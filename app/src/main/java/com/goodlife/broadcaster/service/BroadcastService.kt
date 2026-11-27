package com.goodlife.broadcaster.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import com.goodlife.broadcaster.data.network.RadioSocketBroadcaster
import com.goodlife.broadcaster.data.playlist.PlaylistManager
import com.goodlife.broadcaster.data.profile.StationProfileRepository
import com.goodlife.broadcaster.model.ConnectionStatus
import com.goodlife.broadcaster.model.StationProfile
import com.goodlife.broadcaster.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.InputStream

class BroadcastService : Service(), AudioManager.OnAudioFocusChangeListener {

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var streamingJob: Job? = null

    private lateinit var notificationManager: ServiceNotificationManager
    private lateinit var mediaSession: MediaSessionCompat
    private lateinit var audioManager: AudioManager
    private lateinit var powerManager: PowerManager
    private lateinit var wifiManager: WifiManager

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private val socketBroadcaster = RadioSocketBroadcaster()
    lateinit var playlistManager: PlaylistManager
        private set
    lateinit var profileRepo: StationProfileRepository
        private set

    // Service Telemetry State
    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()

    private val _bytesSent = MutableStateFlow(0L)
    val bytesSent: StateFlow<Long> = _bytesSent.asStateFlow()

    private val _uptimeSeconds = MutableStateFlow(0L)
    val uptimeSeconds: StateFlow<Long> = _uptimeSeconds.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    inner class LocalBinder : Binder() {
        val service: BroadcastService
            get() = this@BroadcastService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        notificationManager = ServiceNotificationManager(this)
        playlistManager = PlaylistManager(this)
        profileRepo = StationProfileRepository(this)

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

        initMediaSession()
        acquireLocks()
    }

