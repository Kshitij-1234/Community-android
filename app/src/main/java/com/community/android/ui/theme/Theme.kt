package com.community.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Three-way theme mode matching the website's System / Light / Dark switcher. */
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

// Website Light Tokens (from community-app/app/globals.css)
val LightCanvas = Color(0xFFFAF8F5)
val LightCard = Color(0xFFFFFFFF)
val LightCardSubtle = Color(0xFFF7F5EF)
val LightBorder = Color(0xFFE8E4DA)
val LightTextPrimary = Color(0xFF191816)
val LightTextMuted = Color(0xFF615E56)
val LightTextDim = Color(0xFF8C8980)
val LightPrimary = Color(0xFF234C36)
val LightBadgeBg = Color(0xFFEEF3F0)
val LightBadgeText = Color(0xFF1B3A29)

// Website Dark Tokens (from community-app/app/globals.css)
val DarkCanvas = Color(0xFF0E120F)
val DarkCard = Color(0xFF151B17)
val DarkCardSubtle = Color(0xFF1A221D)
val DarkBorder = Color(0xFF232C25)
val DarkTextPrimary = Color(0xFFF1F3F1)
val DarkTextMuted = Color(0xFF9EA39F)
val DarkTextDim = Color(0xFF737A75)
val DarkPrimary = Color(0xFF34D399)
val DarkPrimaryText = Color(0xFF0A130E)
val DarkBadgeBg = Color(0xFF151F18)

private val LightColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightBadgeBg,
    onPrimaryContainer = LightBadgeText,
    secondary = Color(0xFF183726),
    onSecondary = Color.White,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightCard,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCardSubtle,
    onSurfaceVariant = LightTextMuted,
    outline = LightBorder,
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkPrimaryText,
    primaryContainer = DarkBadgeBg,
    onPrimaryContainer = DarkPrimary,
    secondary = Color(0xFF10B981),
    onSecondary = DarkPrimaryText,
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkCardSubtle,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkBorder,
    error = Color(0xFFF87171),
    onError = Color(0xFF1F0909)
)

private val CommunityTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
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
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun CommunityTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = CommunityTypography,
        content = content
    )
}
