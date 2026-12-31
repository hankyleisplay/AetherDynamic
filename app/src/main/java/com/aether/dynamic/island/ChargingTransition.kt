package com.aether.dynamic.island

/** Sticky battery broadcasts establish a baseline before emitting a transition. */
internal object ChargingTransition {
    fun changed(previous: Boolean?, current: Boolean): Boolean =
        previous != null && previous != current
}
