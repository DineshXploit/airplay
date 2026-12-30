package com.airplay.music.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.airplay.music.data.ThemeMode

data class GlassTokens(
    val isDark: Boolean,
    val backgroundBase: Color,
    val backgroundMid: Color,
    val backgroundEnd: Color,
    val surface: Color,
    val surfaceStrong: Color,
    val border: Color,
    val topHighlight: Color,
    val bottomEdge: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentReadable: Color,
    val onAccent: Color,
    val divider: Color,
    val danger: Color
)

val LocalGlassTokens = staticCompositionLocalOf {
    GlassTokens(
        isDark = true,
        backgroundBase = Color(0xFF0A141F),
        backgroundMid = Color(0xFF102234),
        backgroundEnd = Color(0xFF080E16),
        surface = Color(0x2EFFFFFF),
        surfaceStrong = Color(0x40FFFFFF),
        border = Color(0x38FFFFFF),
        topHighlight = Color(0x66FFFFFF),
        bottomEdge = Color(0x26000000),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFCBD5E1),
        accent = Color(0xFF0EA5E9),
        accentReadable = Color(0xFF7DD3FC),
        onAccent = Color(0xFFFFFFFF),
        divider = Color(0x1FFFFFFF),
        danger = Color(0xFFFB7185)
    )
}

private val AirplayTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.25).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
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
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

/**
 * Ensures accent text stays high-contrast against light or dark surfaces.
 */
private fun ensureReadableAccent(raw: Color, isDark: Boolean): Color {
    val lum = raw.luminance()
    return if (isDark) {
        if (lum < 0.36f) Color(
            red = (raw.red + 0.42f).coerceAtMost(1f),
            green = (raw.green + 0.42f).coerceAtMost(1f),
            blue = (raw.blue + 0.42f).coerceAtMost(1f),
            alpha = 1f
        ) else raw
    } else {
        if (lum > 0.32f) Color(
            red = (raw.red * 0.52f).coerceAtLeast(0.05f),
            green = (raw.green * 0.52f).coerceAtLeast(0.05f),
            blue = (raw.blue * 0.52f).coerceAtLeast(0.05f),
            alpha = 1f
        ) else raw
    }
}

@Composable
fun AirplayTheme(
    themeMode: ThemeMode,
    dynamicAccent: Color,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val ink = if (isDark) Color.White else Color(0xFF1A1A1A)
    val paper = if (isDark) Color(0xFF121212) else Color(0xFFF5F5F7)
    val readableAccent = ink
    val onAccent = paper
    val tokens = GlassTokens(
        isDark = isDark,
        backgroundBase = paper, backgroundMid = paper, backgroundEnd = paper,
        surface = if (isDark) Color(0xFF1E1E1F) else Color.White,
        surfaceStrong = if (isDark) Color(0xF2242426) else Color(0xF5FFFFFF),
        border = ink.copy(alpha = 0.07f),
        topHighlight = ink.copy(alpha = 0.07f),
        bottomEdge = ink.copy(alpha = 0.07f),
        textPrimary = ink,
        textSecondary = if (isDark) Color(0xFFB4B4B8) else Color(0xFF636366),
        accent = ink, accentReadable = ink, onAccent = onAccent,
        divider = ink.copy(alpha = 0.09f),
        danger = if (isDark) Color(0xFFFB7185) else Color(0xFFBE123C)
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = readableAccent,
            onPrimary = onAccent,
            background = tokens.backgroundBase,
            surface = tokens.backgroundMid,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary,
            onSurfaceVariant = tokens.textSecondary
        )
    } else {
        lightColorScheme(
            primary = readableAccent,
            onPrimary = onAccent,
            background = tokens.backgroundBase,
            surface = tokens.backgroundMid,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary,
            onSurfaceVariant = tokens.textSecondary
        )
    }

    CompositionLocalProvider(LocalGlassTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AirplayTypography,
            content = content
        )
    }
}
