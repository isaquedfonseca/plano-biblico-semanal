package com.leiturabiblica.jw.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.leiturabiblica.jw.data.prefs.ThemeMode

private val LightColors = lightColorScheme(
    primary = JwBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E4F7),
    onPrimaryContainer = Color(0xFF13284A),
    secondary = JwPlum,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE3FA),
    onSecondaryContainer = Color(0xFF281642),
    tertiary = JwEmerald,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD7F2D9),
    onTertiaryContainer = Color(0xFF0C3810),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF3F5FA),
    surfaceContainer = Color(0xFFEDF0F7),
    surfaceContainerHigh = Color(0xFFE5E9F3),
    outline = Color(0xFFC2C7D6),
    outlineVariant = Color(0xFFDFE3EE)
)

private val DarkColors = darkColorScheme(
    primary = JwBlueLight,
    onPrimary = Color(0xFF10284E),
    primaryContainer = JwBlueDark,
    onPrimaryContainer = Color(0xFFD9E4F7),
    secondary = JwPlumLight,
    onSecondary = Color(0xFF361F55),
    secondaryContainer = Color(0xFF4F3870),
    onSecondaryContainer = Color(0xFFEDE3FA),
    tertiary = JwEmeraldLight,
    onTertiary = Color(0xFF0A3910),
    tertiaryContainer = Color(0xFF1D5222),
    onTertiaryContainer = Color(0xFFD7F2D9),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0D0F14),
    surfaceContainerLow = Color(0xFF161920),
    surfaceContainer = Color(0xFF1C2029),
    surfaceContainerHigh = Color(0xFF242834),
    outline = Color(0xFF454B5E),
    outlineVariant = Color(0xFF2E3342)
)

@Composable
fun LeituraBiblicaTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (isDark) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
