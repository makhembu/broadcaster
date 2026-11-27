use std::io::{BufRead, BufReader, Write};
use std::net::{TcpStream, ToSocketAddrs};
use std::time::Duration;
use base64::prelude::*;
use crate::types::StationConfig;

pub fn connect_icecast(config: &StationConfig) -> Result<TcpStream, String> {
    let host_port = format!("{}:{}", config.host, config.port);
    let socket_addrs: Vec<_> = host_port
        .to_socket_addrs()
        .map_err(|e| format!("Could not resolve host '{}': {}", config.host, e))?
        .collect();

    let target_addr = socket_addrs
        .first()
        .ok_or_else(|| format!("No IP address found for host '{}'", config.host))?;

    let mut stream = TcpStream::connect_timeout(
        target_addr,
        Duration::from_secs(4),
    ).map_err(|e| format!("Failed to connect to Icecast server at {}: {}", host_port, e))?;

    // Set short timeout for handshake (4s max so UI remains responsive)
    stream.set_read_timeout(Some(Duration::from_secs(4))).map_err(|e| e.to_string())?;
    stream.set_write_timeout(Some(Duration::from_secs(4))).map_err(|e| e.to_string())?;

    let auth_str = format!("{}:{}", config.username, config.password);
    let auth_base64 = BASE64_STANDARD.encode(auth_str.as_bytes());

    let handshake = format!(
        "SOURCE {} HTTP/1.0\r\n\
        Authorization: Basic {}\r\n\
        Content-Type: audio/mpeg\r\n\
        ice-name: {}\r\n\
        ice-public: 1\r\n\
        ice-description: {}\r\n\
        ice-audio-info: bitrate={};channels=2;samplerate=44100\r\n\
        ice-genre: {}\r\n\
        User-Agent: AirCastStudio/1.0 (Windows)\r\n\
        \r\n",
        config.mount,
        auth_base64,
        config.station_name,
        config.description,
        config.bitrate,
        config.genre
    );

    stream.write_all(handshake.as_bytes()).map_err(|e| format!("Failed to send Icecast handshake: {}", e))?;
    stream.flush().map_err(|e| format!("Failed to flush handshake: {}", e))?;

    // Read HTTP response header line
    let mut reader = BufReader::new(&stream);
    let mut status_line = String::new();
    reader.read_line(&mut status_line).map_err(|e| format!("Server closed connection during handshake: {}", e))?;

    if status_line.contains("200 OK") || status_line.contains("200") {
        // Drain any remaining HTTP headers until empty line
        let mut header_line = String::new();
        while reader.read_line(&mut header_line).is_ok() {
            if header_line.trim().is_empty() {
                break;
            }
            header_line.clear();
        }

        // CRITICAL: Clear socket read timeout so the live stream stays active indefinitely
        stream.set_read_timeout(None).ok();
        stream.set_write_timeout(Some(Duration::from_secs(15))).ok();
        Ok(stream)
    } else if status_line.contains("401") {
        Err(format!("Authentication failed (401 Unauthorized). Verify your username ({}) and stream key.", config.username))
    } else if status_line.contains("403") {
        Err(format!("Access denied (403 Forbidden). Mount point '{}' may already be in use.", config.mount))
    } else {
        Err(format!("Ingest server rejected connection: {}", status_line.trim()))
    }
}

pub fn update_metadata(config: &StationConfig, title: &str) {
    let host_port = format!("{}:{}", config.host, config.port);
    if let Ok(mut addrs) = host_port.to_socket_addrs() {
        if let Some(addr) = addrs.next() {
            if let Ok(mut stream) = TcpStream::connect_timeout(&addr, Duration::from_secs(5)) {
                let auth_str = format!("{}:{}", config.username, config.password);
                let auth_base64 = BASE64_STANDARD.encode(auth_str.as_bytes());
                let encoded_title = url_encode(title);

                let req = format!(
                    "GET /admin/metadata?mode=updinfo&mount={}&song={} HTTP/1.0\r\n\
                    Host: {}\r\n\
                    Authorization: Basic {}\r\n\
                    User-Agent: AirCastStudio/1.0\r\n\
                    Connection: close\r\n\
                    \r\n",
                    config.mount,
                    encoded_title,
                    host_port,
                    auth_base64
                );

                let _ = stream.write_all(req.as_bytes());
                let _ = stream.flush();
            }
        }
    }
}

fn url_encode(input: &str) -> String {
    let mut encoded = String::new();
    for b in input.bytes() {
        match b {
            b'a'..=b'z' | b'A'..=b'Z' | b'0'..=b'9' | b'-' | b'_' | b'.' | b'~' => {
                encoded.push(b as char);
            }
            b' ' => encoded.push_str("%20"),
            _ => {
                encoded.push_str(&format!("%{:02X}", b));
            }
        }
    }
    encoded
}
