package com.goodlife.broadcaster.data.network

import com.goodlife.broadcaster.model.StationProfile
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream

class ShoutcastProtocolHandler : ProtocolHandler {
    override fun executeHandshake(
        profile: StationProfile,
        outputStream: OutputStream,
        inputStream: InputStream
    ): Result<Unit> {
        return try {
            val mount = if (profile.mount.startsWith("/")) profile.mount else "/${profile.mount}"

            val requestBuilder = StringBuilder()
            requestBuilder.append("${profile.password}\r\n")
            requestBuilder.append("icy-name:${profile.name}\r\n")
            requestBuilder.append("icy-genre:${profile.stationGenre}\r\n")
            requestBuilder.append("icy-br:${profile.bitrateKbps}\r\n")
            requestBuilder.append("icy-pub:${if (profile.isPublic) 1 else 0}\r\n")
            requestBuilder.append("icy-url:https://goodlife.co.ke\r\n")
            requestBuilder.append("\r\n")

            outputStream.write(requestBuilder.toString().toByteArray(Charsets.ISO_8859_1))
            outputStream.flush()

            val reader = BufferedReader(InputStreamReader(inputStream, Charsets.ISO_8859_1))
            val response = reader.readLine()
                ?: return Result.failure(Exception("No response from Shoutcast server"))

            if (response.startsWith("OK2") || response.contains("OK")) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Shoutcast rejected connection: $response"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
