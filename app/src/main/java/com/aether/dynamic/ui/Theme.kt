package com.aether.dynamic.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AetherNavyBg = Color(0xFF080D18)
val AetherNavySurface = Color(0xFF0F172A)
val AetherNavyCard = Color(0xFF131E33)
val AetherCyan = Color(0xFF22D3EE)
val AetherTeal = Color(0xFF2DD4BF)

private val AetherColorScheme = darkColorScheme(
    primary = AetherCyan,
    onPrimary = Color(0xFF04202B),
    secondary = AetherTeal,
    background = AetherNavyBg,
    onBackground = Color(0xFFE2E8F0),
    surface = AetherNavySurface,
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = AetherNavyCard,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF1E3A4C),
)

/** Aether 系列深藍 + 青色主題 */
@Composable
fun AetherDynamicTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AetherColorScheme, content = content)
}