    private fun initMediaSession() {
        mediaSession = MediaSessionCompat(this, "GoodlifeBroadcastSession").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onSkipToNext() {
                    skipNext()
                }

                override fun onStop() {
                    stopBroadcast()
                }
            })
            isActive = true
        }
    }

    private fun acquireLocks() {
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "GoodlifeBroadcaster:StreamingWakeLock"
        ).apply {
            setReferenceCounted(false)
        }

        wifiLock = wifiManager.createWifiLock(
            WifiManager.WIFI_MODE_FULL_HIGH_PERF,
            "GoodlifeBroadcaster:StreamingWifiLock"
        ).apply {
            setReferenceCounted(false)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startBroadcast()
            ACTION_STOP -> stopBroadcast()
            ACTION_SKIP_NEXT -> skipNext()
        }
        return START_NOT_STICKY
    }

    fun startBroadcast() {
        if (_connectionStatus.value == ConnectionStatus.ON_AIR) return

        val profile = profileRepo.activeProfile.value
        if (profile.password.isBlank()) {
            _statusMessage.value = "Please enter your Stream Key or Password first."
            _connectionStatus.value = ConnectionStatus.ERROR
            return
        }

        if (playlistManager.playlist.value.isEmpty()) {
            _statusMessage.value = "Playlist is empty. Please tap '+ Add Audio Files' before going live."
            _connectionStatus.value = ConnectionStatus.ERROR
            return
        }

        requestAudioFocus()
        wakeLock?.acquire(12 * 60 * 60 * 1000L) // 12-hour safe auto-release timeout
        wifiLock?.acquire()

        _connectionStatus.value = ConnectionStatus.CONNECTING
        _statusMessage.value = "Connecting to ${profile.host}:${profile.port}..."

        startServiceForeground(profile)

        streamingJob?.cancel()
        streamingJob = serviceScope.launch(Dispatchers.IO) {
            val connectResult = socketBroadcaster.connect(profile)
            if (connectResult.isFailure) {
                _connectionStatus.value = ConnectionStatus.ERROR
                _statusMessage.value = connectResult.exceptionOrNull()?.message ?: "Connection failed"
                stopForeground(STOP_FOREGROUND_REMOVE)
                releaseLocks()
                return@launch
            }

            _connectionStatus.value = ConnectionStatus.ON_AIR
            _statusMessage.value = "ON AIR: Streaming live to ${profile.name}"
            startUptimeTimer()

            // Playback Streaming Loop
            while (_connectionStatus.value == ConnectionStatus.ON_AIR) {
                val track = playlistManager.currentTrack
                if (track == null) {
                    _statusMessage.value = "Playlist empty. Add audio files or folders to stream."
                    delay(1000)
                    continue
                }

                _currentTrack.value = track
                updateMediaMetadata(track, profile)
                updateNotification(track, profile, isOnAir = true)

                var audioInputStream: InputStream? = null
                try {
                    val uri = Uri.parse(track.uriString)
                    audioInputStream = contentResolver.openInputStream(uri)
                    if (audioInputStream == null) {
                        playlistManager.nextTrack()
                        continue
                    }

                    val streamResult = socketBroadcaster.streamPacedAudio(
                        audioStream = audioInputStream,
                        bitrateKbps = profile.bitrateKbps
                    ) { bytesChunk ->
                        _bytesSent.value += bytesChunk
                    }

                    if (streamResult.isFailure && _connectionStatus.value == ConnectionStatus.ON_AIR) {
                        // Socket dropped; try auto-reconnect
                        _connectionStatus.value = ConnectionStatus.RECONNECTING
                        _statusMessage.value = "Connection dropped. Reconnecting in 3s..."
                        delay(3000)
                        val reconnect = socketBroadcaster.connect(profile)
                        if (reconnect.isSuccess) {
                            _connectionStatus.value = ConnectionStatus.ON_AIR
                        } else {
                            _connectionStatus.value = ConnectionStatus.ERROR
                            _statusMessage.value = "Reconnection failed: ${reconnect.exceptionOrNull()?.message}"
                            break
                        }
                    } else {
                        // Track completed cleanly; advance to next track
                        val next = playlistManager.nextTrack()
                        if (next == null) {
                            _statusMessage.value = "Playlist finished."
                            break
                        }
                    }
                } catch (e: Exception) {
                    playlistManager.nextTrack()
                } finally {
                    try {
                        audioInputStream?.close()
                    } catch (_: Exception) {}
                }
            }

            stopBroadcast()
        }
    }

    fun stopBroadcast() {
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
        _statusMessage.value = "Broadcast stopped."
        streamingJob?.cancel()
        streamingJob = null
        socketBroadcaster.disconnect()
        abandonAudioFocus()
        releaseLocks()

        val profile = profileRepo.activeProfile.value
        updateNotification(_currentTrack.value, profile, isOnAir = false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    fun skipNext() {
        val next = playlistManager.nextTrack()
        if (next != null) {
            _currentTrack.value = next
            // Restart audio stream with next track
            if (_connectionStatus.value == ConnectionStatus.ON_AIR) {
                streamingJob?.cancel()
                streamingJob = serviceScope.launch(Dispatchers.IO) {
                    val profile = profileRepo.activeProfile.value
                    // The main loop will pick up the new track immediately
                    startBroadcast()
                }
            }
        }
    }

    private fun startUptimeTimer() {
        _uptimeSeconds.value = 0L
        serviceScope.launch {
            while (_connectionStatus.value == ConnectionStatus.ON_AIR) {
                delay(1000)
                _uptimeSeconds.value += 1
            }
        }
    }

    private fun startServiceForeground(profile: StationProfile) {
        val notification = notificationManager.buildNotification(
            track = _currentTrack.value,
            profile = profile,
            isOnAir = true,
            mediaSession = mediaSession
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(track: Track?, profile: StationProfile, isOnAir: Boolean) {
        val notification = notificationManager.buildNotification(
            track = track,
            profile = profile,
            isOnAir = isOnAir,
            mediaSession = mediaSession
        )
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(NOTIFICATION_ID, notification)
    }

    private fun updateMediaMetadata(track: Track, profile: StationProfile) {
        val metadata = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, track.title)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, track.artist)
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, track.album.ifBlank { profile.name })
            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, track.durationMs)
            .build()
        mediaSession.setMetadata(metadata)

        val state = PlaybackStateCompat.Builder()
            .setState(
                PlaybackStateCompat.STATE_PLAYING,
                PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN,
                1.0f
            )
            .setActions(
                PlaybackStateCompat.ACTION_PLAY_PAUSE or
                PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                PlaybackStateCompat.ACTION_STOP
            )
            .build()
        mediaSession.setPlaybackState(state)
    }

    private fun requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val playbackAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(playbackAttributes)
                .setOnAudioFocusChangeListener(this)
                .build()

            audioFocusRequest?.let { audioManager.requestAudioFocus(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                this,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(this)
        }
    }

    override fun onAudioFocusChange(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                // Incoming phone call or another app took exclusive focus
                stopBroadcast()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                // Temporarily paused
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                // Regained focus
            }
        }
    }

    private fun releaseLocks() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {}
        try {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        stopBroadcast()
        mediaSession.release()
        serviceScope.cancel()
    }

    companion object {
        const val NOTIFICATION_ID = 2548
        const val ACTION_START = "com.goodlife.broadcaster.ACTION_START"
        const val ACTION_STOP = "com.goodlife.broadcaster.ACTION_STOP"
        const val ACTION_SKIP_NEXT = "com.goodlife.broadcaster.ACTION_SKIP_NEXT"
    }
}
