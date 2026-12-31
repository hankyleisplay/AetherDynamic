package com.aether.dynamic

import com.aether.dynamic.island.CutoutBoundsPx
import com.aether.dynamic.island.CutoutPosition
import com.aether.dynamic.island.DeviceCutoutDetector
import com.aether.dynamic.island.DeviceFormFactor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceCutoutDetectorTest {

    @Test
    fun samsungS24UltraCenterExactCutoutAlignsCenter() {
        val profile = DeviceCutoutDetector.computeProfile(
            manufacturer = "samsung",
            brand = "samsung",
            model = "SM-S928B",
            deviceCode = "e3q",
            screenWidthPx = 1080,
            screenHeightPx = 2340,
            density = 3.0f,
            smallestScreenWidthDp = 360,
            statusBarHeightDp = 38,
            cutoutBounds = CutoutBoundsPx(
                left = 510f,
                top = 36f,
                right = 570f,
                bottom = 96f,
                fromExactPath = true,
            ),
        )
        assertEquals(DeviceFormFactor.PHONE, profile.formFactor)
        assertEquals(CutoutPosition.CENTER_PUNCH, profile.cutoutPosition)
        assertEquals(1, profile.recommendedAlignment)
        assertEquals(0, profile.recommendedHorizontalOffsetDp)
        assertTrue(profile.usedHardwareCutout)
        assertNotNull(profile.matchedModelProfile)
        assertEquals(32, profile.recommendedPillHeightDp)
        assertEquals(6, profile.recommendedTopOffsetDp)
    }

    @Test
    fun onePlusLeftPunchAlignsLeft() {
        val profile = DeviceCutoutDetector.computeProfile(
            manufacturer = "OnePlus",
            brand = "OnePlus",
            model = "NE2213",
            deviceCode = "OP516FL1",
            screenWidthPx = 1080,
            screenHeightPx = 2412,
            density = 3.0f,
            smallestScreenWidthDp = 360,
            statusBarHeightDp = 36,
            cutoutBounds = CutoutBoundsPx(
                left = 48f,
                top = 30f,
                right = 108f,
                bottom = 90f,
                fromExactPath = true,
            ),
        )
        assertEquals(DeviceFormFactor.PHONE, profile.formFactor)
        assertEquals(CutoutPosition.LEFT_PUNCH, profile.cutoutPosition)
        assertEquals(0, profile.recommendedAlignment)
        assertTrue(profile.recommendedHorizontalOffsetDp >= 0)
        assertNotNull(profile.matchedModelProfile)
    }

    @Test
    fun samsungS10PlusRightPunchAlignsRight() {
        val profile = DeviceCutoutDetector.computeProfile(
            manufacturer = "samsung",
            brand = "samsung",
            model = "SM-G975F",
            deviceCode = "beyond2",
            screenWidthPx = 1080,
            screenHeightPx = 2280,
            density = 3.0f,
            smallestScreenWidthDp = 360,
            statusBarHeightDp = 40,
            cutoutBounds = CutoutBoundsPx(
                left = 870f,
                top = 36f,
                right = 1032f,
                bottom = 96f,
                fromExactPath = true,
            ),
        )
        assertEquals(DeviceFormFactor.PHONE, profile.formFactor)
        assertEquals(CutoutPosition.RIGHT_PUNCH, profile.cutoutPosition)
        assertEquals(2, profile.recommendedAlignment)
        assertTrue(profile.recommendedHorizontalOffsetDp <= 0)
    }

    @Test
    fun xiaomiPadNoCutoutDetectsTabletAndFitsStatusBar() {
        val profile = DeviceCutoutDetector.computeProfile(
            manufacturer = "Xiaomi",
            brand = "Xiaomi",
            model = "23043RP34G",
            deviceCode = "pipa",
            screenWidthPx = 1800,
            screenHeightPx = 2880,
            density = 2.25f,
            smallestScreenWidthDp = 800,
            statusBarHeightDp = 28,
            cutoutBounds = null,
        )
        assertEquals(DeviceFormFactor.TABLET, profile.formFactor)
        assertEquals(CutoutPosition.BEZEL_NO_CUTOUT, profile.cutoutPosition)
        assertFalse(profile.usedHardwareCutout)
        assertEquals(1, profile.recommendedAlignment)
        assertEquals(0, profile.recommendedHorizontalOffsetDp)
        assertTrue(profile.recommendedPillHeightDp in 28..34)
        assertTrue(profile.recommendedTopOffsetDp in 0..4)
    }

    @Test
    fun samsungTabS9UltraWithTopNotchAlignsFlushTop() {
        val profile = DeviceCutoutDetector.computeProfile(
            manufacturer = "samsung",
            brand = "samsung",
            model = "SM-X910",
            deviceCode = "gts9u",
            screenWidthPx = 2960,
            screenHeightPx = 1848,
            density = 2.0f,
            smallestScreenWidthDp = 924,
            statusBarHeightDp = 32,
            cutoutBounds = CutoutBoundsPx(
                left = 1360f,
                top = 0f,
                right = 1600f,
                bottom = 64f,
                fromExactPath = false,
            ),
        )
        assertEquals(DeviceFormFactor.TABLET, profile.formFactor)
        assertEquals(CutoutPosition.TOP_NOTCH, profile.cutoutPosition)
        assertEquals(0, profile.recommendedTopOffsetDp)
        assertEquals(1, profile.recommendedAlignment)
    }

    @Test
    fun genericPhoneWithBoundingRectTopCentersVerticallyInsteadOfTopZero() {
        val profile = DeviceCutoutDetector.computeProfile(
            manufacturer = "Generic",
            brand = "Generic",
            model = "Phone X",
            deviceCode = "generic",
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = 3.0f,
            smallestScreenWidthDp = 360,
            statusBarHeightDp = 36,
            cutoutBounds = CutoutBoundsPx(
                left = 498f,
                top = 0f,
                right = 582f,
                bottom = 108f,
                fromExactPath = false,
            ),
        )
        assertEquals(DeviceFormFactor.PHONE, profile.formFactor)
        assertEquals(CutoutPosition.CENTER_PUNCH, profile.cutoutPosition)
        assertEquals(1, profile.recommendedAlignment)
        assertTrue(profile.recommendedTopOffsetDp > 0)
        assertEquals(34, profile.recommendedPillHeightDp)
        assertEquals(1, profile.recommendedTopOffsetDp)
    }

    @Test
    fun samsungS25FeMatchesModelAndPreservesFallbackWidth() {
        val withHw = DeviceCutoutDetector.computeProfile(
            manufacturer = "samsung",
            brand = "samsung",
            model = "SM-S731B",
            deviceCode = "r13s",
            screenWidthPx = 1080,
            screenHeightPx = 2340,
            density = 2.8125f,
            smallestScreenWidthDp = 384,
            statusBarHeightDp = 38,
            cutoutBounds = CutoutBoundsPx(
                left = 504f,
                top = 34f,
                right = 576f,
                bottom = 106f,
                fromExactPath = true,
            ),
        )
        assertEquals(DeviceFormFactor.PHONE, withHw.formFactor)
        assertEquals(CutoutPosition.CENTER_PUNCH, withHw.cutoutPosition)
        assertNotNull(withHw.matchedModelProfile)
        assertTrue(withHw.cutoutWidthDp > 0)
        assertTrue(withHw.cutoutBottomDp >= 30)

        val fallback = DeviceCutoutDetector.computeProfile(
            manufacturer = "samsung",
            brand = "samsung",
            model = "SM-S731B",
            deviceCode = "r13s",
            screenWidthPx = 1080,
            screenHeightPx = 2340,
            density = 2.8125f,
            smallestScreenWidthDp = 384,
            statusBarHeightDp = 38,
            cutoutBounds = null,
        )
        assertEquals(CutoutPosition.CENTER_PUNCH, fallback.cutoutPosition)
        assertEquals(24, fallback.cutoutWidthDp)
        assertEquals(38, fallback.cutoutBottomDp)
    }
}
