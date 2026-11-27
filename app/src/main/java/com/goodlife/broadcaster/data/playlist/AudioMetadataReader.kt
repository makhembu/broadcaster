package com.goodlife.broadcaster.data.playlist

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.goodlife.broadcaster.model.Track
import java.util.UUID

class AudioMetadataReader(private val context: Context) {

    fun readTrack(uri: Uri, crateName: String = "General"): Track {
        var fileName = "Audio Track"
        var fileSize = 0L

        // Query display name and size from ContentResolver
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex != -1) fileName = cursor.getString(nameIndex) ?: fileName
                    if (sizeIndex != -1) fileSize = cursor.getLong(sizeIndex)
                }
            }
        } catch (_: Exception) {}

        var title = fileName.substringBeforeLast(".")
        var artist = "Unknown Artist"
        var album = ""
        var genre = ""
        var durationMs = 0L
        var bitrate = 320
        var mimeType = context.contentResolver.getType(uri) ?: "audio/mpeg"

        // Extract ID3 metadata via MediaMetadataRetriever
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val extractedTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val extractedArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            val extractedAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            val extractedGenre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
            val extractedDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val extractedBitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
            val extractedMime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)

            if (!extractedTitle.isNullOrBlank()) title = extractedTitle.trim()
            if (!extractedArtist.isNullOrBlank()) artist = extractedArtist.trim()
            if (!extractedAlbum.isNullOrBlank()) album = extractedAlbum.trim()
            if (!extractedGenre.isNullOrBlank()) genre = extractedGenre.trim()
            if (!extractedDuration.isNullOrBlank()) durationMs = extractedDuration.toLongOrNull() ?: 0L
            if (!extractedBitrate.isNullOrBlank()) {
                val rawBitrate = extractedBitrate.toIntOrNull() ?: 320000
                bitrate = (rawBitrate / 1000).coerceIn(64, 320)
            }
            if (!extractedMime.isNullOrBlank()) mimeType = extractedMime
        } catch (_: Exception) {
            // MediaMetadataRetriever can fail on custom or raw streams, fallback to filenames
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }

        // Determine final crate: use subfolder crate name, or if "General", check if genre is known
        val finalCrate = if (crateName.isNotBlank() && crateName != "General") {
            crateName
        } else if (genre.isNotBlank()) {
            genre
        } else {
            "General"
        }

        return Track(
            id = UUID.randomUUID().toString(),
            uriString = uri.toString(),
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            sizeBytes = fileSize,
            bitrateKbps = bitrate,
            mimeType = mimeType,
            crateName = finalCrate,
            genre = genre
        )
    }
}
