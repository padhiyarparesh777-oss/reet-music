package com.reetmusic.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
    val DeepNavy = Color(0xFF0A0D16)
    val MidnightBlue = Color(0xFF131620)
    val AbyssalBlue = Color(0xFF182236)
    val WarmPaper = Color(0xFFF4F1EA)
    val WarmStone = Color(0xFFE9E4D8)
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
    val RoseFavorite = Color(0xFFFF4F8B)
    val LiquidGreen = Color(0xFF34C759)
    val LiquidBlue = Color(0xFF0A84FF)
}

@Immutable
data class ReetGlassPalette(
    val isLight: Boolean = false,
    val accent: Color,
    val accentSecondary: Color,
    val accentGlow: Color,
    val dynamicArtTint: Color? = null,
    val bgTop: Color = Color(0xFF131318),
    val bgBottom: Color = Color(0xFF07090F),
    val dotColor: Color = Color(0x3894A3B8),
    val textPrimary: Color = ReetColors.TextPrimary,
    val textSecondary: Color = ReetColors.TextSecondary,
    val textMuted: Color = ReetColors.TextMuted,
    val glassBorder: Color = Color(0x33FFFFFF),
    val glassSurface: Color = Color(0x14FFFFFF),
    val sheetSurface: Color = Color(0xFF141B2D)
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
    isLightTheme: Boolean = false,
    dynamicArtTint: Color? = null,
    content: @Composable () -> Unit
) {
    val resolvedAccent = if (isLightTheme && themeAccent == AppThemeAccent.FROST_SILVER) {
        Color(0xFF0A84FF)
    } else if (isLightTheme && themeAccent == AppThemeAccent.ICE_BLUE) {
        Color(0xFF0284C7)
    } else {
        themeAccent.primaryColor
    }

    val colorScheme = if (isLightTheme) {
        lightColorScheme(
            primary = resolvedAccent,
            onPrimary = Color.White,
            secondary = themeAccent.secondaryColor,
            onSecondary = Color.White,
            tertiary = themeAccent.glowColor,
            background = ReetColors.WarmPaper,
            onBackground = Color(0xFF16161A),
            surface = Color(0xFFFDFBF7),
            onSurface = Color(0xFF16161A),
            surfaceVariant = ReetColors.WarmStone,
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0x280F172A)
        )
    } else {
        darkColorScheme(
            primary = resolvedAccent,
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
    }

    val glassPalette = if (isLightTheme) {
        ReetGlassPalette(
            isLight = true,
            accent = resolvedAccent,
            accentSecondary = themeAccent.secondaryColor,
            accentGlow = Color.White,
            dynamicArtTint = dynamicArtTint,
            bgTop = Color(0xFFF4F1EA),
            bgBottom = Color(0xFFEAE5DA),
            dotColor = Color(0x529A9386),
            textPrimary = Color(0xFF16161A),
            textSecondary = Color(0xFF4A4E59),
            textMuted = Color(0xFF757985),
            glassBorder = Color(0x99FFFFFF),
            glassSurface = Color(0x66FFFFFF),
            sheetSurface = Color(0xFFF3EFE6)
        )
    } else {
        ReetGlassPalette(
            isLight = false,
            accent = resolvedAccent,
            accentSecondary = themeAccent.secondaryColor,
            accentGlow = themeAccent.glowColor,
            dynamicArtTint = dynamicArtTint,
            bgTop = Color(0xFF131318),
            bgBottom = Color(0xFF060911),
            dotColor = Color(0x368A96B0),
            textPrimary = ReetColors.TextPrimary,
            textSecondary = ReetColors.TextSecondary,
            textMuted = ReetColors.TextMuted,
            glassBorder = Color(0x2EFFFFFF),
            glassSurface = Color(0x14FFFFFF),
            sheetSurface = Color(0xFF101829)
        )
    }

    CompositionLocalProvider(LocalReetGlassPalette provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ReetTypography,
            content = content
        )
    }
}
