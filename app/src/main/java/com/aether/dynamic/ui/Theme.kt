package com.aether.dynamic.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aether.dynamic.island.AppThemeMode

// Core accent and semantic tokens preserved across themes
val AetherNavyBg = Color(0xFF06080F)
val AetherNavySurface = Color(0xFF0E1119)
val AetherNavyCard = Color(0xFF141824)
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

/** Multi-layer translucent Liquid Glass design tokens for Dark and Light appearances. */
@Immutable
data class AetherGlassPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val ambientOrbPrimary: Color,
    val ambientOrbSecondary: Color,
    val ambientOrbTertiary: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassElevatedFill: Color,
    val glassSubtleFill: Color,
    val glassSpecularTop: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val glassShadowColor: Color,
    val navBarFill: Color,
    val navBarBorder: Color,
    val navActivePill: Color,
    val sheetSurface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSecondary: Color,
    val accentSoft: Color,
    val accentOnFill: Color,
    val divider: Color,
    val previewStageTop: Color,
    val previewStageBottom: Color,
    val previewStageBorder: Color,
)

val DarkGlassPalette = AetherGlassPalette(
    isDark = true,
    bgTop = Color(0xFF090D16),
    bgBottom = Color(0xFF04060B),
    ambientOrbPrimary = Color(0xFF17365D),
    ambientOrbSecondary = Color(0xFF103E47),
    ambientOrbTertiary = Color(0xFF221F46),
    glassFillTop = Color(0xCC1A2130),
    glassFillBottom = Color(0xC2101521),
    glassElevatedFill = Color(0x33FFFFFF),
    glassSubtleFill = Color(0x14FFFFFF),
    glassSpecularTop = Color(0x28FFFFFF),
    glassBorderTop = Color(0x3DFFFFFF),
    glassBorderBottom = Color(0x14FFFFFF),
    glassShadowColor = Color(0x8A000000),
    navBarFill = Color(0xD8121723),
    navBarBorder = Color(0x38FFFFFF),
    navActivePill = Color(0x2E3B9EFF),
    sheetSurface = Color(0xFF111622),
    textPrimary = Color(0xFFF3F6FC),
    textSecondary = Color(0xFFB3BED0),
    textTertiary = Color(0xFF7B879B),
    accent = Color(0xFF2D95FF),
    accentSecondary = Color(0xFF38D4EC),
    accentSoft = Color(0x262D95FF),
    accentOnFill = Color.White,
    divider = Color(0x1AFFFFFF),
    previewStageTop = Color(0xFF131B2E),
    previewStageBottom = Color(0xFF0B101C),
    previewStageBorder = Color(0x2BFFFFFF),
)

val LightGlassPalette = AetherGlassPalette(
    isDark = false,
    bgTop = Color(0xFFF2F5FA),
    bgBottom = Color(0xFFE4ECF5),
    ambientOrbPrimary = Color(0xFFBDD9FA),
    ambientOrbSecondary = Color(0xFFC3ECE8),
    ambientOrbTertiary = Color(0xFFD9D5F7),
    glassFillTop = Color(0xD9FFFFFF),
    glassFillBottom = Color(0xB8F4F7FC),
    glassElevatedFill = Color(0xE6FFFFFF),
    glassSubtleFill = Color(0x120F172A),
    glassSpecularTop = Color(0xA6FFFFFF),
    glassBorderTop = Color(0xE6FFFFFF),
    glassBorderBottom = Color(0x260F172A),
    glassShadowColor = Color(0x241E293B),
    navBarFill = Color(0xD9F8FAFE),
    navBarBorder = Color(0xCCFFFFFF),
    navActivePill = Color(0x22007AFF),
    sheetSurface = Color(0xFFF5F7FB),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textTertiary = Color(0xFF64748B),
    accent = Color(0xFF007AFF),
    accentSecondary = Color(0xFF0891B2),
    accentSoft = Color(0x1C007AFF),
    accentOnFill = Color.White,
    divider = Color(0x170F172A),
    previewStageTop = Color(0xFF1A2438),
    previewStageBottom = Color(0xFF0F1624),
    previewStageBorder = Color(0x260F172A),
)

val LocalAetherGlassPalette = staticCompositionLocalOf { DarkGlassPalette }

object AetherGlassTheme {
    val palette: AetherGlassPalette
        @Composable get() = LocalAetherGlassPalette.current
}

private val AetherDarkColorScheme = darkColorScheme(
    primary = Color(0xFF2D95FF),
    onPrimary = Color.White,
    secondary = Color(0xFF38D4EC),
    onSecondary = Color(0xFF04202B),
    tertiary = AetherGreen,
    background = Color(0xFF06080F),
    onBackground = Color(0xFFF3F6FC),
    surface = Color(0xFF111622),
    onSurface = Color(0xFFF3F6FC),
    surfaceVariant = Color(0xFF181F2D),
    onSurfaceVariant = Color(0xFFB3BED0),
    outline = Color(0x33FFFFFF),
)

private val AetherLightColorScheme = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color.White,
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    tertiary = Color(0xFF1FA84B),
    background = Color(0xFFEEF2F8),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF8FAFE),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE7EDF6),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0x260F172A),
)

private val AetherTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        lineHeight = 36.sp,
    ),
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        lineHeight = 30.sp,
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp,
        lineHeight = 16.sp,
    ),
)

/** Aether Dynamic Liquid Glass theme supporting System, Dark, and Light appearances. */
@Composable
fun AetherDynamicTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }
    val palette = if (useDark) DarkGlassPalette else LightGlassPalette
    val colorScheme = if (useDark) AetherDarkColorScheme else AetherLightColorScheme

    CompositionLocalProvider(LocalAetherGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AetherTypography,
            content = content,
        )
    }
}
