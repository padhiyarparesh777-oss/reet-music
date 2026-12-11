package com.reetmusic.player.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reetmusic.player.data.model.RepeatModeOption
import com.reetmusic.player.playback.PlaybackUiState
import com.reetmusic.player.ui.components.AmbientGlassBackground
import com.reetmusic.player.ui.components.GlassCard
import com.reetmusic.player.ui.components.GlassIconButton
import com.reetmusic.player.ui.components.QueueBottomSheet
import com.reetmusic.player.ui.components.SleepTimerBottomSheet
import com.reetmusic.player.ui.components.SongArtwork
import com.reetmusic.player.ui.components.formatDuration
import com.reetmusic.player.ui.theme.LocalReetGlassPalette
import com.reetmusic.player.ui.theme.ReetColors

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    visualizerLevels: List<Float>,
    isFavorite: Boolean,
    dynamicBackgroundEnabled: Boolean,
    sleepTimerRemainingMs: Long,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSkipToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onSelectSleepTimer: (Int) -> Unit,
    onOpenEqualizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassPalette = LocalReetGlassPalette.current
    val song = playbackState.currentSong
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }

    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekFraction by remember { mutableFloatStateOf(0f) }

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val currentFraction = if (isDraggingSeek) {
        dragSeekFraction
    } else {
        (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }
    val displayedPositionMs = if (isDraggingSeek) {
        (dragSeekFraction * durationMs).toLong()
    } else {
        playbackState.positionMs
    }

    AmbientGlassBackground(
        currentSong = song,
        dynamicBackgroundEnabled = dynamicBackgroundEnabled,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(onClick = onCollapse) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse player",
                        tint = ReetColors.TextPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelMedium,
                        color = glassPalette.accent,
                        fontWeight = FontWeight.Bold
                    )
                    if (song != null) {
                        val srKhz = String.format("%.1f kHz", playbackState.currentSampleRateHz / 1000f)
                        val br = playbackState.currentBitrateKbps.takeIf { it > 0 }?.let { " • $it kbps" }.orEmpty()
                        Text(
                            text = "${song.formatLabel} • $srKhz$br",
                            style = MaterialTheme.typography.labelSmall,
                            color = ReetColors.TextSecondary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassIconButton(
                        onClick = { showSleepTimerSheet = true },
                        highlighted = sleepTimerRemainingMs > 0L
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = "Sleep timer",
                            tint = if (sleepTimerRemainingMs > 0L) glassPalette.accent else ReetColors.TextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    GlassIconButton(onClick = onOpenEqualizer) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = "Equalizer",
                            tint = glassPalette.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Large Glowing Artwork
            val artScale by animateFloatAsState(
                targetValue = if (playbackState.isPlaying) 1.0f else 0.94f,
                animationSpec = tween(durationMillis = 450),
                label = "artScale"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f * artScale)
                    .aspectRatio(1f)
                    .shadow(
                        elevation = 28.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = glassPalette.accent,
                        spotColor = glassPalette.accentSecondary
                    )
            ) {
                SongArtwork(
                    song = song,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 30.dp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Song Metadata + Favorite Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song?.title ?: "No Track Selected",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ReetColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (song != null) "${song.artist} — ${song.album}" else "Pick a song from your offline library",
                        style = MaterialTheme.typography.bodyLarge,
                        color = ReetColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                GlassIconButton(
                    onClick = onToggleFavorite,
                    size = 46.dp,
                    highlighted = isFavorite
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favourite",
                        tint = if (isFavorite) ReetColors.RoseFavorite else ReetColors.TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Live Audio Visualizer
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                AudioVisualizerCanvas(
                    levels = visualizerLevels,
                    isPlaying = playbackState.isPlaying,
                    accentColor = glassPalette.accent,
                    secondaryColor = glassPalette.accentSecondary,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive Seek Bar + Timestamps
            Slider(
                value = currentFraction,
                onValueChange = { value ->
                    isDraggingSeek = true
                    dragSeekFraction = value
                },
                onValueChangeFinished = {
                    onSeekTo((dragSeekFraction * durationMs).toLong())
                    isDraggingSeek = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = glassPalette.accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(displayedPositionMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = ReetColors.TextSecondary
                )
                Text(
                    text = formatDuration(playbackState.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = ReetColors.TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Frosted Glass Playback Controls
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                highlighted = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playbackState.shuffleEnabled) glassPalette.accent else ReetColors.TextMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = ReetColors.TextPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = glassPalette.accent,
                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.65f)),
                        shadowElevation = 14.dp,
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                tint = ReetColors.DeepNavy,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = ReetColors.TextPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    IconButton(onClick = onCycleRepeat) {
                        Icon(
                            imageVector = if (playbackState.repeatMode == RepeatModeOption.ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = "Repeat",
                            tint = if (playbackState.repeatMode != RepeatModeOption.OFF) glassPalette.accent else ReetColors.TextMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Volume Control + Queue Button
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                        contentDescription = "Volume",
                        tint = ReetColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Slider(
                        value = playbackState.volumeFraction,
                        onValueChange = onVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = glassPalette.accent,
                            activeTrackColor = glassPalette.accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = ReetColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = { showQueueSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = glassPalette.accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, glassPalette.accent.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "Queue",
                                tint = glassPalette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${playbackState.queue.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = glassPalette.accent
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showQueueSheet) {
        QueueBottomSheet(
            queue = playbackState.queue,
            currentIndex = playbackState.currentQueueIndex,
            onSkipTo = onSkipToQueueIndex,
            onRemove = onRemoveFromQueue,
            onDismiss = { showQueueSheet = false }
        )
    }

    if (showSleepTimerSheet) {
        SleepTimerBottomSheet(
            remainingMs = sleepTimerRemainingMs,
            onSelectMinutes = onSelectSleepTimer,
            onDismiss = { showSleepTimerSheet = false }
        )
    }
}

@Composable
private fun AudioVisualizerCanvas(
    levels: List<Float>,
    isPlaying: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = levels.size.coerceAtLeast(1)
        val totalGap = size.width * 0.38f
        val barWidth = (size.width - totalGap) / count
        val gap = totalGap / (count - 1).coerceAtLeast(1)

        levels.forEachIndexed { index, rawLevel ->
            val level = if (isPlaying) rawLevel.coerceIn(0.10f, 1.0f) else 0.10f
            val barHeight = (size.height * level).coerceAtLeast(4f)
            val x = index * (barWidth + gap)
            val y = (size.height - barHeight) / 2f

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        accentColor,
                        secondaryColor
                    )
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
