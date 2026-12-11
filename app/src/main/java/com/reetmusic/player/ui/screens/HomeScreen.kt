package com.reetmusic.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reetmusic.player.data.model.PlaylistInfo
import com.reetmusic.player.data.model.Song
import com.reetmusic.player.playback.PlaybackUiState
import com.reetmusic.player.ui.components.EmptyLibraryCard
import com.reetmusic.player.ui.components.GlassCard
import com.reetmusic.player.ui.components.GlassIconButton
import com.reetmusic.player.ui.components.GlassSectionHeader
import com.reetmusic.player.ui.components.ReetBrandEmblem
import com.reetmusic.player.ui.components.SongArtwork
import com.reetmusic.player.ui.components.formatDuration
import com.reetmusic.player.ui.theme.LocalReetGlassPalette
import com.reetmusic.player.ui.theme.ReetColors

@Composable
fun HomeScreen(
    allSongs: List<Song>,
    continueListeningSong: Song?,
    playbackState: PlaybackUiState,
    recentlyPlayed: List<Song>,
    recentlyAdded: List<Song>,
    favoriteSongs: List<Song>,
    mostPlayed: List<Pair<Song, Int>>,
    featuredPlaylists: List<PlaylistInfo>,
    isScanning: Boolean,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onPlaySongList: (List<Song>, Int, Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenPlaylist: (PlaylistInfo) -> Unit,
    onOpenFavoritesLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassPalette = LocalReetGlassPalette.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Branded Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ReetBrandEmblem(size = 34.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "REET MUSIC",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = ReetColors.TextPrimary
                        )
                        Text(
                            text = "Feel Every Beat. Your Music, Your World.",
                            style = MaterialTheme.typography.labelSmall,
                            color = glassPalette.accent
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassIconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search music",
                            tint = ReetColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    GlassIconButton(onClick = onOpenEqualizer) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = "Equalizer",
                            tint = glassPalette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    GlassIconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = ReetColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Empty / Permission / Scanning State
        if (allSongs.isEmpty()) {
            item {
                EmptyLibraryCard(
                    isScanning = isScanning,
                    hasPermission = hasPermission,
                    onRequestPermission = onRequestPermission,
                    onRescan = onRescan
                )
            }
        } else {
            // Quick Play / Shuffle Banner
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        highlighted = true,
                        onClick = { onPlaySongList(allSongs, 0, false) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = glassPalette.accent
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Play All", style = MaterialTheme.typography.titleMedium, color = ReetColors.TextPrimary)
                                Text("${allSongs.size} offline tracks", style = MaterialTheme.typography.labelSmall, color = ReetColors.TextSecondary)
                            }
                        }
                    }

                    GlassCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        onClick = { onPlaySongList(allSongs, (allSongs.indices).random(), true) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = null,
                                tint = glassPalette.accent
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Shuffle Mix", style = MaterialTheme.typography.titleMedium, color = ReetColors.TextPrimary)
                                Text("Instant vibe", style = MaterialTheme.typography.labelSmall, color = ReetColors.TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Continue Listening Hero Card
        if (continueListeningSong != null) {
            item {
                val isCurrent = playbackState.currentSong?.id == continueListeningSong.id
                val progress = if (isCurrent && playbackState.durationMs > 0) {
                    (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassSectionHeader(
                        title = "Continue Listening",
                        subtitle = if (isCurrent && playbackState.isPlaying) "Playing right now" else "Pick up where you left off"
                    )
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(24.dp),
                        highlighted = true,
                        onClick = {
                            if (isCurrent) {
                                onOpenNowPlaying()
                            } else {
                                val idx = allSongs.indexOfFirst { it.id == continueListeningSong.id }.coerceAtLeast(0)
                                onPlaySongList(allSongs, idx, false)
                            }
                        }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SongArtwork(
                                    song = continueListeningSong,
                                    modifier = Modifier.size(68.dp),
                                    cornerRadius = 16.dp
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = glassPalette.accent.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = continueListeningSong.qualityBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glassPalette.accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = continueListeningSong.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ReetColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${continueListeningSong.artist} • ${continueListeningSong.album}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ReetColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    onClick = {
                                        if (isCurrent) onTogglePlayPause()
                                        else {
                                            val idx = allSongs.indexOfFirst { it.id == continueListeningSong.id }.coerceAtLeast(0)
                                            onPlaySongList(allSongs, idx, false)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = glassPalette.accent,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isCurrent && playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = "Play or Pause",
                                            tint = ReetColors.DeepNavy
                                        )
                                    }
                                }
                            }
                            if (isCurrent && playbackState.durationMs > 0) {
                                Spacer(modifier = Modifier.height(12.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape),
                                    color = glassPalette.accent,
                                    trackColor = Color.White.copy(alpha = 0.12f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Featured Playlists
        if (featuredPlaylists.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassSectionHeader(
                        title = "Featured Playlists",
                        subtitle = "Curated offline mixes from your collection"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(featuredPlaylists, key = { it.id }) { playlist ->
                            GlassCard(
                                modifier = Modifier.width(172.dp),
                                shape = RoundedCornerShape(22.dp),
                                onClick = { onOpenPlaylist(playlist) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Box {
                                        SongArtwork(
                                            song = playlist.songs.firstOrNull(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(124.dp),
                                            cornerRadius = 16.dp
                                        )
                                        Surface(
                                            color = ReetColors.DeepNavy.copy(alpha = 0.72f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = glassPalette.accent,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "${playlist.songCount}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ReetColors.TextPrimary
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ReetColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = playlist.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ReetColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recently Played
        if (recentlyPlayed.isNotEmpty()) {
            item {
                HorizontalSongSection(
                    title = "Recently Played",
                    subtitle = "Your latest listening trail",
                    songs = recentlyPlayed,
                    onPlaySong = { index -> onPlaySongList(recentlyPlayed, index, false) }
                )
            }
        }

        // Favourite Songs
        if (favoriteSongs.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassSectionHeader(
                        title = "Favourite Songs",
                        subtitle = "${favoriteSongs.size} loved tracks",
                        actionText = "Play All",
                        onActionClick = { onPlaySongList(favoriteSongs, 0, false) }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(favoriteSongs, key = { _, s -> "fav_${s.id}" }) { index, song ->
                            HorizontalSongCard(
                                song = song,
                                badgeIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = ReetColors.RoseFavorite,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                onClick = { onPlaySongList(favoriteSongs, index, false) }
                            )
                        }
                    }
                }
            }
        }

        // Recently Added
        if (recentlyAdded.isNotEmpty()) {
            item {
                HorizontalSongSection(
                    title = "Recently Added",
                    subtitle = "Fresh audio files on your device",
                    songs = recentlyAdded,
                    onPlaySong = { index -> onPlaySongList(recentlyAdded, index, false) }
                )
            }
        }

        // Most Played
        if (mostPlayed.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassSectionHeader(
                        title = "Most Played",
                        subtitle = "Top tracks in your offline rotation",
                        actionText = "Play Top",
                        onActionClick = { onPlaySongList(mostPlayed.map { it.first }, 0, false) }
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        mostPlayed.take(6).forEachIndexed { index, (song, count) ->
                            GlassCard(
                                shape = RoundedCornerShape(18.dp),
                                onClick = { onPlaySongList(mostPlayed.map { it.first }, index, false) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = glassPalette.accent,
                                        modifier = Modifier.width(26.dp)
                                    )
                                    SongArtwork(song = song, modifier = Modifier.size(48.dp), cornerRadius = 12.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = song.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = ReetColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = song.artist,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ReetColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        color = glassPalette.accent.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, glassPalette.accent.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = "$count plays",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glassPalette.accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalSongSection(
    title: String,
    subtitle: String,
    songs: List<Song>,
    onPlaySong: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassSectionHeader(
            title = title,
            subtitle = subtitle,
            actionText = "Play All",
            onActionClick = { onPlaySong(0) }
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(songs, key = { _, s -> "${title}_${s.id}" }) { index, song ->
                HorizontalSongCard(
                    song = song,
                    onClick = { onPlaySong(index) }
                )
            }
        }
    }
}

@Composable
private fun HorizontalSongCard(
    song: Song,
    onClick: () -> Unit,
    badgeIcon: (@Composable () -> Unit)? = null
) {
    GlassCard(
        modifier = Modifier.width(142.dp),
        shape = RoundedCornerShape(20.dp),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box {
                SongArtwork(
                    song = song,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(118.dp),
                    cornerRadius = 14.dp
                )
                if (badgeIcon != null) {
                    Surface(
                        color = ReetColors.DeepNavy.copy(alpha = 0.72f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Box(modifier = Modifier.padding(5.dp)) { badgeIcon() }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyLarge,
                color = ReetColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${song.artist} • ${formatDuration(song.durationMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = ReetColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
