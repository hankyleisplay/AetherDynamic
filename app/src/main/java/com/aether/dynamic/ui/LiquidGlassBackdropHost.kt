package com.aether.dynamic.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize

/**
 * Pure GPU offscreen backdrop state backed by Compose [GraphicsLayer] (`RenderNode` on Android).
 * Avoids per-frame Bitmap allocations and GPU-to-CPU pixel readbacks.
 *
 * Non-recursion invariant: any [LiquidGlassSurface] that reads [LocalGlassBackdropState]
 * MUST be composed outside the [LiquidGlassBackdropSource] recording that state.
 */
@Stable
class LiquidGlassBackdropState(
    val graphicsLayer: GraphicsLayer,
) {
    /** Root-space origin of the recorded backdrop subtree. */
    var originInRoot by mutableStateOf(Offset.Zero)
        internal set

    /** Plain volatile flags avoid triggering Compose state invalidations inside DrawScope. */
    @Volatile
    var hasRecorded: Boolean = false
        internal set

    @Volatile
    var recordedWidth: Int = 0
        internal set

    @Volatile
    var recordedHeight: Int = 0
        internal set
}

/** Provides the nearest non-recursive in-app GPU backdrop layer for [LiquidGlassSurface]. */
val LocalGlassBackdropState = staticCompositionLocalOf<LiquidGlassBackdropState?> { null }

/** Remembers a lifecycle-managed GPU [LiquidGlassBackdropState]. */
@Composable
fun rememberLiquidGlassBackdropState(): LiquidGlassBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { LiquidGlassBackdropState(layer) }
}

/**
 * Records its child subtree directly into [state]'s GPU [GraphicsLayer] when [enabled] is true,
 * then draws that layer normally to the screen. Sibling [LiquidGlassSurface] overlays positioned
 * outside this composable can sample the recorded pixels with real AGSL refraction and blur.
 */
@Composable
fun LiquidGlassBackdropSource(
    state: LiquidGlassBackdropState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .then(
                if (enabled) {
                    Modifier
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            if ((pos - state.originInRoot).getDistanceSquared() > 0.25f) {
                                state.originInRoot = pos
                            }
                        }
                        .drawWithContent {
                            val w = size.width.toInt()
                            val h = size.height.toInt()
                            if (w >= 1 && h >= 1) {
                                state.graphicsLayer.record(size = IntSize(w, h)) {
                                    this@drawWithContent.drawContent()
                                }
                                state.recordedWidth = w
                                state.recordedHeight = h
                                state.hasRecorded = true
                                drawLayer(state.graphicsLayer)
                            } else {
                                drawContent()
                            }
                        }
                } else {
                    Modifier
                },
            ),
        content = content,
    )
}
