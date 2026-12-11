package com.reetmusic.player.data.model

import android.net.Uri
import androidx.compose.ui.graphics.Color

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri,
    val filePath: String,
    val folderName: String,
    val folderPath: String,
    val dateAddedSec: Long,
    val trackNumber: Int,
    val year: Int,
    val mimeType: String,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val sizeBytes: Long
) {
    val formatLabel: String
        get() {
            val lowerPath = filePath.lowercase()
            return when {
                lowerPath.endsWith(".flac") || mimeType.contains("flac", true) -> "FLAC"
                lowerPath.endsWith(".wav") || mimeType.contains("wav", true) -> "WAV"
                lowerPath.endsWith(".m4a") || mimeType.contains("mp4", true) -> "M4A"
                lowerPath.endsWith(".aac") || mimeType.contains("aac", true) -> "AAC"
                lowerPath.endsWith(".ogg") || mimeType.contains("ogg", true) || mimeType.contains("vorbis", true) -> "OGG"
                lowerPath.endsWith(".opus") || mimeType.contains("opus", true) -> "OPUS"
                else -> "MP3"
            }
        }

    val qualityBadge: String
        get() = buildString {
            append(formatLabel)
            if (bitrateKbps > 0) {
                append(" • ")
                append(bitrateKbps)
                append(" kbps")
            } else if (formatLabel == "FLAC" || formatLabel == "WAV") {
                append(" • Lossless")
            }
        }
}

data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val albumArtUri: Uri,
    val songs: List<Song>
) {
    val songCount: Int get() = songs.size
    val totalDurationMs: Long get() = songs.sumOf { it.durationMs }
}

data class Artist(
    val name: String,
    val artworkUri: Uri?,
    val albumCount: Int,
    val songs: List<Song>
) {
    val songCount: Int get() = songs.size
}

data class MusicFolder(
    val name: String,
    val path: String,
    val songs: List<Song>
) {
    val songCount: Int get() = songs.size
}

data class PlaylistInfo(
    val id: Long,
    val name: String,
    val description: String,
    val createdAt: Long,
    val songs: List<Song>,
    val isSmartFeatured: Boolean = false
) {
    val songCount: Int get() = songs.size
    val totalDurationMs: Long get() = songs.sumOf { it.durationMs }
    val coverArtUri: Uri? get() = songs.firstOrNull()?.albumArtUri
}

enum class SortOption(val label: String) {
    TITLE_ASC("Title (A–Z)"),
    ARTIST_ASC("Artist (A–Z)"),
    ALBUM_ASC("Album (A–Z)"),
    DURATION_DESC("Duration (Longest)"),
    DATE_ADDED_DESC("Recently Added")
}

enum class RepeatModeOption {
    OFF,
    ALL,
    ONE
}

enum class AppThemeAccent(
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val glowHex: Long
) {
    ICE_BLUE("Ice Blue", 0xFF6CE5FF, 0xFF38BDF8, 0xFFA5F3FC),
    GLACIER_TEAL("Glacier Teal", 0xFF5EEAD4, 0xFF14B8A6, 0xFF99F6E4),
    AURORA_INDIGO("Aurora Indigo", 0xFF93C5FD, 0xFF6366F1, 0xFFC4B5FD),
    FROST_SILVER("Frost Silver", 0xFFE2E8F0, 0xFF94A3B8, 0xFFF8FAFC);

    val primaryColor: Color get() = Color(primaryHex)
    val secondaryColor: Color get() = Color(secondaryHex)
    val glowColor: Color get() = Color(glowHex)
}

enum class EqualizerPreset(val label: String, val bandOffsetsMillibels: List<Int>) {
    NORMAL("Normal", listOf(0, 0, 0, 0, 0)),
    ROCK("Rock", listOf(450, 250, -100, 300, 480)),
    POP("Pop", listOf(-150, 280, 420, 200, -120)),
    JAZZ("Jazz", listOf(350, 180, -150, 220, 380)),
    CLASSICAL("Classical", listOf(420, 260, -80, 240, 360)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0))
}

data class EqualizerBandInfo(
    val index: Int,
    val centerFreqHz: Int,
    val levelMillibels: Int,
    val minMillibels: Int,
    val maxMillibels: Int
)

data class EqualizerState(
    val enabled: Boolean = false,
    val preset: EqualizerPreset = EqualizerPreset.NORMAL,
    val bands: List<EqualizerBandInfo> = defaultBands(),
    val bassBoostStrength: Int = 0, // 0..1000
    val virtualizerStrength: Int = 0, // 0..1000
    val isHardwareSupported: Boolean = true
) {
    companion object {
        fun defaultBands(): List<EqualizerBandInfo> = listOf(
            EqualizerBandInfo(0, 60, 0, -1500, 1500),
            EqualizerBandInfo(1, 230, 0, -1500, 1500),
            EqualizerBandInfo(2, 910, 0, -1500, 1500),
            EqualizerBandInfo(3, 3600, 0, -1500, 1500),
            EqualizerBandInfo(4, 14000, 0, -1500, 1500)
        )
    }
}

data class AppPreferences(
    val themeAccent: AppThemeAccent = AppThemeAccent.ICE_BLUE,
    val isLightTheme: Boolean = false,
    val dynamicAlbumBackground: Boolean = true,
    val gaplessPlayback: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val sleepTimerEndEpochMs: Long = 0L,
    val sortOption: SortOption = SortOption.TITLE_ASC,
    val lastPlayedSongId: Long = -1L,
    val lastPlayedPositionMs: Long = 0L,
    val lastQueueSongIds: List<Long> = emptyList(),
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val eqEnabled: Boolean = false,
    val eqPreset: EqualizerPreset = EqualizerPreset.NORMAL,
    val eqBandLevels: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0
)

data class LibraryQualityStats(
    val totalSongs: Int = 0,
    val losslessCount: Int = 0,
    val highResCount: Int = 0,
    val averageBitrateKbps: Int = 0,
    val totalSizeMb: Long = 0L,
    val formatCounts: Map<String, Int> = emptyMap()
)
