package com.goodlife.broadcaster.data.playlist

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.goodlife.broadcaster.model.LoopMode
import com.goodlife.broadcaster.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class PlaylistManager(private val context: Context) {
    private val metadataReader = AudioMetadataReader(context)

    private val _playlist = MutableStateFlow<List<Track>>(emptyList())
    val playlist: StateFlow<List<Track>> = _playlist.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _loopMode = MutableStateFlow(LoopMode.OFF)
    val loopMode: StateFlow<LoopMode> = _loopMode.asStateFlow()

    private val _isShuffle = MutableStateFlow(false)
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    val currentTrack: Track?
        get() {
            val list = _playlist.value
            val idx = _currentIndex.value
            return if (idx in list.indices) list[idx] else null
        }

    fun addUris(uris: List<Uri>) {
        val tracks = uris.map { metadataReader.readTrack(it) }
        val updated = _playlist.value.toMutableList().apply { addAll(tracks) }
        _playlist.value = updated
        if (_currentIndex.value == -1 && updated.isNotEmpty()) {
            _currentIndex.value = 0
        }
    }

    suspend fun addFolderTree(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        val rootDir = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext 0
        val foundTracks = mutableListOf<Track>()

        fun scanFolder(dir: DocumentFile) {
            val files = dir.listFiles()
            for (file in files) {
                if (file.isDirectory) {
                    scanFolder(file)
                } else if (file.isFile) {
                    val mime = file.type ?: ""
                    val name = file.name?.lowercase() ?: ""
                    if (mime.startsWith("audio/") ||
                        name.endsWith(".mp3") || name.endsWith(".aac") ||
                        name.endsWith(".m4a") || name.endsWith(".flac") ||
                        name.endsWith(".wav") || name.endsWith(".ogg")
                    ) {
                        foundTracks.add(metadataReader.readTrack(file.uri))
                    }
                }
            }
        }

        scanFolder(rootDir)
        if (foundTracks.isNotEmpty()) {
            withContext(Dispatchers.Main) {
                val updated = _playlist.value.toMutableList().apply { addAll(foundTracks) }
                _playlist.value = updated
                if (_currentIndex.value == -1) {
                    _currentIndex.value = 0
                }
            }
        }
        return@withContext foundTracks.size
    }

    fun removeTrack(trackId: String) {
        val current = _playlist.value.toMutableList()
        val index = current.indexOfFirst { it.id == trackId }
        if (index == -1) return

        current.removeAt(index)
        _playlist.value = current

        val activeIdx = _currentIndex.value
        if (current.isEmpty()) {
            _currentIndex.value = -1
        } else if (index < activeIdx) {
            _currentIndex.value = activeIdx - 1
        } else if (activeIdx >= current.size) {
            _currentIndex.value = current.size - 1
        }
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
    }

    fun setTrackIndex(index: Int) {
        if (index in _playlist.value.indices) {
            _currentIndex.value = index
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
                return list[nextIdx]
            }
            LoopMode.OFF -> {
                if (current + 1 < list.size) {
                    _currentIndex.value = current + 1
                    return list[current + 1]
                } else {
                    return null // Reached end of playlist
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
            return list[current - 1]
        } else if (_loopMode.value == LoopMode.REPEAT_ALL) {
            _currentIndex.value = list.size - 1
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
    }

    fun toggleShuffle() {
        _isShuffle.value = !_isShuffle.value
    }

    fun clearQueue() {
        _playlist.value = emptyList()
        _currentIndex.value = -1
    }
}
