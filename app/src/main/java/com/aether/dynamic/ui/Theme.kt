package com.aether.dynamic.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 兼容既有引用的 Aether 色彩與 Apple OLED 深色控制台色票
val AetherNavyBg = Color(0xFF06070B)
val AetherNavySurface = Color(0xFF0E1017)
val AetherNavyCard = Color(0xFF141720)
val AetherCyan = Color(0xFF22D3EE)
val AetherTeal = Color(0xFF2DD4BF)

val OledBlack = Color(0xFF000000)
val OledCard = Color(0xFF151822)
val OledCardBorder = Color(0xFF232838)
val AppleBlue = Color(0xFF0A84FF)
val AppleGreen = Color(0xFF30D158)
val AppleOrange = Color(0xFFFF9F0A)
val AppleRed = Color(0xFFFF453A)
val ApplePurple = Color(0xFFBF5AF2)

private val AetherColorScheme = darkColorScheme(
    primary = AppleBlue,
    onPrimary = Color.White,
    secondary = AetherCyan,
    onSecondary = Color(0xFF04202B),
    tertiary = AppleGreen,
    background = AetherNavyBg,
    onBackground = Color(0xFFF1F5F9),
    surface = AetherNavySurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = AetherNavyCard,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = OledCardBorder,
)

/** Aether Dynamic Apple OLED 控制中心主題 */
@Composable
fun AetherDynamicTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AetherColorScheme, content = content)
}
