package com.community.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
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

// Golden-Hour Trail Brand Accents
val SunriseCoral = Color(0xFFFF6B35)
val WarmAmber = Color(0xFFF59E0B)
val ElectricEmerald = Color(0xFF10B981)

val SunsetGradient = Brush.linearGradient(
    colors = listOf(SunriseCoral, WarmAmber)
)

val EmeraldGradient = Brush.linearGradient(
    colors = listOf(ElectricEmerald, Color(0xFF059669))
)

// Light Tokens (Warm Ivory + Vibrant Pine + Sunrise Coral)
val LightCanvas = Color(0xFFFCFBF8)
val LightCard = Color(0xFFFFFFFF)
val LightCardSubtle = Color(0xFFF5F2EA)
val LightBorder = Color(0xFFE7E2D8)
val LightTextPrimary = Color(0xFF151716)
val LightTextMuted = Color(0xFF5D605B)
val LightPrimary = Color(0xFF15803D)
val LightBadgeBg = Color(0xFFEBF7F0)
val LightBadgeText = Color(0xFF14532D)

// Dark Tokens (Obsidian + Electric Emerald + Sunrise Coral)
val DarkCanvas = Color(0xFF0B0D0C)
val DarkCard = Color(0xFF141816)
val DarkCardSubtle = Color(0xFF1B211E)
val DarkBorder = Color(0xFF252E29)
val DarkTextPrimary = Color(0xFFF4F6F4)
val DarkTextMuted = Color(0xFFA2AAA4)
val DarkPrimary = ElectricEmerald
val DarkPrimaryText = Color(0xFF06130D)
val DarkBadgeBg = Color(0xFF13241B)

private val LightColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightBadgeBg,
    onPrimaryContainer = LightBadgeText,
    secondary = SunriseCoral,
    onSecondary = Color.White,
    tertiary = WarmAmber,
    onTertiary = Color(0xFF1F1300),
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
    secondary = SunriseCoral,
    onSecondary = Color.White,
    tertiary = WarmAmber,
    onTertiary = Color(0xFF1F1300),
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
