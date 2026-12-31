package com.aether.dynamic

import com.aether.dynamic.util.BitmapUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class ColorExtractorTest {

    @Test
    fun picksVibrantColorOverBlackWhiteAndGray() {
        val fallback = 0xFF22D3EE.toInt()
        val pureBlack = 0xFF000000.toInt()
        val pureWhite = 0xFFFFFFFF.toInt()
        val neutralGray = 0xFF777777.toInt()
        val vibrantBlue = 0xFF0A84FF.toInt()

        val result = BitmapUtils.pickVibrantArgb(
            pixels = intArrayOf(pureBlack, pureWhite, neutralGray, vibrantBlue),
            fallbackArgb = fallback,
        )
        assertEquals(vibrantBlue, result)
    }

    @Test
    fun returnsFallbackWhenPixelsAreEmptyOrMonochrome() {
        val fallback = 0xFF22D3EE.toInt()
        assertEquals(fallback, BitmapUtils.pickVibrantArgb(intArrayOf(), fallback))
        assertEquals(
            fallback,
            BitmapUtils.pickVibrantArgb(
                intArrayOf(0xFF000000.toInt(), 0xFF444444.toInt(), 0xFFEEEEEE.toInt()),
                fallback,
            ),
        )
    }
}
