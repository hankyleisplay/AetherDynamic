package com.aether.dynamic

import com.aether.dynamic.island.DevicePerformanceProfile
import com.aether.dynamic.island.RenderQualityMode
import com.aether.dynamic.island.RenderTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DevicePerformanceProfileTest {
    private fun r(mode: RenderQualityMode = RenderQualityMode.AUTO, hz: Float = 60f, low: Boolean = false, ps: Boolean = false, sdk: Int = 34) =
        DevicePerformanceProfile.resolve(mode, hz, low, ps, sdk)

    @Test fun refreshBuckets() {
        assertEquals(60, r(hz = 60f).refreshBucketHz)
        assertEquals(90, r(hz = 90f).refreshBucketHz)
        assertEquals(120, r(hz = 119.9f).refreshBucketHz)
        assertEquals(144, r(hz = 144f).refreshBucketHz)
        assertEquals(60, r(hz = Float.NaN).refreshBucketHz)
    }

    @Test fun stiffnessScalesWithRefreshRate() {
        assertEquals(1.0f, r(hz = 60f).springStiffnessScale, 0.0001f)
        assertEquals(1.04f, r(hz = 90f).springStiffnessScale, 0.0001f)
        assertEquals(1.08f, r(hz = 120f).springStiffnessScale, 0.0001f)
    }

    @Test fun autoTierFollowsPowerSaveAndLowRam() {
        assertEquals(RenderTier.HIGH, r().effectiveTier)
        assertEquals(RenderTier.BALANCED, r(low = true).effectiveTier)
        assertEquals(RenderTier.ECO, r(ps = true, low = true).effectiveTier)
    }

    @Test fun explicitModesOverrideAuto() {
        assertEquals(RenderTier.HIGH, r(mode = RenderQualityMode.HIGH, ps = true).effectiveTier)
        assertEquals(RenderTier.ECO, r(mode = RenderQualityMode.ECO).effectiveTier)
        assertEquals(RenderTier.BALANCED, r(mode = RenderQualityMode.BALANCED).effectiveTier)
    }

    @Test fun capabilitiesPerTier() {
        val eco = r(mode = RenderQualityMode.ECO)
        assertFalse(eco.allowBlur); assertFalse(eco.allowGlowPulse); assertFalse(eco.allowAuraAnimation); assertFalse(eco.allowWaveformMotion)
        val bal = r(mode = RenderQualityMode.BALANCED)
        assertTrue(bal.allowAuraAnimation); assertTrue(bal.allowWaveformMotion); assertFalse(bal.allowGlowPulse)
    }

    @Test fun blurNeedsApi31() {
        assertTrue(r(sdk = 31).allowBlur)
        assertFalse(r(sdk = 29).allowBlur)
    }

    @Test fun reduceMotionDisablesContinuousMotionAndResetsStiffness() {
        val prof = DevicePerformanceProfile.resolve(
            mode = RenderQualityMode.HIGH,
            refreshRateHz = 120f,
            isLowRamDevice = false,
            isPowerSaveMode = false,
            sdkInt = 35,
            isReduceMotion = true,
        )
        assertTrue(prof.isReduceMotion)
        assertFalse(prof.allowAuraAnimation)
        assertFalse(prof.allowGlowPulse)
        assertFalse(prof.allowWaveformMotion)
        assertEquals(1.0f, prof.springStiffnessScale, 0.0001f)
    }
}
