package com.reetmusic.player.data.scanner

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.key.Keyer
import coil.request.Options
import okio.Buffer

data class SongArtworkRequest(
    val songUri: Uri,
    val albumArtUri: Uri,
    val songId: Long
)

class SongArtworkKeyer : Keyer<SongArtworkRequest> {
    override fun key(data: SongArtworkRequest, options: Options): String {
        return "song_art_${data.songId}_${data.albumArtUri}"
    }
}

class SongArtworkFetcher(
    private val context: Context,
    private val data: SongArtworkRequest
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        // 1. Try MediaStore album art URI first
        val contentArtBytes = runCatching {
            context.contentResolver.openInputStream(data.albumArtUri)?.use { it.readBytes() }
        }.getOrNull()

        if (contentArtBytes != null && contentArtBytes.isNotEmpty()) {
            val buffer = Buffer().write(contentArtBytes)
            return SourceResult(
                source = ImageSource(buffer, context),
                mimeType = "image/jpeg",
                dataSource = DataSource.DISK
            )
        }

        // 2. Fallback to embedded ID3/Vorbis/FLAC artwork via MediaMetadataRetriever
        val embeddedBytes = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, data.songUri)
                retriever.embeddedPicture
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull()

        if (embeddedBytes != null && embeddedBytes.isNotEmpty()) {
            val buffer = Buffer().write(embeddedBytes)
            return SourceResult(
                source = ImageSource(buffer, context),
                mimeType = "image/jpeg",
                dataSource = DataSource.DISK
            )
        }

        return null
    }

    class Factory(private val context: Context) : Fetcher.Factory<SongArtworkRequest> {
        override fun create(
            data: SongArtworkRequest,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher = SongArtworkFetcher(context.applicationContext, data)
    }
}
