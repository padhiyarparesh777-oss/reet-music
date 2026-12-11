package com.reetmusic.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reetmusic.player.data.model.Album
import com.reetmusic.player.data.model.Artist
import com.reetmusic.player.data.model.MusicFolder
import com.reetmusic.player.data.model.PlaylistInfo
import com.reetmusic.player.data.model.Song
import com.reetmusic.player.data.model.SortOption
import com.reetmusic.player.ui.components.CreatePlaylistDialog
import com.reetmusic.player.ui.components.EmptyLibraryCard
import com.reetmusic.player.ui.components.GlassCard
import com.reetmusic.player.ui.components.GlassIconButton
import com.reetmusic.player.ui.components.SongArtwork
import com.reetmusic.player.ui.components.SongListRow
import com.reetmusic.player.ui.components.formatDuration
import com.reetmusic.player.ui.theme.LocalReetGlassPalette
import com.reetmusic.player.ui.theme.ReetColors

enum class LibraryTab(val title: String) {
    ALL_SONGS("All Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    PLAYLISTS("Playlists")
}

private sealed interface LibraryDrilldown {
    data class AlbumDetail(val album: Album) : LibraryDrilldown
    data class ArtistDetail(val artist: Artist) : LibraryDrilldown
    data class FolderDetail(val folder: MusicFolder) : LibraryDrilldown
}

@Composable
fun LibraryScreen(
    songs: List<Song>,
    albums: List<Album>,
    artists: List<Artist>,
    folders: List<MusicFolder>,
    userPlaylists: List<PlaylistInfo>,
    featuredPlaylists: List<PlaylistInfo>,
    favoriteSongIds: Set<Long>,
    currentSongId: Long?,
    searchQuery: String,
    sortOption: SortOption,
    isScanning: Boolean,
    hasPermission: Boolean,
    initialTab: LibraryTab = LibraryTab.ALL_SONGS,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionSelected: (SortOption) -> Unit,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onPlaySongs: (List<Song>, Int, Boolean) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onOpenPlaylistDetail: (PlaylistInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val glassPalette = LocalReetGlassPalette.current
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var drilldown by remember { mutableStateOf<LibraryDrilldown?>(null) }

    val activeDrilldown = drilldown
    if (activeDrilldown != null) {
        val (title, subtitle, detailSongs) = when (activeDrilldown) {
            is LibraryDrilldown.AlbumDetail -> Triple(
                activeDrilldown.album.name,
                "${activeDrilldown.album.artist} • ${activeDrilldown.album.songCount} tracks",
                activeDrilldown.album.songs
            )
            is LibraryDrilldown.ArtistDetail -> Triple(
                activeDrilldown.artist.name,
                "${activeDrilldown.artist.albumCount} albums • ${activeDrilldown.artist.songCount} tracks",
                activeDrilldown.artist.songs
            )
            is LibraryDrilldown.FolderDetail -> Triple(
                activeDrilldown.folder.name,
                activeDrilldown.folder.path,
                activeDrilldown.folder.songs
            )
        }

        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(onClick = { drilldown = null }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = glassPalette.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = glassPalette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glassPalette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassIconButton(onClick = { onPlaySongs(detailSongs, 0, false) }, highlighted = true) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play all", tint = glassPalette.accent)
                }
                Spacer(modifier = Modifier.width(8.dp))
                GlassIconButton(onClick = { onPlaySongs(detailSongs, 0, true) }) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = glassPalette.textPrimary)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 160.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(detailSongs, key = { _, s -> "detail_${s.id}" }) { index, song ->
                    SongListRow(
                        song = song,
                        isPlayingNow = song.id == currentSongId,
                        isFavorite = song.id in favoriteSongIds,
                        onClick = { onPlaySongs(detailSongs, index, false) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onMoreClick = { onSongMoreClick(song) }
                    )
                }
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header + Search + Sort
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Music Library",
                    style = MaterialTheme.typography.headlineMedium,
                    color = glassPalette.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        GlassIconButton(onClick = { sortMenuExpanded = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort songs",
                                tint = glassPalette.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                            containerColor = glassPalette.sheetSurface
                        ) {
                            SortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            color = if (option == sortOption) glassPalette.accent else glassPalette.textPrimary
                                        )
                                    },
                                    onClick = {
                                        onSortOptionSelected(option)
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    GlassIconButton(onClick = onRescan) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Scan music",
                            tint = glassPalette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Frosted Glass Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "Search songs, artists, albums, folders...",
                        color = glassPalette.textMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = glassPalette.accent
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = glassPalette.textSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = if (glassPalette.isLight) 0.55f else 0.08f),
                    unfocusedContainerColor = Color.White.copy(alpha = if (glassPalette.isLight) 0.42f else 0.06f),
                    focusedBorderColor = glassPalette.accent.copy(alpha = 0.7f),
                    unfocusedBorderColor = glassPalette.glassBorder,
                    focusedTextColor = glassPalette.textPrimary,
                    unfocusedTextColor = glassPalette.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 5 Tabs Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LibraryTab.entries) { tab ->
                val selected = tab == selectedTab
                Surface(
                    onClick = { selectedTab = tab },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) glassPalette.accent.copy(alpha = 0.22f) else Color.White.copy(alpha = if (glassPalette.isLight) 0.45f else 0.06f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) glassPalette.accent.copy(alpha = 0.65f) else glassPalette.glassBorder
                    )
                ) {
                    Text(
                        text = tab.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) glassPalette.accent else glassPalette.textSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (songs.isEmpty() && selectedTab != LibraryTab.PLAYLISTS && searchQuery.isBlank()) {
            Box(modifier = Modifier.padding(top = 16.dp)) {
                EmptyLibraryCard(
                    isScanning = isScanning,
                    hasPermission = hasPermission,
                    onRequestPermission = onRequestPermission,
                    onRescan = onRescan
                )
            }
        } else {
            when (selectedTab) {
                LibraryTab.ALL_SONGS -> {
                    if (songs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No matching tracks for \"$searchQuery\"",
                                style = MaterialTheme.typography.bodyLarge,
                                color = glassPalette.textSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 160.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(songs, key = { _, s -> "lib_${s.id}" }) { index, song ->
                                SongListRow(
                                    song = song,
                                    isPlayingNow = song.id == currentSongId,
                                    isFavorite = song.id in favoriteSongIds,
                                    onClick = { onPlaySongs(songs, index, false) },
                                    onToggleFavorite = { onToggleFavorite(song.id) },
                                    onMoreClick = { onSongMoreClick(song) }
                                )
                            }
                        }
                    }
                }

                LibraryTab.ALBUMS -> {
                    val filteredAlbums = remember(albums, searchQuery) {
                        val q = searchQuery.trim().lowercase()
                        if (q.isEmpty()) albums else albums.filter {
                            it.name.lowercase().contains(q) || it.artist.lowercase().contains(q)
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 160.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredAlbums, key = { "${it.id}_${it.name}" }) { album ->
                            GlassCard(
                                shape = RoundedCornerShape(20.dp),
                                onClick = { drilldown = LibraryDrilldown.AlbumDetail(album) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    SongArtwork(
                                        song = album.songs.firstOrNull(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(132.dp),
                                        cornerRadius = 14.dp
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = album.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = glassPalette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${album.artist} • ${album.songCount} songs",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glassPalette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                LibraryTab.ARTISTS -> {
                    val filteredArtists = remember(artists, searchQuery) {
                        val q = searchQuery.trim().lowercase()
                        if (q.isEmpty()) artists else artists.filter { it.name.lowercase().contains(q) }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 160.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredArtists, key = { it.name }) { artist ->
                            GlassCard(
                                shape = RoundedCornerShape(18.dp),
                                onClick = { drilldown = LibraryDrilldown.ArtistDetail(artist) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = glassPalette.accent.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, glassPalette.accent.copy(alpha = 0.4f)),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = glassPalette.accent
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = artist.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = glassPalette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${artist.albumCount} albums • ${artist.songCount} tracks",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = glassPalette.textSecondary
                                        )
                                    }
                                    IconButton(onClick = { onPlaySongs(artist.songs, 0, false) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Play artist",
                                            tint = glassPalette.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.FOLDERS -> {
                    val filteredFolders = remember(folders, searchQuery) {
                        val q = searchQuery.trim().lowercase()
                        if (q.isEmpty()) folders else folders.filter {
                            it.name.lowercase().contains(q) || it.path.lowercase().contains(q)
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 160.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredFolders, key = { it.path }) { folder ->
                            GlassCard(
                                shape = RoundedCornerShape(18.dp),
                                onClick = { drilldown = LibraryDrilldown.FolderDetail(folder) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = glassPalette.accent.copy(alpha = 0.16f),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = glassPalette.accent
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = glassPalette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${folder.songCount} songs • ${folder.path}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = glassPalette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onPlaySongs(folder.songs, 0, false) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Play folder",
                                            tint = glassPalette.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.PLAYLISTS -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 160.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            GlassCard(
                                shape = RoundedCornerShape(18.dp),
                                highlighted = true,
                                onClick = { showCreatePlaylistDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = glassPalette.accent)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Create Custom Playlist", style = MaterialTheme.typography.titleMedium, color = glassPalette.textPrimary)
                                        Text("Organize your favorite offline tracks", style = MaterialTheme.typography.bodyMedium, color = glassPalette.textSecondary)
                                    }
                                }
                            }
                        }

                        if (userPlaylists.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Your Playlists",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ReetColors.TextSecondary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(userPlaylists, key = { "u_${it.id}" }) { playlist ->
                                PlaylistRowCard(playlist = playlist, onClick = { onOpenPlaylistDetail(playlist) })
                            }
                        }

                        if (featuredPlaylists.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Smart Mixes",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ReetColors.TextSecondary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(featuredPlaylists, key = { "f_${it.id}" }) { playlist ->
                                PlaylistRowCard(playlist = playlist, onClick = { onOpenPlaylistDetail(playlist) })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            title = "Create Playlist",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { showCreatePlaylistDialog = false },
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreatePlaylistDialog = false
            }
        )
    }
}

@Composable
fun PlaylistRowCard(
    playlist: PlaylistInfo,
    onClick: () -> Unit
) {
    val glassPalette = LocalReetGlassPalette.current
    GlassCard(
        shape = RoundedCornerShape(18.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SongArtwork(
                song = playlist.songs.firstOrNull(),
                modifier = Modifier.size(56.dp),
                cornerRadius = 14.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = glassPalette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${playlist.songCount} songs • ${formatDuration(playlist.totalDurationMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glassPalette.textSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                contentDescription = "Open playlist",
                tint = glassPalette.accent
            )
        }
    }
}
