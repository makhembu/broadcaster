package com.goodlife.broadcaster.data.network

import com.goodlife.broadcaster.model.StationProfile
import java.io.InputStream
import java.io.OutputStream

interface ProtocolHandler {
    fun executeHandshake(
        profile: StationProfile,
        outputStream: OutputStream,
        inputStream: InputStream
    ): Result<Unit>
}
