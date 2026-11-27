package com.goodlife.broadcaster.data.network

import android.util.Base64
import com.goodlife.broadcaster.model.StationProfile
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream

class IcecastProtocolHandler : ProtocolHandler {
    override fun executeHandshake(
        profile: StationProfile,
        outputStream: OutputStream,
        inputStream: InputStream
    ): Result<Unit> {
        return try {
            val authCredentials = "${profile.username}:${profile.password}"
            val encodedAuth = Base64.encodeToString(authCredentials.toByteArray(), Base64.NO_WRAP)
            val mount = if (profile.mount.startsWith("/")) profile.mount else "/${profile.mount}"

            val requestBuilder = StringBuilder()
            requestBuilder.append("SOURCE $mount HTTP/1.0\r\n")
            requestBuilder.append("Authorization: Basic $encodedAuth\r\n")
            requestBuilder.append("Content-Type: ${profile.codec.mimeType}\r\n")
            requestBuilder.append("ice-name: ${profile.name}\r\n")
            requestBuilder.append("ice-description: Broadcast via AirCast Broadcaster\r\n")
            requestBuilder.append("ice-genre: ${profile.stationGenre}\r\n")
            requestBuilder.append("ice-bitrate: ${profile.bitrateKbps}\r\n")
            requestBuilder.append("ice-public: ${if (profile.isPublic) "1" else "0"}\r\n")
            requestBuilder.append("User-Agent: AirCast-Mobile/1.0\r\n")
            requestBuilder.append("\r\n")

            outputStream.write(requestBuilder.toString().toByteArray(Charsets.ISO_8859_1))
            outputStream.flush()

            // Read HTTP response line
            val reader = BufferedReader(InputStreamReader(inputStream, Charsets.ISO_8859_1))
            val statusLine = reader.readLine()
                ?: return Result.failure(Exception("Server closed connection during Icecast handshake"))

            if (statusLine.contains("200")) {
                // Handshake succeeded; consume remaining headers until empty line
                var line: String? = reader.readLine()
                while (!line.isNullOrBlank()) {
                    line = reader.readLine()
                }
                Result.success(Unit)
            } else if (statusLine.contains("401")) {
                Result.failure(Exception("Authentication failed (401 Unauthorized). Verify DJ username and stream key."))
            } else if (statusLine.contains("403")) {
                Result.failure(Exception("Access denied (403 Forbidden). Mountpoint may be already in use or slot not live."))
            } else {
                Result.failure(Exception("Icecast error: $statusLine"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
