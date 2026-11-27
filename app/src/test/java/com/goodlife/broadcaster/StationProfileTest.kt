package com.goodlife.broadcaster

import com.goodlife.broadcaster.model.AudioCodec
import com.goodlife.broadcaster.model.BroadcastProtocol
import com.goodlife.broadcaster.model.StationProfile
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class StationProfileTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    @Test
    fun defaultProfile_isGoodlifeRadio() {
        val defaultProfile = StationProfile.GOODLIFE_DEFAULT
        assertEquals("GOODLIFE Radio 254", defaultProfile.name)
        assertEquals("stream.darajadigital.com", defaultProfile.host)
        assertEquals(8005, defaultProfile.port)
        assertEquals("/live", defaultProfile.mount)
        assertEquals(BroadcastProtocol.ICECAST_2, defaultProfile.protocol)
        assertEquals(320, defaultProfile.bitrateKbps)
    }

    @Test
    fun profileSerialization_roundTripSuccess() {
        val custom = StationProfile(
            name = "Test Radio FM",
            protocol = BroadcastProtocol.SHOUTCAST_V1,
            host = "live.testradio.com",
            port = 8000,
            mount = "/stream",
            username = "source",
            password = "secret_password_123",
            codec = AudioCodec.AAC,
            bitrateKbps = 192
        )

        val encoded = json.encodeToString(custom)
        val decoded = json.decodeFromString<StationProfile>(encoded)

        assertEquals(custom.name, decoded.name)
        assertEquals(custom.protocol, decoded.protocol)
        assertEquals(custom.host, decoded.host)
        assertEquals(custom.port, decoded.port)
        assertEquals(custom.password, decoded.password)
        assertEquals(custom.bitrateKbps, decoded.bitrateKbps)
    }
}
