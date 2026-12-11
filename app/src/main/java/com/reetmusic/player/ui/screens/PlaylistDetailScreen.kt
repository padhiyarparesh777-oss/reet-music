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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reetmusic.player.data.model.PlaylistInfo
import com.reetmusic.player.data.model.Song
import com.reetmusic.player.ui.components.CreatePlaylistDialog
import com.reetmusic.player.ui.components.GlassCard
import com.reetmusic.player.ui.components.GlassIconButton
import com.reetmusic.player.ui.components.SongArtwork
import com.reetmusic.player.ui.components.SongListRow
import com.reetmusic.player.ui.components.formatDuration
import com.reetmusic.player.ui.theme.LocalReetGlassPalette
import com.reetmusic.player.ui.theme.ReetColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistInfo,
    allLibrarySongs: List<Song>,
    favoriteSongIds: Set<Long>,
    currentSongId: Long?,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int, Boolean) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddSongs: (Long, List<Long>) -> Unit,
    onRemoveSong: (Long, Long) -> Unit,
    onReorderSongs: (Long, List<Long>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val glassPalette = LocalReetGlassPalette.current
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddSongsSheet by remember { mutableStateOf(false) }
    var reorderMode by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = glassPalette.textPrimary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = if (playlist.isSmartFeatured) "Featured Mix" else "Playlist",
                style = MaterialTheme.typography.titleLarge,
                color = glassPalette.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (!playlist.isSmartFeatured) {
                GlassIconButton(onClick = { showAddSongsSheet = true }, highlighted = true) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add songs", tint = glassPalette.accent)
                }
                Spacer(modifier = Modifier.width(8.dp))
                GlassIconButton(onClick = { showRenameDialog = true }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Rename playlist", tint = glassPalette.textPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                GlassIconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = ReetColors.RoseFavorite)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Playlist Hero Card
            item {
                GlassCard(highlighted = true, shape = RoundedCornerShape(24.dp)) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SongArtwork(
                                song = playlist.songs.firstOrNull(),
                                modifier = Modifier.size(84.dp),
                                cornerRadius = 18.dp
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = glassPalette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (playlist.description.isNotBlank()) {
                                    Text(
                                        text = playlist.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glassPalette.textSecondary,
                                        maxLines = 2
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${playlist.songCount} songs • ${formatDuration(playlist.totalDurationMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glassPalette.accent
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = { if (playlist.songs.isNotEmpty()) onPlaySongs(playlist.songs, 0, false) },
                                enabled = playlist.songs.isNotEmpty(),
                                shape = RoundedCornerShape(16.dp),
                                color = glassPalette.accent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ReetColors.DeepNavy)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Play All", color = ReetColors.DeepNavy, fontWeight = FontWeight.Bold)
                                }
                            }

                            Surface(
                                onClick = { if (playlist.songs.isNotEmpty()) onPlaySongs(playlist.songs, 0, true) },
                                enabled = playlist.songs.isNotEmpty(),
                                shape = RoundedCornerShape(16.dp),
                                color = ReetColors.GlassSurfaceElevated,
                                border = BorderStroke(1.dp, ReetColors.GlassBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = glassPalette.accent)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Shuffle", color = ReetColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (!playlist.isSmartFeatured && playlist.songs.size > 1) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                onClick = { reorderMode = !reorderMode },
                                shape = RoundedCornerShape(14.dp),
                                color = if (reorderMode) glassPalette.accent.copy(alpha = 0.2f) else ReetColors.GlassSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (reorderMode) glassPalette.accent else ReetColors.GlassBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (reorderMode) "Done Reordering" else "Reorder Songs",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (reorderMode) glassPalette.accent else ReetColors.TextSecondary,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            if (playlist.songs.isEmpty()) {
                item {
                    GlassCard(shape = RoundedCornerShape(20.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No songs in this playlist yet", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap + above to add offline tracks from your library.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ReetColors.TextSecondary
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(playlist.songs, key = { _, s -> "pl_${playlist.id}_${s.id}" }) { index, song ->
                    SongListRow(
                        song = song,
                        isPlayingNow = song.id == currentSongId,
                        isFavorite = song.id in favoriteSongIds,
                        onClick = { onPlaySongs(playlist.songs, index, false) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onMoreClick = { onSongMoreClick(song) },
                        trailingContent = if (!playlist.isSmartFeatured && reorderMode) {
                            {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        enabled = index > 0,
                                        onClick = {
                                            val mutable = playlist.songs.map { it.id }.toMutableList()
                                            val moved = mutable.removeAt(index)
                                            mutable.add(index - 1, moved)
                                            onReorderSongs(playlist.id, mutable)
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.ArrowUpward,
                                            contentDescription = "Move up",
                                            tint = if (index > 0) glassPalette.accent else ReetColors.TextMuted
                                        )
                                    }
                                    IconButton(
                                        enabled = index < playlist.songs.lastIndex,
                                        onClick = {
                                            val mutable = playlist.songs.map { it.id }.toMutableList()
                                            val moved = mutable.removeAt(index)
                                            mutable.add(index + 1, moved)
                                            onReorderSongs(playlist.id, mutable)
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.ArrowDownward,
                                            contentDescription = "Move down",
                                            tint = if (index < playlist.songs.lastIndex) glassPalette.accent else ReetColors.TextMuted
                                        )
                                    }
                                    IconButton(onClick = { onRemoveSong(playlist.id, song.id) }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Remove from playlist",
                                            tint = ReetColors.RoseFavorite
                                        )
                                    }
                                }
                            }
                        } else if (!playlist.isSmartFeatured) {
                            {
                                IconButton(onClick = { onRemoveSong(playlist.id, song.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove song",
                                        tint = ReetColors.TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else null
                    )
                }
            }
        }
    }

    if (showRenameDialog) {
        CreatePlaylistDialog(
            title = "Rename Playlist",
            initialName = playlist.name,
            confirmLabel = "Save",
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                onRenamePlaylist(playlist.id, newName)
                showRenameDialog = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = glassPalette.sheetSurface,
            title = { Text("Delete Playlist?", color = glassPalette.textPrimary) },
            text = {
                Text(
                    "\"${playlist.name}\" will be removed. Your local audio files will stay untouched.",
                    color = glassPalette.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePlaylist(playlist.id)
                    showDeleteConfirm = false
                    onBack()
                }) {
                    Text("Delete", color = ReetColors.RoseFavorite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = ReetColors.TextSecondary)
                }
            }
        )
    }

    if (showAddSongsSheet) {
        val existingIds = remember(playlist.songs) { playlist.songs.map { it.id }.toSet() }
        val availableSongs = remember(allLibrarySongs, existingIds) {
            allLibrarySongs.filterNot { it.id in existingIds }
        }
        val selectedIds = remember { mutableStateListOf<Long>() }

        ModalBottomSheet(
            onDismissRequest = { showAddSongsSheet = false },
            containerColor = glassPalette.sheetSurface,
            contentColor = glassPalette.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add Songs", style = MaterialTheme.typography.titleLarge)
                    TextButton(
                        enabled = selectedIds.isNotEmpty(),
                        onClick = {
                            onAddSongs(playlist.id, selectedIds.toList())
                            showAddSongsSheet = false
                        }
                    ) {
                        Text("Add (${selectedIds.size})", color = glassPalette.accent)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (availableSongs.isEmpty()) {
                    Text(
                        text = "All scanned library songs are already in this playlist.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ReetColors.TextSecondary,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(360.dp)) {
                        items(availableSongs, key = { it.id }) { song ->
                            val checked = song.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedIds.remove(song.id) else selectedIds.add(song.id)
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it) selectedIds.add(song.id) else selectedIds.remove(song.id)
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = glassPalette.accent)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                SongArtwork(song = song, modifier = Modifier.size(42.dp), cornerRadius = 10.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = glassPalette.textPrimary)
                                    Text(song.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 1, color = glassPalette.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
