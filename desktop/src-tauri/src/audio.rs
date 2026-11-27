use std::fs::File;
use std::io::{Read, Write};
use std::path::Path;
use std::sync::atomic::{AtomicBool, AtomicU64, AtomicUsize, Ordering};
use std::sync::{Arc, Mutex};
use std::thread;
use std::time::{Duration, Instant};

use cpal::traits::{DeviceTrait, HostTrait};
use id3::TagLike;
use crate::icecast::{connect_icecast, update_metadata};
use crate::types::{AudioDevice, BroadcastState, StationConfig, TrackItem};

pub struct BroadcastController {
    is_running: Arc<AtomicBool>,
    skip_requested: Arc<AtomicBool>,
    mic_active: Arc<AtomicBool>,
    mic_volume: Arc<Mutex<f32>>,
    current_index: Arc<AtomicUsize>,
    bytes_sent: Arc<AtomicU64>,
    uptime_secs: Arc<AtomicU64>,
    state: Arc<Mutex<BroadcastState>>,
}

impl BroadcastController {
    pub fn new() -> Self {
        Self {
            is_running: Arc::new(AtomicBool::new(false)),
            skip_requested: Arc::new(AtomicBool::new(false)),
            mic_active: Arc::new(AtomicBool::new(false)),
            mic_volume: Arc::new(Mutex::new(1.0)),
            current_index: Arc::new(AtomicUsize::new(0)),
            bytes_sent: Arc::new(AtomicU64::new(0)),
            uptime_secs: Arc::new(AtomicU64::new(0)),
            state: Arc::new(Mutex::new(BroadcastState::default())),
        }
    }

    pub fn is_live(&self) -> bool {
        self.is_running.load(Ordering::SeqCst)
    }

    pub fn stop(&self) {
        self.is_running.store(false, Ordering::SeqCst);
        let mut st = self.state.lock().unwrap();
        st.is_live = false;
        st.error_message = None;
    }

    pub fn skip(&self) {
        self.skip_requested.store(true, Ordering::SeqCst);
    }

    pub fn set_mic(&self, active: bool) {
        self.mic_active.store(active, Ordering::SeqCst);
        if let Ok(mut st) = self.state.lock() {
            st.mic_active = active;
        }
    }

    pub fn set_mic_vol(&self, vol: f32) {
        if let Ok(mut v) = self.mic_volume.lock() {
            *v = vol.clamp(0.0, 2.0);
        }
        if let Ok(mut st) = self.state.lock() {
            st.mic_volume = vol;
        }
    }

    pub fn get_status(&self) -> BroadcastState {
        let mut st = self.state.lock().unwrap().clone();
        st.bytes_sent = self.bytes_sent.load(Ordering::Relaxed);
        st.uptime_secs = self.uptime_secs.load(Ordering::Relaxed);
        st.current_track_index = self.current_index.load(Ordering::Relaxed);
        st.is_live = self.is_running.load(Ordering::SeqCst);
        st
    }

