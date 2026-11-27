package com.goodlife.broadcaster.data.network

import com.goodlife.broadcaster.model.BroadcastProtocol
import com.goodlife.broadcaster.model.StationProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class RadioSocketBroadcaster {
    private var socket: Socket? = null
    private var outputStream: OutputStream? = null
    private var inputStream: InputStream? = null
    private val isBroadcasting = AtomicBoolean(false)

    val isActive: Boolean
        get() = isBroadcasting.get() && (socket?.isConnected == true)

    suspend fun connect(profile: StationProfile): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            disconnect()

            val s = Socket()
            s.tcpNoDelay = true
            s.sendBufferSize = 64 * 1024
            s.soTimeout = 15000

            s.connect(InetSocketAddress(profile.host, profile.port), 10000)

            val out = s.getOutputStream()
            val inp = s.getInputStream()

            val handler: ProtocolHandler = when (profile.protocol) {
                BroadcastProtocol.ICECAST_2 -> IcecastProtocolHandler()
                BroadcastProtocol.SHOUTCAST_V1,
                BroadcastProtocol.SHOUTCAST_V2 -> ShoutcastProtocolHandler()
            }

            val handshakeResult = handler.executeHandshake(profile, out, inp)
            if (handshakeResult.isFailure) {
                s.close()
                return@withContext handshakeResult
            }

            // Remove timeout for continuous non-blocking streaming
            s.soTimeout = 0

            socket = s
            outputStream = out
            inputStream = inp
            isBroadcasting.set(true)

            Result.success(Unit)
        } catch (e: Exception) {
            disconnect()
            Result.failure(e)
        }
    }

    /**
     * Streams an audio stream to the connected socket with microsecond real-time pacing.
     * Prevents buffer overruns on server side and smooths out packet jitter.
     */
    suspend fun streamPacedAudio(
        audioStream: InputStream,
        bitrateKbps: Int,
        onProgress: (bytesSentChunk: Int) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val out = outputStream ?: return@withContext Result.failure(Exception("Socket is not connected"))
        val chunkSize = 4096
        val buffer = ByteArray(chunkSize)

        // Target bytes per second: e.g. 320 kbps = (320 * 1000) / 8 = 40,000 bytes/sec
        val targetBitrate = if (bitrateKbps in 32..320) bitrateKbps else 320
        val bytesPerSecond = (targetBitrate * 1000L) / 8L
        val nanosPerChunk = ((chunkSize.toDouble() / bytesPerSecond.toDouble()) * 1_000_000_000L).toLong()

        // 3-second pre-buffer burst to instantly prime Liquidsoap's 2.0s harbor buffer
        val prebufferBytes = bytesPerSecond * 3L
        var totalBytesStreamedThisTrack = 0L
        var nextFrameNanos = System.nanoTime()

        try {
            var bytesRead: Int
            while (isBroadcasting.get()) {
                bytesRead = audioStream.read(buffer, 0, chunkSize)
                if (bytesRead == -1) {
                    // Audio stream finished naturally
                    break
                }

                out.write(buffer, 0, bytesRead)
                out.flush()
                totalBytesStreamedThisTrack += bytesRead
                onProgress(bytesRead)

                // Only pace after initial 3-second prebuffer is delivered to the server
                if (totalBytesStreamedThisTrack > prebufferBytes) {
                    nextFrameNanos += nanosPerChunk
                    val delayNanos = nextFrameNanos - System.nanoTime()

                    if (delayNanos > 2_000_000L) { // If more than 2ms ahead of real-time clock
                        Thread.sleep(delayNanos / 1_000_000L, (delayNanos % 1_000_000L).toInt())
                    } else if (delayNanos < -500_000_000L) {
                        // Fell behind by more than 500ms; reset baseline clock to avoid burst flooding
                        nextFrameNanos = System.nanoTime()
                    }
                } else {
                    // Reset pacing baseline once prebuffer is filled
                    nextFrameNanos = System.nanoTime()
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun disconnect() {
        isBroadcasting.set(false)
        try {
            outputStream?.flush()
        } catch (_: Exception) {}
        try {
            outputStream?.close()
        } catch (_: Exception) {}
        try {
            inputStream?.close()
        } catch (_: Exception) {}
        try {
            socket?.close()
        } catch (_: Exception) {}
        socket = null
        outputStream = null
        inputStream = null
    }
}
