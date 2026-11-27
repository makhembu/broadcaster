package com.goodlife.broadcaster.data.playlist

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.goodlife.broadcaster.model.CrateInfo
import com.goodlife.broadcaster.model.LoopMode
import com.goodlife.broadcaster.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class PlaylistManager(private val context: Context) {
    private val metadataReader = AudioMetadataReader(context)
    private val scope = CoroutineScope(Dispatchers.IO)

    private val prefs: SharedPreferences =
        context.getSharedPreferences("playlist_store", Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _playlist = MutableStateFlow<List<Track>>(emptyList())
    val playlist: StateFlow<List<Track>> = _playlist.asStateFlow()

    private val _crates = MutableStateFlow<List<CrateInfo>>(emptyList())
    val crates: StateFlow<List<CrateInfo>> = _crates.asStateFlow()

    private val _selectedCrate = MutableStateFlow<String?>(null)
    val selectedCrate: StateFlow<String?> = _selectedCrate.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _loopMode = MutableStateFlow(LoopMode.OFF)
    val loopMode: StateFlow<LoopMode> = _loopMode.asStateFlow()

    private val _isShuffle = MutableStateFlow(false)
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanningStatus = MutableStateFlow("")
    val scanningStatus: StateFlow<String> = _scanningStatus.asStateFlow()

    init {
        loadPersistedState()
    }

    val currentTrack: Track?
        get() {
            val list = _playlist.value
            val idx = _currentIndex.value
            return if (idx in list.indices) list[idx] else null
        }

    fun addUris(uris: List<Uri>, defaultCrate: String = "General") {
        val tracks = uris.map { metadataReader.readTrack(it, defaultCrate) }
        val updated = _playlist.value.toMutableList().apply { addAll(tracks) }
        _playlist.value = updated
        updateCratesList(updated)
        if (_currentIndex.value == -1 && updated.isNotEmpty()) {
            _currentIndex.value = 0
        }
        savePersistedState()
    }

    suspend fun addFolderTree(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        _isScanning.value = true
        _scanningStatus.value = "Scanning music folders..."

        val rootDir = DocumentFile.fromTreeUri(context, treeUri)
        if (rootDir == null) {
            _isScanning.value = false
            return@withContext 0
        }

        val foundTracks = mutableListOf<Track>()
        val defaultRootCrate = rootDir.name ?: "Imported"

        fun scanFolder(dir: DocumentFile, currentCrate: String) {
            val files = dir.listFiles()
            for (file in files) {
                if (file.isDirectory) {
                    val subCrate = file.name ?: currentCrate
                    _scanningStatus.value = "Discovering crate: $subCrate (${foundTracks.size} tracks)..."
                    scanFolder(file, subCrate)
                } else if (file.isFile) {
                    val mime = file.type ?: ""
                    val name = file.name?.lowercase() ?: ""
                    if (mime.startsWith("audio/") ||
                        name.endsWith(".mp3") || name.endsWith(".aac") ||
                        name.endsWith(".m4a") || name.endsWith(".flac") ||
                        name.endsWith(".wav") || name.endsWith(".ogg")
                    ) {
                        val track = metadataReader.readTrack(file.uri, crateName = currentCrate)
                        foundTracks.add(track)
                    }
                }
            }
        }

        scanFolder(rootDir, defaultRootCrate)

        if (foundTracks.isNotEmpty()) {
            withContext(Dispatchers.Main) {
                val updated = _playlist.value.toMutableList().apply { addAll(foundTracks) }
                _playlist.value = updated
                updateCratesList(updated)
                if (_currentIndex.value == -1) {
                    _currentIndex.value = 0
                }
                savePersistedState()
            }
        }

        _scanningStatus.value = "Added ${foundTracks.size} songs across crates"
        _isScanning.value = false
        return@withContext foundTracks.size
    }

    fun selectCrate(crateName: String?) {
        _selectedCrate.value = crateName
        prefs.edit().putString(KEY_SELECTED_CRATE, crateName).apply()
    }

    fun playCrate(crateName: String) {
        val list = _playlist.value
        val index = list.indexOfFirst { it.crateName.equals(crateName, ignoreCase = true) }
        if (index != -1) {
            _currentIndex.value = index
            _selectedCrate.value = crateName
            savePersistedState()
        }
    }

    fun shuffleCrate(crateName: String) {
        val list = _playlist.value.toMutableList()
        val crateTracks = list.filter { it.crateName.equals(crateName, ignoreCase = true) }.shuffled()
        val otherTracks = list.filterNot { it.crateName.equals(crateName, ignoreCase = true) }
        val reordered = crateTracks + otherTracks
        _playlist.value = reordered
        _currentIndex.value = 0
        _selectedCrate.value = crateName
        updateCratesList(reordered)
        savePersistedState()
    }

    fun removeTrack(trackId: String) {
        val current = _playlist.value.toMutableList()
        val index = current.indexOfFirst { it.id == trackId }
        if (index == -1) return

        current.removeAt(index)
        _playlist.value = current
        updateCratesList(current)

        val activeIdx = _currentIndex.value
        if (current.isEmpty()) {
            _currentIndex.value = -1
        } else if (index < activeIdx) {
            _currentIndex.value = activeIdx - 1
        } else if (activeIdx >= current.size) {
            _currentIndex.value = current.size - 1
        }
        savePersistedState()
    }

    fun reorderTrack(fromIndex: Int, toIndex: Int) {
        val list = _playlist.value.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices) return

        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)
        _playlist.value = list

        val activeIdx = _currentIndex.value
        if (activeIdx == fromIndex) {
            _currentIndex.value = toIndex
        } else if (fromIndex < activeIdx && toIndex >= activeIdx) {
            _currentIndex.value = activeIdx - 1
        } else if (fromIndex > activeIdx && toIndex <= activeIdx) {
            _currentIndex.value = activeIdx + 1
        }
        savePersistedState()
    }

    fun setTrackIndex(index: Int) {
        if (index in _playlist.value.indices) {
            _currentIndex.value = index
            savePersistedState()
        }
    }

    fun nextTrack(): Track? {
        val list = _playlist.value
        if (list.isEmpty()) return null

        val current = _currentIndex.value
        when (_loopMode.value) {
            LoopMode.REPEAT_ONE -> {
                return currentTrack
            }
            LoopMode.REPEAT_ALL -> {
                val nextIdx = (current + 1) % list.size
                _currentIndex.value = nextIdx
                savePersistedState()
                return list[nextIdx]
            }
            LoopMode.OFF -> {
                if (current + 1 < list.size) {
                    _currentIndex.value = current + 1
                    savePersistedState()
                    return list[current + 1]
                } else {
                    return null
                }
            }
        }
    }

    fun previousTrack(): Track? {
        val list = _playlist.value
        if (list.isEmpty()) return null

        val current = _currentIndex.value
        if (current > 0) {
            _currentIndex.value = current - 1
            savePersistedState()
            return list[current - 1]
        } else if (_loopMode.value == LoopMode.REPEAT_ALL) {
            _currentIndex.value = list.size - 1
            savePersistedState()
            return list.last()
        }
        return list.firstOrNull()
    }

    fun toggleLoopMode() {
        _loopMode.value = when (_loopMode.value) {
            LoopMode.OFF -> LoopMode.REPEAT_ALL
            LoopMode.REPEAT_ALL -> LoopMode.REPEAT_ONE
            LoopMode.REPEAT_ONE -> LoopMode.OFF
        }
        prefs.edit().putString(KEY_LOOP_MODE, _loopMode.value.name).apply()
    }

    fun toggleShuffle() {
        _isShuffle.value = !_isShuffle.value
        prefs.edit().putBoolean(KEY_SHUFFLE, _isShuffle.value).apply()
    }

    fun clearQueue() {
        _playlist.value = emptyList()
        _crates.value = emptyList()
        _currentIndex.value = -1
        _selectedCrate.value = null
        savePersistedState()
    }

    private fun updateCratesList(tracks: List<Track>) {
        val grouped = tracks.groupBy { it.crateName.ifBlank { "General" } }
        val crateList = grouped.map { (name, items) ->
            CrateInfo(
                name = name,
                trackCount = items.size,
                totalDurationMs = items.sumOf { it.durationMs }
            )
        }.sortedByDescending { it.trackCount }
        _crates.value = crateList
    }

    private fun savePersistedState() {
        scope.launch {
            try {
                val list = _playlist.value
                val rawJson = json.encodeToString(list)
                prefs.edit()
                    .putString(KEY_PLAYLIST_JSON, rawJson)
                    .putInt(KEY_CURRENT_INDEX, _currentIndex.value)
                    .putString(KEY_LOOP_MODE, _loopMode.value.name)
                    .putBoolean(KEY_SHUFFLE, _isShuffle.value)
                    .putString(KEY_SELECTED_CRATE, _selectedCrate.value)
                    .apply()
            } catch (_: Exception) {}
        }
    }

    private fun loadPersistedState() {
        try {
            val rawJson = prefs.getString(KEY_PLAYLIST_JSON, null)
            if (!rawJson.isNullOrBlank()) {
                val savedTracks = json.decodeFromString<List<Track>>(rawJson)
                _playlist.value = savedTracks
                updateCratesList(savedTracks)

                val savedIndex = prefs.getInt(KEY_CURRENT_INDEX, -1)
                _currentIndex.value = if (savedIndex in savedTracks.indices) savedIndex else if (savedTracks.isNotEmpty()) 0 else -1
            }

            val savedLoop = prefs.getString(KEY_LOOP_MODE, LoopMode.OFF.name) ?: LoopMode.OFF.name
            _loopMode.value = try { LoopMode.valueOf(savedLoop) } catch (_: Exception) { LoopMode.OFF }

            _isShuffle.value = prefs.getBoolean(KEY_SHUFFLE, false)
            _selectedCrate.value = prefs.getString(KEY_SELECTED_CRATE, null)
        } catch (_: Exception) {}
    }

    companion object {
        private const val KEY_PLAYLIST_JSON = "key_playlist_json"
        private const val KEY_CURRENT_INDEX = "key_current_index"
        private const val KEY_LOOP_MODE = "key_loop_mode"
        private const val KEY_SHUFFLE = "key_shuffle"
        private const val KEY_SELECTED_CRATE = "key_selected_crate"
    }
}
