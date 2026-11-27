package com.goodlife.broadcaster.model

import kotlinx.serialization.Serializable

@Serializable
enum class BroadcastProtocol(val displayName: String) {
    ICECAST_2("Icecast 2 (SOURCE/PUT)"),
    SHOUTCAST_V1("Shoutcast v1 (ICY)"),
    SHOUTCAST_V2("Shoutcast v2 (Ultravox)")
}
