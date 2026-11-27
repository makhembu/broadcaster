package com.goodlife.broadcaster.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class LoopMode {
    OFF,
    REPEAT_ALL,
    REPEAT_ONE
}

@Serializable
data class CrateInfo(
    val name: String,
    val trackCount: Int,
    val totalDurationMs: Long = 0L
)

@Serializable
data class Track(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val title: String,
    val artist: String = "Unknown Artist",
    val album: String = "",
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val bitrateKbps: Int = 320,
    val mimeType: String = "audio/mpeg",
    val crateName: String = "General",
    val genre: String = ""
) {
    val formattedDuration: String
        get() {
            val totalSeconds = durationMs / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return String.format("%d:%02d", minutes, seconds)
        }
}
