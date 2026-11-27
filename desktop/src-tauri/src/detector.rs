use std::path::Path;
use std::process::Command;
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct DetectedApp {
    pub id: String,
    pub name: String,
    pub category: String, // "dj", "player", "system"
    pub installed: bool,
    pub exe_path: Option<String>,
    pub download_url: String,
    pub description: String,
}

pub fn detect_media_apps() -> Vec<DetectedApp> {
    let program_files = std::env::var("ProgramFiles").unwrap_or_else(|_| "C:\\Program Files".to_string());
    let program_files_x86 = std::env::var("ProgramFiles(x86)").unwrap_or_else(|_| "C:\\Program Files (x86)".to_string());
    let app_data = std::env::var("APPDATA").unwrap_or_else(|_| "".to_string());
    let local_app_data = std::env::var("LOCALAPPDATA").unwrap_or_else(|_| "".to_string());

    let mut apps = Vec::new();

    // 1. VirtualDJ
    let vdj_paths = [
        format!("{}\\VirtualDJ\\virtualdj.exe", program_files),
        format!("{}\\VirtualDJ\\virtualdj8.exe", program_files),
        format!("{}\\VirtualDJ\\virtualdj.exe", program_files_x86),
        format!("{}\\VirtualDJ\\virtualdj.exe", local_app_data),
    ];
    let vdj_installed = vdj_paths.iter().find(|p| Path::new(p).exists()).cloned();
    apps.push(DetectedApp {
        id: "virtualdj".to_string(),
        name: "VirtualDJ".to_string(),
        category: "dj".to_string(),
        installed: vdj_installed.is_some(),
        exe_path: vdj_installed,
        download_url: "https://www.virtualdj.com/download/".to_string(),
        description: "Professional DJ mixing software. Stream your decks and live mix directly.".to_string(),
    });

    // 2. VLC Media Player
    let vlc_paths = [
        format!("{}\\VideoLAN\\VLC\\vlc.exe", program_files),
        format!("{}\\VideoLAN\\VLC\\vlc.exe", program_files_x86),
    ];
    let vlc_installed = vlc_paths.iter().find(|p| Path::new(p).exists()).cloned();
    apps.push(DetectedApp {
        id: "vlc".to_string(),
        name: "VLC Media Player".to_string(),
        category: "player".to_string(),
        installed: vlc_installed.is_some(),
        exe_path: vlc_installed,
        download_url: "https://www.videolan.org/vlc/".to_string(),
        description: "World's most popular open-source media player. Plays any song or video.".to_string(),
    });

    // 3. Winamp
    let winamp_paths = [
        format!("{}\\Winamp\\winamp.exe", program_files_x86),
        format!("{}\\Winamp\\winamp.exe", program_files),
    ];
    let winamp_installed = winamp_paths.iter().find(|p| Path::new(p).exists()).cloned();
    apps.push(DetectedApp {
        id: "winamp".to_string(),
        name: "Winamp".to_string(),
        category: "player".to_string(),
        installed: winamp_installed.is_some(),
        exe_path: winamp_installed,
        download_url: "https://www.winamp.com/".to_string(),
        description: "The classic radio broadcaster's favorite media player with equalizer.".to_string(),
    });

    // 4. Spotify
    let spotify_paths = [
        format!("{}\\Spotify\\Spotify.exe", app_data),
        format!("{}\\Microsoft\\WindowsApps\\Spotify.exe", local_app_data),
    ];
    let spotify_installed = spotify_paths.iter().find(|p| Path::new(p).exists()).cloned();
    apps.push(DetectedApp {
        id: "spotify".to_string(),
        name: "Spotify".to_string(),
        category: "player".to_string(),
        installed: spotify_installed.is_some(),
        exe_path: spotify_installed,
        download_url: "https://www.spotify.com/download/".to_string(),
        description: "Stream curated playlists or albums directly from your Spotify account.".to_string(),
    });

    // 5. Windows Media Player
    let wmp_paths = [
        format!("{}\\Windows Media Player\\wmplayer.exe", program_files),
        format!("{}\\Windows Media Player\\wmplayer.exe", program_files_x86),
    ];
    let wmp_installed = wmp_paths.iter().find(|p| Path::new(p).exists()).cloned();
    apps.push(DetectedApp {
        id: "wmplayer".to_string(),
        name: "Windows Media Player".to_string(),
        category: "player".to_string(),
        installed: wmp_installed.is_some(),
        exe_path: wmp_installed,
        download_url: "https://support.microsoft.com/windows/get-windows-media-player".to_string(),
        description: "Standard built-in Windows media player for music libraries.".to_string(),
    });

    apps
}

pub fn launch_app(exe_path: &str) -> Result<(), String> {
    if !Path::new(exe_path).exists() {
        return Err(format!("Application executable not found at: {}", exe_path));
    }

    Command::new(exe_path)
        .spawn()
        .map_err(|e| format!("Failed to launch application: {}", e))?;

    Ok(())
}
