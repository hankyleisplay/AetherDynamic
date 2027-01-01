package com.aether.dynamic.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 安全的 Bitmap 轉換、縮放、App 圖示快取與主色萃取工具。
 * 避免在 StateFlow 中直接保存 Drawable 或使用過大 Bitmap 造成 OOM / 掉幀。
 */
object BitmapUtils {

    /**
     * 將 Drawable 安全轉為縮小後的 Bitmap（上限 maxPx）。
     */
    fun drawableToBitmap(drawable: Drawable?, maxPx: Int = 96): Bitmap? {
        if (drawable == null || maxPx <= 0) return null
        return try {
            if (drawable is BitmapDrawable) {
                val bmp = drawable.bitmap
                if (bmp != null && !bmp.isRecycled) {
                    return scaleDown(bmp, maxPx)
                }
            }
            val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxPx
            val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxPx
            val ratio = min(1f, maxPx.toFloat() / max(intrinsicW, intrinsicH).toFloat())
            val targetW = (intrinsicW * ratio).roundToInt().coerceAtLeast(1)
            val targetH = (intrinsicH * ratio).roundToInt().coerceAtLeast(1)
            val bitmap = createBitmap(targetW, targetH)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, targetW, targetH)
            drawable.draw(canvas)
            bitmap
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * 將 Bitmap 等比例縮小至長邊不超過 maxPx；若已足夠小則直接回傳。
     */
    fun scaleDown(bitmap: Bitmap?, maxPx: Int): Bitmap? {
        if (bitmap == null || bitmap.isRecycled || maxPx <= 0) return null
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return null
        val maxSide = max(w, h)
        if (maxSide <= maxPx) {
            return if (bitmap.config == Bitmap.Config.HARDWARE) {
                runCatching { bitmap.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
            } else {
                bitmap
            }
        }
        val ratio = maxPx.toFloat() / maxSide.toFloat()
        val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
        return try {
            val scaled = bitmap.scale(targetW, targetH)
            if (scaled.config == Bitmap.Config.HARDWARE) {
                scaled.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                scaled
            }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * 從 Bitmap 採樣萃取鮮明主色，適合用於動態彩光邊框與波形漸層。
     */
    fun extractVibrantColor(bitmap: Bitmap?, fallbackArgb: Int): Int {
        if (bitmap == null || bitmap.isRecycled) return fallbackArgb
        return try {
            val sample = scaleDown(bitmap, 24) ?: return fallbackArgb
            val software = if (sample.config == Bitmap.Config.HARDWARE) {
                sample.copy(Bitmap.Config.ARGB_8888, false) ?: return fallbackArgb
            } else {
                sample
            }
            val pixels = IntArray(software.width * software.height)
            software.getPixels(
                pixels,
                0,
                software.width,
                0,
                0,
                software.width,
                software.height,
            )
            pickVibrantArgb(pixels, fallbackArgb)
        } catch (_: Throwable) {
            fallbackArgb
        }
    }

    /**
     * 純 JVM 可測試之主色挑選演算法（不依賴 Android Color / Bitmap API）。
     * 以飽和度與平衡亮度加權，選出最適合深黑 OLED 背景上點綴的鮮明色彩。
     */
    fun pickVibrantArgb(pixels: IntArray, fallbackArgb: Int): Int {
        if (pixels.isEmpty()) return fallbackArgb

        var bestColor = fallbackArgb
        var bestScore = 0f

        for (argb in pixels) {
            val alpha = (argb ushr 24) and 0xFF
            if (alpha < 128) continue

            val r = ((argb ushr 16) and 0xFF) / 255f
            val g = ((argb ushr 8) and 0xFF) / 255f
            val b = (argb and 0xFF) / 255f

            val cMax = max(r, max(g, b))
            val cMin = min(r, min(g, b))
            val delta = cMax - cMin
            val saturation = if (cMax == 0f) 0f else delta / cMax
            val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b

            // 排除過暗或過白/過灰的像素，保留在 OLED 黑底上顯色的色彩
            if (luminance < 0.14f || luminance > 0.92f) continue
            if (saturation < 0.22f) continue

            val lumaWeight = 1f - kotlin.math.abs(luminance - 0.56f) * 1.4f
            val score = saturation * 1.8f + lumaWeight.coerceAtLeast(0f) + cMax * 0.25f

            if (score > bestScore) {
                bestScore = score
                bestColor = (0xFF shl 24) or (argb and 0x00FFFFFF)
            }
        }

        // 若沒有高飽和色彩，嘗試避免回傳純黑或純白
        if (bestScore <= 0f) {
            return fallbackArgb
        }
        return normalizeForDarkBg(bestColor)
    }

    private fun normalizeForDarkBg(argb: Int): Int {
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
        if (luma < 85f) {
            val factor = 115f / luma.coerceAtLeast(1f)
            val nr = (r * factor).roundToInt().coerceIn(0, 255)
            val ng = (g * factor).roundToInt().coerceIn(0, 255)
            val nb = (b * factor).roundToInt().coerceIn(0, 255)
            return Color.rgb(nr, ng, nb)
        }
        return (0xFF shl 24) or (argb and 0x00FFFFFF)
    }

    /**
     * Returns true when a custom action icon contains meaningful chromatic color
     * (e.g. player-native active green highlight) rather than monochrome white/black/gray.
     */
    fun isColorizedIcon(pixels: IntArray): Boolean {
        if (pixels.isEmpty()) return false
        var visibleCount = 0
        var colorfulCount = 0
        for (argb in pixels) {
            val alpha = (argb ushr 24) and 0xFF
            if (alpha < 100) continue
            visibleCount++
            val r = ((argb ushr 16) and 0xFF) / 255f
            val g = ((argb ushr 8) and 0xFF) / 255f
            val b = (argb and 0xFF) / 255f
            val cMax = max(r, max(g, b))
            val cMin = min(r, min(g, b))
            val sat = if (cMax == 0f) 0f else (cMax - cMin) / cMax
            if (sat >= 0.28f && cMax >= 0.22f) {
                colorfulCount++
            }
        }
        return visibleCount > 0 && colorfulCount * 100 >= visibleCount * 3
    }

    fun isColorizedBitmap(bitmap: Bitmap?): Boolean {
        if (bitmap == null || bitmap.isRecycled) return false
        return runCatching {
            val sample = scaleDown(bitmap, 32) ?: return@runCatching false
            val software = if (sample.config == Bitmap.Config.HARDWARE) {
                sample.copy(Bitmap.Config.ARGB_8888, false) ?: return@runCatching false
            } else {
                sample
            }
            val pixels = IntArray(software.width * software.height)
            software.getPixels(
                pixels,
                0,
                software.width,
                0,
                0,
                software.width,
                software.height,
            )
            isColorizedIcon(pixels)
        }.getOrDefault(false)
    }
}

/**
 * 執行緒安全的已安裝 App 圖示快取。
 */
object AppIconCache {
    private val cache = object : LruCache<String, Bitmap>(80) {}

    fun getOrLoad(context: Context, packageName: String, maxPx: Int = 96): Bitmap? {
        if (packageName.isBlank()) return null
        val key = "$packageName@$maxPx"
        cache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        val loaded = try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            BitmapUtils.drawableToBitmap(drawable, maxPx)
        } catch (_: Throwable) {
            null
        }
        if (loaded != null) {
            cache.put(key, loaded)
        }
        return loaded
    }

    fun getAppLabel(context: Context, packageName: String): String {
        if (packageName.isBlank()) return ""
        return try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        } catch (_: Throwable) {
            packageName
        }
    }

    fun clear() {
        cache.evictAll()
    }
}