    pub fn start_broadcast(
        &self,
        config: StationConfig,
        mode: String,
        tracks: Vec<TrackItem>,
        _mic_device: Option<String>,
    ) -> Result<(), String> {
        if self.is_live() {
            return Err("Broadcast is already running".to_string());
        }

        if tracks.is_empty() && mode == "playlist" {
            return Err("Playlist is empty. Please add audio files before going live.".to_string());
        }

        // Test connection first
        let mut socket = connect_icecast(&config)?;

        self.is_running.store(true, Ordering::SeqCst);
        self.skip_requested.store(false, Ordering::SeqCst);
        self.bytes_sent.store(0, Ordering::SeqCst);
        self.uptime_secs.store(0, Ordering::SeqCst);
        self.current_index.store(0, Ordering::SeqCst);

        {
            let mut st = self.state.lock().unwrap();
            st.is_live = true;
            st.mode = mode.clone();
            st.bitrate = config.bitrate;
            st.error_message = None;
            st.current_track = tracks.first().cloned();
        }

        let is_running = self.is_running.clone();
        let skip_requested = self.skip_requested.clone();
        let bytes_sent = self.bytes_sent.clone();
        let uptime_secs = self.uptime_secs.clone();
        let current_index = self.current_index.clone();
        let state = self.state.clone();

        thread::spawn(move || {
            let start_time = Instant::now();
            let mut track_idx = 0;
            let byte_rate = (config.bitrate * 1000 / 8) as usize; // e.g. 40,000 B/s for 320kbps
            let chunk_size = 4096;
            let chunk_duration = Duration::from_micros((chunk_size as u64 * 1_000_000) / byte_rate as u64);

            // 1. Send Pre-Buffer Burst (3 seconds = ~120KB at 320kbps)
            // This primes Liquidsoap harbor buffer so it NEVER disconnects
            let prebuffer_target = byte_rate * 3;
            let mut prebuffered = 0;

            if let Some(first_track) = tracks.get(0) {
                if let Ok(mut f) = File::open(&first_track.file_path) {
                    let mut buf = vec![0u8; chunk_size];
                    while prebuffered < prebuffer_target && is_running.load(Ordering::SeqCst) {
                        match f.read(&mut buf) {
                            Ok(0) => break,
                            Ok(n) => {
                                if socket.write_all(&buf[..n]).is_err() {
                                    is_running.store(false, Ordering::SeqCst);
                                    if let Ok(mut st) = state.lock() {
                                        st.error_message = Some("Failed to stream pre-buffer to server".to_string());
                                        st.is_live = false;
                                    }
                                    return;
                                }
                                prebuffered += n;
                                bytes_sent.fetch_add(n as u64, Ordering::Relaxed);
                            }
                            Err(_) => break,
                        }
                    }
                }
            }

            // Update metadata for first song
            if let Some(t) = tracks.get(0) {
                let song_meta = format!("{} - {}", t.artist, t.title);
                update_metadata(&config, &song_meta);
            }

            // 2. Continuous Broadcast Loop
            while is_running.load(Ordering::SeqCst) {
                if tracks.is_empty() {
                    thread::sleep(Duration::from_millis(100));
                    continue;
                }

                let track = match tracks.get(track_idx) {
                    Some(t) => t.clone(),
                    None => {
                        // Loop back to beginning
                        track_idx = 0;
                        current_index.store(0, Ordering::Relaxed);
                        continue;
                    }
                };

                current_index.store(track_idx, Ordering::Relaxed);
                if let Ok(mut st) = state.lock() {
                    st.current_track = Some(track.clone());
                    st.current_track_index = track_idx;
                }

                // Push live metadata update
                let song_meta = format!("{} - {}", track.artist, track.title);
                update_metadata(&config, &song_meta);

                let mut file = match File::open(&track.file_path) {
                    Ok(f) => f,
                    Err(e) => {
                        eprintln!("Failed to open track {}: {}", track.file_path, e);
                        track_idx = (track_idx + 1) % tracks.len();
                        continue;
                    }
                };

                let mut buf = vec![0u8; chunk_size];
                let mut chunk_timer = Instant::now();

                loop {
                    if !is_running.load(Ordering::SeqCst) {
                        break;
                    }

                    if skip_requested.swap(false, Ordering::SeqCst) {
                        break;
                    }

                    match file.read(&mut buf) {
                        Ok(0) => break, // Track finished, advance to next
                        Ok(n) => {
                            if socket.write_all(&buf[..n]).is_err() {
                                is_running.store(false, Ordering::SeqCst);
                                if let Ok(mut st) = state.lock() {
                                    st.error_message = Some("Disconnected from broadcast server".to_string());
                                    st.is_live = false;
                                }
                                return;
                            }

                            bytes_sent.fetch_add(n as u64, Ordering::Relaxed);
                            uptime_secs.store(start_time.elapsed().as_secs(), Ordering::Relaxed);

                            // Calculate peak decibel approximation for VU meter
                            let mut peak: f32 = 0.0;
                            for &b in &buf[..n] {
                                let sample = (b as f32 - 128.0).abs() / 128.0;
                                if sample > peak {
                                    peak = sample;
                                }
                            }
                            if let Ok(mut st) = state.lock() {
                                st.peak_left = peak;
                                st.peak_right = peak * 0.95;
                            }

                            // Precise rate limiting to 1x broadcast speed
                            let elapsed = chunk_timer.elapsed();
                            if elapsed < chunk_duration {
                                thread::sleep(chunk_duration - elapsed);
                            }
                            chunk_timer = Instant::now();
                        }
                        Err(e) => {
                            eprintln!("Error reading audio file: {}", e);
                            break;
                        }
                    }
                }

                track_idx = (track_idx + 1) % tracks.len();
            }

            let _ = socket.flush();
            if let Ok(mut st) = state.lock() {
                st.is_live = false;
            }
        });

        Ok(())
    }
}

