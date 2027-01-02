package com.aether.dynamic.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Navigation destination descriptor shared between floating bottom bar and tablet rail. */
data class NavTabSpec<T>(
    val tab: T,
    val icon: ImageVector,
    val label: String,
)

/** Tactile button emphasis variants for the Aether Design System. */
enum class LiquidGlassButtonVariant {
    PRIMARY,
    SECONDARY,
    DESTRUCTIVE,
}

/**
 * Full-bleed atmospheric Liquid Glass backdrop with soft static radial light wells.
 * Drawn once via `drawBehind` with zero idle GPU animation burn.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = AetherGlassTheme.palette
    val lightShift = LocalGlassLightShift.current
    val glassTier = LocalLiquidGlassTier.current
    val ambientBackdrop = rememberLiquidGlassBackdropState()
    Box(modifier = modifier.fillMaxSize()) {
        LiquidGlassBackdropSource(
            state = ambientBackdrop,
            enabled = glassTier != LiquidGlassTier.FROSTED_STATIC,
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(palette.bgTop, palette.bgBottom),
                        ),
                    )
                    val w = size.width
                    val h = size.height
                    val drift = kotlin.math.sin(lightShift.toDouble()).toFloat() * 0.04f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.ambientOrbPrimary.copy(alpha = if (palette.isDark) 0.42f else 0.38f),
                                Color.Transparent,
                            ),
                            center = Offset(w * (0.14f + drift), h * 0.09f),
                            radius = w.coerceAtLeast(h) * 0.58f,
                        ),
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.ambientOrbSecondary.copy(alpha = if (palette.isDark) 0.30f else 0.28f),
                                Color.Transparent,
                            ),
                            center = Offset(w * (0.88f - drift), h * 0.26f),
                            radius = w.coerceAtLeast(h) * 0.48f,
                        ),
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.ambientOrbTertiary.copy(alpha = if (palette.isDark) 0.24f else 0.24f),
                                Color.Transparent,
                            ),
                            center = Offset(w * 0.50f, h * 0.88f),
                            radius = w.coerceAtLeast(h) * 0.54f,
                        ),
                    )
                },
        ) {}
        CompositionLocalProvider(LocalGlassBackdropState provides ambientBackdrop) {
            content()
        }
    }
}

/**
 * Optical Liquid Glass card built on [LiquidGlassSurface] with CJK-friendly headers
 * that give titles room and prevent cramped wrapping beside trailing badges.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    trailingBadge: (@Composable () -> Unit)? = null,
    cornerRadius: Dp = 24.dp,
    contentPadding: Dp = AetherSpacing.cardPadding,
    elevated: Boolean = false,
    accentTint: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = AetherGlassTheme.palette
    val shape = liquidGlassRoundedShape(cornerRadius)
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        cornerRadiusDp = cornerRadius,
        elevated = elevated,
        accentTint = accentTint,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
        ) {
            if (!title.isNullOrBlank() || trailingBadge != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.weight(1f)) {
                        if (!title.isNullOrBlank()) {
                            Text(
                                text = title,
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 21.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                            )
                        }
                    }
                    trailingBadge?.invoke()
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}

/** Native tactile Liquid Glass button with spring compression, optical rim, and contrast-aware ink. */
@Composable
fun LiquidGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: LiquidGlassButtonVariant = LiquidGlassButtonVariant.SECONDARY,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    compact: Boolean = false,
) {
    val palette = AetherGlassTheme.palette
    val motion = AetherGlassTheme.motion
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressFraction by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = motion.pressSpring(),
        label = "glassBtnPress",
    )
    val scale = if (motion.reduceMotion) 1f else (1f - 0.036f * pressFraction)
    val shape = AetherShapes.button

    val fillBrush = when (variant) {
        LiquidGlassButtonVariant.PRIMARY -> if (enabled) {
            Brush.verticalGradient(
                listOf(
                    palette.accent.copy(alpha = 0.98f),
                    palette.accent.copy(red = palette.accent.red * 0.86f, green = palette.accent.green * 0.88f, blue = palette.accent.blue),
                ),
            )
        } else {
            Brush.verticalGradient(listOf(palette.glassSubtleFill, palette.glassSubtleFill))
        }
        LiquidGlassButtonVariant.DESTRUCTIVE -> if (enabled) {
            Brush.verticalGradient(
                listOf(
                    AetherRed.copy(alpha = if (palette.isDark) 0.24f else 0.14f),
                    AetherRed.copy(alpha = if (palette.isDark) 0.16f else 0.10f),
                ),
            )
        } else {
            Brush.verticalGradient(listOf(palette.glassSubtleFill, palette.glassSubtleFill))
        }
        LiquidGlassButtonVariant.SECONDARY -> Brush.verticalGradient(
            listOf(
                palette.glassElevatedFill.copy(alpha = if (palette.isDark) 0.18f else 0.90f),
                palette.glassSubtleFill,
            ),
        )
    }

    val borderColor = when (variant) {
        LiquidGlassButtonVariant.PRIMARY -> if (enabled) Color.White.copy(alpha = 0.32f) else palette.divider
        LiquidGlassButtonVariant.DESTRUCTIVE -> if (enabled) AetherRed.copy(alpha = 0.48f) else palette.divider
        LiquidGlassButtonVariant.SECONDARY -> if (enabled) palette.glassBorderTop.copy(alpha = if (palette.isDark) 0.28f else 0.85f) else palette.divider
    }

    val fgColor = when (variant) {
        LiquidGlassButtonVariant.PRIMARY -> if (enabled) {
            AetherGlassTokens.resolveContrastColor(palette.accent, Color(0xFF0F172A), Color.White)
        } else {
            palette.textTertiary
        }
        LiquidGlassButtonVariant.DESTRUCTIVE -> if (enabled) {
            if (palette.isDark) Color(0xFFFF7A72) else Color(0xFFD92D20)
        } else {
            palette.textTertiary
        }
        LiquidGlassButtonVariant.SECONDARY -> if (enabled) palette.textPrimary else palette.textTertiary
    }

    val minHeight = if (compact) 40.dp else 44.dp
    val pad = if (compact) PaddingValues(horizontal = 14.dp, vertical = 8.dp) else PaddingValues(horizontal = 16.dp, vertical = 10.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .then(
                if (scale < 0.999f) {
                    Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                } else {
                    Modifier
                },
            )
            .then(
                if (variant == LiquidGlassButtonVariant.PRIMARY && enabled) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = palette.accent.copy(alpha = 0.32f),
                        spotColor = palette.accent.copy(alpha = 0.40f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(fillBrush)
            .border(width = 0.9.dp, color = borderColor, shape = shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .then(if (enabled) Modifier else Modifier.alpha(0.72f))
            .drawBehind {
                if (enabled) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (variant == LiquidGlassButtonVariant.PRIMARY) 0.22f else 0.14f),
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = size.height * 0.48f,
                        ),
                    )
                }
            }
            .padding(pad),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp),
                )
            }
            Text(
                text = text,
                color = fgColor,
                fontSize = if (compact) 12.5.sp else 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Native optical Liquid Glass toggle switch replacing plain Material Switch.
 * Features a recessed frosted track and spring-sliding specular glass thumb with gentle press stretch.
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = AetherGlassTheme.palette
    val motion = AetherGlassTheme.motion
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val trackColor by animateColorAsState(
        targetValue = when {
            checked && enabled -> palette.accent
            checked -> palette.accent.copy(alpha = 0.45f)
            else -> if (palette.isDark) Color(0x28FFFFFF) else Color(0x200F172A)
        },
        animationSpec = motion.fadeSpec(),
        label = "glassSwitchTrack",
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (pressed && enabled && !motion.reduceMotion) 28.dp else 24.dp,
        animationSpec = motion.pressSpring(),
        label = "glassSwitchThumbW",
    )
    val thumbOffsetX by animateDpAsState(
        targetValue = if (checked) (52.dp - thumbWidth - 4.dp) else 4.dp,
        animationSpec = motion.toggleSpring(),
        label = "glassSwitchOffset",
    )

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .size(width = 52.dp, height = 31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = 0.85.dp,
                color = if (checked) Color.White.copy(alpha = 0.28f) else palette.divider,
                shape = CircleShape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .alpha(if (enabled) 1f else 0.55f),
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetX.roundToPx(), 0) }
                .size(width = thumbWidth, height = 23.dp)
                .shadow(
                    elevation = 4.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.30f),
                )
                .clip(CircleShape)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(Color.White, Color(0xFFEAF0FA)),
                    ),
                )
                .border(0.6.dp, Color.White.copy(alpha = 0.9f), CircleShape),
        )
    }
}

