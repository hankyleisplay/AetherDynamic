package com.aether.dynamic.island

/** Reason why the event-driven Power Engine scheduler wakes up or suspends. */
enum class WakeReason {
    /** Screen is off and no background timer needs to fire (zero wakeups). */
    SCREEN_OFF_IDLE,

    /** Screen is off, sleeping until the built-in countdown timer deadline. */
    SCREEN_OFF_TIMER,

    /** Screen is on with no expiring deadlines and no playing media (zero wakeups). */
    IDLE_SUSPEND,

    /** Built-in countdown timer reaches zero. */
    TIMER_EXPIRE,

    /** Transient system event (charging, ringer, Bluetooth, timer-done) expires. */
    SYSTEM_EVENT_EXPIRE,

    /** Notification activity expires. */
    NOTIFICATION_EXPIRE,

    /** Notification auto-expand window ends. */
    AUTO_EXPAND_END,

    /** Manually expanded capsule auto-collapses. */
    AUTO_COLLAPSE,

    /** Playing media position/state refresh while screen is interactive. */
    MEDIA_POLL,
}

/** Snapshot of state evaluated by [PowerScheduleCoordinator.computeNextWake]. */
data class PowerScheduleInput(
    val isScreenInteractive: Boolean,
    val nowWallMs: Long,
    val nowElapsedMs: Long,
    val timer: TimerState,
    val systemEvent: SystemEvent?,
    val notifications: List<NotificationActivity>,
    val media: MediaState?,
    val musicEnabled: Boolean,
    val expanded: Boolean,
    val expandedSinceElapsedMs: Long,
    val quickReplyOpen: Boolean,
    val autoCollapseSeconds: Int,
    val manualCollapsedAutoKey: String? = null,
)

/** Decision specifying exact sleep duration (`null` = suspend indefinitely until a state event). */
data class PowerScheduleDecision(
    val nextDelayMs: Long?,
    val reason: WakeReason,
    val shouldPollMedia: Boolean,
    val shouldEmitUiClockTick: Boolean,
)

/**
 * Pure JVM-testable event-driven wakeup scheduler for Power Engine 2.0.
 * Eliminates periodic idle polling and guarantees zero UI ticks while the screen is off,
 * while preserving exact monotonic countdown expiry in the background.
 */
object PowerScheduleCoordinator {

    private const val MEDIA_POLL_EXPANDED_MS = 1_000L
    private const val MEDIA_POLL_COLLAPSED_MS = 2_500L

    /** Computes remaining milliseconds for an active unpaused timer, preferring monotonic clock. */
    fun remainingTimerMs(
        timer: TimerState,
        nowWallMs: Long,
        nowElapsedMs: Long,
    ): Long? {
        if (timer.isPaused) return null
        return when {
            timer.endAtElapsedRealtimeMs > 0L && nowElapsedMs >= 0L ->
                (timer.endAtElapsedRealtimeMs - nowElapsedMs).coerceAtLeast(0L)
            timer.endAtMillis > 0L ->
                (timer.endAtMillis - nowWallMs).coerceAtLeast(0L)
            else -> null
        }
    }

    /** Returns true when a running unpaused built-in timer has reached its expiry deadline. */
    fun isTimerExpired(
        timer: TimerState,
        nowWallMs: Long,
        nowElapsedMs: Long,
    ): Boolean {
        if (timer.isPaused) return false
        return when {
            timer.endAtElapsedRealtimeMs > 0L && nowElapsedMs >= 0L ->
                nowElapsedMs >= timer.endAtElapsedRealtimeMs
            timer.endAtMillis > 0L ->
                nowWallMs >= timer.endAtMillis
            else -> false
        }
    }

    /**
     * Selects the single earliest deadline requiring a coroutine wakeup.
     * Returns `nextDelayMs = null` when nothing needs time-based attention so the service
     * suspends completely until an incoming broadcast or `IslandBus` event arrives.
     */
    fun computeNextWake(input: PowerScheduleInput): PowerScheduleDecision {
        val timerRemaining = remainingTimerMs(input.timer, input.nowWallMs, input.nowElapsedMs)

        if (!input.isScreenInteractive) {
            return if (timerRemaining != null) {
                PowerScheduleDecision(
                    nextDelayMs = timerRemaining,
                    reason = WakeReason.SCREEN_OFF_TIMER,
                    shouldPollMedia = false,
                    shouldEmitUiClockTick = false,
                )
            } else {
                PowerScheduleDecision(
                    nextDelayMs = null,
                    reason = WakeReason.SCREEN_OFF_IDLE,
                    shouldPollMedia = false,
                    shouldEmitUiClockTick = false,
                )
            }
        }

        var bestDelay: Long? = null
        var bestReason: WakeReason = WakeReason.IDLE_SUSPEND

        fun consider(delayMs: Long, reason: WakeReason) {
            val clamped = delayMs.coerceAtLeast(0L)
            if (bestDelay == null || clamped < bestDelay!!) {
                bestDelay = clamped
                bestReason = reason
            }
        }

        if (timerRemaining != null) {
            consider(timerRemaining, WakeReason.TIMER_EXPIRE)
        }

        input.systemEvent?.let { event ->
            if (event.expiresAtMillis > 0L) {
                consider(event.expiresAtMillis - input.nowWallMs, WakeReason.SYSTEM_EVENT_EXPIRE)
            }
        }

        for (notif in input.notifications) {
            if (notif.expiresAtMillis in (input.nowWallMs + 1L) until Long.MAX_VALUE) {
                consider(notif.expiresAtMillis - input.nowWallMs, WakeReason.NOTIFICATION_EXPIRE)
            }
            if (notif.autoExpandUntilMillis > input.nowWallMs &&
                notif.key != input.manualCollapsedAutoKey
            ) {
                consider(notif.autoExpandUntilMillis - input.nowWallMs, WakeReason.AUTO_EXPAND_END)
            }
        }

        if (input.expanded &&
            !input.quickReplyOpen &&
            input.autoCollapseSeconds > 0 &&
            input.expandedSinceElapsedMs > 0L
        ) {
            val collapseAtElapsed = input.expandedSinceElapsedMs + input.autoCollapseSeconds * 1_000L
            consider(collapseAtElapsed - input.nowElapsedMs, WakeReason.AUTO_COLLAPSE)
        }

        if (input.musicEnabled && input.media?.isPlaying == true) {
            val pollInterval = if (input.expanded) MEDIA_POLL_EXPANDED_MS else MEDIA_POLL_COLLAPSED_MS
            consider(pollInterval, WakeReason.MEDIA_POLL)
        }

        val finalDelay = bestDelay ?: return PowerScheduleDecision(
            nextDelayMs = null,
            reason = WakeReason.IDLE_SUSPEND,
            shouldPollMedia = false,
            shouldEmitUiClockTick = false,
        )

        return PowerScheduleDecision(
            nextDelayMs = finalDelay,
            reason = bestReason,
            shouldPollMedia = bestReason == WakeReason.MEDIA_POLL,
            shouldEmitUiClockTick = false,
        )
    }
}
