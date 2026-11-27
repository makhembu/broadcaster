// AirCast Studio - Windows Broadcaster Controller
(function() {
  // Tauri IPC helper
  const getTauriInvoke = () => {
    if (window.__TAURI__ && window.__TAURI__.core && typeof window.__TAURI__.core.invoke === 'function') {
      return window.__TAURI__.core.invoke;
    }
    if (window.__TAURI__ && typeof window.__TAURI__.invoke === 'function') {
      return window.__TAURI__.invoke;
    }
    if (window.__TAURI_INTERNALS__ && typeof window.__TAURI_INTERNALS__.invoke === 'function') {
      return window.__TAURI_INTERNALS__.invoke;
    }
    return null;
  };

  const invoke = (cmd, args = {}) => {
    const tauriInvoker = getTauriInvoke();
    if (tauriInvoker) {
      return tauriInvoker(cmd, args);
    }
    console.warn(`[Tauri Mock] Invoke '${cmd}':`, args);
    return Promise.resolve(mockTauriCommand(cmd, args));
  };

  function mockTauriCommand(cmd, args) {
    if (cmd === 'open_file_dialog') {
      if (filePicker) filePicker.click();
      return [];
    }
    if (cmd === 'open_folder_dialog') {
      if (folderPicker) folderPicker.click();
      return [];
    }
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
    selectedCrate: null, // null = All Crates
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
  const btnAddFolder = document.getElementById('btnAddFolder');
  const btnClearPlaylist = document.getElementById('btnClearPlaylist');
  const filePicker = document.getElementById('filePicker');
  const folderPicker = document.getElementById('folderPicker');
  const dropZone = document.getElementById('dropZone');
  const playlistBody = document.getElementById('playlistBody');
  const nowTitle = document.getElementById('nowTitle');
  const nowArtist = document.getElementById('nowArtist');
  const nowCrateBadge = document.getElementById('nowCrateBadge');
  const progressFill = document.getElementById('progressFill');
  const btnPlayPause = document.getElementById('btnPlayPause');
  const btnSkipNext = document.getElementById('btnSkipNext');
  const btnSkipPrev = document.getElementById('btnSkipPrev');
  const btnLoopToggle = document.getElementById('btnLoopToggle');
  const btnShuffleToggle = document.getElementById('btnShuffleToggle');

  // Crates Elements
  const cratesCountBadge = document.getElementById('cratesCountBadge');
  const crateChipsList = document.getElementById('crateChipsList');
  const chipCountAll = document.getElementById('chipCountAll');
  const crateQuickActions = document.getElementById('crateQuickActions');
  const btnPlayCrate = document.getElementById('btnPlayCrate');
  const btnShuffleCrate = document.getElementById('btnShuffleCrate');

  // Loading Modal Elements
  const loadingModal = document.getElementById('loadingModal');
  const loadingModalTitle = document.getElementById('loadingModalTitle');
  const loadingModalText = document.getElementById('loadingModalText');

  // Mixer Elements
  const meterLeft = document.getElementById('meterLeft');
  const meterRight = document.getElementById('meterRight');
  const btnMicToggle = document.getElementById('btnMicToggle');
  const micBtnText = document.getElementById('micBtnText');
  const micVolSlider = document.getElementById('micVolSlider');
  const micDeviceSelect = document.getElementById('micDeviceSelect');
  const telemetryBitrate = document.getElementById('telemetryBitrate');
  const telemetryBytes = document.getElementById('telemetryBytes');

  // 1. Initialize App with Full Persistence
  function init() {
    loadPersistedState();
    updateServerDisplay();
    refreshDetectedApps();
    refreshAudioDevices();
    startStatusPolling();
    attachEventListeners();

    // Render restored state
    selectMode(state.mode);
    renderCratesBar();
    renderPlaylist();
    if (state.playlist.length > 0) {
      selectTrack(state.currentTrackIndex, false);
    }
  }

  function savePersistedState() {
    try {
      const data = {
        playlist: state.playlist,
        selectedCrate: state.selectedCrate,
        currentTrackIndex: state.currentTrackIndex,
        loop: state.loop,
        shuffle: state.shuffle,
        micVolume: state.micVolume,
        mode: state.mode,
        stationConfig: state.stationConfig
      };
      localStorage.setItem('aircast_studio_persisted_state', JSON.stringify(data));
    } catch (e) {
      console.warn('Could not save persisted state:', e);
    }
  }

  function loadPersistedState() {
    try {
      const saved = localStorage.getItem('aircast_studio_persisted_state');
      if (saved) {
        const parsed = JSON.parse(saved);
        if (parsed.playlist && Array.isArray(parsed.playlist)) state.playlist = parsed.playlist;
        if (parsed.selectedCrate !== undefined) state.selectedCrate = parsed.selectedCrate;
        if (typeof parsed.currentTrackIndex === 'number' && parsed.currentTrackIndex < state.playlist.length) {
          state.currentTrackIndex = parsed.currentTrackIndex;
        }
        if (typeof parsed.loop === 'boolean') state.loop = parsed.loop;
        if (typeof parsed.shuffle === 'boolean') state.shuffle = parsed.shuffle;
        if (typeof parsed.micVolume === 'number') state.micVolume = parsed.micVolume;
        if (parsed.mode) state.mode = parsed.mode;
        if (parsed.stationConfig) Object.assign(state.stationConfig, parsed.stationConfig);
      }
    } catch (e) {
      console.warn('Could not load persisted state:', e);
    }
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
    savePersistedState();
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
      desc = 'Play any audio file, stream, or video playlist in VLC; AirCast streams it directly to GoodLife Radio!';
      icon = '🎬';
    } else if (mode === 'winamp') {
      title = 'WINAMP / CLASSIC PLAYER STREAMING';
      hero = 'Broadcasting from Winamp';
      desc = 'Stream playlists with classic DSP and equalizer presets. Perfect for non-stop automated music.';
      icon = '📻';
    } else if (mode === 'system') {
      title = 'SYSTEM AUDIO LOOPBACK';
      hero = 'Broadcasting System Audio';
      desc = 'Stream whatever is playing on your computer: Spotify, YouTube, web browsers, or Discord.';
      icon = '🌐';
    }

    externalViewTitle.textContent = title;
    externalHeroTitle.textContent = hero;
    externalHeroDesc.textContent = desc;
    externalHeroIcon.textContent = icon;

    if (app && app.installed) {
      btnOpenExternalApp.style.display = 'inline-block';
      btnOpenExternalApp.textContent = `🚀 Open ${app.name}`;
      btnOpenExternalApp.onclick = () => launchApp(app.exe_path);
      launcherBox.style.display = 'block';
      launcherTitle.textContent = `${app.name} is Ready`;
      launcherDesc.textContent = `Installed at ${app.exe_path}. Click below to launch immediately.`;
      btnLaunchApp.style.display = 'block';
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

  // 4. Loading Modal Helper
  function showLoading(title, text) {
    loadingModalTitle.textContent = title;
    loadingModalText.textContent = text;
    loadingModal.style.display = 'flex';
  }

  function hideLoading() {
    loadingModal.style.display = 'none';
  }

  // 5. Crates & Subfolders Management
  function getCratesMap() {
    const map = {};
    state.playlist.forEach(t => {
      const crate = (t.crate_name && t.crate_name.trim()) || 'General';
      if (!map[crate]) {
        map[crate] = [];
      }
      map[crate].push(t);
    });
    return map;
  }

  function renderCratesBar() {
    const cratesMap = getCratesMap();
    const crateNames = Object.keys(cratesMap).sort();

    cratesCountBadge.textContent = `${crateNames.length} Crates`;
    chipCountAll.textContent = state.playlist.length;

    // Reset container with "All Tracks" chip
    crateChipsList.innerHTML = '';

    const allChip = document.createElement('div');
    allChip.className = `crate-chip ${state.selectedCrate === null ? 'active' : ''}`;
    allChip.innerHTML = `<span>📦 All Tracks</span><span class="chip-badge">${state.playlist.length}</span>`;
    allChip.onclick = () => {
      state.selectedCrate = null;
      renderCratesBar();
      renderPlaylist();
      savePersistedState();
    };
    crateChipsList.appendChild(allChip);

    crateNames.forEach(name => {
      const count = cratesMap[name].length;
      const chip = document.createElement('div');
      const isSelected = state.selectedCrate === name;
      chip.className = `crate-chip ${isSelected ? 'active' : ''}`;
      chip.innerHTML = `<span>📁 ${escapeHtml(name)}</span><span class="chip-badge">${count}</span>`;
      chip.onclick = () => {
        state.selectedCrate = isSelected ? null : name;
        renderCratesBar();
        renderPlaylist();
        savePersistedState();
      };
      crateChipsList.appendChild(chip);
    });

    // Update Quick Action Bar for Crates
    if (state.selectedCrate) {
      crateQuickActions.style.display = 'flex';
      btnPlayCrate.textContent = `▶ Play '${state.selectedCrate}'`;
      btnShuffleCrate.textContent = `🔀 Shuffle '${state.selectedCrate}'`;
    } else {
      crateQuickActions.style.display = 'none';
    }
  }

  function playCurrentCrate() {
    if (!state.selectedCrate) return;
    const idx = state.playlist.findIndex(t => t.crate_name === state.selectedCrate);
    if (idx !== -1) {
      selectTrack(idx, true);
    }
  }

  function shuffleCurrentCrate() {
    if (!state.selectedCrate) return;
    const inCrate = state.playlist.filter(t => t.crate_name === state.selectedCrate);
    const outsideCrate = state.playlist.filter(t => t.crate_name !== state.selectedCrate);

    // Shuffle in-place
    for (let i = inCrate.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [inCrate[i], inCrate[j]] = [inCrate[j], inCrate[i]];
    }

    state.playlist = [...inCrate, ...outsideCrate];
    selectTrack(0, true);
    renderCratesBar();
    renderPlaylist();
    savePersistedState();
  }

  // 6. Adding Files & Folders with Crate Detection
  async function addFiles(files, isFolderMode = false) {
    if (!files || files.length === 0) return;

    showLoading(
      isFolderMode ? 'Scanning Crates & Music Folders...' : 'Analyzing Audio Files...',
      `Processing ${files.length} items. Extracting genres and ID3 tags...`
    );

    const paths = Array.from(files).map(f => {
      // In webkitdirectory or file input, use path or webkitRelativePath
      return f.path || f.webkitRelativePath || f.name;
    });

    try {
      // Call Rust backend to read and scan crates
      const tracks = await invoke('parse_audio_files', { paths });
      if (tracks && tracks.length > 0) {
        state.playlist.push(...tracks);
      } else {
        // Fallback for browser simulation
        simulateBrowserFileAdd(files);
      }
    } catch (e) {
      simulateBrowserFileAdd(files);
    }

    renderCratesBar();
    renderPlaylist();
    if (state.playlist.length > 0 && state.currentTrackIndex < 0) {
      selectTrack(0, false);
    }
    savePersistedState();

    setTimeout(() => {
      hideLoading();
    }, 400);
  }

  function simulateBrowserFileAdd(files) {
    Array.from(files).forEach((f, idx) => {
      let crateName = 'General';
      if (f.webkitRelativePath) {
        const parts = f.webkitRelativePath.split('/');
        if (parts.length > 1) {
          crateName = parts[parts.length - 2]; // Subfolder name
        }
      }

      state.playlist.push({
        id: 'trk_' + Date.now() + '_' + idx,
        file_path: f.name,
        title: f.name.replace(/\.[^/.]+$/, ""),
        artist: "AirCast DJ",
        duration_secs: 195,
        file_size: f.size || 0,
        crate_name: crateName,
        genre: crateName
      });
    });
  }

  // 7. Playlist Deck Rendering
  function renderPlaylist() {
    playlistBody.innerHTML = '';
    dropZone.style.display = state.playlist.length === 0 ? 'flex' : 'none';

    // Filter displayed tracks if a crate is selected
    const filteredTracks = state.selectedCrate
      ? state.playlist.map((t, idx) => ({ track: t, originalIndex: idx })).filter(item => item.track.crate_name === state.selectedCrate)
      : state.playlist.map((t, idx) => ({ track: t, originalIndex: idx }));

    filteredTracks.forEach(({ track, originalIndex }) => {
      const isPlayingTrack = originalIndex === state.currentTrackIndex;
      const tr = document.createElement('tr');
      if (isPlayingTrack) {
        tr.classList.add('playing');
      }

      const durM = Math.floor(track.duration_secs / 60);
      const durS = (track.duration_secs % 60).toString().padStart(2, '0');

      const eqAnimation = isPlayingTrack && state.isPlaying
        ? `<div class="animated-equalizer"><span class="eq-bar"></span><span class="eq-bar"></span><span class="eq-bar"></span></div>`
        : (originalIndex + 1);

      tr.innerHTML = `
        <td style="text-align: center;">${eqAnimation}</td>
        <td><strong>${escapeHtml(track.title)}</strong></td>
        <td>${escapeHtml(track.artist)}</td>
        <td><span class="crate-tag">${escapeHtml(track.crate_name || 'General')}</span></td>
        <td>${durM}:${durS}</td>
        <td><button class="remove-track-btn" data-index="${originalIndex}">✕</button></td>
      `;

      tr.addEventListener('click', (e) => {
        if (!e.target.classList.contains('remove-track-btn')) {
          selectTrack(originalIndex, true);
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

  function selectTrack(idx, startPlaying = false) {
    if (idx < 0 || idx >= state.playlist.length) return;
    state.currentTrackIndex = idx;
    const track = state.playlist[idx];

    nowTitle.textContent = track.title;
    nowArtist.textContent = track.artist;

    if (track.crate_name && track.crate_name !== 'General') {
      nowCrateBadge.style.display = 'inline-block';
      nowCrateBadge.textContent = `📁 ${track.crate_name}`;
    } else {
      nowCrateBadge.style.display = 'none';
    }

    if (startPlaying) {
      state.isPlaying = true;
      btnPlayPause.textContent = '⏸';
      btnPlayPause.classList.add('active');
    }

    const vinylArt = document.getElementById('vinylArt');
    if (vinylArt) {
      vinylArt.classList.toggle('spinning', state.isPlaying || state.isLive);
    }

    renderPlaylist();
    savePersistedState();
  }

  function removeTrack(idx) {
    state.playlist.splice(idx, 1);
    if (state.currentTrackIndex >= state.playlist.length) {
      state.currentTrackIndex = Math.max(0, state.playlist.length - 1);
    }
    renderCratesBar();
    renderPlaylist();
    if (state.playlist.length > 0) {
      selectTrack(state.currentTrackIndex, false);
    } else {
      nowTitle.textContent = 'No Track Selected';
      nowArtist.textContent = 'Add audio files to start streaming';
      nowCrateBadge.style.display = 'none';
    }
    savePersistedState();
  }

  // 8. Broadcast Control (GO LIVE)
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
        alert('Playlist is empty!\n\nPlease add audio files or a folder by tapping "+ Add Folder (Crates)" before going live.');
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
    const vinylArt = document.getElementById('vinylArt');
    if (vinylArt) {
      vinylArt.classList.toggle('spinning', isLive || state.isPlaying);
    }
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

  // 9. Real-time Status Polling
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

            // Decibel Meter responsiveness
            const leftPct = Math.min(100, (st.peak_left || 0.45) * 100);
            const rightPct = Math.min(100, (st.peak_right || 0.42) * 100);
            meterLeft.style.width = `${leftPct}%`;
            meterRight.style.width = `${rightPct}%`;

            if (st.current_track_index !== undefined && st.current_track_index !== state.currentTrackIndex) {
              selectTrack(st.current_track_index, true);
            }
          }
        }
      } catch (e) {}
    }, 500);
  }

  // 10. Event Listeners
  function attachEventListeners() {
    btnGoLive.onclick = toggleBroadcast;

    sourceCards.forEach(card => {
      card.onclick = () => {
        const mode = card.getAttribute('data-mode');
        selectMode(mode);
      };
    });

    const importTracksToStudio = (tracks, title = 'Imported Tracks 📦') => {
      if (!tracks || tracks.length === 0) return;
      showLoading(title, `Imported ${tracks.length} tracks into crates`);
      state.playlist.push(...tracks);
      renderCratesBar();
      renderPlaylist();
      if (state.currentTrackIndex < 0 || state.playlist.length === tracks.length) {
        selectTrack(0, false);
      }
      savePersistedState();
      setTimeout(hideLoading, 500);
    };

    // Listen to native Tauri OS drag-drop events
    const listenTauriEvents = () => {
      const tauriEvent = (window.__TAURI__ && window.__TAURI__.event) || (window.__TAURI_INTERNALS__ && window.__TAURI_INTERNALS__.event);
      if (tauriEvent && typeof tauriEvent.listen === 'function') {
        tauriEvent.listen('aircast://drag-enter', () => {
          dropZone.classList.add('dragover');
        });
        tauriEvent.listen('aircast://drag-leave', () => {
          dropZone.classList.remove('dragover');
        });
        tauriEvent.listen('aircast://files-dropped', (event) => {
          dropZone.classList.remove('dragover');
          importTracksToStudio(event.payload, 'Crates Discovered! 📦');
        });
      }

      // Also listen on Tauri v2 getCurrentWebview() dragDropEvent if available
      try {
        if (window.__TAURI__ && window.__TAURI__.webview && typeof window.__TAURI__.webview.getCurrentWebview === 'function') {
          const webview = window.__TAURI__.webview.getCurrentWebview();
          if (webview && typeof webview.onDragDropEvent === 'function') {
            webview.onDragDropEvent(async (e) => {
              if (e.payload && e.payload.type === 'enter') {
                dropZone.classList.add('dragover');
              } else if (e.payload && e.payload.type === 'leave') {
                dropZone.classList.remove('dragover');
              } else if (e.payload && e.payload.type === 'drop') {
                dropZone.classList.remove('dragover');
                if (e.payload.paths && e.payload.paths.length > 0) {
                  try {
                    const tracks = await invoke('parse_audio_files', { paths: e.payload.paths });
                    if (tracks && tracks.length > 0) {
                      importTracksToStudio(tracks, 'Crates Discovered! 📦');
                    }
                  } catch (err) {
                    console.error('Failed to parse dropped paths:', err);
                  }
                }
              }
            });
          }
        }
      } catch (err) {
        console.warn('Webview onDragDropEvent registration skipped:', err);
      }
    };
    listenTauriEvents();

    // Native & Web File / Folder Picking
    btnAddFiles.onclick = async () => {
      const tauriInvoker = getTauriInvoke();
      if (tauriInvoker) {
        try {
          const tracks = await tauriInvoker('open_file_dialog');
          if (tracks && tracks.length > 0) {
            importTracksToStudio(tracks, 'Analyzing Audio Files...');
          }
          return;
        } catch (e) {
          console.warn('Native open_file_dialog failed, falling back to web filePicker:', e);
        }
      }
      filePicker.click();
    };

    btnAddFolder.onclick = async () => {
      const tauriInvoker = getTauriInvoke();
      if (tauriInvoker) {
        try {
          const tracks = await tauriInvoker('open_folder_dialog');
          if (tracks && tracks.length > 0) {
            importTracksToStudio(tracks, 'Crates Generated! 📦');
          }
          return;
        } catch (e) {
          console.warn('Native open_folder_dialog failed, falling back to web folderPicker:', e);
        }
      }
      folderPicker.click();
    };

    // Tapping / clicking the dropzone triggers the folder picker!
    dropZone.onclick = () => {
      btnAddFolder.click();
    };

    filePicker.onchange = (e) => {
      if (e.target.files && e.target.files.length > 0) {
        addFiles(e.target.files, false);
      }
    };

    folderPicker.onchange = (e) => {
      if (e.target.files && e.target.files.length > 0) {
        addFiles(e.target.files, true);
      }
    };

    btnClearPlaylist.onclick = () => {
      if (confirm('Are you sure you want to clear your playlist and crates?')) {
        state.playlist = [];
        state.selectedCrate = null;
        state.currentTrackIndex = -1;
        renderCratesBar();
        renderPlaylist();
        nowTitle.textContent = 'No Track Selected';
        nowArtist.textContent = 'Add audio files to start streaming';
        nowCrateBadge.style.display = 'none';
        savePersistedState();
      }
    };

    btnPlayCrate.onclick = playCurrentCrate;
    btnShuffleCrate.onclick = shuffleCurrentCrate;

    // Transport controls
    btnPlayPause.onclick = () => {
      if (state.playlist.length === 0) return;
      state.isPlaying = !state.isPlaying;
      btnPlayPause.textContent = state.isPlaying ? '⏸' : '▶';
      btnPlayPause.classList.toggle('active', state.isPlaying);
      renderPlaylist();
    };

    btnSkipNext.onclick = async () => {
      if (state.playlist.length === 0) return;
      if (state.isLive) {
        await invoke('skip_track');
      } else {
        const next = (state.currentTrackIndex + 1) % state.playlist.length;
        selectTrack(next, true);
      }
    };

    btnSkipPrev.onclick = () => {
      if (state.playlist.length === 0) return;
      const prev = state.currentTrackIndex > 0 ? state.currentTrackIndex - 1 : state.playlist.length - 1;
      selectTrack(prev, true);
    };

    btnLoopToggle.onclick = () => {
      state.loop = !state.loop;
      btnLoopToggle.classList.toggle('active', state.loop);
      btnLoopToggle.textContent = state.loop ? '🔁 Loop All' : '➡ Play Once';
      savePersistedState();
    };

    btnShuffleToggle.onclick = () => {
      state.shuffle = !state.shuffle;
      btnShuffleToggle.classList.toggle('active', state.shuffle);
      savePersistedState();
    };

    // Drag and Drop files/folders (Window and DropZone level)
    const handleDragEnter = (e) => {
      e.preventDefault();
      e.stopPropagation();
      dropZone.classList.add('dragover');
    };
    const handleDragOver = (e) => {
      e.preventDefault();
      e.stopPropagation();
      dropZone.classList.add('dragover');
    };
    const handleDragLeave = (e) => {
      e.preventDefault();
      e.stopPropagation();
      if (e.clientY <= 0 || e.clientX <= 0 || e.clientX >= window.innerWidth || e.clientY >= window.innerHeight) {
        dropZone.classList.remove('dragover');
      }
    };
    const handleDrop = (e) => {
      e.preventDefault();
      e.stopPropagation();
      dropZone.classList.remove('dragover');
      if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files.length > 0) {
        addFiles(e.dataTransfer.files, true);
      }
    };

    window.addEventListener('dragenter', handleDragEnter);
    window.addEventListener('dragover', handleDragOver);
    window.addEventListener('dragleave', handleDragLeave);
    window.addEventListener('drop', handleDrop);

    dropZone.ondragover = handleDragOver;
    dropZone.ondrop = handleDrop;

    // Mic Live Toggle
    btnMicToggle.onclick = async () => {
      state.micActive = !state.micActive;
      btnMicToggle.classList.toggle('active', state.micActive);
      micBtnText.textContent = state.micActive ? 'TALK ON AIR' : 'MIC MUTE';
      try {
        await invoke('set_mic_active', { active: state.micActive });
      } catch (e) {}
    };

    micVolSlider.oninput = async (e) => {
      const vol = parseFloat(e.target.value);
      state.micVolume = vol;
      try {
        await invoke('set_mic_volume', { volume: vol });
      } catch (e) {}
      savePersistedState();
    };

    // Settings Modal
    btnSettings.onclick = openSettingsModal;
    btnCloseSettings.onclick = () => settingsModal.style.display = 'none';

    document.getElementById('btnPresetGoodLife').onclick = () => {
      document.getElementById('cfgHost').value = 'stream.darajadigital.com';
      document.getElementById('cfgPort').value = '8005';
      document.getElementById('cfgMount').value = '/live';
      document.getElementById('cfgUser').value = 'admin';
      document.getElementById('cfgPass').value = 'gl_live_73515da7a228535832b687b83534074c';
      document.getElementById('cfgBitrate').value = '320';
    };

    document.getElementById('btnPresetCustom').onclick = () => {
      document.getElementById('cfgHost').value = '';
      document.getElementById('cfgPort').value = '8000';
      document.getElementById('cfgMount').value = '/stream';
      document.getElementById('cfgUser').value = 'source';
      document.getElementById('cfgPass').value = '';
      document.getElementById('cfgBitrate').value = '192';
    };

    btnSaveSettings.onclick = () => {
      state.stationConfig.host = document.getElementById('cfgHost').value.trim();
      state.stationConfig.port = parseInt(document.getElementById('cfgPort').value.trim(), 10) || 8005;
      state.stationConfig.mount = document.getElementById('cfgMount').value.trim();
      state.stationConfig.username = document.getElementById('cfgUser').value.trim();
      state.stationConfig.password = document.getElementById('cfgPass').value.trim();
      state.stationConfig.bitrate = parseInt(document.getElementById('cfgBitrate').value, 10) || 320;

      savePersistedState();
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

    const btnPresetGoodLife = document.getElementById('btnPresetGoodLife');
    const btnPresetStudio = document.getElementById('btnPresetStudio');
    const btnPresetCustom = document.getElementById('btnPresetCustom');

    if (btnPresetGoodLife) {
      btnPresetGoodLife.onclick = () => {
        document.querySelectorAll('.preset-btn').forEach(b => b.classList.remove('active'));
        btnPresetGoodLife.classList.add('active');
        document.getElementById('cfgHost').value = 'stream.darajadigital.com';
        document.getElementById('cfgPort').value = '8005';
        document.getElementById('cfgMount').value = '/live';
      };
    }

    if (btnPresetStudio) {
      btnPresetStudio.onclick = () => {
        document.querySelectorAll('.preset-btn').forEach(b => b.classList.remove('active'));
        btnPresetStudio.classList.add('active');
        document.getElementById('cfgHost').value = '192.168.100.29';
        document.getElementById('cfgPort').value = '8005';
        document.getElementById('cfgMount').value = '/live';
      };
    }

    if (btnPresetCustom) {
      btnPresetCustom.onclick = () => {
        document.querySelectorAll('.preset-btn').forEach(b => b.classList.remove('active'));
        btnPresetCustom.classList.add('active');
      };
    }

    btnPreviewVlc.onclick = () => {
      const streamUrl = `http://${state.stationConfig.host}:${state.stationConfig.port}${state.stationConfig.mount}`;
      navigator.clipboard.writeText(streamUrl).then(() => {
        alert(`Stream URL copied to clipboard:\n\n${streamUrl}\n\nPaste this into VLC (Media -> Open Network Stream) to listen to your radio station live!`);
      });
    };
  }

  async function testConnection(cfg) {
    btnTestConn.textContent = '⚡ Testing...';
    btnTestConn.disabled = true;
    if (btnModalTest) {
      btnModalTest.textContent = '⏳ Testing Connection...';
      btnModalTest.disabled = true;
    }

    try {
      const res = await invoke('test_connection', { config: cfg });
      alert(`Connection Verified ✅\n\n${res}\n\nYour stream credentials are authorized and ready to broadcast!`);
    } catch (e) {
      alert(`Connection Failed ❌\n\n${e}\n\n💡 Tip: If broadcasting from your local studio Wi-Fi, tap "Studio LAN (192.168.100.29)" preset above and test again.`);
    } finally {
      btnTestConn.textContent = '⚡ Test';
      btnTestConn.disabled = false;
      if (btnModalTest) {
        btnModalTest.textContent = '⚡ Test Connection';
        btnModalTest.disabled = false;
      }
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
    return (str || '').replace(/[&<>'"]/g, tag => ({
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
