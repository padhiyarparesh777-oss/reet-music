package com.reetmusic.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reetmusic.player.BuildConfig
import com.reetmusic.player.data.model.AppPreferences
import com.reetmusic.player.data.model.AppThemeAccent
import com.reetmusic.player.data.model.LibraryQualityStats
import com.reetmusic.player.playback.PlaybackUiState
import com.reetmusic.player.ui.components.ElasticGlassSwitch
import com.reetmusic.player.ui.components.GlassCard
import com.reetmusic.player.ui.components.GlassIconButton
import com.reetmusic.player.ui.components.LiquidGlassSurface
import com.reetmusic.player.ui.components.MagnifyingLiquidSlider
import com.reetmusic.player.ui.components.MetaballLiquidLoader
import com.reetmusic.player.ui.components.ReetBrandEmblem
import com.reetmusic.player.ui.components.SleepTimerBottomSheet
import com.reetmusic.player.ui.components.formatDuration
import com.reetmusic.player.ui.theme.LocalReetGlassPalette
import com.reetmusic.player.ui.theme.ReetColors
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    qualityStats: LibraryQualityStats,
    playbackState: PlaybackUiState,
    discoveredFolders: List<String>,
    excludedFolders: Set<String>,
    isScanning: Boolean,
    sleepTimerRemainingMs: Long,
    onBack: () -> Unit,
    onSelectThemeAccent: (AppThemeAccent) -> Unit,
    onToggleLightTheme: (Boolean) -> Unit,
    onToggleDynamicBackground: (Boolean) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onRescanLibrary: () -> Unit,
    onToggleExcludedFolder: (String) -> Unit,
    onSelectSleepTimer: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val glassPalette = LocalReetGlassPalette.current
    var showFolderExcludeSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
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
            Column {
                Text("Settings", style = MaterialTheme.typography.titleLarge, color = glassPalette.textPrimary)
                Text("Audio engine, library & liquid glass theme", style = MaterialTheme.typography.bodyMedium, color = glassPalette.textSecondary)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 170.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Theme Customization
            item {
                GlassCard(shape = RoundedCornerShape(22.dp), highlighted = true) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = glassPalette.accent)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Liquid Glass Appearance", style = MaterialTheme.typography.titleMedium, color = glassPalette.textPrimary)
                        }

                        SettingSwitchRow(
                            title = "Warm Paper Light Mode",
                            subtitle = "Switch between Dark Obsidian & Warm Paper Glass",
                            checked = preferences.isLightTheme,
                            activeColor = ReetColors.LiquidBlue,
                            onCheckedChange = onToggleLightTheme
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeAccent.entries.forEach { accent ->
                                val selected = preferences.themeAccent == accent
                                Surface(
                                    onClick = { onSelectThemeAccent(accent) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) accent.primaryColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) accent.primaryColor else glassPalette.glassBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(accent.primaryColor)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = accent.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) glassPalette.accent else glassPalette.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        SettingSwitchRow(
                            title = "Dynamic Album Artwork Backdrop",
                            subtitle = "Blend album cover glow into glass surfaces",
                            checked = preferences.dynamicAlbumBackground,
                            activeColor = ReetColors.LiquidGreen,
                            onCheckedChange = onToggleDynamicBackground
                        )
                    }
                }
            }

            // Playback Engine (Gapless, Crossfade, Sleep Timer)
            item {
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = glassPalette.accent)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Playback Engine", style = MaterialTheme.typography.titleMedium, color = glassPalette.textPrimary)
                        }

                        SettingSwitchRow(
                            title = "Gapless Playback",
                            subtitle = "Seamless transitions between consecutive album tracks",
                            checked = preferences.gaplessPlayback,
                            activeColor = ReetColors.LiquidGreen,
                            onCheckedChange = onToggleGapless
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Crossfade Duration", style = MaterialTheme.typography.bodyLarge, color = glassPalette.textPrimary)
                                Text(
                                    text = if (preferences.crossfadeSeconds == 0) "Off" else "${preferences.crossfadeSeconds} sec",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glassPalette.accent
                                )
                            }
                            MagnifyingLiquidSlider(
                                value = preferences.crossfadeSeconds.toFloat(),
                                onValueChange = { onCrossfadeChange(it.roundToInt()) },
                                valueRange = 0f..12f,
                                liquidColor = ReetColors.LiquidBlue,
                                scaleLabels = listOf("0s", "3s", "6s", "9s", "12s")
                            )
                        }

                        LiquidGlassSurface(
                            onClick = { showSleepTimerSheet = true },
                            cornerRadius = 16.dp,
                            elevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = glassPalette.accent)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Sleep Timer", style = MaterialTheme.typography.bodyLarge, color = glassPalette.textPrimary)
                                        Text("Auto-fade and pause playback", style = MaterialTheme.typography.bodyMedium, color = glassPalette.textSecondary)
                                    }
                                }
                                Text(
                                    text = if (sleepTimerRemainingMs > 0L) formatDuration(sleepTimerRemainingMs) else "Off",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glassPalette.accent
                                )
                            }
                        }
                    }
                }
            }

            // Library Scan & Exclude Folders
            item {
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Offline Music Library", style = MaterialTheme.typography.titleMedium, color = glassPalette.textPrimary)

                        LiquidGlassSurface(
                            onClick = onRescanLibrary,
                            cornerRadius = 16.dp,
                            tintColor = glassPalette.accent,
                            tintAlpha = 0.18f,
                            highlighted = true,
                            elevation = 4.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = glassPalette.accent)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Scan Music Library", style = MaterialTheme.typography.bodyLarge, color = glassPalette.textPrimary)
                                            Text("${qualityStats.totalSongs} tracks indexed offline", style = MaterialTheme.typography.bodyMedium, color = glassPalette.textSecondary)
                                        }
                                    }
                                    Text(
                                        text = if (isScanning) "Scanning..." else "Rescan",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glassPalette.accent
                                    )
                                }
                                if (isScanning) {
                                    MetaballLiquidLoader(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(64.dp),
                                        isActive = true
                                    )
                                }
                            }
                        }

                        LiquidGlassSurface(
                            onClick = { showFolderExcludeSheet = true },
                            cornerRadius = 16.dp,
                            elevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.FolderOff, contentDescription = null, tint = glassPalette.textSecondary)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Exclude Folders", style = MaterialTheme.typography.bodyLarge, color = glassPalette.textPrimary)
                                        Text("${excludedFolders.size} folder(s) hidden", style = MaterialTheme.typography.bodyMedium, color = glassPalette.textSecondary)
                                    }
                                }
                                Text("Manage", style = MaterialTheme.typography.labelMedium, color = glassPalette.accent)
                            }
                        }
                    }
                }
            }

            // Audio Quality Information
            item {
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = glassPalette.accent)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Audio Quality Information", style = MaterialTheme.typography.titleMedium, color = glassPalette.textPrimary)
                        }
                        val activeSong = playbackState.currentSong
                        QualityRow(
                            "Active Stream",
                            if (activeSong != null) "${activeSong.formatLabel} • ${playbackState.currentSampleRateHz} Hz • ${playbackState.currentBitrateKbps} kbps"
                            else "Idle — ExoPlayer PCM 16/24-bit Ready"
                        )
                        QualityRow("Lossless Tracks (FLAC/WAV)", "${qualityStats.losslessCount} files")
                        QualityRow("Average Library Bitrate", if (qualityStats.averageBitrateKbps > 0) "${qualityStats.averageBitrateKbps} kbps" else "—")
                        QualityRow("Total Audio Storage", "${qualityStats.totalSizeMb} MB")
                        if (qualityStats.formatCounts.isNotEmpty()) {
                            QualityRow(
                                "Codec Breakdown",
                                qualityStats.formatCounts.entries.joinToString("  •  ") { "${it.key}: ${it.value}" }
                            )
                        }
                    }
                }
            }

            // About Reet Music
            item {
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ReetBrandEmblem(size = 30.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("About Reet Music", style = MaterialTheme.typography.titleMedium, color = glassPalette.textPrimary)
                                Text("Feel Every Beat. Your Music, Your World.", style = MaterialTheme.typography.labelSmall, color = glassPalette.accent)
                            }
                        }
                        Text(
                            text = "100% offline, privacy-first audiophile player powered by Media3 ExoPlayer, Room, and AGSL Liquid Glass UI.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glassPalette.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = glassPalette.textMuted, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("App Version", style = MaterialTheme.typography.bodyMedium, color = glassPalette.textSecondary)
                            }
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelMedium,
                                color = glassPalette.accent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSleepTimerSheet) {
        SleepTimerBottomSheet(
            remainingMs = sleepTimerRemainingMs,
            onSelectMinutes = onSelectSleepTimer,
            onDismiss = { showSleepTimerSheet = false }
        )
    }

    if (showFolderExcludeSheet) {
        val allPaths = remember(discoveredFolders, excludedFolders) {
            (discoveredFolders + excludedFolders).distinct().sorted()
        }
        ModalBottomSheet(
            onDismissRequest = { showFolderExcludeSheet = false },
            containerColor = glassPalette.sheetSurface,
            contentColor = glassPalette.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text("Exclude Folders", style = MaterialTheme.typography.titleLarge, color = glassPalette.textPrimary)
                Text(
                    "Checked folders are hidden from your library.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glassPalette.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (allPaths.isEmpty()) {
                    Text(
                        "No audio folders scanned yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glassPalette.textMuted,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(340.dp)) {
                        items(allPaths, key = { it }) { folderPath ->
                            val isExcluded = folderPath in excludedFolders
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleExcludedFolder(folderPath) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isExcluded,
                                    onCheckedChange = { onToggleExcludedFolder(folderPath) },
                                    colors = CheckboxDefaults.colors(checkedColor = ReetColors.RoseFavorite)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = folderPath,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isExcluded) glassPalette.textMuted else glassPalette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    activeColor: Color = ReetColors.LiquidGreen,
    onCheckedChange: (Boolean) -> Unit
) {
    val glassPalette = LocalReetGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = glassPalette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = glassPalette.textSecondary)
        }
        ElasticGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            activeColor = activeColor
        )
    }
}

@Composable
private fun QualityRow(label: String, value: String) {
    val glassPalette = LocalReetGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = glassPalette.textSecondary)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = glassPalette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
