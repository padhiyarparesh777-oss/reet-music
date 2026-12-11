package com.reetmusic.player.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reetmusic.player.data.model.PlaylistInfo
import com.reetmusic.player.data.model.Song
import com.reetmusic.player.ui.components.CreatePlaylistDialog
import com.reetmusic.player.ui.components.GlassCard
import com.reetmusic.player.ui.components.GlassIconButton
import com.reetmusic.player.ui.theme.LocalReetGlassPalette
import com.reetmusic.player.ui.theme.ReetColors

@Composable
fun PlaylistsScreen(
    userPlaylists: List<PlaylistInfo>,
    featuredPlaylists: List<PlaylistInfo>,
    favoriteSongs: List<Song>,
    onCreatePlaylist: (String) -> Unit,
    onOpenPlaylist: (PlaylistInfo) -> Unit,
    onPlayFavorites: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassPalette = LocalReetGlassPalette.current
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Playlists", style = MaterialTheme.typography.headlineMedium, color = glassPalette.textPrimary)
                Text("Custom mixes & smart offline collections", style = MaterialTheme.typography.bodyMedium, color = glassPalette.textSecondary)
            }
            GlassIconButton(onClick = { showCreateDialog = true }, highlighted = true) {
                Icon(Icons.Rounded.Add, contentDescription = "Create playlist", tint = glassPalette.accent)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Favourites quick banner
            item {
                GlassCard(
                    shape = RoundedCornerShape(20.dp),
                    highlighted = true,
                    onClick = {
                        if (favoriteSongs.isNotEmpty()) {
                            onOpenPlaylist(
                                PlaylistInfo(
                                    id = -101L,
                                    name = "Favourite Songs",
                                    description = "Tracks you hearted across your library",
                                    createdAt = 0L,
                                    songs = favoriteSongs,
                                    isSmartFeatured = true
                                )
                            )
                        } else {
                            onPlayFavorites()
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = ReetColors.RoseFavorite)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Favourite Songs", style = MaterialTheme.typography.titleMedium, color = glassPalette.textPrimary)
                            Text("${favoriteSongs.size} tracks saved", style = MaterialTheme.typography.bodyMedium, color = glassPalette.textSecondary)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(2.dp))
                Text("Your Custom Playlists", style = MaterialTheme.typography.titleMedium, color = glassPalette.textSecondary)
            }

            if (userPlaylists.isEmpty()) {
                item {
                    GlassCard(
                        shape = RoundedCornerShape(18.dp),
                        onClick = { showCreateDialog = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = glassPalette.accent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Create Your First Playlist", style = MaterialTheme.typography.titleMedium, color = glassPalette.textPrimary)
                                Text("Tap to name a new playlist and add songs", style = MaterialTheme.typography.bodyMedium, color = glassPalette.textSecondary)
                            }
                        }
                    }
                }
            } else {
                items(userPlaylists, key = { "pl_hub_${it.id}" }) { playlist ->
                    PlaylistRowCard(playlist = playlist, onClick = { onOpenPlaylist(playlist) })
                }
            }

            if (featuredPlaylists.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Featured Offline Mixes", style = MaterialTheme.typography.titleMedium, color = glassPalette.textSecondary)
                }
                items(featuredPlaylists, key = { "pl_feat_${it.id}" }) { playlist ->
                    PlaylistRowCard(playlist = playlist, onClick = { onOpenPlaylist(playlist) })
                }
            }
        }
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            title = "Create Playlist",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreateDialog = false
            }
        )
    }
}
