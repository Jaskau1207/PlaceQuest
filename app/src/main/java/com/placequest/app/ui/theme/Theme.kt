package com.placequest.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Correct = Color(0xFF16A34A)
val Wrong = Color(0xFFDC2626)
val Gold = Color(0xFFF59E0B)

private val Light = lightColorScheme(
    primary = Color(0xFF4F46E5), onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E2FF), onPrimaryContainer = Color(0xFF1B1778),
    secondary = Color(0xFF0D9488), tertiary = Gold,
    background = Color(0xFFF6F6FB), onBackground = Color(0xFF14142B),
    surface = Color.White, onSurface = Color(0xFF14142B),
    surfaceVariant = Color(0xFFEBEBF6), onSurfaceVariant = Color(0xFF5B5B78),
    outlineVariant = Color(0xFFDCDCEC)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9B97FF), onPrimary = Color(0xFF14115C),
    primaryContainer = Color(0xFF2E2A8F), onPrimaryContainer = Color(0xFFE3E2FF),
    secondary = Color(0xFF2DD4BF), tertiary = Gold,
    background = Color(0xFF0E1020), onBackground = Color(0xFFEDEDFA),
    surface = Color(0xFF181A30), onSurface = Color(0xFFEDEDFA),
    surfaceVariant = Color(0xFF23253F), onSurfaceVariant = Color(0xFFA9A9C6),
    outlineVariant = Color(0xFF34365A)
)

@Composable
fun PlaceTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
