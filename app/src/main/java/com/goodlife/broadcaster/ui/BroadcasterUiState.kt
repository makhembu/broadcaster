package com.goodlife.broadcaster.ui

import com.goodlife.broadcaster.model.ConnectionStatus
import com.goodlife.broadcaster.model.CrateInfo
import com.goodlife.broadcaster.model.LoopMode
import com.goodlife.broadcaster.model.StationProfile
import com.goodlife.broadcaster.model.Track

data class BroadcasterUiState(
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val activeProfile: StationProfile = StationProfile.GOODLIFE_DEFAULT,
    val savedProfiles: List<StationProfile> = emptyList(),
    val playlist: List<Track> = emptyList(),
    val crates: List<CrateInfo> = emptyList(),
    val selectedCrate: String? = null,
    val currentTrack: Track? = null,
    val currentIndex: Int = -1,
    val loopMode: LoopMode = LoopMode.OFF,
    val isShuffle: Boolean = false,
    val uptimeSeconds: Long = 0L,
    val bytesSent: Long = 0L,
    val statusMessage: String? = null,
    val isEditingProfile: Boolean = false,
    val editingProfileTarget: StationProfile? = null,
    val isScanningFolder: Boolean = false,
    val scanningStatus: String = ""
) {
    val displayedTracks: List<Track>
        get() = if (selectedCrate.isNullOrBlank()) {
            playlist
        } else {
            playlist.filter { it.crateName.equals(selectedCrate, ignoreCase = true) }
        }

    val formattedUptime: String
        get() {
            val hours = uptimeSeconds / 3600
            val minutes = (uptimeSeconds % 3600) / 60
            val seconds = uptimeSeconds % 60
            return String.format("%02d:%02d:%02d", hours, minutes, seconds)
        }

    val formattedMegaBytes: String
        get() {
            val mb = bytesSent.toDouble() / (1024.0 * 1024.0)
            return String.format("%.2f MB", mb)
        }
}
