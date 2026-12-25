package com.fedoramusic.app.ui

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
import com.fedoramusic.app.data.ThemeMode

// Original Fedora Music palette: deep indigo night, teal sound, amber note.
// No Fedora Linux branding colors/logo are used.
private val Indigo = Color(0xFF3D5AFE)
private val Teal = Color(0xFF0E9594)
private val Amber = Color(0xFFF5B544)

private val LightColors = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE2FF),
    onPrimaryContainer = Color(0xFF0A1B5E),
    secondary = Teal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC7F2EF),
    onSecondaryContainer = Color(0xFF003A3A),
    tertiary = Color(0xFF9A6200),
    tertiaryContainer = Color(0xFFFFE3B3),
    onTertiaryContainer = Color(0xFF4A2E00),
    background = Color(0xFFF7F8FC),
    surface = Color(0xFFF7F8FC),
    surfaceVariant = Color(0xFFE3E6F2),
    onBackground = Color(0xFF141B33),
    onSurface = Color(0xFF141B33),
    onSurfaceVariant = Color(0xFF454E6B),
    outline = Color(0xFF8A92AD),
    outlineVariant = Color(0xFFC9CEDE),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB3C0FF),
    onPrimary = Color(0xFF0A1B5E),
    primaryContainer = Color(0xFF2440B8),
    onPrimaryContainer = Color(0xFFDCE2FF),
    secondary = Color(0xFF5FE3DC),
    onSecondary = Color(0xFF003A3A),
    secondaryContainer = Color(0xFF00504E),
    onSecondaryContainer = Color(0xFFC7F2EF),
    tertiary = Amber,
    onTertiary = Color(0xFF4A2E00),
    tertiaryContainer = Color(0xFF6B4700),
    onTertiaryContainer = Color(0xFFFFE3B3),
    background = Color(0xFF0E1220),
    surface = Color(0xFF0E1220),
    surfaceVariant = Color(0xFF232B45),
    onBackground = Color(0xFFE6E9F5),
    onSurface = Color(0xFFE6E9F5),
    onSurfaceVariant = Color(0xFFB9C0D8),
    outline = Color(0xFF6B7494),
    outlineVariant = Color(0xFF39415E),
)

private val OledColors = DarkColors.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceVariant = Color(0xFF10131C),
)

private val FedoraTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
)

@Composable
fun FedoraMusicTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val colors = when (themeMode) {
        ThemeMode.SYSTEM -> if (systemDark) DarkColors else LightColors
        ThemeMode.LIGHT -> LightColors
        ThemeMode.DARK -> DarkColors
        ThemeMode.OLED -> OledColors
    }
    MaterialTheme(colorScheme = colors, typography = FedoraTypography, content = content)
}
