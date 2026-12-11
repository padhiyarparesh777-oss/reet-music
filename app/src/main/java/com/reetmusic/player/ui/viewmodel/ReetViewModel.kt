package com.reetmusic.player.ui.viewmodel

import android.app.Application
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.reetmusic.player.ReetMusicApp
import com.reetmusic.player.data.model.Album
import com.reetmusic.player.data.model.AppPreferences
import com.reetmusic.player.data.model.AppThemeAccent
import com.reetmusic.player.data.model.Artist
import com.reetmusic.player.data.model.EqualizerPreset
import com.reetmusic.player.data.model.EqualizerState
import com.reetmusic.player.data.model.LibraryQualityStats
import com.reetmusic.player.data.model.MusicFolder
import com.reetmusic.player.data.model.PlaylistInfo
import com.reetmusic.player.data.model.Song
import com.reetmusic.player.data.model.SortOption
import com.reetmusic.player.data.scanner.SongArtworkRequest
import com.reetmusic.player.playback.PlaybackUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ReetViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ReetMusicApp
    private val container = app.container
    private val repository = container.repository
    private val playbackController = container.playbackController

    private val _hasStoragePermission = MutableStateFlow(false)
    val hasStoragePermission: StateFlow<Boolean> = _hasStoragePermission.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _dynamicArtColor = MutableStateFlow<Color?>(null)
    val dynamicArtColor: StateFlow<Color?> = _dynamicArtColor.asStateFlow()

    private val _sleepTimerRemainingMs = MutableStateFlow(0L)
    val sleepTimerRemainingMs: StateFlow<Long> = _sleepTimerRemainingMs.asStateFlow()

    val isScanning: StateFlow<Boolean> = repository.isScanning
    val hasScannedOnce: StateFlow<Boolean> = repository.hasScannedOnce
    val allSongs: StateFlow<List<Song>> = repository.allSongs
    val albums: StateFlow<List<Album>> = repository.albums
    val artists: StateFlow<List<Artist>> = repository.artists
    val folders: StateFlow<List<MusicFolder>> = repository.folders
    val discoveredFolders: StateFlow<List<String>> = repository.discoveredFolders
    val excludedFolders: StateFlow<Set<String>> = repository.excludedFolders
    val playlists: StateFlow<List<PlaylistInfo>> = repository.playlists
    val featuredPlaylists: StateFlow<List<PlaylistInfo>> = repository.featuredPlaylists
    val favoriteSongIds: StateFlow<Set<Long>> = repository.favoriteSongIds
    val favoriteSongs: StateFlow<List<Song>> = repository.favoriteSongs
    val recentlyPlayed: StateFlow<List<Song>> = repository.recentlyPlayed
    val mostPlayed: StateFlow<List<Pair<Song, Int>>> = repository.mostPlayed
    val recentlyAdded: StateFlow<List<Song>> = repository.recentlyAdded
    val qualityStats: StateFlow<LibraryQualityStats> = repository.qualityStats

    val preferences: StateFlow<AppPreferences> = repository.preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    val playbackState: StateFlow<PlaybackUiState> = playbackController.playbackState
    val visualizerLevels: StateFlow<List<Float>> = playbackController.visualizerLevels
    val equalizerState: StateFlow<EqualizerState> = playbackController.equalizerState

    val filteredSongs: StateFlow<List<Song>> = combine(allSongs, _searchQuery) { songs, query ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            songs
        } else {
            songs.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val continueListeningSong: StateFlow<Song?> = combine(
        playbackState,
        preferences,
        repository.songsById
    ) { pb, prefs, map ->
        pb.currentSong ?: map[prefs.lastPlayedSongId]
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        playbackController.connect()
        observeArtworkPalette()
        startSleepTimerTicker()
    }

    private fun observeArtworkPalette() {
        viewModelScope.launch {
            playbackState
                .map { it.currentSong }
                .distinctUntilChanged { a, b -> a?.id == b?.id }
                .collect { song ->
                    if (song == null) {
                        _dynamicArtColor.value = null
                    } else {
                        extractDynamicColor(song)
                    }
                }
        }
    }

    private fun extractDynamicColor(song: Song) {
        viewModelScope.launch(Dispatchers.IO) {
            val color = runCatching {
                val request = ImageRequest.Builder(app)
                    .data(SongArtworkRequest(song.contentUri, song.albumArtUri, song.id))
                    .allowHardware(false)
                    .size(160)
                    .build()
                val result = app.imageLoader.execute(request)
                if (result is SuccessResult) {
                    val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                    if (bitmap != null) {
                        val palette = Palette.from(bitmap).generate()
                        val swatchInt = palette.getVibrantColor(
                            palette.getLightVibrantColor(
                                palette.getMutedColor(0)
                            )
                        )
                        if (swatchInt != 0) Color(swatchInt) else null
                    } else null
                } else null
            }.getOrNull()
            _dynamicArtColor.value = color
        }
    }

    private fun startSleepTimerTicker() {
        viewModelScope.launch {
            while (isActive) {
                val endMs = preferences.value.sleepTimerEndEpochMs
                val remaining = if (endMs > 0L) (endMs - System.currentTimeMillis()).coerceAtLeast(0L) else 0L
                _sleepTimerRemainingMs.value = remaining
                delay(1000L)
            }
        }
    }

    fun onStoragePermissionChanged(granted: Boolean) {
        val wasGranted = _hasStoragePermission.value
        _hasStoragePermission.value = granted
        if (granted && (!wasGranted || !hasScannedOnce.value)) {
            rescanLibrary()
        }
    }

    fun rescanLibrary() {
        viewModelScope.launch {
            repository.scanLibrary()
            playbackController.tryRestoreLastSessionOnLibraryReady()
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: SortOption) {
        viewModelScope.launch { repository.preferences.setSortOption(option) }
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = false) {
        playbackController.playSongs(songs, startIndex, shuffle)
    }

    fun playSongFromList(song: Song, contextList: List<Song> = allSongs.value) {
        val list = if (contextList.isEmpty()) listOf(song) else contextList
        val idx = list.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        playbackController.playSongs(list, idx, shuffle = false)
    }

    fun playNextInQueue(song: Song) = playbackController.playNextInQueue(song)
    fun addToQueue(song: Song) = playbackController.addToQueue(song)
    fun skipToQueueIndex(index: Int) = playbackController.skipToQueueIndex(index)
    fun removeFromQueue(index: Int) = playbackController.removeFromQueue(index)

    fun togglePlayPause() = playbackController.togglePlayPause()
    fun next() = playbackController.next()
    fun previous() = playbackController.previous()
    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)
    fun toggleShuffle() = playbackController.toggleShuffle()
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
    fun setVolumeFraction(fraction: Float) = playbackController.setVolumeFraction(fraction)

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch { repository.toggleFavorite(songId) }
    }

    fun createPlaylist(name: String, description: String = "", initialSongIds: List<Long> = emptyList()) {
        viewModelScope.launch { repository.createPlaylist(name, description, initialSongIds) }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch { repository.renamePlaylist(playlistId, newName) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        viewModelScope.launch { repository.addSongsToPlaylist(playlistId, songIds) }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { repository.removeSongFromPlaylist(playlistId, songId) }
    }

    fun reorderPlaylistSongs(playlistId: Long, orderedSongIds: List<Long>) {
        viewModelScope.launch { repository.reorderPlaylistSongs(playlistId, orderedSongIds) }
    }

    fun setEqEnabled(enabled: Boolean) = playbackController.setEqEnabled(enabled)
    fun applyEqPreset(preset: EqualizerPreset) = playbackController.applyEqPreset(preset)
    fun setEqBandLevel(bandIndex: Int, levelMillibels: Int) = playbackController.setEqBandLevel(bandIndex, levelMillibels)
    fun setBassBoost(strength: Int) = playbackController.setBassBoost(strength)
    fun setVirtualizer(strength: Int) = playbackController.setVirtualizer(strength)

    fun setThemeAccent(accent: AppThemeAccent) {
        viewModelScope.launch { repository.preferences.setThemeAccent(accent) }
    }

    fun setDynamicAlbumBackground(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setDynamicAlbumBackground(enabled) }
    }

    fun setGaplessPlayback(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setGaplessPlayback(enabled) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        viewModelScope.launch { repository.preferences.setCrossfadeSeconds(seconds) }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        viewModelScope.launch {
            val endMs = when {
                minutes == 0 -> 0L
                minutes < 0 -> {
                    val state = playbackState.value
                    val remaining = (state.durationMs - state.positionMs).coerceAtLeast(2000L)
                    System.currentTimeMillis() + remaining
                }
                else -> System.currentTimeMillis() + minutes * 60_000L
            }
            repository.preferences.setSleepTimerEndEpochMs(endMs)
        }
    }

    fun toggleExcludedFolder(folderPath: String) {
        viewModelScope.launch { repository.toggleExcludedFolder(folderPath) }
    }
}
