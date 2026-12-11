package com.reetmusic.player.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.reetmusic.player.data.model.Song
import com.reetmusic.player.data.scanner.SongArtworkRequest
import com.reetmusic.player.ui.theme.LocalReetGlassPalette
import com.reetmusic.player.ui.theme.ReetColors
import java.util.Locale

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%d:%02d", mins, secs)
    }
}

@Composable
fun AmbientGlassBackground(
    currentSong: Song?,
    dynamicBackgroundEnabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glassPalette = LocalReetGlassPalette.current
    val targetOrbColor = if (dynamicBackgroundEnabled && glassPalette.dynamicArtTint != null) {
        glassPalette.dynamicArtTint
    } else {
        glassPalette.accentSecondary
    }
    val animatedOrb by animateColorAsState(
        targetValue = targetOrbColor,
        animationSpec = tween(durationMillis = 700),
        label = "ambientOrbColor"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        glassPalette.bgTop,
                        glassPalette.bgBottom
                    )
                )
            )
    ) {
        if (dynamicBackgroundEnabled && currentSong != null) {
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier
                    .fillMaxSize()
                    .blur(64.dp)
                    .alpha(if (glassPalette.isLight) 0.14f else 0.24f)
            } else {
                Modifier
                    .fillMaxSize()
                    .alpha(if (glassPalette.isLight) 0.08f else 0.12f)
            }
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(SongArtworkRequest(currentSong.contentUri, currentSong.albumArtUri, currentSong.id))
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = blurModifier
            )
        }

        // Faint precision dot grid + ambient liquid orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacing = 26.dp.toPx()
            val dotRadius = 1.15.dp.toPx()
            var x = spacing * 0.5f
            while (x < size.width) {
                var y = spacing * 0.5f
                while (y < size.height) {
                    drawCircle(
                        color = glassPalette.dotColor,
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                    y += spacing
                }
                x += spacing
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedOrb.copy(alpha = if (glassPalette.isLight) 0.18f else 0.26f),
                        animatedOrb.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.14f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.18f, size.height * 0.14f)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glassPalette.accent.copy(alpha = if (glassPalette.isLight) 0.12f else 0.18f),
                        glassPalette.accentSecondary.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.56f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.88f, size.height * 0.56f)
            )
        }

        if (!glassPalette.isLight) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x450B0E17),
                                Color(0x700B0E17),
                                Color(0xB806080E)
                            )
                        )
                    )
            )
        }

        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    highlighted: Boolean = false,
    tintColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val cornerRadius = when (shape) {
        is RoundedCornerShape -> 22.dp
        else -> 22.dp
    }
    LiquidGlassSurface(
        modifier = modifier,
        cornerRadius = cornerRadius,
        tintColor = tintColor,
        tintAlpha = if (tintColor != null) 0.22f else 0.10f,
        highlighted = highlighted,
        elevation = if (highlighted) 12.dp else 8.dp,
        onClick = onClick,
        content = content
    )
}

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    highlighted: Boolean = false,
    content: @Composable () -> Unit
) {
    val glassPalette = LocalReetGlassPalette.current
    JellyGlassButton(
        onClick = onClick,
        modifier = modifier.size(size),
        cornerRadius = size / 2f,
        tintColor = if (highlighted) glassPalette.accent else Color.White,
        highlighted = highlighted
    ) {
        content()
    }
}

@Composable
fun ReetBrandEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val glassPalette = LocalReetGlassPalette.current
    Canvas(modifier = modifier.size(size)) {
        val barHeights = listOf(0.42f, 0.75f, 1.0f, 0.68f, 0.38f)
        val barWidth = this.size.width / 8.5f
        val spacing = (this.size.width - barWidth * barHeights.size) / (barHeights.size - 1)
        barHeights.forEachIndexed { index, ratio ->
            val h = this.size.height * ratio
            val x = index * (barWidth + spacing)
            val y = (this.size.height - h) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        if (glassPalette.isLight) glassPalette.accent else Color.White,
                        glassPalette.accent,
                        glassPalette.accentSecondary
                    )
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun SongArtwork(
    song: Song?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp
) {
    val glassPalette = LocalReetGlassPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF10254A),
                        Color(0xFF071124)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.20f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (song != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(SongArtworkRequest(song.contentUri, song.albumArtUri, song.id))
                    .crossfade(true)
                    .build(),
                contentDescription = song.album,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    FallbackArtworkContent(accent = glassPalette.accent)
                },
                loading = {
                    FallbackArtworkContent(accent = glassPalette.accent.copy(alpha = 0.5f))
                }
            )
        } else {
            FallbackArtworkContent(accent = glassPalette.accent)
        }
    }
}

@Composable
private fun FallbackArtworkContent(accent: Color) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.28f),
                        Color(0xFF09162E),
                        Color(0xFF040A17)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = accent.copy(alpha = 0.90f),
            modifier = Modifier.fillMaxSize(0.42f)
        )
    }
}

@Composable
fun SongListRow(
    song: Song,
    isPlayingNow: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val glassPalette = LocalReetGlassPalette.current
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        highlighted = isPlayingNow,
        elevation = if (isPlayingNow) 12.dp else 6.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center) {
                SongArtwork(
                    song = song,
                    modifier = Modifier.size(52.dp),
                    cornerRadius = 13.dp
                )
                if (isPlayingNow) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Playing",
                            tint = glassPalette.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isPlayingNow) glassPalette.accent else glassPalette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${song.artist} • ${song.album}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glassPalette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = glassPalette.accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = song.formatLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = glassPalette.accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = formatDuration(song.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = glassPalette.textMuted
                    )
                }
            }

            if (trailingContent != null) {
                trailingContent()
            } else {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) ReetColors.RoseFavorite else glassPalette.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onMoreClick) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Song options",
                        tint = glassPalette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GlassSectionHeader(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glassPalette = LocalReetGlassPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = glassPalette.textPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = glassPalette.textMuted
                )
            }
        }
        if (actionText != null && onActionClick != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium,
                color = glassPalette.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun EmptyLibraryCard(
    isScanning: Boolean,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassPalette = LocalReetGlassPalette.current
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        highlighted = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isScanning) {
                MetaballLiquidLoader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    isActive = true
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Scanning Your Offline Library",
                    style = MaterialTheme.typography.titleMedium,
                    color = glassPalette.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Reading local MP3, FLAC, WAV, AAC, OGG, and M4A tracks...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glassPalette.textSecondary,
                    textAlign = TextAlign.Center
                )
            } else if (!hasPermission) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = glassPalette.accent,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Storage Permission Needed",
                    style = MaterialTheme.typography.titleMedium,
                    color = glassPalette.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Allow Reet Music to read local audio files stored on your device. Everything stays 100% offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glassPalette.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                JellyGlassButton(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .width(200.dp)
                        .height(46.dp),
                    cornerRadius = 23.dp,
                    tintColor = glassPalette.accent
                ) {
                    Text(
                        text = "Grant Audio Access",
                        style = MaterialTheme.typography.labelMedium,
                        color = glassPalette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = glassPalette.accent,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "No Offline Audio Found",
                    style = MaterialTheme.typography.titleMedium,
                    color = glassPalette.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Add MP3, FLAC, WAV, AAC, OGG, or M4A files to your phone storage, or check excluded folders in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glassPalette.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                JellyGlassButton(
                    onClick = onRescan,
                    modifier = Modifier
                        .width(200.dp)
                        .height(46.dp),
                    cornerRadius = 23.dp,
                    tintColor = glassPalette.accent
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = glassPalette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Scan Music Library",
                            style = MaterialTheme.typography.labelMedium,
                            color = glassPalette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
