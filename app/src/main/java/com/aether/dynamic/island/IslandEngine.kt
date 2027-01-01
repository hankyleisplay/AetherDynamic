package com.aether.dynamic.island

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable

/** Formal lifecycle phase of the Dynamic Island visual state machine. */
enum class IslandPhase {
    HIDDEN,
    IDLE,
    COMPACT,
    DUAL_ACTIVITY,
    EXPANDED,
    TRANSITIONING,
}

/** Pure input snapshot for evaluating the Dynamic Island state machine. */
@Immutable
data class IslandEngineInput(
    val settings: IslandSettings,
    val systemEvent: SystemEvent?,
    val media: MediaState?,
    val builtinTimer: TimerState,
    val notifications: List<NotificationActivity>,
    val selectedActivityId: String?,
    val manualCollapsedAutoKey: String?,
    val expandedManual: Boolean,
    val quickReplyKey: String?,
    val isScreenInteractive: Boolean,
    val isLocked: Boolean,
    val isLandscape: Boolean,
    val foregroundGameActive: Boolean,
    val manualGameModeActive: Boolean,
    val nowMillis: Long,
)

/** Unified output state consumed by both the overlay controller and interactive preview. */
@Stable
data class IslandEngineSnapshot(
    val displayState: IslandDisplayState,
    val phase: IslandPhase,
    val effectiveExpanded: Boolean,
    val shouldHideOverlay: Boolean,
    val gameModeSuppressed: Boolean,
    val compactTier: CompactWidthTier,
    val quickReplyOpen: Boolean = false,
)

/**
 * Unified Dynamic Island state machine wrapping [IslandResolver] with visibility rules,
 * game-mode suppression, dual-activity coordination, and phase classification.
 */
object IslandEngine {

    fun evaluate(input: IslandEngineInput): IslandEngineSnapshot {
        val baseDisplay = IslandResolver.resolve(
            settings = input.settings,
            systemEvent = input.systemEvent,
            media = input.media,
            builtinTimer = input.builtinTimer,
            notifications = input.notifications,
            selectedActivityId = input.selectedActivityId,
            manualCollapsedAutoKey = input.manualCollapsedAutoKey,
            nowMillis = input.nowMillis,
        )

        val gameActive = input.settings.gameModeEnabled &&
            (input.foregroundGameActive || input.manualGameModeActive)

        val minimalCompactGame = gameActive && input.settings.gameModeAction == GameModeAction.MINIMAL_COMPACT
        val adjustedDisplay = if (minimalCompactGame) {
            baseDisplay.copy(
                secondary = null,
                autoExpanded = false,
            )
        } else {
            baseDisplay
        }

        val gameModeHidden = gameActive && input.settings.gameModeAction == GameModeAction.HIDE
        val shouldHideOverlay = !input.settings.enabled ||
            !input.isScreenInteractive ||
            !adjustedDisplay.visible ||
            (input.settings.hideInLandscape && input.isLandscape) ||
            (input.isLocked && !input.settings.showOnLockscreen) ||
            gameModeHidden

        val quickReplyOpen = input.quickReplyKey != null
        val effectiveExpanded = input.expandedManual ||
            adjustedDisplay.autoExpanded ||
            quickReplyOpen

        val phase = when {
            shouldHideOverlay -> IslandPhase.HIDDEN
            effectiveExpanded -> IslandPhase.EXPANDED
            adjustedDisplay.primary is IslandItem.IdleItem -> IslandPhase.IDLE
            adjustedDisplay.secondary != null -> IslandPhase.DUAL_ACTIVITY
            else -> IslandPhase.COMPACT
        }

        val compactTier = CompactWindowMetrics.tierFor(adjustedDisplay.primary, input.settings.idleStyle)

        return IslandEngineSnapshot(
            displayState = adjustedDisplay,
            phase = phase,
            effectiveExpanded = effectiveExpanded,
            shouldHideOverlay = shouldHideOverlay,
            gameModeSuppressed = gameActive,
            compactTier = compactTier,
            quickReplyOpen = quickReplyOpen,
        )
    }
}
