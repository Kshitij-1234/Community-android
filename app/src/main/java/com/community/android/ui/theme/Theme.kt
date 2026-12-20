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

/** Three-way theme mode (PlayMate Dark is the default signature appearance). */
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

// PlayMate Exact Color Tokens (extracted from PlayMate.apk ColorKt)
val PrimaryGreen = Color(0xFF2ECC71)
val SecondaryGreen = Color(0xFF27AE60)
val PrimaryDark = Color(0xFF1B1F23)
val BackgroundDark = Color(0xFF0F1215)
val SurfaceDark = Color(0xFF1C2127)
val CardBackground = Color(0xFF252B32)
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFA0AEC0)
val AccentOrange = Color(0xFFE67E22)

// Brand Logo & CTA Gradients matching PlayMate
val PlayMateLogoGradient = Brush.linearGradient(
    colors = listOf(PrimaryGreen, AccentOrange)
)

val PlayMateGreenGradient = Brush.linearGradient(
    colors = listOf(PrimaryGreen, SecondaryGreen)
)

private val PlayMateDarkColors = darkColorScheme(
    primary = PrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF193526),
    onPrimaryContainer = PrimaryGreen,
    secondary = SecondaryGreen,
    onSecondary = Color.White,
    tertiary = AccentOrange,
    onTertiary = Color.White,
    background = BackgroundDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = CardBackground,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFF333C45),
    error = Color(0xFFEF4444),
    onError = Color.White
)

private val PlayMateLightColors = lightColorScheme(
    primary = SecondaryGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F8EF),
    onPrimaryContainer = Color(0xFF14532D),
    secondary = PrimaryGreen,
    onSecondary = Color.White,
    tertiary = AccentOrange,
    onTertiary = Color.White,
    background = Color(0xFFF6F8FA),
    onBackground = PrimaryDark,
    surface = Color.White,
    onSurface = PrimaryDark,
    surfaceVariant = Color(0xFFEDF1F5),
    onSurfaceVariant = Color(0xFF5A6572),
    outline = Color(0xFFD8E0E8),
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val CommunityTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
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
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (useDark) PlayMateDarkColors else PlayMateLightColors,
        typography = CommunityTypography,
        content = content
    )
}
