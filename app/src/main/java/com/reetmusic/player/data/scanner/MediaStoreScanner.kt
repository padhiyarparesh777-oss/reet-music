package com.reetmusic.player.data.scanner

import android.content.ContentUris
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.reetmusic.player.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaStoreScanner(private val context: Context) {

    companion object {
        private val SUPPORTED_EXTENSIONS = setOf("mp3", "flac", "wav", "aac", "ogg", "oga", "opus", "m4a")
        private val ALBUM_ART_BASE_URI: Uri = Uri.parse("content://media/external/audio/albumart")
    }

    data class ScanResult(
        val songs: List<Song>,
        val discoveredFolderPaths: List<String>
    )

    suspend fun scanAudioLibrary(excludedFolders: Set<String>): ScanResult = withContext(Dispatchers.IO) {
        val allSongs = mutableListOf<Song>()
        val discoveredFolders = linkedSetOf<String>()

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.BITRATE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf("1000")
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
                val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val displayNameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1
                val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = if (displayNameCol >= 0) cursor.getString(displayNameCol).orEmpty() else ""
                    val rawPath = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                    val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""

                    val extension = displayName.substringAfterLast('.', rawPath.substringAfterLast('.', "")).lowercase()
                    val isSupportedAudio = mimeType.startsWith("audio/") || extension in SUPPORTED_EXTENSIONS
                    if (!isSupportedAudio) continue

                    val folderPath = resolveFolderPath(rawPath, relPath)
                    val folderName = resolveFolderName(folderPath)
                    if (folderPath.isNotBlank()) {
                        discoveredFolders.add(folderPath)
                    }

                    if (folderPath in excludedFolders) continue

                    val rawTitle = if (titleCol >= 0) cursor.getString(titleCol) else null
                    val fallbackTitle = displayName.substringBeforeLast('.').ifBlank { "Track $id" }
                    val cleanTitle = sanitizeMetadata(rawTitle, fallbackTitle)

                    val rawArtist = if (artistCol >= 0) cursor.getString(artistCol) else null
                    val cleanArtist = sanitizeMetadata(rawArtist, "Unknown Artist")

                    val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol) else null
                    val cleanAlbum = sanitizeMetadata(rawAlbum, "Unknown Album")

                    val albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else 0L
                    val durationMs = if (durationCol >= 0) cursor.getLong(durationCol).coerceAtLeast(0L) else 0L
                    val dateAddedSec = if (dateAddedCol >= 0) cursor.getLong(dateAddedCol) else 0L
                    val trackNumber = if (trackCol >= 0) cursor.getInt(trackCol) else 0
                    val year = if (yearCol >= 0) cursor.getInt(yearCol) else 0
                    val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    val rawBitrateBps = if (bitrateCol >= 0) cursor.getInt(bitrateCol) else 0
                    val bitrateKbps = if (rawBitrateBps > 0) rawBitrateBps / 1000 else {
                        if (durationMs > 0 && sizeBytes > 0) {
                            ((sizeBytes * 8) / durationMs).toInt()
                        } else 0
                    }

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val albumArtUri = ContentUris.withAppendedId(ALBUM_ART_BASE_URI, albumId)

                    allSongs.add(
                        Song(
                            id = id,
                            title = cleanTitle,
                            artist = cleanArtist,
                            album = cleanAlbum,
                            albumId = albumId,
                            durationMs = durationMs,
                            contentUri = contentUri,
                            albumArtUri = albumArtUri,
                            filePath = rawPath.ifBlank { "$relPath$displayName" },
                            folderName = folderName,
                            folderPath = folderPath,
                            dateAddedSec = dateAddedSec,
                            trackNumber = trackNumber,
                            year = year,
                            mimeType = mimeType,
                            bitrateKbps = bitrateKbps,
                            sampleRateHz = 44100,
                            sizeBytes = sizeBytes
                        )
                    )
                }
            }
        }

        ScanResult(
            songs = allSongs,
            discoveredFolderPaths = discoveredFolders.sorted()
        )
    }

    suspend fun extractTechnicalMetadata(song: Song): Pair<Int, Int> = withContext(Dispatchers.IO) {
        var bitrateKbps = song.bitrateKbps
        var sampleRateHz = song.sampleRateHz

        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, song.contentUri)
                val br = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
                if (br != null && br > 0) {
                    bitrateKbps = br / 1000
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val sr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()
                    if (sr != null && sr > 0) {
                        sampleRateHz = sr
                    }
                }
            } finally {
                runCatching { retriever.release() }
            }
        }

        if (sampleRateHz == 44100) {
            runCatching {
                val extractor = MediaExtractor()
                try {
                    extractor.setDataSource(context, song.contentUri, null)
                    for (i in 0 until extractor.trackCount) {
                        val format = extractor.getTrackFormat(i)
                        val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                        if (mime.startsWith("audio/") && format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRateHz = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            break
                        }
                    }
                } finally {
                    runCatching { extractor.release() }
                }
            }
        }

        bitrateKbps to sampleRateHz
    }

    private fun sanitizeMetadata(raw: String?, fallback: String): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isBlank() || trimmed.equals("<unknown>", ignoreCase = true) || trimmed.equals("unknown", ignoreCase = true)) {
            fallback
        } else {
            trimmed
        }
    }

    private fun resolveFolderPath(rawPath: String, relPath: String): String {
        if (rawPath.isNotBlank()) {
            return File(rawPath).parent ?: rawPath
        }
        return relPath.trimEnd('/').ifBlank { "Internal Storage" }
    }

    private fun resolveFolderName(folderPath: String): String {
        if (folderPath.isBlank()) return "Music"
        val name = File(folderPath).name
        return name.ifBlank { folderPath }
    }
}