/** Sleek optical glass capsule pill used for statuses, refresh rates, and compact permission chips. */
@Composable
fun LiquidGlassCapsule(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color? = null,
    active: Boolean = false,
    showDot: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val palette = AetherGlassTheme.palette
    val motion = AetherGlassTheme.motion
    val resolvedTint = tint ?: palette.accent
    val bg by animateColorAsState(
        targetValue = if (active) resolvedTint.copy(alpha = if (palette.isDark) 0.18f else 0.14f)
        else palette.glassSubtleFill,
        animationSpec = motion.fadeSpec(),
        label = "capsuleBg",
    )
    val fg = if (active) {
        if (palette.isDark) resolvedTint
        else resolvedTint.copy(
            red = resolvedTint.red * 0.62f,
            green = resolvedTint.green * 0.66f,
            blue = resolvedTint.blue * 0.62f,
        )
    } else {
        palette.textSecondary
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 0.8.dp,
                color = if (active) resolvedTint.copy(alpha = 0.40f) else palette.divider,
                shape = CircleShape,
            )
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        if (showDot) {
            Box(
                Modifier
                    .size(6.5.dp)
                    .clip(CircleShape)
                    .background(if (active) resolvedTint else palette.textTertiary),
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.5.dp),
            )
        }
        Text(
            text = text,
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Compact translucent status capsule built on [LiquidGlassCapsule]. */
@Composable
fun LiquidGlassStatusPill(
    text: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    activeColor: Color = AetherGreen,
) {
    LiquidGlassCapsule(
        text = text,
        tint = activeColor,
        active = active,
        showDot = true,
        modifier = modifier,
    )
}

/** Floating optical glass modal dialog adapting cleanly across phones and tablets. */
@Composable
fun LiquidGlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    headerTrailing: (@Composable RowScope.() -> Unit)? = null,
    closeContentDescription: String = "Close",
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = AetherGlassTheme.palette
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (palette.isDark) 0.52f else 0.30f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest,
                )
                .padding(horizontal = 18.dp, vertical = 24.dp),
        ) {
            LiquidGlassSurface(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = 680.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = AetherShapes.dialog,
                cornerRadiusDp = 28.dp,
                elevated = true,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = palette.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = subtitle,
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                )
                            }
                        }
                        headerTrailing?.invoke(this)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.glassSubtleFill)
                                .border(0.75.dp, palette.divider, CircleShape)
                                .clickable(onClick = onDismissRequest),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = closeContentDescription,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    content()
                    if (actions != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                            content = actions,
                        )
                    }
                }
            }
        }
    }
}