pub fn list_audio_devices() -> (Vec<AudioDevice>, Vec<AudioDevice>) {
    let host = cpal::default_host();
    let mut inputs = Vec::new();
    let mut outputs = Vec::new();

    let default_input_name = host.default_input_device()
        .and_then(|d| d.description().ok())
        .map(|desc| desc.name().to_string());
        
    let default_output_name = host.default_output_device()
        .and_then(|d| d.description().ok())
        .map(|desc| desc.name().to_string());

    if let Ok(devs) = host.input_devices() {
        for (i, dev) in devs.enumerate() {
            if let Ok(desc) = dev.description() {
                let name = desc.name().to_string();
                let is_default = default_input_name.as_ref() == Some(&name);
                inputs.push(AudioDevice {
                    id: format!("in_{}", i),
                    name,
                    is_default,
                    is_input: true,
                });
            }
        }
    }

    if let Ok(devs) = host.output_devices() {
        for (i, dev) in devs.enumerate() {
            if let Ok(desc) = dev.description() {
                let name = desc.name().to_string();
                let is_default = default_output_name.as_ref() == Some(&name);
                outputs.push(AudioDevice {
                    id: format!("out_{}", i),
                    name,
                    is_default,
                    is_input: false,
                });
            }
        }
    }

    (inputs, outputs)
}

pub fn parse_track(path_str: &str) -> TrackItem {
    let path = Path::new(path_str);
    let file_size = std::fs::metadata(path).map(|m| m.len()).unwrap_or(0);
    let default_filename = path.file_stem().and_then(|s| s.to_str()).unwrap_or("Unknown Track");

    let mut artist = "AirCast Live".to_string();
    let mut title = default_filename.to_string();
    let mut genre = String::new();
    let mut duration_secs = if file_size > 0 { (file_size * 8) / (320 * 1000) } else { 0 };

    if let Ok(tag) = id3::Tag::read_from_path(path) {
        if let Some(a) = tag.artist() {
            if !a.trim().is_empty() {
                artist = a.trim().to_string();
            }
        }
        if let Some(t) = tag.title() {
            if !t.trim().is_empty() {
                title = t.trim().to_string();
            }
        }
        if let Some(g) = tag.genre() {
            if !g.trim().is_empty() {
                genre = g.trim().to_string();
            }
        }
        if let Some(d) = tag.duration() {
            if d > 0 {
                duration_secs = (d / 1000) as u64;
            }
        }
    } else if default_filename.contains(" - ") {
        let parts: Vec<&str> = default_filename.splitn(2, " - ").collect();
        if parts.len() == 2 {
            artist = parts[0].trim().to_string();
            title = parts[1].trim().to_string();
        }
    }

    let parent_name = path.parent()
        .and_then(|p| p.file_name())
        .and_then(|s| s.to_str())
        .unwrap_or("General");

    let crate_name = if !parent_name.is_empty() && parent_name != "Downloads" && parent_name != "Music" && parent_name != "Desktop" {
        parent_name.to_string()
    } else if !genre.is_empty() {
        genre.clone()
    } else {
        "General".to_string()
    };

    TrackItem {
        id: format!("{:x}", md5_hash(path_str)),
        file_path: path_str.to_string(),
        title,
        artist,
        duration_secs,
        file_size,
        crate_name,
        genre,
    }
}

pub fn scan_folder_recursive(dir_path: &str) -> Vec<TrackItem> {
    let mut tracks = Vec::new();
    let root = Path::new(dir_path);
    if !root.is_dir() {
        return tracks;
    }
    scan_dir_inner(root, "", &mut tracks);
    tracks
}

fn scan_dir_inner(dir: &Path, crate_override: &str, out: &mut Vec<TrackItem>) {
    let entries = match std::fs::read_dir(dir) {
        Ok(e) => e,
        Err(_) => return,
    };

    let dir_name = dir.file_name().and_then(|s| s.to_str()).unwrap_or("");
    let current_crate = if !crate_override.is_empty() {
        crate_override
    } else if !dir_name.is_empty() {
        dir_name
    } else {
        "General"
    };

    for entry in entries.flatten() {
        let path = entry.path();
        if path.is_dir() {
            let sub_name = path.file_name().and_then(|s| s.to_str()).unwrap_or("");
            scan_dir_inner(&path, sub_name, out);
        } else if path.is_file() {
            let ext = path.extension().and_then(|s| s.to_str()).map(|s| s.to_lowercase()).unwrap_or_default();
            if matches!(ext.as_str(), "mp3" | "wav" | "aac" | "flac" | "m4a" | "ogg") {
                if let Some(path_str) = path.to_str() {
                    let mut track = parse_track(path_str);
                    if track.crate_name == "General" || track.crate_name.is_empty() {
                        track.crate_name = current_crate.to_string();
                    }
                    out.push(track);
                }
            }
        }
    }
}

fn md5_hash(input: &str) -> u64 {
    let mut hash: u64 = 5381;
    for b in input.bytes() {
        hash = ((hash << 5).wrapping_add(hash)).wrapping_add(b as u64);
    }
    hash
}
