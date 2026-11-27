package com.goodlife.broadcaster.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class StationProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val protocol: BroadcastProtocol = BroadcastProtocol.ICECAST_2,
    val host: String,
    val port: Int = 8005,
    val mount: String = "/live",
    val username: String = "source",
    val password: String = "",
    val codec: AudioCodec = AudioCodec.MP3,
    val bitrateKbps: Int = 320,
    val stationGenre: String = "Afro-House, Amapiano, Urban, Live",
    val isPublic: Boolean = true
) {
    companion object {
        val GOODLIFE_DEFAULT = StationProfile(
            id = "goodlife-radio-254",
            name = "GOODLIFE Radio 254",
            protocol = BroadcastProtocol.ICECAST_2,
            host = "stream.darajadigital.com",
            port = 8005,
            mount = "/live",
            username = "source",
            password = "",
            codec = AudioCodec.MP3,
            bitrateKbps = 320,
            stationGenre = "Afro-House, Urban, Amapiano",
            isPublic = true
        )
    }
}