/** Floating translucent Liquid Glass pill navigation bar for compact phones. */
@Composable
fun <T> LiquidGlassBottomBar(
    items: List<NavTabSpec<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherGlassTheme.palette
    val motion = AetherGlassTheme.motion
    val shape = AetherShapes.navBar
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = shape,
            cornerRadiusDp = 30.dp,
            tier = GlassSurfaceTier.FLOATING,
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.navBarFill.copy(alpha = if (LocalGlassBackdropState.current != null && LocalLiquidGlassTier.current != LiquidGlassTier.FROSTED_STATIC) 0.24f else 0.62f))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
            ) {
                items.forEach { spec ->
                    val isSelected = spec.tab == selected
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed && !motion.reduceMotion) 0.92f else 1f,
                        animationSpec = motion.pressSpring(),
                        label = "navItemScale",
                    )
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) palette.navActivePill else Color.Transparent,
                        animationSpec = motion.fadeSpec(),
                        label = "navPillBg",
                    )
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) palette.accent else palette.textSecondary,
                        animationSpec = motion.fadeSpec(),
                        label = "navPillFg",
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 50.dp)
                            .then(
                                if (pressScale < 0.999f) {
                                    Modifier.graphicsLayer {
                                        scaleX = pressScale
                                        scaleY = pressScale
                                    }
                                } else {
                                    Modifier
                                },
                            )
                            .clip(RoundedCornerShape(24.dp))
                            .background(bg)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                            ) { onSelect(spec.tab) }
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                    ) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = spec.label,
                            tint = fg,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = spec.label,
                            color = fg,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Three-mode collapsible Liquid Glass navigation sidebar for medium/expanded screens
 * (tablets, foldables, landscape, and wide split-screen windows):
 * - [NavigationSidebarMode.EXPANDED] (`212dp`): Launcher icon + brand title + icon & full label
 * - [NavigationSidebarMode.COMPACT] (`76dp`): Launcher icon + centered icon-only destinations
 * - [NavigationSidebarMode.COLLAPSED] (`0dp`): Completely collapsed so main content reclaims full width
 *
 * Uses the real installed launcher icon via [LauncherAppIcon] and honors Reduce Motion.
 */
