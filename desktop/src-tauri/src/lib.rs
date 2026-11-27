pub mod types;
pub mod icecast;
pub mod audio;
pub mod detector;

use tauri::{Emitter, State};
use crate::audio::{list_audio_devices, parse_track, BroadcastController};
use crate::detector::{detect_media_apps, launch_app, DetectedApp};
use crate::icecast::connect_icecast;
use crate::types::{AudioDevice, BroadcastState, StationConfig, TrackItem};

pub struct AppState {
    pub controller: BroadcastController,
}

#[tauri::command]
fn get_audio_devices() -> (Vec<AudioDevice>, Vec<AudioDevice>) {
    list_audio_devices()
}

#[tauri::command]
fn get_detected_apps() -> Vec<DetectedApp> {
    detect_media_apps()
}

#[tauri::command]
fn launch_external_app(exe_path: String) -> Result<(), String> {
    launch_app(&exe_path)
}

#[tauri::command]
fn parse_audio_files(paths: Vec<String>) -> Vec<TrackItem> {
    let mut tracks = Vec::new();
    for p in paths {
        let path = std::path::Path::new(&p);
        if path.is_dir() {
            tracks.extend(crate::audio::scan_folder_recursive(&p));
        } else if path.is_file() {
            tracks.push(parse_track(&p));
        }
    }
    tracks
}

#[tauri::command]
fn scan_folder_tree(folder_path: String) -> Vec<TrackItem> {
    crate::audio::scan_folder_recursive(&folder_path)
}

#[tauri::command]
fn open_file_dialog() -> Vec<TrackItem> {
    let files = rfd::FileDialog::new()
        .add_filter("Audio Files", &["mp3", "wav", "aac", "flac", "m4a", "ogg"])
        .add_filter("All Files", &["*"])
        .set_title("Select Audio Tracks to Broadcast")
        .pick_files();

    if let Some(paths) = files {
        let string_paths: Vec<String> = paths.into_iter().filter_map(|p| p.to_str().map(|s| s.to_string())).collect();
        parse_audio_files(string_paths)
    } else {
        Vec::new()
    }
}

#[tauri::command]
fn open_folder_dialog() -> Vec<TrackItem> {
    let folder = rfd::FileDialog::new()
        .set_title("Select Music Folder or Crate (e.g. Afro House, Amapiano)")
        .pick_folder();

    if let Some(path) = folder {
        if let Some(path_str) = path.to_str() {
            scan_folder_tree(path_str.to_string())
        } else {
            Vec::new()
        }
    } else {
        Vec::new()
    }
}

#[tauri::command]
async fn test_connection(config: StationConfig) -> Result<String, String> {
    tokio::task::spawn_blocking(move || {
        let _stream = connect_icecast(&config)?;
        Ok(format!("Successfully connected to {} on mount point {}!", config.host, config.mount))
    })
    .await
    .map_err(|e| format!("Task error: {}", e))?
}

#[tauri::command]
fn start_broadcast(
    state: State<'_, AppState>,
    config: StationConfig,
    mode: String,
    tracks: Vec<TrackItem>,
    mic_device: Option<String>,
) -> Result<(), String> {
    state.controller.start_broadcast(config, mode, tracks, mic_device)
}

#[tauri::command]
fn stop_broadcast(state: State<'_, AppState>) -> Result<(), String> {
    state.controller.stop();
    Ok(())
}

#[tauri::command]
fn skip_track(state: State<'_, AppState>) -> Result<(), String> {
    state.controller.skip();
    Ok(())
}

#[tauri::command]
fn set_mic_active(state: State<'_, AppState>, active: bool) -> Result<(), String> {
    state.controller.set_mic(active);
    Ok(())
}

#[tauri::command]
fn set_mic_volume(state: State<'_, AppState>, volume: f32) -> Result<(), String> {
    state.controller.set_mic_vol(volume);
    Ok(())
}

#[tauri::command]
fn get_broadcast_status(state: State<'_, AppState>) -> BroadcastState {
    state.controller.get_status()
}

#[cfg_attr(mobile, tauri::mobile_entry_point)]
pub fn run() {
    tauri::Builder::default()
        .manage(AppState {
            controller: BroadcastController::new(),
        })
        .on_window_event(|window, event| {
            match event {
                tauri::WindowEvent::DragDrop(tauri::DragDropEvent::Enter { .. }) => {
                    let _ = window.emit("aircast://drag-enter", ());
                }
                tauri::WindowEvent::DragDrop(tauri::DragDropEvent::Leave) => {
                    let _ = window.emit("aircast://drag-leave", ());
                }
                tauri::WindowEvent::DragDrop(tauri::DragDropEvent::Drop { paths, .. }) => {
                    let _ = window.emit("aircast://drag-leave", ());
                    let string_paths: Vec<String> = paths.iter().filter_map(|p| p.to_str().map(|s| s.to_string())).collect();
                    let tracks = parse_audio_files(string_paths);
                    if !tracks.is_empty() {
                        let _ = window.emit("aircast://files-dropped", tracks);
                    }
                }
                _ => {}
            }
        })
        .invoke_handler(tauri::generate_handler![
            get_audio_devices,
            get_detected_apps,
            launch_external_app,
            parse_audio_files,
            scan_folder_tree,
            open_file_dialog,
            open_folder_dialog,
            test_connection,
            start_broadcast,
            stop_broadcast,
            skip_track,
            set_mic_active,
            set_mic_volume,
            get_broadcast_status,
        ])
        .run(tauri::generate_context!())
        .expect("error while running aircast studio");
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_parse_and_crate_detection() {
        let test_dir = std::env::temp_dir().join("aircast_crate_test");
        let crate_afro = test_dir.join("Afro House");
        let crate_amapiano = test_dir.join("Amapiano");
        let _ = std::fs::create_dir_all(&crate_afro);
        let _ = std::fs::create_dir_all(&crate_amapiano);

        // Copy sample MP3 or create dummy files
        let track1 = crate_afro.join("Black Coffee - Drive.mp3");
        let track2 = crate_amapiano.join("Kabza De Small - Nana Thula.mp3");
        let _ = std::fs::write(&track1, b"ID3dummydata");
        let _ = std::fs::write(&track2, b"ID3dummydata");

        let tracks = scan_folder_tree(test_dir.to_str().unwrap().to_string());
        assert_eq!(tracks.len(), 2);

        let t1 = tracks.iter().find(|t| t.title.contains("Drive")).expect("Track 1 found");
        assert_eq!(t1.crate_name, "Afro House");
        assert_eq!(t1.artist, "Black Coffee");

        let t2 = tracks.iter().find(|t| t.title.contains("Nana Thula")).expect("Track 2 found");
        assert_eq!(t2.crate_name, "Amapiano");
        assert_eq!(t2.artist, "Kabza De Small");

        // Clean up
        let _ = std::fs::remove_dir_all(&test_dir);
    }
}
