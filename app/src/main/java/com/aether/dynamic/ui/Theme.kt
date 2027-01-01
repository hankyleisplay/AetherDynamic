package com.aether.dynamic.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aether.dynamic.island.AppThemeMode
import com.aether.dynamic.island.DevicePerformanceProfile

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
    bgTop = Color(0xFF080C15),
    bgBottom = Color(0xFF04060B),
    ambientOrbPrimary = Color(0xFF183D6B),
    ambientOrbSecondary = Color(0xFF0F4550),
    ambientOrbTertiary = Color(0xFF251E4E),
    glassFillTop = Color(0xB81E273A),
    glassFillBottom = Color(0xA6101624),
    glassElevatedFill = Color(0x36FFFFFF),
    glassSubtleFill = Color(0x16FFFFFF),
    glassSpecularTop = Color(0x2EFFFFFF),
    glassBorderTop = Color(0x45FFFFFF),
    glassBorderBottom = Color(0x16FFFFFF),
    glassShadowColor = Color(0x94000000),
    navBarFill = Color(0xD4121826),
    navBarBorder = Color(0x40FFFFFF),
    navActivePill = Color(0x303B9EFF),
    sheetSurface = Color(0xFF111622),
    textPrimary = Color(0xFFF3F6FC),
    textSecondary = Color(0xFFB5C0D2),
    textTertiary = Color(0xFF818EA3),
    accent = Color(0xFF2D95FF),
    accentSecondary = Color(0xFF38D4EC),
    accentSoft = Color(0x282D95FF),
    accentOnFill = Color.White,
    divider = Color(0x1CFFFFFF),
    previewStageTop = Color(0xFF131B2E),
    previewStageBottom = Color(0xFF0A0F1A),
    previewStageBorder = Color(0x2EFFFFFF),
)

val LightGlassPalette = AetherGlassPalette(
    isDark = false,
    bgTop = Color(0xFFF0F4FA),
    bgBottom = Color(0xFFE1EAF5),
    ambientOrbPrimary = Color(0xFFB4D4FA),
    ambientOrbSecondary = Color(0xFFB9EBE6),
    ambientOrbTertiary = Color(0xFFD6D0F7),
    glassFillTop = Color(0xD4FFFFFF),
    glassFillBottom = Color(0xB0F3F7FD),
    glassElevatedFill = Color(0xEBFFFFFF),
    glassSubtleFill = Color(0x140F172A),
    glassSpecularTop = Color(0xB8FFFFFF),
    glassBorderTop = Color(0xF0FFFFFF),
    glassBorderBottom = Color(0x240F172A),
    glassShadowColor = Color(0x261E293B),
    navBarFill = Color(0xDCF8FAFE),
    navBarBorder = Color(0xD9FFFFFF),
    navActivePill = Color(0x24007AFF),
    sheetSurface = Color(0xFFF5F8FD),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF425166),
    textTertiary = Color(0xFF64748B),
    accent = Color(0xFF007AFF),
    accentSecondary = Color(0xFF0891B2),
    accentSoft = Color(0x1E007AFF),
    accentOnFill = Color.White,
    divider = Color(0x180F172A),
    previewStageTop = Color(0xFF182236),
    previewStageBottom = Color(0xFF0E1422),
    previewStageBorder = Color(0x290F172A),
)

val LocalAetherGlassPalette = staticCompositionLocalOf { DarkGlassPalette }

object AetherGlassTheme {
    val palette: AetherGlassPalette
        @Composable get() = LocalAetherGlassPalette.current
    val motion: AetherMotionTokens
        @Composable get() = LocalAetherMotion.current
    val glassTier: LiquidGlassTier
        @Composable get() = LocalLiquidGlassTier.current
    val layout: AdaptiveLayoutSpec
        @Composable get() = LocalAdaptiveLayout.current
    val spacing: AetherSpacing get() = AetherSpacing
    val shapes: AetherShapes get() = AetherShapes
    val elevation: AetherElevation get() = AetherElevation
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
    onSurfaceVariant = Color(0xFFB5C0D2),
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
    onSurfaceVariant = Color(0xFF425166),
    outline = Color(0x260F172A),
)

private val AetherTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
        lineHeight = 36.sp,
    ),
    headlineSmall = TextStyle(
        fontSize = 23.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.25).sp,
        lineHeight = 31.sp,
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.05).sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 17.sp,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.05.sp,
        lineHeight = 16.sp,
    ),
)

/** Aether Dynamic Liquid Glass theme supporting System, Dark, Light, and adaptive performance/motion tokens. */
@Composable
fun AetherDynamicTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    performanceProfile: DevicePerformanceProfile = DevicePerformanceProfile.DEFAULT,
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
    val motion = remember(performanceProfile.isReduceMotion, performanceProfile.springStiffnessScale) {
        AetherMotionTokens(
            reduceMotion = performanceProfile.isReduceMotion,
            stiffnessScale = performanceProfile.springStiffnessScale,
        )
    }
    val glassTier = remember(performanceProfile.effectiveTier, performanceProfile.isReduceMotion) {
        AetherGlassTokens.resolveGlassTier(
            sdkInt = Build.VERSION.SDK_INT,
            renderTier = performanceProfile.effectiveTier,
            isReduceMotion = performanceProfile.isReduceMotion,
        )
    }

    CompositionLocalProvider(
        LocalAetherGlassPalette provides palette,
        LocalAetherMotion provides motion,
        LocalLiquidGlassTier provides glassTier,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AetherTypography,
            content = content,
        )
    }
}
