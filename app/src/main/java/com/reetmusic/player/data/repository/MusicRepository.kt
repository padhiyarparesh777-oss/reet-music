package com.reetmusic.player.data.repository

import com.reetmusic.player.data.local.db.ExcludedFolderDao
import com.reetmusic.player.data.local.db.ExcludedFolderEntity
import com.reetmusic.player.data.local.db.FavoriteDao
import com.reetmusic.player.data.local.db.FavoriteEntity
import com.reetmusic.player.data.local.db.PlaybackHistoryDao
import com.reetmusic.player.data.local.db.PlaylistDao
import com.reetmusic.player.data.local.db.PlaylistEntity
import com.reetmusic.player.data.local.db.PlaylistSongCrossRef
import com.reetmusic.player.data.local.preferences.PreferencesManager
import com.reetmusic.player.data.model.Album
import com.reetmusic.player.data.model.Artist
import com.reetmusic.player.data.model.LibraryQualityStats
import com.reetmusic.player.data.model.MusicFolder
import com.reetmusic.player.data.model.PlaylistInfo
import com.reetmusic.player.data.model.Song
import com.reetmusic.player.data.model.SortOption
import com.reetmusic.player.data.scanner.MediaStoreScanner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MusicRepository(
    private val scanner: MediaStoreScanner,
    private val favoriteDao: FavoriteDao,
    private val playlistDao: PlaylistDao,
    private val historyDao: PlaybackHistoryDao,
    private val excludedFolderDao: ExcludedFolderDao,
    val preferences: PreferencesManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _rawSongs = MutableStateFlow<List<Song>>(emptyList())
    private val _discoveredFolders = MutableStateFlow<List<String>>(emptyList())
    private val _isScanning = MutableStateFlow(false)
    private val _hasScannedOnce = MutableStateFlow(false)

    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()
    val hasScannedOnce: StateFlow<Boolean> = _hasScannedOnce.asStateFlow()
    val discoveredFolders: StateFlow<List<String>> = _discoveredFolders.asStateFlow()

    val excludedFolders: StateFlow<Set<String>> = excludedFolderDao.observeExcludedFolders()
        .map { it.toSet() }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    val allSongs: StateFlow<List<Song>> = combine(
        _rawSongs,
        excludedFolders,
        preferences.preferencesFlow.map { it.sortOption }
    ) { songs, excluded, sort ->
        val filtered = songs.filterNot { it.folderPath in excluded }
        sortSongs(filtered, sort)
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val songsById: StateFlow<Map<Long, Song>> = _rawSongs
        .map { list -> list.associateBy { it.id } }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    val favoriteSongIds: StateFlow<Set<Long>> = favoriteDao.observeFavoriteSongIds()
        .map { it.toSet() }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    val favoriteSongs: StateFlow<List<Song>> = combine(
        favoriteDao.observeFavoriteSongIds(),
        songsById
    ) { ids, map ->
        ids.mapNotNull { map[it] }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val recentlyPlayed: StateFlow<List<Song>> = combine(
        historyDao.observeRecentlyPlayed(),
        songsById
    ) { history, map ->
        history.mapNotNull { map[it.songId] }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val mostPlayed: StateFlow<List<Pair<Song, Int>>> = combine(
        historyDao.observeMostPlayed(),
        songsById
    ) { history, map ->
        history.mapNotNull { entry -> map[entry.songId]?.let { it to entry.playCount } }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val recentlyAdded: StateFlow<List<Song>> = allSongs
        .map { songs -> songs.sortedByDescending { it.dateAddedSec }.take(20) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val albums: StateFlow<List<Album>> = allSongs
        .map { songs ->
            songs.groupBy { it.albumId to it.album }
                .values
                .map { group ->
                    val first = group.first()
                    Album(
                        id = first.albumId,
                        name = first.album,
                        artist = first.artist,
                        albumArtUri = first.albumArtUri,
                        songs = group.sortedWith(compareBy<Song> { it.trackNumber }.thenBy { it.title.lowercase() })
                    )
                }
                .sortedBy { it.name.lowercase() }
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val artists: StateFlow<List<Artist>> = allSongs
        .map { songs ->
            songs.groupBy { it.artist }
                .map { (artistName, group) ->
                    Artist(
                        name = artistName,
                        artworkUri = group.firstOrNull()?.albumArtUri,
                        albumCount = group.map { it.album }.distinct().size,
                        songs = group.sortedBy { it.title.lowercase() }
                    )
                }
                .sortedBy { it.name.lowercase() }
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val folders: StateFlow<List<MusicFolder>> = allSongs
        .map { songs ->
            songs.groupBy { it.folderPath }
                .map { (path, group) ->
                    MusicFolder(
                        name = group.first().folderName,
                        path = path,
                        songs = group.sortedBy { it.title.lowercase() }
                    )
                }
                .sortedBy { it.name.lowercase() }
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val playlists: StateFlow<List<PlaylistInfo>> = combine(
        playlistDao.observeAllPlaylists(),
        playlistDao.observeAllPlaylistSongs(),
        songsById
    ) { entities, crossRefs, map ->
        val grouped = crossRefs.groupBy { it.playlistId }
        entities.map { entity ->
            val playlistSongs = grouped[entity.id]
                .orEmpty()
                .sortedBy { it.position }
                .mapNotNull { map[it.songId] }
            PlaylistInfo(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                createdAt = entity.createdAt,
                songs = playlistSongs,
                isSmartFeatured = false
            )
        }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val featuredPlaylists: StateFlow<List<PlaylistInfo>> = combine(
        allSongs,
        favoriteSongs,
        mostPlayed,
        recentlyAdded
    ) { songs, favs, top, recent ->
        buildList {
            if (favs.isNotEmpty()) {
                add(
                    PlaylistInfo(
                        id = -101L,
                        name = "Ice Vault Favorites",
                        description = "Your most loved offline tracks",
                        createdAt = 0L,
                        songs = favs,
                        isSmartFeatured = true
                    )
                )
            }
            if (top.isNotEmpty()) {
                add(
                    PlaylistInfo(
                        id = -102L,
                        name = "Heavy Rotation",
                        description = "Tracks you replay the most",
                        createdAt = 0L,
                        songs = top.map { it.first },
                        isSmartFeatured = true
                    )
                )
            }
            val lossless = songs.filter { it.formatLabel == "FLAC" || it.formatLabel == "WAV" || it.bitrateKbps >= 320 }
            if (lossless.isNotEmpty()) {
                add(
                    PlaylistInfo(
                        id = -103L,
                        name = "Pure Hi-Res Mix",
                        description = "Lossless & high-bitrate audio",
                        createdAt = 0L,
                        songs = lossless.take(25),
                        isSmartFeatured = true
                    )
                )
            }
            if (recent.isNotEmpty()) {
                add(
                    PlaylistInfo(
                        id = -104L,
                        name = "Fresh Arrivals",
                        description = "Recently added to your device",
                        createdAt = 0L,
                        songs = recent.take(20),
                        isSmartFeatured = true
                    )
                )
            }
            if (songs.size >= 4) {
                add(
                    PlaylistInfo(
                        id = -105L,
                        name = "Midnight Drift",
                        description = "Curated all-library flow",
                        createdAt = 0L,
                        songs = songs.shuffled().take(20),
                        isSmartFeatured = true
                    )
                )
            }
        }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val qualityStats: StateFlow<LibraryQualityStats> = allSongs
        .map { songs ->
            if (songs.isEmpty()) {
                LibraryQualityStats()
            } else {
                val lossless = songs.count { it.formatLabel == "FLAC" || it.formatLabel == "WAV" }
                val highRes = songs.count { it.bitrateKbps >= 320 || it.formatLabel == "FLAC" || it.formatLabel == "WAV" }
                val bitrates = songs.mapNotNull { it.bitrateKbps.takeIf { b -> b > 0 } }
                val avgBitrate = if (bitrates.isNotEmpty()) bitrates.average().toInt() else 0
                val totalMb = songs.sumOf { it.sizeBytes } / (1024L * 1024L)
                val formats = songs.groupingBy { it.formatLabel }.eachCount()
                LibraryQualityStats(
                    totalSongs = songs.size,
                    losslessCount = lossless,
                    highResCount = highRes,
                    averageBitrateKbps = avgBitrate,
                    totalSizeMb = totalMb,
                    formatCounts = formats
                )
            }
        }
        .stateIn(scope, SharingStarted.Eagerly, LibraryQualityStats())

    suspend fun scanLibrary() {
        if (_isScanning.value) return
        _isScanning.value = true
        try {
            val excluded = excludedFolderDao.getExcludedFoldersSync().toSet()
            val result = scanner.scanAudioLibrary(excludedFolders = emptySet())
            _rawSongs.value = result.songs
            _discoveredFolders.value = result.discoveredFolderPaths
            // Keep excluded state applied reactively via allSongs
            if (excluded.isNotEmpty() && _discoveredFolders.value.isEmpty()) {
                _discoveredFolders.value = excluded.sorted()
            }
            _hasScannedOnce.value = true
        } finally {
            _isScanning.value = false
        }
    }

    suspend fun enrichTechnicalInfo(song: Song): Pair<Int, Int> {
        return scanner.extractTechnicalMetadata(song)
    }

    suspend fun toggleFavorite(songId: Long) {
        if (favoriteDao.isFavorite(songId)) {
            favoriteDao.deleteFavorite(songId)
        } else {
            favoriteDao.insertFavorite(FavoriteEntity(songId = songId))
        }
    }

    suspend fun recordPlay(songId: Long) {
        historyDao.recordPlay(songId)
    }

    suspend fun createPlaylist(name: String, description: String = "", initialSongIds: List<Long> = emptyList()): Long {
        val cleanName = name.trim().ifBlank { "Untitled Playlist" }
        val id = playlistDao.insertPlaylist(PlaylistEntity(name = cleanName, description = description.trim()))
        if (initialSongIds.isNotEmpty()) {
            playlistDao.replacePlaylistOrder(id, initialSongIds)
        }
        return id
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isNotBlank() && playlistId > 0) {
            playlistDao.renamePlaylist(playlistId, clean)
        }
    }

    suspend fun deletePlaylist(playlistId: Long) {
        if (playlistId > 0) {
            playlistDao.deletePlaylist(playlistId)
        }
    }

    suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        if (playlistId <= 0 || songIds.isEmpty()) return
        val existing = playlistDao.getSongsForPlaylistSync(playlistId)
        var nextPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
        val existingSet = existing.map { it.songId }.toSet()
        songIds.forEach { songId ->
            if (songId !in existingSet) {
                playlistDao.insertPlaylistSong(
                    PlaylistSongCrossRef(
                        playlistId = playlistId,
                        songId = songId,
                        position = nextPos++
                    )
                )
            }
        }
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        if (playlistId > 0) {
            playlistDao.removeSongFromPlaylist(playlistId, songId)
        }
    }

    suspend fun reorderPlaylistSongs(playlistId: Long, orderedSongIds: List<Long>) {
        if (playlistId > 0) {
            playlistDao.replacePlaylistOrder(playlistId, orderedSongIds)
        }
    }

    suspend fun toggleExcludedFolder(folderPath: String) {
        val current = excludedFolderDao.getExcludedFoldersSync()
        if (folderPath in current) {
            excludedFolderDao.includeFolder(folderPath)
        } else {
            excludedFolderDao.excludeFolder(ExcludedFolderEntity(folderPath))
        }
    }

    fun observePlaylistById(playlistId: Long): Flow<PlaylistInfo?> {
        return combine(playlists, featuredPlaylists) { userPlaylists, featured ->
            userPlaylists.firstOrNull { it.id == playlistId }
                ?: featured.firstOrNull { it.id == playlistId }
        }
    }

    companion object {
        fun sortSongs(songs: List<Song>, sortOption: SortOption): List<Song> {
            return when (sortOption) {
                SortOption.TITLE_ASC -> songs.sortedBy { it.title.lowercase() }
                SortOption.ARTIST_ASC -> songs.sortedWith(compareBy<Song> { it.artist.lowercase() }.thenBy { it.title.lowercase() })
                SortOption.ALBUM_ASC -> songs.sortedWith(compareBy<Song> { it.album.lowercase() }.thenBy { it.trackNumber }.thenBy { it.title.lowercase() })
                SortOption.DURATION_DESC -> songs.sortedByDescending { it.durationMs }
                SortOption.DATE_ADDED_DESC -> songs.sortedByDescending { it.dateAddedSec }
            }
        }
    }
}
