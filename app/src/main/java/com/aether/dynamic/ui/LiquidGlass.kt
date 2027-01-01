package com.aether.dynamic.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Navigation destination descriptor shared between floating bottom bar and tablet rail. */
data class NavTabSpec<T>(
    val tab: T,
    val icon: ImageVector,
    val label: String,
)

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
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.bgTop, palette.bgBottom),
                    ),
                )
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.ambientOrbPrimary.copy(alpha = if (palette.isDark) 0.56f else 0.72f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.14f, h * 0.08f),
                        radius = w.coerceAtLeast(h) * 0.58f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.ambientOrbSecondary.copy(alpha = if (palette.isDark) 0.42f else 0.55f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.90f, h * 0.24f),
                        radius = w.coerceAtLeast(h) * 0.46f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.ambientOrbTertiary.copy(alpha = if (palette.isDark) 0.34f else 0.48f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.52f, h * 0.88f),
                        radius = w.coerceAtLeast(h) * 0.52f,
                    ),
                )
            },
    ) {
        content()
    }
}

/**
 * Layered translucent Liquid Glass surface with vertical optical sheen, top-lit hairline
 * rim gradient, and calm natural elevation shadow.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    trailingBadge: (@Composable () -> Unit)? = null,
    cornerRadius: Dp = 24.dp,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = AetherGlassTheme.palette
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.isDark) 12.dp else 10.dp,
                shape = shape,
                ambientColor = palette.glassShadowColor,
                spotColor = palette.glassShadowColor,
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.glassFillTop, palette.glassFillBottom),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(palette.glassBorderTop, palette.glassBorderBottom),
                ),
                shape = shape,
            )
            .drawBehind {
                // Soft optical specular glaze across the upper band of the glass pane
                val glazeHeight = (size.height * 0.34f).coerceAtMost(96.dp.toPx())
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.glassSpecularTop, Color.Transparent),
                        startY = 0f,
                        endY = glazeHeight,
                    ),
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
        ) {
            if (!title.isNullOrBlank() || trailingBadge != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.weight(1f)) {
                        if (!title.isNullOrBlank()) {
                            Text(
                                text = title,
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.1).sp,
                            )
                        }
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
                    trailingBadge?.invoke()
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}

/** Compact translucent status capsule (e.g., Active / Standby, 120Hz, Game Mode). */
@Composable
fun LiquidGlassStatusPill(
    text: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    activeColor: Color = AetherGreen,
) {
    val palette = AetherGlassTheme.palette
    val bg by animateColorAsState(
        targetValue = if (active) activeColor.copy(alpha = if (palette.isDark) 0.18f else 0.14f)
        else palette.glassSubtleFill,
        animationSpec = tween(220),
        label = "statusPillBg",
    )
    val fg = if (active) {
        if (palette.isDark) activeColor else activeColor.copy(red = activeColor.red * 0.65f, green = activeColor.green * 0.70f, blue = activeColor.blue * 0.65f)
    } else {
        palette.textSecondary
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 0.75.dp,
                color = if (active) activeColor.copy(alpha = 0.38f) else palette.divider,
                shape = CircleShape,
            )
            .padding(horizontal = 11.dp, vertical = 5.dp),
    ) {
        Box(
            Modifier
                .size(6.5.dp)
                .clip(CircleShape)
                .background(if (active) activeColor else palette.textTertiary),
        )
        Text(
            text = text,
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Hero master control card kept crisp and compact so Start/Stop always sit above the fold. */
@Composable
fun LiquidGlassHeroControlCard(
    statusMessage: String,
    startLabel: String,
    stopLabel: String,
    canStart: Boolean,
    running: Boolean,
    stopEnabled: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherGlassTheme.palette
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 26.dp,
        contentPadding = 16.dp,
    ) {
        Text(
            text = statusMessage,
            color = palette.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 19.sp,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = onStart,
                enabled = canStart && !running,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.accentOnFill,
                    disabledContainerColor = palette.glassSubtleFill,
                    disabledContentColor = palette.textTertiary,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
            ) {
                Text(
                    text = startLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onStop,
                enabled = stopEnabled,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (stopEnabled) AetherRed.copy(alpha = 0.55f) else palette.divider,
                ),
                modifier = Modifier
                    .weight(0.62f)
                    .height(46.dp),
            ) {
                Text(
                    text = stopLabel,
                    color = if (stopEnabled) {
                        if (palette.isDark) palette.textPrimary else AetherRed
                    } else {
                        palette.textTertiary
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (palette.isDark) 18.dp else 14.dp,
                    shape = shape,
                    ambientColor = palette.glassShadowColor,
                    spotColor = palette.glassShadowColor,
                )
                .clip(shape)
                .background(palette.navBarFill)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.navBarBorder, palette.glassBorderBottom),
                    ),
                    shape = shape,
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            items.forEach { spec ->
                val isSelected = spec.tab == selected
                val bg by animateColorAsState(
                    targetValue = if (isSelected) palette.navActivePill else Color.Transparent,
                    animationSpec = tween(200),
                    label = "navPillBg",
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) palette.accent else palette.textSecondary,
                    animationSpec = tween(200),
                    label = "navPillFg",
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(bg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(spec.tab) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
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
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Frosted vertical navigation rail for tablets and landscape screens. */
@Composable
fun <T> LiquidGlassNavRail(
    items: List<NavTabSpec<T>>,
    selected: T,
    running: Boolean,
    statusLabel: String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherGlassTheme.palette
    val shape = RoundedCornerShape(26.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .width(96.dp)
            .fillMaxHeight()
            .padding(start = 14.dp, top = 14.dp, bottom = 14.dp)
            .shadow(
                elevation = if (palette.isDark) 16.dp else 12.dp,
                shape = shape,
                ambientColor = palette.glassShadowColor,
                spotColor = palette.glassShadowColor,
            )
            .clip(shape)
            .background(palette.navBarFill)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(palette.navBarBorder, palette.glassBorderBottom),
                ),
                shape = shape,
            )
            .padding(horizontal = 8.dp, vertical = 14.dp),
    ) {
        // Brand emblem capsule
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(palette.accent, palette.accentSecondary),
                    ),
                ),
        ) {
            Box(
                Modifier
                    .width(22.dp)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.85f)),
            )
        }
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (running) AetherGreen else palette.textTertiary.copy(alpha = 0.6f)),
        )
        Text(
            text = statusLabel,
            color = if (running) AetherGreen else palette.textTertiary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(12.dp))
        items.forEach { spec ->
            val isSelected = spec.tab == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) palette.navActivePill else Color.Transparent,
                animationSpec = tween(200),
                label = "railBg",
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) palette.accent else palette.textSecondary,
                animationSpec = tween(200),
                label = "railFg",
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onSelect(spec.tab) }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.label,
                    tint = fg,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = spec.label,
                    color = fg,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Tactile translucent glass selection chip. */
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
    val shape = RoundedCornerShape(14.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) palette.accentSoft else palette.glassSubtleFill,
        animationSpec = tween(180),
        label = "chipBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = 0.65f) else palette.divider,
        animationSpec = tween(180),
        label = "chipBorder",
    )
    Column(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .clip(shape)
            .background(bg)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            color = if (selected) palette.accent else palette.textPrimary,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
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

/** Glass switch row with calm typography and balanced vertical breathing room. */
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
                .padding(vertical = 7.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = description,
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = palette.accent,
                    uncheckedThumbColor = if (palette.isDark) Color(0xFFD5DCE8) else Color.White,
                    uncheckedTrackColor = palette.glassSubtleFill,
                    uncheckedBorderColor = palette.divider,
                ),
            )
        }
        if (showDivider) {
            HorizontalDivider(color = palette.divider, thickness = 0.75.dp)
        }
    }
}

/** Glass slider with tabular numeric badge. */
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
                modifier = Modifier.weight(1f),
            )
            Surface(
                color = palette.accentSoft,
                shape = CircleShape,
            ) {
                Text(
                    text = valueText,
                    color = palette.accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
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

/** Permission checklist row with clear grant badge and action trigger. */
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
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 8.dp, horizontal = 2.dp),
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
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = description,
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                )
            }
            if (granted) {
                Surface(
                    color = AetherGreen.copy(alpha = if (palette.isDark) 0.16f else 0.14f),
                    shape = CircleShape,
                ) {
                    Text(
                        text = enabledLabel,
                        color = if (palette.isDark) AetherGreen else Color(0xFF15803D),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accentSoft)
                        .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                ) {
                    Text(
                        text = setupLabel,
                        color = palette.accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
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
            .clip(RoundedCornerShape(14.dp))
            .background(resolvedTint.copy(alpha = if (palette.isDark) 0.12f else 0.09f))
            .border(
                width = 0.75.dp,
                color = resolvedTint.copy(alpha = 0.28f),
                shape = RoundedCornerShape(14.dp),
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
            lineHeight = 16.sp,
        )
    }
}
