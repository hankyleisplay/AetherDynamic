package com.aether.dynamic.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Aether 色彩與深色 OLED 控制台色票
val AetherNavyBg = Color(0xFF06070B)
val AetherNavySurface = Color(0xFF0E1017)
val AetherNavyCard = Color(0xFF141720)
val AetherCyan = Color(0xFF22D3EE)
val AetherTeal = Color(0xFF2DD4BF)

val OledBlack = Color(0xFF000000)
val OledCard = Color(0xFF151822)
val OledCardBorder = Color(0xFF232838)
val AetherBlue = Color(0xFF0A84FF)
val AetherGreen = Color(0xFF30D158)
val AetherOrange = Color(0xFFFF9F0A)
val AetherRed = Color(0xFFFF453A)
val AetherPurple = Color(0xFFBF5AF2)

private val AetherColorScheme = darkColorScheme(
    primary = AetherBlue,
    onPrimary = Color.White,
    secondary = AetherCyan,
    onSecondary = Color(0xFF04202B),
    tertiary = AetherGreen,
    background = AetherNavyBg,
    onBackground = Color(0xFFF1F5F9),
    surface = AetherNavySurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = AetherNavyCard,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = OledCardBorder,
)

/** Aether Dynamic Obsidian OLED 控制中心主題 */
@Composable
fun AetherDynamicTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AetherColorScheme, content = content)
}
