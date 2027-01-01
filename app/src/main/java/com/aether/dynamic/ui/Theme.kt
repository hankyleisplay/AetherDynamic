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
    bgTop = Color(0xFF0A0C11),
    bgBottom = Color(0xFF050609),
    ambientOrbPrimary = Color(0xFF1F2A3A),
    ambientOrbSecondary = Color(0xFF1B2B2E),
    ambientOrbTertiary = Color(0xFF232231),
    glassFillTop = Color(0xC21A1F29),
    glassFillBottom = Color(0xAA10141C),
    glassElevatedFill = Color(0x2EFFFFFF),
    glassSubtleFill = Color(0x12FFFFFF),
    glassSpecularTop = Color(0x28FFFFFF),
    glassBorderTop = Color(0x3EFFFFFF),
    glassBorderBottom = Color(0x14FFFFFF),
    glassShadowColor = Color(0x9C000000),
    navBarFill = Color(0xD811151D),
    navBarBorder = Color(0x38FFFFFF),
    navActivePill = Color(0x282D95FF),
    sheetSurface = Color(0xFF11151D),
    textPrimary = Color(0xFFF4F6FA),
    textSecondary = Color(0xFFB3BCCB),
    textTertiary = Color(0xFF808B9E),
    accent = Color(0xFF2D95FF),
    accentSecondary = Color(0xFF38C9E0),
    accentSoft = Color(0x222D95FF),
    accentOnFill = Color.White,
    divider = Color(0x18FFFFFF),
    previewStageTop = Color(0xFF11141C),
    previewStageBottom = Color(0xFF080A0F),
    previewStageBorder = Color(0x26FFFFFF),
)

val LightGlassPalette = AetherGlassPalette(
    isDark = false,
    bgTop = Color(0xFFF5F6F9),
    bgBottom = Color(0xFFECEFF4),
    ambientOrbPrimary = Color(0xFFDCE4F0),
    ambientOrbSecondary = Color(0xFFDCECEB),
    ambientOrbTertiary = Color(0xFFE4E2F0),
    glassFillTop = Color(0xE6FFFFFF),
    glassFillBottom = Color(0xC8F7F9FC),
    glassElevatedFill = Color(0xF2FFFFFF),
    glassSubtleFill = Color(0x0E0F172A),
    glassSpecularTop = Color(0xC2FFFFFF),
    glassBorderTop = Color(0xFAFFFFFF),
    glassBorderBottom = Color(0x1F0F172A),
    glassShadowColor = Color(0x1F1E293B),
    navBarFill = Color(0xE6FAFBFE),
    navBarBorder = Color(0xE0FFFFFF),
    navActivePill = Color(0x1A007AFF),
    sheetSurface = Color(0xFFF6F7FA),
    textPrimary = Color(0xFF10151F),
    textSecondary = Color(0xFF475366),
    textTertiary = Color(0xFF6B778A),
    accent = Color(0xFF0A78F0),
    accentSecondary = Color(0xFF0E8FA3),
    accentSoft = Color(0x180A78F0),
    accentOnFill = Color.White,
    divider = Color(0x140F172A),
    previewStageTop = Color(0xFF161A24),
    previewStageBottom = Color(0xFF0B0E15),
    previewStageBorder = Color(0x240F172A),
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
