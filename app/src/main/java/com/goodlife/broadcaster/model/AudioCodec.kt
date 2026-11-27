package com.goodlife.broadcaster.model

import kotlinx.serialization.Serializable

@Serializable
enum class AudioCodec(val mimeType: String, val displayName: String) {
    MP3("audio/mpeg", "MP3"),
    AAC("audio/aac", "AAC / AAC+")
}
