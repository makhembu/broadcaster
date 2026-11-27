use aircast_lib::types::StationConfig;
use aircast_lib::icecast::connect_icecast;
use aircast_lib::detector::detect_media_apps;
use std::io::Write;
use std::thread;
use std::time::{Duration, Instant};

#[test]
fn test_app_detection() {
    let apps = detect_media_apps();
    println!("Detected media apps: {}", apps.len());
    for app in &apps {
        println!(" - App: {} (Installed: {})", app.name, app.installed);
    }
    assert!(!apps.is_empty(), "Should detect standard app paths");
}

#[test]
fn test_live_icecast_connection_and_burst() {
    let mut config = StationConfig::default();
    config.username = "admin".to_string();
    config.password = "gl_live_73515da7a228535832b687b83534074c".to_string();
    config.bitrate = 320;

    println!("Testing live connection to {}:{}...", config.host, config.port);
    let mut stream = connect_icecast(&config).expect("Failed to connect to Icecast server");
    println!("Handshake successful: 200 OK (Takeover authorized)");

    // Test 3-second pre-buffer burst (120 KB)
    let burst_chunk = vec![0x55u8; 4096];
    let burst_target = (320 * 1000 / 8) * 3; // 120,000 bytes
    let mut sent = 0;

    println!("Sending 3-second burst ({} bytes)...", burst_target);
    while sent < burst_target {
        stream.write_all(&burst_chunk).expect("Burst write failed");
        sent += burst_chunk.len();
    }
    stream.flush().expect("Flush failed");
    println!("Burst successfully sent: {} bytes", sent);

    // Stream continuous audio for 5 seconds to ensure server does not disconnect
    println!("Streaming live paced audio for 5 seconds...");
    let start = Instant::now();
    let chunk_duration = Duration::from_millis(100);
    let chunk = vec![0xAAu8; 4000]; // 40KB/sec = 320kbps

    while start.elapsed() < Duration::from_secs(5) {
        stream.write_all(&chunk).expect("Paced stream write failed");
        thread::sleep(chunk_duration);
    }
    stream.flush().expect("Final flush failed");
    println!("Paced streaming test passed! Connection remained stable and active.");
}

#[test]
fn test_crate_and_folder_parsing() {
    let dummy_dir = std::env::temp_dir().join("aircast_crate_test");
    let afrohouse_dir = dummy_dir.join("Afro House");
    let amapiano_dir = dummy_dir.join("Amapiano");
    let _ = std::fs::create_dir_all(&afrohouse_dir);
    let _ = std::fs::create_dir_all(&amapiano_dir);

    let song1 = afrohouse_dir.join("track1.mp3");
    let song2 = amapiano_dir.join("track2.mp3");
    let _ = std::fs::write(&song1, b"ID3dummy");
    let _ = std::fs::write(&song2, b"ID3dummy");

    let tracks = aircast_lib::audio::scan_folder_recursive(dummy_dir.to_str().unwrap());
    println!("Found scanned crate tracks: {}", tracks.len());
    for t in &tracks {
        println!(" - Track: {} | Crate: {}", t.title, t.crate_name);
    }
    assert!(tracks.iter().any(|t| t.crate_name == "Afro House"));
    assert!(tracks.iter().any(|t| t.crate_name == "Amapiano"));

    let _ = std::fs::remove_dir_all(&dummy_dir);
}
