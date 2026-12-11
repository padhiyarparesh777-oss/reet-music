package com.reetmusic.player

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reetmusic.player.data.model.PlaylistInfo
import com.reetmusic.player.data.model.Song
import com.reetmusic.player.ui.components.AmbientGlassBackground
import com.reetmusic.player.ui.components.FloatingMiniPlayer
import com.reetmusic.player.ui.components.SongOptionsBottomSheet
import com.reetmusic.player.ui.screens.EqualizerScreen
import com.reetmusic.player.ui.screens.HomeScreen
import com.reetmusic.player.ui.screens.LibraryScreen
import com.reetmusic.player.ui.screens.LibraryTab
import com.reetmusic.player.ui.screens.NowPlayingScreen
import com.reetmusic.player.ui.screens.PlaylistDetailScreen
import com.reetmusic.player.ui.screens.PlaylistsScreen
import com.reetmusic.player.ui.screens.SettingsScreen
import com.reetmusic.player.ui.theme.LocalReetGlassPalette
import com.reetmusic.player.ui.theme.ReetColors
import com.reetmusic.player.ui.theme.ReetMusicTheme
import com.reetmusic.player.ui.viewmodel.ReetViewModel

private enum class MainDestination(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    LIBRARY("Library", Icons.Rounded.LibraryMusic),
    PLAYLISTS("Playlists", Icons.AutoMirrored.Rounded.PlaylistPlay),
    EQUALIZER("Equalizer", Icons.Rounded.Equalizer),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReetMusicRoot()
        }
    }
}

