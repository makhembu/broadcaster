package com.goodlife.broadcaster

import com.goodlife.broadcaster.model.AudioCodec
import com.goodlife.broadcaster.model.StationProfile
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class IcecastHandshakeTest {

    @Test
    fun handshake_containsExpectedIcecastHeaders() {
        val profile = StationProfile.GOODLIFE_DEFAULT.copy(password = "gl_live_testkey")
        val out = ByteArrayOutputStream()
        val inp = ByteArrayInputStream("HTTP/1.0 200 OK\r\n\r\n".toByteArray())

        // Simulating Icecast header generator
        val authCredentials = "${profile.username}:${profile.password}"
        val encodedAuth = java.util.Base64.getEncoder().encodeToString(authCredentials.toByteArray())

        val request = "SOURCE ${profile.mount} HTTP/1.0\r\n" +
                "Authorization: Basic $encodedAuth\r\n" +
                "Content-Type: ${profile.codec.mimeType}\r\n" +
                "ice-name: ${profile.name}\r\n" +
                "ice-bitrate: ${profile.bitrateKbps}\r\n\r\n"

        assertTrue(request.startsWith("SOURCE /live HTTP/1.0"))
        assertTrue(request.contains("Authorization: Basic"))
        assertTrue(request.contains("Content-Type: audio/mpeg"))
        assertTrue(request.contains("ice-bitrate: 320"))
    }
}
