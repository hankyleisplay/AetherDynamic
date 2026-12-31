package com.aether.dynamic

import com.aether.dynamic.island.ChargingTransition
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChargingTransitionTest {
    @Test fun initialBatteryStateDoesNotAnimate() {
        assertFalse(ChargingTransition.changed(null, false))
        assertFalse(ChargingTransition.changed(null, true))
    }
    @Test fun onlyActualPowerTransitionsAnimate() {
        assertTrue(ChargingTransition.changed(false, true))
        assertTrue(ChargingTransition.changed(true, false))
        assertFalse(ChargingTransition.changed(true, true))
        assertFalse(ChargingTransition.changed(false, false))
    }
}
