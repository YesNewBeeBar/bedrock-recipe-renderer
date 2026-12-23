package com.yesnewbeebar.brr.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** 外观模式的中文标签（模式名写进 SharedPreferences）。 */
val APPEARANCE_LABELS = mapOf("system" to "跟随系统", "light" to "浅色", "dark" to "深色")

private val LightColors = lightColorScheme(
    primary = Color(0xFF0067C0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E4FF),
    onPrimaryContainer = Color(0xFF001D35),
    secondaryContainer = Color(0xFFE4E9F0),
    onSecondaryContainer = Color(0xFF1A2430),
    surface = Color(0xFFFFFBFE),
    onSurface = Color(0xFF111318),
    surfaceVariant = Color(0xFFEDEEF2),
    onSurfaceVariant = Color(0xFF45474D),
    background = Color(0xFFF3F3F3),
    onBackground = Color(0xFF111318),
    outline = Color(0xFF8A8E96),
    outlineVariant = Color(0xFFD8DADE),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF60CDFF),
    onPrimary = Color(0xFF003A5C),
    primaryContainer = Color(0xFF00497A),
    onPrimaryContainer = Color(0xFFCDEBFF),
    secondaryContainer = Color(0xFF2B3440),
    onSecondaryContainer = Color(0xFFDCE6F2),
    surface = Color(0xFF1B1D21),
    onSurface = Color(0xFFECEEF2),
    surfaceVariant = Color(0xFF26292F),
    onSurfaceVariant = Color(0xFFBFC3CB),
    background = Color(0xFF14161A),
    onBackground = Color(0xFFECEEF2),
    outline = Color(0xFF8B919C),
    outlineVariant = Color(0xFF3A3E46),
)

@Composable
fun BrrTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
