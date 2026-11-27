use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct StationConfig {
    pub name: String,
    pub host: String,
    pub port: u16,
    pub mount: String,
    pub username: String,
    pub password: String,
    pub bitrate: u32,
    pub station_name: String,
    pub description: String,
    pub genre: String,
}

impl Default for StationConfig {
    fn default() -> Self {
        Self {
            name: "GoodLife Radio 254".to_string(),
            host: "stream.darajadigital.com".to_string(),
            port: 8005,
            mount: "/live".to_string(),
            username: "admin".to_string(),
            password: "".to_string(),
            bitrate: 320,
            station_name: "GoodLife Radio 254 Live Takeover".to_string(),
            description: "AirCast Studio Live Master Stream".to_string(),
            genre: "Afrobeats / Amapiano / Urban".to_string(),
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct TrackItem {
    pub id: String,
    pub file_path: String,
    pub title: String,
    pub artist: String,
    pub duration_secs: u64,
    pub file_size: u64,
    pub crate_name: String,
    pub genre: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct CrateInfo {
    pub name: String,
    pub track_count: usize,
    pub total_duration_secs: u64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct AudioDevice {
    pub id: String,
    pub name: String,
    pub is_default: bool,
    pub is_input: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct BroadcastState {
    pub is_live: bool,
    pub mode: String,
    pub current_track: Option<TrackItem>,
    pub current_track_index: usize,
    pub uptime_secs: u64,
    pub bytes_sent: u64,
    pub bitrate: u32,
    pub peak_left: f32,
    pub peak_right: f32,
    pub mic_active: bool,
    pub mic_volume: f32,
    pub error_message: Option<String>,
}

impl Default for BroadcastState {
    fn default() -> Self {
        Self {
            is_live: false,
            mode: "playlist".to_string(),
            current_track: None,
            current_track_index: 0,
            uptime_secs: 0,
            bytes_sent: 0,
            bitrate: 320,
            peak_left: 0.0,
            peak_right: 0.0,
            mic_active: false,
            mic_volume: 1.0,
            error_message: None,
        }
    }
}
