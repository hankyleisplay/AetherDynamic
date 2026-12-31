package com.aether.dynamic.island

import kotlin.math.roundToInt

/**
 * Width tier for the settled collapsed overlay window so the capsule only
 * claims the minimum horizontal touch area around the camera cutout.
 */
enum class CompactWidthTier {
    IDLE_MINIMAL,
    IDLE_CLOCK,
    NARROW,
    STANDARD,
}

/**
 * Computed dimensions and offsets (in dp) for the collapsed dynamic island window.
 */
data class CompactWindowSpec(
    val primaryMaxDp: Int,
    val secondaryReserveDp: Int,
    val sidePadDp: Int,
    val windowWidthDp: Int,
    val windowOffsetXDp: Int,
) {
    fun windowWidthPx(density: Float, maxScreenPx: Int): Int =
        (windowWidthDp * density).roundToInt().coerceIn(1, maxScreenPx.coerceAtLeast(1))

    fun windowOffsetXPx(density: Float): Int =
        (windowOffsetXDp * density).roundToInt()
}

/**
 * Pure Kotlin layout calculator keeping Samsung One UI Control Center (top-right)
 * and Now Bar / Notification Shade (top-left) completely outside the overlay window
 * while the capsule is collapsed.
 */
object CompactWindowMetrics {

    private const val SIDE_PAD_DP = 6
    private const val EDGE_MARGIN_DP = 8

    fun tierFor(primary: IslandItem, idleStyle: IdleStyle): CompactWidthTier = when (primary) {
        is IslandItem.IdleItem -> when (idleStyle) {
            IdleStyle.CLOCK_BATTERY -> CompactWidthTier.IDLE_CLOCK
            IdleStyle.MINIMAL_PILL, IdleStyle.SHORTCUTS_DOT -> CompactWidthTier.IDLE_MINIMAL
        }
        is IslandItem.TimerItem,
        is IslandItem.RecordingItem,
        -> CompactWidthTier.NARROW
        is IslandItem.SystemEventItem -> when (primary.event) {
            is SystemEvent.RingerMode -> CompactWidthTier.NARROW
            is SystemEvent.Charging,
            is SystemEvent.BluetoothAudio,
            is SystemEvent.TimerDone,
            -> CompactWidthTier.STANDARD
        }
        is IslandItem.MusicItem,
        is IslandItem.NotificationItem,
        is IslandItem.CallItem,
        is IslandItem.NavigationItem,
        is IslandItem.DownloadItem,
        is IslandItem.LiveOngoingItem,
        -> CompactWidthTier.STANDARD
    }

    fun compute(
        screenWidthDp: Int,
        tier: CompactWidthTier,
        alignment: Int,
        horizontalOffsetDp: Int,
        hasSecondary: Boolean,
        scale: Float,
        pillHeightDp: Int,
        hasCenterCutout: Boolean,
        cutoutWidthDp: Int,
    ): CompactWindowSpec {
        val safeScreenDp = screenWidthDp.coerceAtLeast(320)
        val safeScale = scale.coerceIn(0.8f, 1.3f)
        val secReserveDp = if (hasSecondary) {
            (9 + (pillHeightDp * safeScale).roundToInt()).coerceAtLeast(36)
        } else {
            0
        }

        val primaryMaxDp: Int
        val windowOffsetXDp: Int

        when (alignment) {
            0 -> {
                val sideCapDp = (safeScreenDp - 130).coerceAtLeast(152)
                primaryMaxDp = if (hasSecondary) {
                    (sideCapDp - secReserveDp - SIDE_PAD_DP * 2).coerceIn(136, 196)
                } else {
                    when (tier) {
                        CompactWidthTier.IDLE_MINIMAL -> maxOf((122f * safeScale).roundToInt() + 10, 128)
                        CompactWidthTier.IDLE_CLOCK -> 156
                        CompactWidthTier.NARROW -> 164
                        CompactWidthTier.STANDARD -> 216
                    }.coerceAtMost(sideCapDp)
                }
                windowOffsetXDp = (EDGE_MARGIN_DP + horizontalOffsetDp - SIDE_PAD_DP).coerceAtLeast(0)
            }

            2 -> {
                val sideCapDp = (safeScreenDp - 130).coerceAtLeast(152)
                primaryMaxDp = if (hasSecondary) {
                    (sideCapDp - secReserveDp - SIDE_PAD_DP * 2).coerceIn(136, 196)
                } else {
                    when (tier) {
                        CompactWidthTier.IDLE_MINIMAL -> maxOf((122f * safeScale).roundToInt() + 10, 128)
                        CompactWidthTier.IDLE_CLOCK -> 156
                        CompactWidthTier.NARROW -> 164
                        CompactWidthTier.STANDARD -> 216
                    }.coerceAtMost(sideCapDp)
                }
                windowOffsetXDp = (EDGE_MARGIN_DP - horizontalOffsetDp - SIDE_PAD_DP).coerceAtLeast(0)
            }

            else -> {
                primaryMaxDp = if (hasSecondary) {
                    val maxHalfSpan = (safeScreenDp / 2 - 68).coerceAtLeast(108)
                    ((maxHalfSpan - secReserveDp - SIDE_PAD_DP) * 2).coerceIn(136, 196)
                } else {
                    when (tier) {
                        CompactWidthTier.IDLE_MINIMAL -> {
                            val minBase = maxOf(
                                (122f * safeScale).roundToInt() + 10,
                                if (hasCenterCutout) cutoutWidthDp + 84 else 128,
                            )
                            minBase.coerceAtMost((safeScreenDp - 160).coerceAtLeast(132))
                        }
                        CompactWidthTier.IDLE_CLOCK -> {
                            (if (hasCenterCutout) 172 else 148)
                                .coerceAtMost((safeScreenDp - 156).coerceAtLeast(148))
                        }
                        CompactWidthTier.NARROW -> {
                            (if (hasCenterCutout) 178 else 156)
                                .coerceAtMost((safeScreenDp - 156).coerceAtLeast(152))
                        }
                        CompactWidthTier.STANDARD -> {
                            (if (hasCenterCutout) 224 else 212)
                                .coerceAtMost((safeScreenDp - 152).coerceAtLeast(168))
                        }
                    }
                }
                windowOffsetXDp = horizontalOffsetDp + (secReserveDp / 2)
            }
        }

        val windowWidthDp = (primaryMaxDp + secReserveDp + SIDE_PAD_DP * 2)
            .coerceAtMost(safeScreenDp)

        return CompactWindowSpec(
            primaryMaxDp = primaryMaxDp,
            secondaryReserveDp = secReserveDp,
            sidePadDp = SIDE_PAD_DP,
            windowWidthDp = windowWidthDp,
            windowOffsetXDp = windowOffsetXDp,
        )
    }
}