@Composable
private fun ReetMusicRoot(viewModel: ReetViewModel = viewModel()) {
    val context = LocalContext.current
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val dynamicArtColor by viewModel.dynamicArtColor.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val visualizerLevels by viewModel.visualizerLevels.collectAsStateWithLifecycle()
    val equalizerState by viewModel.equalizerState.collectAsStateWithLifecycle()
    val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
    val filteredSongs by viewModel.filteredSongs.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val discoveredFolders by viewModel.discoveredFolders.collectAsStateWithLifecycle()
    val excludedFolders by viewModel.excludedFolders.collectAsStateWithLifecycle()
    val userPlaylists by viewModel.playlists.collectAsStateWithLifecycle()
    val featuredPlaylists by viewModel.featuredPlaylists.collectAsStateWithLifecycle()
    val favoriteSongIds by viewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val favoriteSongs by viewModel.favoriteSongs.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAdded.collectAsStateWithLifecycle()
    val mostPlayed by viewModel.mostPlayed.collectAsStateWithLifecycle()
    val continueListeningSong by viewModel.continueListeningSong.collectAsStateWithLifecycle()
    val qualityStats by viewModel.qualityStats.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val hasStoragePermission by viewModel.hasStoragePermission.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sleepTimerRemainingMs by viewModel.sleepTimerRemainingMs.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainDestination.HOME) }
    var libraryInitialTab by rememberSaveable { mutableStateOf(LibraryTab.ALL_SONGS) }
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var selectedPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var activeSongOptions by remember { mutableStateOf<Song?>(null) }

    val requiredAudioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionsToRequest = remember {
        buildList {
            add(requiredAudioPermission)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val audioGranted = result[requiredAudioPermission] == true ||
            ContextCompat.checkSelfPermission(context, requiredAudioPermission) == PackageManager.PERMISSION_GRANTED
        viewModel.onStoragePermissionChanged(audioGranted)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, requiredAudioPermission) == PackageManager.PERMISSION_GRANTED
        viewModel.onStoragePermissionChanged(granted)
        if (!granted) {
            permissionLauncher.launch(permissionsToRequest)
        }
    }

    val openPlaylist: (PlaylistInfo) -> Unit = { playlist ->
        selectedPlaylistId = playlist.id
    }

    val selectedPlaylist: PlaylistInfo? = remember(selectedPlaylistId, userPlaylists, featuredPlaylists, favoriteSongs) {
        val id = selectedPlaylistId ?: return@remember null
        userPlaylists.firstOrNull { it.id == id }
            ?: featuredPlaylists.firstOrNull { it.id == id }
            ?: if (id == -101L) {
                PlaylistInfo(
                    id = -101L,
                    name = "Favourite Songs",
                    description = "Tracks you hearted across your library",
                    createdAt = 0L,
                    songs = favoriteSongs,
                    isSmartFeatured = true
                )
            } else null
    }

    BackHandler(enabled = showNowPlaying || selectedPlaylist != null || currentTab != MainDestination.HOME) {
        when {
            showNowPlaying -> showNowPlaying = false
            selectedPlaylist != null -> selectedPlaylistId = null
            else -> currentTab = MainDestination.HOME
        }
    }

    ReetMusicTheme(
        themeAccent = preferences.themeAccent,
        dynamicArtTint = if (preferences.dynamicAlbumBackground) dynamicArtColor else null
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientGlassBackground(
                currentSong = playbackState.currentSong,
                dynamicBackgroundEnabled = preferences.dynamicAlbumBackground
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    if (selectedPlaylist != null) {
                        PlaylistDetailScreen(
                            playlist = selectedPlaylist,
                            allLibrarySongs = allSongs,
                            favoriteSongIds = favoriteSongIds,
                            currentSongId = playbackState.currentSong?.id,
                            onBack = { selectedPlaylistId = null },
                            onPlaySongs = { list, idx, shuffle -> viewModel.playSongs(list, idx, shuffle) },
                            onRenamePlaylist = viewModel::renamePlaylist,
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onAddSongs = viewModel::addSongsToPlaylist,
                            onRemoveSong = viewModel::removeSongFromPlaylist,
                            onReorderSongs = viewModel::reorderPlaylistSongs,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onSongMoreClick = { activeSongOptions = it }
                        )
                    } else {
                        when (currentTab) {
                            MainDestination.HOME -> {
                                HomeScreen(
                                    allSongs = allSongs,
                                    continueListeningSong = continueListeningSong,
                                    playbackState = playbackState,
                                    recentlyPlayed = recentlyPlayed,
                                    recentlyAdded = recentlyAdded,
                                    favoriteSongs = favoriteSongs,
                                    mostPlayed = mostPlayed,
                                    featuredPlaylists = featuredPlaylists,
                                    isScanning = isScanning,
                                    hasPermission = hasStoragePermission,
                                    onRequestPermission = { permissionLauncher.launch(permissionsToRequest) },
                                    onRescan = viewModel::rescanLibrary,
                                    onOpenSearch = {
                                        libraryInitialTab = LibraryTab.ALL_SONGS
                                        currentTab = MainDestination.LIBRARY
                                    },
                                    onOpenEqualizer = { currentTab = MainDestination.EQUALIZER },
                                    onOpenSettings = { currentTab = MainDestination.SETTINGS },
                                    onOpenNowPlaying = { showNowPlaying = true },
                                    onPlaySongList = { list, idx, shuffle -> viewModel.playSongs(list, idx, shuffle) },
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onOpenPlaylist = openPlaylist,
                                    onOpenFavoritesLibrary = { currentTab = MainDestination.PLAYLISTS }
                                )
                            }

                            MainDestination.LIBRARY -> {
                                LibraryScreen(
                                    songs = filteredSongs,
                                    albums = albums,
                                    artists = artists,
                                    folders = folders,
                                    userPlaylists = userPlaylists,
                                    featuredPlaylists = featuredPlaylists,
                                    favoriteSongIds = favoriteSongIds,
                                    currentSongId = playbackState.currentSong?.id,
                                    searchQuery = searchQuery,
                                    sortOption = preferences.sortOption,
                                    isScanning = isScanning,
                                    hasPermission = hasStoragePermission,
                                    initialTab = libraryInitialTab,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onSortOptionSelected = viewModel::setSortOption,
                                    onRequestPermission = { permissionLauncher.launch(permissionsToRequest) },
                                    onRescan = viewModel::rescanLibrary,
                                    onPlaySongs = { list, idx, shuffle -> viewModel.playSongs(list, idx, shuffle) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onSongMoreClick = { activeSongOptions = it },
                                    onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                                    onOpenPlaylistDetail = openPlaylist
                                )
                            }

                            MainDestination.PLAYLISTS -> {
                                PlaylistsScreen(
                                    userPlaylists = userPlaylists,
                                    featuredPlaylists = featuredPlaylists,
                                    favoriteSongs = favoriteSongs,
                                    onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                                    onOpenPlaylist = openPlaylist,
                                    onPlayFavorites = {
                                        if (favoriteSongs.isNotEmpty()) {
                                            viewModel.playSongs(favoriteSongs, 0, false)
                                        }
                                    }
                                )
                            }

                            MainDestination.EQUALIZER -> {
                                EqualizerScreen(
                                    state = equalizerState,
                                    onBack = { currentTab = MainDestination.HOME },
                                    onToggleEnabled = viewModel::setEqEnabled,
                                    onSelectPreset = viewModel::applyEqPreset,
                                    onBandLevelChange = viewModel::setEqBandLevel,
                                    onBassBoostChange = viewModel::setBassBoost,
                                    onVirtualizerChange = viewModel::setVirtualizer
                                )
                            }

                            MainDestination.SETTINGS -> {
                                SettingsScreen(
                                    preferences = preferences,
                                    qualityStats = qualityStats,
                                    playbackState = playbackState,
                                    discoveredFolders = discoveredFolders,
                                    excludedFolders = excludedFolders,
                                    isScanning = isScanning,
                                    sleepTimerRemainingMs = sleepTimerRemainingMs,
                                    onBack = { currentTab = MainDestination.HOME },
                                    onSelectThemeAccent = viewModel::setThemeAccent,
                                    onToggleDynamicBackground = viewModel::setDynamicAlbumBackground,
                                    onToggleGapless = viewModel::setGaplessPlayback,
                                    onCrossfadeChange = viewModel::setCrossfadeSeconds,
                                    onRescanLibrary = viewModel::rescanLibrary,
                                    onToggleExcludedFolder = viewModel::toggleExcludedFolder,
                                    onSelectSleepTimer = viewModel::setSleepTimerMinutes
                                )
                            }
                        }
                    }

                    // Bottom Mini-Player + Glass Navigation Bar
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (playbackState.currentSong != null) {
                            FloatingMiniPlayer(
                                playbackState = playbackState,
                                onExpand = { showNowPlaying = true },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onNext = viewModel::next
                            )
                        }

                        GlassBottomNavigationBar(
                            currentTab = currentTab,
                            onSelectTab = { dest ->
                                selectedPlaylistId = null
                                currentTab = dest
                            }
                        )
                    }
                }
            }

            // Full-Screen Immersive Now Playing Overlay
            AnimatedVisibility(
                visible = showNowPlaying,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                val activeSongId = playbackState.currentSong?.id
                NowPlayingScreen(
                    playbackState = playbackState,
                    visualizerLevels = visualizerLevels,
                    isFavorite = activeSongId != null && activeSongId in favoriteSongIds,
                    dynamicBackgroundEnabled = preferences.dynamicAlbumBackground,
                    sleepTimerRemainingMs = sleepTimerRemainingMs,
                    onCollapse = { showNowPlaying = false },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onNext = viewModel::next,
                    onPrevious = viewModel::previous,
                    onSeekTo = viewModel::seekTo,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onToggleFavorite = { activeSongId?.let(viewModel::toggleFavorite) },
                    onVolumeChange = viewModel::setVolumeFraction,
                    onSkipToQueueIndex = viewModel::skipToQueueIndex,
                    onRemoveFromQueue = viewModel::removeFromQueue,
                    onSelectSleepTimer = viewModel::setSleepTimerMinutes,
                    onOpenEqualizer = {
                        showNowPlaying = false
                        selectedPlaylistId = null
                        currentTab = MainDestination.EQUALIZER
                    }
                )
            }

            // Song Options Bottom Sheet
            val optionsSong = activeSongOptions
            if (optionsSong != null) {
                SongOptionsBottomSheet(
                    song = optionsSong,
                    isFavorite = optionsSong.id in favoriteSongIds,
                    playlists = userPlaylists,
                    onDismiss = { activeSongOptions = null },
                    onPlayNow = { viewModel.playSongFromList(optionsSong, allSongs) },
                    onPlayNext = { viewModel.playNextInQueue(optionsSong) },
                    onAddToQueue = { viewModel.addToQueue(optionsSong) },
                    onToggleFavorite = { viewModel.toggleFavorite(optionsSong.id) },
                    onAddToPlaylist = { plId -> viewModel.addSongsToPlaylist(plId, listOf(optionsSong.id)) },
                    onCreatePlaylistWithSong = { name ->
                        viewModel.createPlaylist(name, initialSongIds = listOf(optionsSong.id))
                    }
                )
            }
        }
    }
}

@Composable
private fun GlassBottomNavigationBar(
    currentTab: MainDestination,
    onSelectTab: (MainDestination) -> Unit
) {
    val glassPalette = LocalReetGlassPalette.current
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .shadow(16.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xEB0E1E3A),
                        Color(0xF0071124)
                    )
                )
            )
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    )
                ),
                shape = shape
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MainDestination.entries.forEach { dest ->
            val selected = dest == currentTab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (selected) glassPalette.accent.copy(alpha = 0.18f) else Color.Transparent
                    )
                    .clickable { onSelectTab(dest) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = dest.icon,
                    contentDescription = dest.label,
                    tint = if (selected) glassPalette.accent else ReetColors.TextMuted,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = dest.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) glassPalette.accent else ReetColors.TextMuted,
                    maxLines = 1
                )
            }
        }
    }
}
