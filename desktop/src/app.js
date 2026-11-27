// AirCast Studio - Windows Broadcaster Controller
(function() {
  // Tauri IPC helper
  const invoke = (cmd, args = {}) => {
    if (window.__TAURI__ && window.__TAURI__.core && window.__TAURI__.core.invoke) {
      return window.__TAURI__.core.invoke(cmd, args);
    }
    console.warn(`[Tauri Mock] Invoke '${cmd}':`, args);
    return Promise.resolve(mockTauriCommand(cmd, args));
  };

  function mockTauriCommand(cmd, args) {
    if (cmd === 'get_detected_apps') {
      return [
        { id: 'virtualdj', name: 'VirtualDJ', category: 'dj', installed: true, exe_path: 'C:\\Program Files\\VirtualDJ\\virtualdj.exe', download_url: 'https://www.virtualdj.com/download/', description: 'Professional DJ mixing software.' },
        { id: 'vlc', name: 'VLC Media Player', category: 'player', installed: true, exe_path: 'C:\\Program Files\\VideoLAN\\VLC\\vlc.exe', download_url: 'https://www.videolan.org/vlc/', description: 'Plays any media format.' },
        { id: 'winamp', name: 'Winamp', category: 'player', installed: false, exe_path: null, download_url: 'https://www.winamp.com/', description: 'Classic media player.' },
      ];
    }
    if (cmd === 'get_audio_devices') {
      return [
        [{ id: 'mic_default', name: 'Microphone Array (Default)', is_default: true, is_input: true }],
        [{ id: 'speaker_default', name: 'Speakers (Default Output)', is_default: true, is_input: false }]
      ];
    }
    if (cmd === 'test_connection') {
      return 'Connected 200 OK (Simulated)';
    }
    if (cmd === 'get_broadcast_status') {
      return { is_live: state.isLive, uptime_secs: state.uptime, bytes_sent: state.bytesSent, peak_left: state.isLive ? 0.65 : 0, peak_right: state.isLive ? 0.62 : 0 };
    }
    return null;
  }

  // Application State
  const state = {
    mode: 'playlist', // 'playlist' | 'virtualdj' | 'vlc' | 'winamp' | 'system'
    isLive: false,
    uptime: 0,
    bytesSent: 0,
    playlist: [],
    currentTrackIndex: 0,
    isPlaying: false,
    loop: true,
    shuffle: false,
    micActive: false,
    micVolume: 1.0,
    detectedApps: [],
    stationConfig: {
      name: 'GoodLife Radio 254',
      host: 'stream.darajadigital.com',
      port: 8005,
      mount: '/live',
      username: 'admin',
      password: 'gl_live_73515da7a228535832b687b83534074c',
      bitrate: 320,
      station_name: 'GoodLife Radio 254 Live Takeover',
      description: 'AirCast Studio Live Stream',
      genre: 'Afrobeats / Amapiano / Urban'
    }
  };

  // DOM Elements
  const btnGoLive = document.getElementById('btnGoLive');
  const btnGoLiveText = document.getElementById('btnGoLiveText');
  const liveIndicator = document.getElementById('liveIndicator');
  const liveLabel = document.getElementById('liveLabel');
  const uptimeDisplay = document.getElementById('uptimeDisplay');
  const serverDisplay = document.getElementById('serverDisplay');
  const btnTestConn = document.getElementById('btnTestConn');
  const btnSettings = document.getElementById('btnSettings');
  const settingsModal = document.getElementById('settingsModal');
  const btnCloseSettings = document.getElementById('btnCloseSettings');
  const btnSaveSettings = document.getElementById('btnSaveSettings');
  const btnModalTest = document.getElementById('btnModalTest');

  // Source Elements
  const sourceCards = document.querySelectorAll('.source-card');
  const viewPlaylist = document.getElementById('viewPlaylist');
  const viewExternal = document.getElementById('viewExternal');
  const launcherBox = document.getElementById('launcherBox');
  const launcherTitle = document.getElementById('launcherTitle');
  const launcherDesc = document.getElementById('launcherDesc');
  const btnLaunchApp = document.getElementById('btnLaunchApp');
  const launcherDownload = document.getElementById('launcherDownload');
  const externalViewTitle = document.getElementById('externalViewTitle');
  const externalHeroTitle = document.getElementById('externalHeroTitle');
  const externalHeroDesc = document.getElementById('externalHeroDesc');
  const externalHeroIcon = document.getElementById('externalHeroIcon');
  const btnOpenExternalApp = document.getElementById('btnOpenExternalApp');
  const btnPreviewVlc = document.getElementById('btnPreviewVlc');

  // Playlist Elements
  const btnAddFiles = document.getElementById('btnAddFiles');
  const btnClearPlaylist = document.getElementById('btnClearPlaylist');
  const filePicker = document.getElementById('filePicker');
  const dropZone = document.getElementById('dropZone');
  const playlistBody = document.getElementById('playlistBody');
  const nowTitle = document.getElementById('nowTitle');
  const nowArtist = document.getElementById('nowArtist');
  const progressFill = document.getElementById('progressFill');
  const btnPlayPause = document.getElementById('btnPlayPause');
  const btnSkipNext = document.getElementById('btnSkipNext');
  const btnSkipPrev = document.getElementById('btnSkipPrev');
  const btnLoopToggle = document.getElementById('btnLoopToggle');
  const btnShuffleToggle = document.getElementById('btnShuffleToggle');

  // Mixer Elements
  const meterLeft = document.getElementById('meterLeft');
  const meterRight = document.getElementById('meterRight');
  const btnMicToggle = document.getElementById('btnMicToggle');
  const micBtnText = document.getElementById('micBtnText');
  const micVolSlider = document.getElementById('micVolSlider');
  const micDeviceSelect = document.getElementById('micDeviceSelect');
  const telemetryBitrate = document.getElementById('telemetryBitrate');
  const telemetryBytes = document.getElementById('telemetryBytes');

  // 1. Initialize App
  function init() {
    loadSavedSettings();
    updateServerDisplay();
    refreshDetectedApps();
    refreshAudioDevices();
    startStatusPolling();
    attachEventListeners();
  }

  function loadSavedSettings() {
    try {
      const saved = localStorage.getItem('aircast_station_config');
      if (saved) {
        Object.assign(state.stationConfig, JSON.parse(saved));
      }
    } catch (e) {}
  }

  function updateServerDisplay() {
    serverDisplay.textContent = `${state.stationConfig.host}:${state.stationConfig.port}${state.stationConfig.mount}`;
    telemetryBitrate.textContent = `${state.stationConfig.bitrate} kbps`;
  }

  // 2. Detect Media Apps on PC
  async function refreshDetectedApps() {
    try {
      const apps = await invoke('get_detected_apps');
      state.detectedApps = apps || [];

      // Update Cards
      const vdj = state.detectedApps.find(a => a.id === 'virtualdj');
      const vlc = state.detectedApps.find(a => a.id === 'vlc');
      const winamp = state.detectedApps.find(a => a.id === 'winamp');

      updateAppBadge('badgeVirtualDJ', vdj);
      updateAppBadge('badgeVLC', vlc);
      updateAppBadge('badgeWinamp', winamp);
    } catch (e) {
      console.error('Failed to detect apps:', e);
    }
  }

  function updateAppBadge(elemId, app) {
    const el = document.getElementById(elemId);
    if (!el) return;
    if (app && app.installed) {
      el.textContent = 'Installed';
      el.className = 'card-badge installed';
    } else {
      el.textContent = 'Not Installed';
      el.className = 'card-badge';
    }
  }

  async function refreshAudioDevices() {
    try {
      const res = await invoke('get_audio_devices');
      if (res && res[0]) {
        micDeviceSelect.innerHTML = '';
        res[0].forEach(d => {
          const opt = document.createElement('option');
          opt.value = d.id;
          opt.textContent = d.is_default ? `${d.name} (Default)` : d.name;
          if (d.is_default) opt.selected = true;
          micDeviceSelect.appendChild(opt);
        });
      }
    } catch (e) {}
  }

  // 3. Source Mode Switcher
  function selectMode(newMode) {
    state.mode = newMode;
    sourceCards.forEach(c => {
      c.classList.toggle('active', c.getAttribute('data-mode') === newMode);
    });

    if (newMode === 'playlist') {
      viewPlaylist.style.display = 'flex';
      viewExternal.style.display = 'none';
      launcherBox.style.display = 'none';
    } else {
      viewPlaylist.style.display = 'none';
      viewExternal.style.display = 'flex';
      setupExternalView(newMode);
    }
  }

  function setupExternalView(mode) {
    const app = state.detectedApps.find(a => a.id === mode);
    let title = 'EXTERNAL APP STREAMING';
    let hero = 'Broadcasting Desktop Audio';
    let desc = 'AirCast Studio captures the master sound output. Any music you play will be streamed live.';
    let icon = '🎧';

    if (mode === 'virtualdj') {
      title = 'VIRTUAL DJ STREAMING';
      hero = 'Broadcasting from VirtualDJ';
      desc = 'AirCast captures everything you cue and mix in VirtualDJ in real-time. No virtual cables needed!';
      icon = '🎧';
    } else if (mode === 'vlc') {
      title = 'VLC MEDIA PLAYER STREAMING';
      hero = 'Broadcasting from VLC Media Player';
      desc = 'Play your songs or video audio in VLC. AirCast streams it straight to GoodLife Radio!';
      icon = '🎬';
    } else if (mode === 'winamp') {
      title = 'WINAMP STREAMING';
      hero = 'Broadcasting from Winamp';
      desc = 'Play audio files or streams in Winamp with your custom EQ settings.';
      icon = '📻';
    } else if (mode === 'system') {
      title = 'SYSTEM AUDIO STREAMING';
      hero = 'Broadcasting Spotify / YouTube / Browser';
      desc = 'Streams whatever music or video sound is currently playing on your Windows computer.';
      icon = '🌐';
    }

    externalViewTitle.textContent = title;
    externalHeroTitle.textContent = hero;
    externalHeroDesc.textContent = desc;
    externalHeroIcon.textContent = icon;

    if (app && app.installed && app.exe_path) {
      btnOpenExternalApp.style.display = 'inline-block';
      btnOpenExternalApp.textContent = `🚀 Open ${app.name}`;
      btnOpenExternalApp.onclick = () => launchApp(app.exe_path);
      launcherBox.style.display = 'block';
      launcherTitle.textContent = `${app.name} (Installed)`;
      launcherDesc.textContent = `Click to launch ${app.name}. AirCast will stream your sound as soon as you hit GO LIVE.`;
      btnLaunchApp.style.display = 'inline-block';
      btnLaunchApp.onclick = () => launchApp(app.exe_path);
      launcherDownload.style.display = 'none';
    } else if (app) {
      btnOpenExternalApp.style.display = 'none';
      launcherBox.style.display = 'block';
      launcherTitle.textContent = `${app.name} (Not Installed)`;
      launcherDesc.textContent = `${app.description} You can download it for free or use our Built-in DJ Player.`;
      btnLaunchApp.style.display = 'none';
      launcherDownload.style.display = 'inline-block';
      launcherDownload.href = app.download_url;
      launcherDownload.textContent = `📥 Download free official ${app.name}`;
    } else {
      launcherBox.style.display = 'none';
      btnOpenExternalApp.style.display = 'none';
    }
  }

  async function launchApp(exePath) {
    try {
      await invoke('launch_external_app', { exePath });
    } catch (e) {
      alert(`Could not launch app: ${e}`);
    }
  }

  // 4. Playlist & Audio Files
  function addFiles(files) {
    if (!files || files.length === 0) return;
    const paths = Array.from(files).map(f => f.path || f.name);
    
    // Parse files via Rust backend
    invoke('parse_audio_files', { paths }).then(tracks => {
      if (tracks && tracks.length > 0) {
        state.playlist.push(...tracks);
        renderPlaylist();
        if (state.playlist.length === tracks.length) {
          selectTrack(0);
        }
      }
    }).catch(e => {
      // Fallback for browser testing
      Array.from(files).forEach((f, idx) => {
        state.playlist.push({
          id: 'trk_' + Date.now() + '_' + idx,
          file_path: f.name,
          title: f.name.replace(/\.[^/.]+$/, ""),
          artist: "Local Track",
          duration_secs: 180,
          file_size: f.size || 0
        });
      });
      renderPlaylist();
      if (state.playlist.length === files.length) {
        selectTrack(0);
      }
    });
  }

  function renderPlaylist() {
    playlistBody.innerHTML = '';
    dropZone.style.display = state.playlist.length === 0 ? 'flex' : 'none';

    state.playlist.forEach((track, i) => {
      const tr = document.createElement('tr');
      if (i === state.currentTrackIndex) {
        tr.classList.add('playing');
      }

      const durM = Math.floor(track.duration_secs / 60);
      const durS = (track.duration_secs % 60).toString().padStart(2, '0');

      tr.innerHTML = `
        <td>${i === state.currentTrackIndex && state.isPlaying ? '▶' : (i + 1)}</td>
        <td><strong>${escapeHtml(track.title)}</strong></td>
        <td>${escapeHtml(track.artist)}</td>
        <td>${durM}:${durS}</td>
        <td><button class="remove-track-btn" data-index="${i}">✕</button></td>
      `;

      tr.addEventListener('click', (e) => {
        if (!e.target.classList.contains('remove-track-btn')) {
          selectTrack(i);
        }
      });

      playlistBody.appendChild(tr);
    });

    document.querySelectorAll('.remove-track-btn').forEach(b => {
      b.onclick = (e) => {
        e.stopPropagation();
        const idx = parseInt(b.getAttribute('data-index'), 10);
        removeTrack(idx);
      };
    });
  }

  function selectTrack(idx) {
    if (idx < 0 || idx >= state.playlist.length) return;
    state.currentTrackIndex = idx;
    const track = state.playlist[idx];
    nowTitle.textContent = track.title;
    nowArtist.textContent = track.artist;
    renderPlaylist();
  }

  function removeTrack(idx) {
    state.playlist.splice(idx, 1);
    if (state.currentTrackIndex >= state.playlist.length) {
      state.currentTrackIndex = Math.max(0, state.playlist.length - 1);
    }
    renderPlaylist();
    if (state.playlist.length > 0) {
      selectTrack(state.currentTrackIndex);
    } else {
      nowTitle.textContent = 'No Track Selected';
      nowArtist.textContent = 'Add audio files to start streaming';
    }
  }

  // 5. Broadcast Control (GO LIVE)
  async function toggleBroadcast() {
    if (state.isLive) {
      // STOP
      btnGoLive.disabled = true;
      try {
        await invoke('stop_broadcast');
        state.isLive = false;
        updateBroadcastUI(false);
      } catch (e) {
        alert('Error stopping broadcast: ' + e);
      } finally {
        btnGoLive.disabled = false;
      }
    } else {
      // START
      if (state.mode === 'playlist' && state.playlist.length === 0) {
        alert('Playlist is empty!\n\nPlease add audio files by tapping "+ Add Songs" before going live.');
        return;
      }

      btnGoLive.disabled = true;
      btnGoLiveText.textContent = 'CONNECTING...';

      try {
        await invoke('start_broadcast', {
          config: state.stationConfig,
          mode: state.mode,
          tracks: state.playlist,
          micDevice: micDeviceSelect.value || null
        });

        state.isLive = true;
        state.uptime = 0;
        updateBroadcastUI(true);
      } catch (err) {
        alert(`Could not go live:\n\n${err}`);
        updateBroadcastUI(false);
      } finally {
        btnGoLive.disabled = false;
      }
    }
  }

  function updateBroadcastUI(isLive) {
    state.isLive = isLive;
    if (isLive) {
      btnGoLive.classList.add('active');
      btnGoLiveText.textContent = 'STOP STREAM';
      liveIndicator.className = 'live-indicator on-air';
      liveLabel.textContent = 'ON AIR';
    } else {
      btnGoLive.classList.remove('active');
      btnGoLiveText.textContent = 'GO LIVE';
      liveIndicator.className = 'live-indicator off-air';
      liveLabel.textContent = 'OFF AIR';
      meterLeft.style.width = '0%';
      meterRight.style.width = '0%';
    }
  }

  // 6. Real-time Status Polling
  function startStatusPolling() {
    setInterval(async () => {
      try {
        const st = await invoke('get_broadcast_status');
        if (st) {
          if (st.is_live !== state.isLive) {
            updateBroadcastUI(st.is_live);
          }

          if (st.is_live) {
            state.uptime = st.uptime_secs;
            state.bytesSent = st.bytes_sent;

            const h = Math.floor(st.uptime_secs / 3600).toString().padStart(2, '0');
            const m = Math.floor((st.uptime_secs % 3600) / 60).toString().padStart(2, '0');
            const s = (st.uptime_secs % 60).toString().padStart(2, '0');
            uptimeDisplay.textContent = `${h}:${m}:${s}`;

            const mb = (st.bytes_sent / (1024 * 1024)).toFixed(1);
            telemetryBytes.textContent = `${mb} MB`;

            // Animate VU meter
            const pL = Math.min(100, Math.round(st.peak_left * 100));
            const pR = Math.min(100, Math.round(st.peak_right * 100));
            meterLeft.style.width = `${pL}%`;
            meterRight.style.width = `${pR}%`;

            if (st.current_track) {
              nowTitle.textContent = st.current_track.title;
              nowArtist.textContent = st.current_track.artist;
            }
          }
        }
      } catch (e) {}
    }, 250);
  }

  // 7. Event Listeners
  function attachEventListeners() {
    btnGoLive.onclick = toggleBroadcast;

    sourceCards.forEach(c => {
      c.onclick = () => selectMode(c.getAttribute('data-mode'));
    });

    btnAddFiles.onclick = () => filePicker.click();
    filePicker.onchange = (e) => addFiles(e.target.files);

    btnClearPlaylist.onclick = () => {
      if (confirm('Clear entire playlist?')) {
        state.playlist = [];
        renderPlaylist();
      }
    };

    btnPlayPause.onclick = () => {
      state.isPlaying = !state.isPlaying;
      btnPlayPause.textContent = state.isPlaying ? '⏸' : '▶';
      renderPlaylist();
    };

    btnSkipNext.onclick = async () => {
      if (state.isLive) {
        await invoke('skip_track');
      } else if (state.playlist.length > 0) {
        state.currentTrackIndex = (state.currentTrackIndex + 1) % state.playlist.length;
        selectTrack(state.currentTrackIndex);
      }
    };

    btnSkipPrev.onclick = () => {
      if (state.playlist.length > 0) {
        state.currentTrackIndex = (state.currentTrackIndex - 1 + state.playlist.length) % state.playlist.length;
        selectTrack(state.currentTrackIndex);
      }
    };

    btnLoopToggle.onclick = () => {
      state.loop = !state.loop;
      btnLoopToggle.classList.toggle('active', state.loop);
    };

    btnShuffleToggle.onclick = () => {
      state.shuffle = !state.shuffle;
      btnShuffleToggle.classList.toggle('active', state.shuffle);
    };

    // Drag and drop audio files
    dropZone.ondragover = (e) => {
      e.preventDefault();
      dropZone.classList.add('dragover');
    };
    dropZone.ondragleave = () => dropZone.classList.remove('dragover');
    dropZone.ondrop = (e) => {
      e.preventDefault();
      dropZone.classList.remove('dragover');
      if (e.dataTransfer && e.dataTransfer.files) {
        addFiles(e.dataTransfer.files);
      }
    };

    // Mic Controls
    btnMicToggle.onclick = async () => {
      state.micActive = !state.micActive;
      btnMicToggle.classList.toggle('active', state.micActive);
      micBtnText.textContent = state.micActive ? 'MIC LIVE' : 'MIC OFF';
      await invoke('set_mic_active', { active: state.micActive });
    };

    micVolSlider.oninput = async (e) => {
      state.micVolume = parseFloat(e.target.value);
      await invoke('set_mic_volume', { volume: state.micVolume });
    };

    // Settings Modal
    btnSettings.onclick = () => openSettingsModal();
    btnCloseSettings.onclick = () => settingsModal.style.display = 'none';

    btnSaveSettings.onclick = () => {
      state.stationConfig.host = document.getElementById('cfgHost').value.trim();
      state.stationConfig.port = parseInt(document.getElementById('cfgPort').value.trim(), 10) || 8005;
      state.stationConfig.mount = document.getElementById('cfgMount').value.trim();
      state.stationConfig.username = document.getElementById('cfgUser').value.trim();
      state.stationConfig.password = document.getElementById('cfgPass').value.trim();
      state.stationConfig.bitrate = parseInt(document.getElementById('cfgBitrate').value, 10) || 320;

      localStorage.setItem('aircast_station_config', JSON.stringify(state.stationConfig));
      updateServerDisplay();
      settingsModal.style.display = 'none';
      alert('Station settings saved successfully!');
    };

    btnTestConn.onclick = () => testConnection(state.stationConfig);
    btnModalTest.onclick = () => {
      const cfg = {
        ...state.stationConfig,
        host: document.getElementById('cfgHost').value.trim(),
        port: parseInt(document.getElementById('cfgPort').value.trim(), 10) || 8005,
        mount: document.getElementById('cfgMount').value.trim(),
        username: document.getElementById('cfgUser').value.trim(),
        password: document.getElementById('cfgPass').value.trim(),
        bitrate: parseInt(document.getElementById('cfgBitrate').value, 10) || 320,
      };
      testConnection(cfg);
    };

    btnPreviewVlc.onclick = () => {
      const streamUrl = `http://${state.stationConfig.host}:${state.stationConfig.port}${state.stationConfig.mount}`;
      navigator.clipboard.writeText(streamUrl).then(() => {
        alert(`Stream URL copied to clipboard:\n\n${streamUrl}\n\nPaste this into VLC (Media -> Open Network Stream) to listen to your radio station live!`);
      });
    };
  }

  async function testConnection(cfg) {
    btnTestConn.textContent = 'Testing...';
    try {
      const res = await invoke('test_connection', { config: cfg });
      alert(`Connection Verified ✅\n\n${res}\n\nYour stream credentials are authorized and ready to broadcast!`);
    } catch (e) {
      alert(`Connection Failed ❌\n\n${e}`);
    } finally {
      btnTestConn.textContent = '⚡ Test';
    }
  }

  function openSettingsModal() {
    document.getElementById('cfgHost').value = state.stationConfig.host;
    document.getElementById('cfgPort').value = state.stationConfig.port;
    document.getElementById('cfgMount').value = state.stationConfig.mount;
    document.getElementById('cfgUser').value = state.stationConfig.username;
    document.getElementById('cfgPass').value = state.stationConfig.password;
    document.getElementById('cfgBitrate').value = state.stationConfig.bitrate.toString();
    settingsModal.style.display = 'flex';
  }

  function escapeHtml(str) {
    return str.replace(/[&<>'"]/g, tag => ({
      '&': '&amp;',
      '<': '&lt;',
      '>': '&gt;',
      "'": '&#39;',
      '"': '&quot;'
    }[tag] || tag));
  }

  // Launch on ready
  window.addEventListener('DOMContentLoaded', init);
})();