@Composable
fun <T> LiquidGlassNavigationSidebar(
    items: List<NavTabSpec<T>>,
    selected: T,
    mode: NavigationSidebarMode,
    strings: AppStrings,
    onSelect: (T) -> Unit,
    onModeChange: (NavigationSidebarMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherGlassTheme.palette
    val motion = AetherGlassTheme.motion
    val shape = AetherShapes.navRail
    val isExpanded = mode == NavigationSidebarMode.EXPANDED
    val isCollapsed = mode == NavigationSidebarMode.COLLAPSED

    val animatedWidth by animateDpAsState(
        targetValue = NavigationSidebarSpec.widthDp(mode).dp,
        animationSpec = motion.layoutSpring(),
        label = "sidebarWidth",
    )
    val animatedStartPad by animateDpAsState(
        targetValue = if (isCollapsed) 0.dp else 10.dp,
        animationSpec = motion.layoutSpring(),
        label = "sidebarStartPad",
    )

    if (animatedWidth > 1.dp) {
        Box(
            modifier = modifier
                .width(animatedWidth + animatedStartPad)
                .fillMaxHeight()
                .clipToBounds()
                .padding(start = animatedStartPad, top = 8.dp, bottom = 8.dp),
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .width(animatedWidth.coerceAtLeast(1.dp))
                    .fillMaxHeight(),
                shape = shape,
                cornerRadiusDp = 26.dp,
                tier = GlassSurfaceTier.FLOATING,
            ) {
                Column(
                    horizontalAlignment = if (isExpanded) Alignment.Start else Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.navBarFill.copy(alpha = 0.58f))
                        .padding(horizontal = if (isExpanded) 12.dp else 8.dp, vertical = 14.dp),
                ) {
                    // Brand header synced directly to the installed Adaptive Launcher Icon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isExpanded) 4.dp else 0.dp),
                    ) {
                        if (!isExpanded) {
                            Spacer(Modifier.weight(1f))
                        }
                        LauncherAppIcon(
                            size = if (isExpanded) 36.dp else 38.dp,
                            contentDescription = "Aether Dynamic",
                        )
                        if (isExpanded) {
                            Text(
                                text = "Aether Dynamic",
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.25).sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    items.forEach { spec ->
                        val isSelected = spec.tab == selected
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        val pressScale by animateFloatAsState(
                            targetValue = if (pressed && !motion.reduceMotion) 0.94f else 1f,
                            animationSpec = motion.pressSpring(),
                            label = "railItemScale",
                        )
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) palette.navActivePill else Color.Transparent,
                            animationSpec = motion.fadeSpec(),
                            label = "railBg",
                        )
                        val fg by animateColorAsState(
                            targetValue = if (isSelected) palette.accent else palette.textSecondary,
                            animationSpec = motion.fadeSpec(),
                            label = "railFg",
                        )
                        val itemModifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = if (isExpanded) 48.dp else 52.dp)
                            .then(
                                if (pressScale < 0.999f) {
                                    Modifier.graphicsLayer {
                                        scaleX = pressScale
                                        scaleY = pressScale
                                    }
                                } else {
                                    Modifier
                                },
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .semantics {
                                this.selected = isSelected
                            }
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Tab,
                            ) { onSelect(spec.tab) }

                        if (isExpanded) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = itemModifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = spec.label,
                                    color = fg,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = itemModifier.padding(vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = spec.label,
                                    tint = fg,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    // Bottom mode controls (44dp minimum touch targets with bilingual a11y labels)
                    if (isExpanded) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SidebarModeIconButton(
                                icon = Icons.Filled.ChevronLeft,
                                contentDescription = strings.sidebarCompactDesc,
                                onClick = { onModeChange(NavigationSidebarMode.COMPACT) },
                                modifier = Modifier.weight(1f),
                            )
                            SidebarModeIconButton(
                                icon = Icons.Filled.KeyboardDoubleArrowLeft,
                                contentDescription = strings.sidebarCollapseDesc,
                                onClick = { onModeChange(NavigationSidebarMode.COLLAPSED) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SidebarModeIconButton(
                                icon = Icons.Filled.ChevronRight,
                                contentDescription = strings.sidebarExpandDesc,
                                onClick = { onModeChange(NavigationSidebarMode.EXPANDED) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            SidebarModeIconButton(
                                icon = Icons.Filled.ChevronLeft,
                                contentDescription = strings.sidebarCollapseDesc,
                                onClick = { onModeChange(NavigationSidebarMode.COLLAPSED) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarModeIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherGlassTheme.palette
    val motion = AetherGlassTheme.motion
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !motion.reduceMotion) 0.92f else 1f,
        animationSpec = motion.pressSpring(),
        label = "sidebarModeBtnScale",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .then(
                if (pressScale < 0.999f) {
                    Modifier.graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                } else {
                    Modifier
                },
            )
            .clip(RoundedCornerShape(14.dp))
            .background(palette.glassSubtleFill)
            .border(0.75.dp, palette.glassBorderTop, RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.textSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Compact floating glass pill handle shown in a dedicated top row when the tablet sidebar
 * is in [NavigationSidebarMode.COLLAPSED] mode so users can re-open it without overlapping cards.
 */
@Composable
fun LiquidGlassSidebarExpandHandle(
    strings: AppStrings,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherGlassTheme.palette
    LiquidGlassSurface(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp),
        shape = CircleShape,
        cornerRadiusDp = 22.dp,
        tier = GlassSurfaceTier.FLOATING,
        onClick = onExpand,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Menu,
                contentDescription = strings.sidebarOpenDesc,
                tint = palette.textPrimary,
                modifier = Modifier.size(20.dp),
            )
            LauncherAppIcon(
                size = 24.dp,
                contentDescription = null,
            )
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Tactile translucent glass selection chip with spring press compression. */
@Composable
fun LiquidGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    fullWidth: Boolean = false,
) {
    val palette = AetherGlassTheme.palette
    val motion = AetherGlassTheme.motion
    val shape = AetherShapes.chip
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !motion.reduceMotion) 0.955f else 1f,
        animationSpec = motion.pressSpring(),
        label = "chipScale",
    )
    val bg by animateColorAsState(
        targetValue = if (selected) palette.accentSoft else palette.glassSubtleFill,
        animationSpec = motion.fadeSpec(),
        label = "chipBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = 0.65f) else palette.divider,
        animationSpec = motion.fadeSpec(),
        label = "chipBorder",
    )
    Column(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .then(
                if (pressScale < 0.999f) {
                    Modifier.graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(bg)
            .border(width = 0.95.dp, color = borderColor, shape = shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 13.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            color = if (selected) palette.accent else palette.textPrimary,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
        }
    }
}

/** Horizontally scrollable strip of translucent glass chips. */
@Composable
fun <T> LiquidGlassChipRow(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.horizontalScroll(rememberScrollState()),
    ) {
        items.forEach { item ->
            LiquidGlassChip(
                label = labelOf(item),
                selected = item == selected,
                onClick = { onSelect(item) },
            )
        }
    }
}

/** Glass switch row built with native [LiquidGlassSwitch] and balanced CJK/Latin line spacing. */
@Composable
fun LiquidGlassToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = AetherGlassTheme.palette
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = description,
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
            }
            LiquidGlassSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
        if (showDivider) {
            HorizontalDivider(color = palette.divider, thickness = 0.75.dp)
        }
    }
}

/** Glass slider with tabular numeric capsule badge. */
@Composable
fun LiquidGlassSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherGlassTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = label,
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            LiquidGlassCapsule(
                text = valueText,
                active = true,
                tint = palette.accent,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.divider,
            ),
        )
    }
}

/** Permission checklist row with single-line CJK-safe title, status pill, and compact trigger. */
@Composable
fun LiquidGlassPermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    enabledLabel: String,
    setupLabel: String,
    onClick: () -> Unit,
    showDivider: Boolean = false,
) {
    val palette = AetherGlassTheme.palette
    Column(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(AetherShapes.chip)
                .clickable(onClick = onClick)
                .padding(vertical = 9.dp, horizontal = 2.dp),
        ) {
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (granted) AetherGreen else palette.textTertiary,
                modifier = Modifier.size(21.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
            }
            if (granted) {
                LiquidGlassCapsule(
                    text = enabledLabel,
                    active = true,
                    tint = AetherGreen,
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accentSoft)
                        .border(0.75.dp, palette.accent.copy(alpha = 0.35f), CircleShape)
                        .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                ) {
                    Text(
                        text = setupLabel,
                        color = palette.accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(color = palette.divider, thickness = 0.75.dp)
        }
    }
}

/** Subtle informational / limitation / feedback banner inside cards. */
@Composable
fun LiquidGlassInfoBanner(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    val palette = AetherGlassTheme.palette
    val resolvedTint = tint ?: palette.accent
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(AetherShapes.chip)
            .background(resolvedTint.copy(alpha = if (palette.isDark) 0.12f else 0.09f))
            .border(
                width = 0.8.dp,
                color = resolvedTint.copy(alpha = 0.30f),
                shape = AetherShapes.chip,
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = resolvedTint,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp),
        )
        Text(
            text = text,
            color = palette.textSecondary,
            fontSize = 11.5.sp,
            lineHeight = 17.sp,
        )
    }
}
