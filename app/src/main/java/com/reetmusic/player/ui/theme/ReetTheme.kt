package com.reetmusic.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.reetmusic.player.data.model.AppThemeAccent

object ReetColors {
    val DeepNavy = Color(0xFF040914)
    val MidnightBlue = Color(0xFF091428)
    val AbyssalBlue = Color(0xFF0F203E)
    val GlassSurface = Color(0x16FFFFFF)
    val GlassSurfaceElevated = Color(0x22FFFFFF)
    val GlassBorder = Color(0x29FFFFFF)
    val GlassHighlight = Color(0x40A5F3FC)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFB6C6DF)
    val TextMuted = Color(0xFF7B8CA8)
    val IceBlue = Color(0xFF6CE5FF)
    val GlacierCyan = Color(0xFF38BDF8)
    val FrostWhite = Color(0xFFE0F7FF)
    val RoseFavorite = Color(0xFFFF6B9E)
}

@Immutable
data class ReetGlassPalette(
    val accent: Color,
    val accentSecondary: Color,
    val accentGlow: Color,
    val dynamicArtTint: Color? = null
)

val LocalReetGlassPalette = staticCompositionLocalOf {
    ReetGlassPalette(
        accent = ReetColors.IceBlue,
        accentSecondary = ReetColors.GlacierCyan,
        accentGlow = ReetColors.FrostWhite
    )
}

private val ReetTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun ReetMusicTheme(
    themeAccent: AppThemeAccent = AppThemeAccent.ICE_BLUE,
    dynamicArtTint: Color? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = themeAccent.primaryColor,
        onPrimary = ReetColors.DeepNavy,
        secondary = themeAccent.secondaryColor,
        onSecondary = ReetColors.DeepNavy,
        tertiary = themeAccent.glowColor,
        background = ReetColors.DeepNavy,
        onBackground = ReetColors.TextPrimary,
        surface = ReetColors.MidnightBlue,
        onSurface = ReetColors.TextPrimary,
        surfaceVariant = ReetColors.AbyssalBlue,
        onSurfaceVariant = ReetColors.TextSecondary,
        outline = ReetColors.GlassBorder
    )

    val glassPalette = ReetGlassPalette(
        accent = themeAccent.primaryColor,
        accentSecondary = themeAccent.secondaryColor,
        accentGlow = themeAccent.glowColor,
        dynamicArtTint = dynamicArtTint
    )

    CompositionLocalProvider(LocalReetGlassPalette provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ReetTypography,
            content = content
        )
    }
}
