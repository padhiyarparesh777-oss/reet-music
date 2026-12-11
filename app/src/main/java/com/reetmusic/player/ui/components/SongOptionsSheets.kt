package com.reetmusic.player.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reetmusic.player.data.model.PlaylistInfo
import com.reetmusic.player.data.model.Song
import com.reetmusic.player.ui.theme.LocalReetGlassPalette
import com.reetmusic.player.ui.theme.ReetColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongOptionsBottomSheet(
    song: Song,
    isFavorite: Boolean,
    playlists: List<PlaylistInfo>,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onCreatePlaylistWithSong: (String) -> Unit
) {
    val glassPalette = LocalReetGlassPalette.current
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glassPalette.sheetSurface,
        contentColor = glassPalette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SongArtwork(song = song, modifier = Modifier.size(54.dp), cornerRadius = 12.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = glassPalette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${song.artist} • ${song.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glassPalette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = glassPalette.glassBorder)
            Spacer(modifier = Modifier.height(8.dp))

            if (!showPlaylistPicker) {
                SheetActionRow(Icons.Rounded.PlayArrow, "Play Now", glassPalette.accent) {
                    onPlayNow(); onDismiss()
                }
                SheetActionRow(Icons.Rounded.QueuePlayNext, "Play Next", glassPalette.textPrimary) {
                    onPlayNext(); onDismiss()
                }
                SheetActionRow(Icons.AutoMirrored.Rounded.QueueMusic, "Add to Queue", glassPalette.textPrimary) {
                    onAddToQueue(); onDismiss()
                }
                SheetActionRow(
                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = if (isFavorite) "Remove from Favourites" else "Add to Favourites",
                    tint = if (isFavorite) ReetColors.RoseFavorite else glassPalette.textPrimary
                ) {
                    onToggleFavorite(); onDismiss()
                }
                SheetActionRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to Playlist", glassPalette.accent) {
                    showPlaylistPicker = true
                }
                SheetActionRow(Icons.Rounded.Info, "Audio & File Info", glassPalette.textSecondary) {
                    showInfoDialog = true
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select Playlist",
                        style = MaterialTheme.typography.titleMedium,
                        color = glassPalette.textPrimary
                    )
                    TextButton(onClick = { showCreatePlaylistDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = glassPalette.accent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New", color = glassPalette.accent)
                    }
                }
                if (playlists.isEmpty()) {
                    Text(
                        text = "No playlists yet. Create one to add this track.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glassPalette.textMuted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(playlists, key = { it.id }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddToPlaylist(pl.id)
                                        onDismiss()
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = glassPalette.textPrimary
                                )
                                Text(
                                    text = "${pl.songCount} songs",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glassPalette.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            title = "New Playlist",
            initialName = "",
            confirmLabel = "Create & Add",
            onDismiss = { showCreatePlaylistDialog = false },
            onConfirm = { name ->
                onCreatePlaylistWithSong(name)
                showCreatePlaylistDialog = false
                onDismiss()
            }
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = glassPalette.sheetSurface,
            title = { Text("Track Information", color = glassPalette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoLine("Title", song.title)
                    InfoLine("Artist", song.artist)
                    InfoLine("Album", song.album)
                    InfoLine("Format", song.qualityBadge)
                    InfoLine("Duration", formatDuration(song.durationMs))
                    InfoLine("Size", String.format("%.2f MB", song.sizeBytes / (1024f * 1024f)))
                    InfoLine("Folder", song.folderPath)
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("Close", color = glassPalette.accent)
                }
            }
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    val palette = LocalReetGlassPalette.current
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    val palette = LocalReetGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
    }
}

@Composable
fun CreatePlaylistDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val glassPalette = LocalReetGlassPalette.current
    var name by remember { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glassPalette.sheetSurface,
        title = { Text(title, color = glassPalette.textPrimary) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Playlist name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = glassPalette.accent,
                    unfocusedBorderColor = glassPalette.glassBorder,
                    focusedTextColor = glassPalette.textPrimary,
                    unfocusedTextColor = glassPalette.textPrimary,
                    focusedLabelColor = glassPalette.accent,
                    unfocusedLabelColor = glassPalette.textSecondary
                )
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                enabled = name.isNotBlank()
            ) {
                Text(confirmLabel, color = glassPalette.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = glassPalette.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerBottomSheet(
    remainingMs: Long,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val glassPalette = LocalReetGlassPalette.current
    val options = listOf(
        10 to "10 Minutes",
        15 to "15 Minutes",
        30 to "30 Minutes",
        45 to "45 Minutes",
        60 to "60 Minutes",
        -1 to "End of Current Track"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glassPalette.sheetSurface,
        contentColor = glassPalette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = glassPalette.accent)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Sleep Timer", style = MaterialTheme.typography.titleLarge, color = glassPalette.textPrimary)
                }
                if (remainingMs > 0L) {
                    Surface(
                        color = glassPalette.accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = formatDuration(remainingMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = glassPalette.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            options.forEach { (minutes, label) ->
                LiquidGlassSurface(
                    onClick = {
                        onSelectMinutes(minutes)
                        onDismiss()
                    },
                    cornerRadius = 16.dp,
                    elevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = glassPalette.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            }

            if (remainingMs > 0L) {
                Surface(
                    onClick = {
                        onSelectMinutes(0)
                        onDismiss()
                    },
                    color = ReetColors.RoseFavorite.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ReetColors.RoseFavorite.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = ReetColors.RoseFavorite)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Turn Off Sleep Timer", color = ReetColors.RoseFavorite)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    queue: List<Song>,
    currentIndex: Int,
    onSkipTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val glassPalette = LocalReetGlassPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glassPalette.sheetSurface,
        contentColor = glassPalette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Up Next (${queue.size})",
                style = MaterialTheme.typography.titleLarge,
                color = glassPalette.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (queue.isEmpty()) {
                Text(
                    text = "Your playback queue is empty.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glassPalette.textMuted,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(queue.size) { index ->
                        val song = queue[index]
                        val isCurrent = index == currentIndex
                        GlassCard(
                            shape = RoundedCornerShape(16.dp),
                            highlighted = isCurrent,
                            onClick = { onSkipTo(index) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SongArtwork(song = song, modifier = Modifier.size(44.dp), cornerRadius = 10.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isCurrent) glassPalette.accent else glassPalette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = song.artist,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glassPalette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onRemove(index) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove from queue",
                                        tint = glassPalette.textMuted,
                                        modifier = Modifier.size(18.dp)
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
