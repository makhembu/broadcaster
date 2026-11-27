package com.goodlife.broadcaster.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.goodlife.broadcaster.data.profile.StationProfileRepository
import com.goodlife.broadcaster.model.StationProfile
import com.goodlife.broadcaster.service.BroadcastService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BroadcasterViewModel(application: Application) : AndroidViewModel(application) {

    private val profileRepo = StationProfileRepository(application)
    private var broadcastService: BroadcastService? = null
    private var isBound = false
    private val pendingUris = mutableListOf<Uri>()
    private var pendingFolder: Uri? = null

    private val _uiState = MutableStateFlow(
        BroadcasterUiState(
            activeProfile = profileRepo.activeProfile.value,
            savedProfiles = profileRepo.profiles.value
        )
    )
    val uiState: StateFlow<BroadcasterUiState> = _uiState.asStateFlow()

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val localBinder = binder as? BroadcastService.LocalBinder ?: return
            val service = localBinder.service
            broadcastService = service
            isBound = true

            // Deliver any pending selections
            if (pendingUris.isNotEmpty()) {
                service.playlistManager.addUris(pendingUris)
                pendingUris.clear()
            }
            pendingFolder?.let {
                viewModelScope.launch {
                    service.playlistManager.addFolderTree(it)
                }
                pendingFolder = null
            }

            // Observe service state flows
            viewModelScope.launch {
                service.connectionStatus.collect { status ->
                    _uiState.update { it.copy(connectionStatus = status) }
                }
            }
            viewModelScope.launch {
                service.currentTrack.collect { track ->
                    _uiState.update { it.copy(currentTrack = track) }
                }
            }
            viewModelScope.launch {
                service.uptimeSeconds.collect { sec ->
                    _uiState.update { it.copy(uptimeSeconds = sec) }
                }
            }
            viewModelScope.launch {
                service.bytesSent.collect { bytes ->
                    _uiState.update { it.copy(bytesSent = bytes) }
                }
            }
            viewModelScope.launch {
                service.statusMessage.collect { msg ->
                    _uiState.update { it.copy(statusMessage = msg) }
                }
            }
            viewModelScope.launch {
                service.playlistManager.playlist.collect { list ->
                    _uiState.update { it.copy(playlist = list) }
                }
            }
            viewModelScope.launch {
                service.playlistManager.crates.collect { crateList ->
                    _uiState.update { it.copy(crates = crateList) }
                }
            }
            viewModelScope.launch {
                service.playlistManager.selectedCrate.collect { crate ->
                    _uiState.update { it.copy(selectedCrate = crate) }
                }
            }
            viewModelScope.launch {
                service.playlistManager.currentIndex.collect { idx ->
                    _uiState.update { it.copy(currentIndex = idx) }
                }
            }
            viewModelScope.launch {
                service.playlistManager.loopMode.collect { mode ->
                    _uiState.update { it.copy(loopMode = mode) }
                }
            }
            viewModelScope.launch {
                service.playlistManager.isShuffle.collect { shuf ->
                    _uiState.update { it.copy(isShuffle = shuf) }
                }
            }
            viewModelScope.launch {
                service.playlistManager.isScanning.collect { scanning ->
                    _uiState.update { it.copy(isScanningFolder = scanning) }
                }
            }
            viewModelScope.launch {
                service.playlistManager.scanningStatus.collect { statusStr ->
                    _uiState.update { it.copy(scanningStatus = statusStr) }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            broadcastService = null
            isBound = false
        }
    }

    init {
        // Observe profile changes
        viewModelScope.launch {
            profileRepo.profiles.collect { list ->
                _uiState.update { it.copy(savedProfiles = list) }
            }
        }
        viewModelScope.launch {
            profileRepo.activeProfile.collect { active ->
                _uiState.update { it.copy(activeProfile = active) }
            }
        }

        // Bind to background broadcast service
        val intent = Intent(application, BroadcastService::class.java)
        application.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun startBroadcast() {
        val app = getApplication<Application>()
        val startIntent = Intent(app, BroadcastService::class.java).apply {
            action = BroadcastService.ACTION_START
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            app.startForegroundService(startIntent)
        } else {
            app.startService(startIntent)
        }
        broadcastService?.startBroadcast()
    }

    fun stopBroadcast() {
        broadcastService?.stopBroadcast()
    }

    fun skipNext() {
        broadcastService?.skipNext()
    }

    fun addAudioFiles(uris: List<Uri>) {
        val context = getApplication<Application>()
        uris.forEach { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
        }
        val service = broadcastService
        if (service != null) {
            service.playlistManager.addUris(uris)
        } else {
            pendingUris.addAll(uris)
        }
    }

    fun addFolder(treeUri: Uri) {
        val context = getApplication<Application>()
        try {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {}

        val service = broadcastService
        if (service != null) {
            viewModelScope.launch {
                service.playlistManager.addFolderTree(treeUri)
            }
        } else {
            pendingFolder = treeUri
        }
    }

    fun selectCrate(crateName: String?) {
        broadcastService?.playlistManager?.selectCrate(crateName)
    }

    fun playCrate(crateName: String) {
        broadcastService?.playlistManager?.playCrate(crateName)
    }

    fun shuffleCrate(crateName: String) {
        broadcastService?.playlistManager?.shuffleCrate(crateName)
    }

    fun removeTrack(trackId: String) {
        broadcastService?.playlistManager?.removeTrack(trackId)
    }

    fun reorderTrack(from: Int, to: Int) {
        broadcastService?.playlistManager?.reorderTrack(from, to)
    }

    fun selectTrack(index: Int) {
        broadcastService?.playlistManager?.setTrackIndex(index)
    }

    fun clearPlaylist() {
        broadcastService?.playlistManager?.clearQueue()
    }

    fun toggleLoopMode() {
        broadcastService?.playlistManager?.toggleLoopMode()
    }

    fun toggleShuffle() {
        broadcastService?.playlistManager?.toggleShuffle()
    }

    fun selectProfile(profileId: String) {
        profileRepo.setActiveProfile(profileId)
    }

    fun openProfileEditor(profile: StationProfile? = null) {
        _uiState.update {
            it.copy(
                isEditingProfile = true,
                editingProfileTarget = profile ?: it.activeProfile
            )
        }
    }

    fun closeProfileEditor() {
        _uiState.update { it.copy(isEditingProfile = false, editingProfileTarget = null) }
    }

    fun saveProfile(profile: StationProfile) {
        profileRepo.saveProfile(profile)
        closeProfileEditor()
    }

    fun deleteProfile(profileId: String) {
        profileRepo.deleteProfile(profileId)
    }

    fun exportActiveProfileJson(): String {
        return profileRepo.exportProfileJson(uiState.value.activeProfile)
    }

    fun importProfileJson(rawJson: String): Result<StationProfile> {
        return profileRepo.importProfileJson(rawJson)
    }

    override fun onCleared() {
        super.onCleared()
        if (isBound) {
            getApplication<Application>().unbindService(serviceConnection)
            isBound = false
        }
    }
}
