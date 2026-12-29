package com.colorinvert.studio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val OpticalCobalt = Color(0xFF1E40FF)
val OpticalCobaltDark = Color(0xFF6685FF)
val OpticalInverseGold = Color(0xFFE1BF00)
val PassGreen = Color(0xFF0F7A3E)
val FailRed = Color(0xFFC42525)

private val LightTableColors = lightColorScheme(
    primary = OpticalCobalt,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFECF0FF),
    onPrimaryContainer = Color(0xFF0E2399),
    secondary = Color(0xFF4D5668),
    onSecondary = Color.White,
    background = Color(0xFFF8F9FA),
    onBackground = Color(0xFF14171F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14171F),
    surfaceVariant = Color(0xFFEFF1F5),
    onSurfaceVariant = Color(0xFF4D5668),
    outline = Color(0xFFC6CEDD),
    outlineVariant = Color(0xFFE2E6EE)
)

private val DarkroomColors = darkColorScheme(
    primary = OpticalCobaltDark,
    onPrimary = Color(0xFF0B0E14),
    primaryContainer = Color(0xFF1D2954),
    onPrimaryContainer = Color(0xFFDDE4FF),
    secondary = Color(0xFFB0B9C9),
    onSecondary = Color(0xFF0D1016),
    background = Color(0xFF0D1016),
    onBackground = Color(0xFFF2F4F8),
    surface = Color(0xFF141923),
    onSurface = Color(0xFFF2F4F8),
    surfaceVariant = Color(0xFF1B2230),
    onSurfaceVariant = Color(0xFFB0B9C9),
    outline = Color(0xFF39465E),
    outlineVariant = Color(0xFF252E3F)
)

@Composable
fun ColorInvertTheme(
    darkroom: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkroom) DarkroomColors else LightTableColors,
        content = content
    )
}
