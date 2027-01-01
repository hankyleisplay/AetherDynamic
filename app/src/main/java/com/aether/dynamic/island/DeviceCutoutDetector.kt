package com.aether.dynamic.island

import android.app.Activity
import android.content.Context
import android.graphics.RectF
import android.os.Build
import android.view.DisplayCutout
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import kotlin.math.roundToInt

/** 裝置型態分類 */
enum class DeviceFormFactor(val label: String) {
    PHONE("手機"),
    FOLDABLE("摺疊機"),
    TABLET("平板"),
}

/** 螢幕挖孔 / 瀏海 / 前鏡頭位置類型 */
enum class CutoutPosition(val label: String) {
    CENTER_PUNCH("置中挖孔"),
    LEFT_PUNCH("左上挖孔"),
    RIGHT_PUNCH("右上挖孔"),
    CENTER_PILL("置中膠囊雙挖孔"),
    TOP_NOTCH("水滴 / 瀏海"),
    BEZEL_NO_CUTOUT("無挖孔 / 邊框鏡頭"),
}

/** 挖孔幾何邊界（像素座標） */
data class CutoutBoundsPx(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val fromExactPath: Boolean,
)

/** 機型匹配規則（內部與單元測試共用） */
data class ModelCutoutSpec(
    val name: String,
    val formFactor: DeviceFormFactor,
    val position: CutoutPosition,
    val defaultTopOffsetDp: Int,
    val defaultPillHeightDp: Int,
)

/** 裝置型號 + 系統通知列 + 挖孔對齊偵測結果 */
data class DeviceCutoutProfile(
    val brand: String,
    val model: String,
    val deviceCode: String,
    val displayName: String,
    val formFactor: DeviceFormFactor,
    val cutoutPosition: CutoutPosition,
    val matchedModelProfile: String?,
    val usedHardwareCutout: Boolean,
    val statusBarHeightDp: Int,
    val cutoutTopDp: Int,
    val cutoutBottomDp: Int,
    val cutoutWidthDp: Int,
    val cutoutHeightDp: Int,
    val recommendedTopOffsetDp: Int,
    val recommendedHorizontalOffsetDp: Int,
    val recommendedAlignment: Int,
    val recommendedPillHeightDp: Int,
)

/**
 * 機型辨識 + 硬體挖孔幾何融合偵測器：
 * 1. 先依 `Build.MANUFACTURER` / `BRAND` / `MODEL` / `DEVICE` 匹配手機、摺疊機與平板挖孔資料庫。
 * 2. 優先結合 Android 12+ `DisplayCutout.cutoutPath` 精確座標（退回 `boundingRectTop`），
 *    以及即時 `WindowInsets.Type.statusBars()` 通知列高度計算膠囊對齊參數。
 * 3. 核心 `computeProfile()` 為純 Kotlin 函式，方便單元測試驗證各大機型與平板。
 */
object DeviceCutoutDetector {

    /** 測量目前裝置通知列高度（dp） */
    fun measureStatusBarHeightDp(context: Context, anchorView: View? = null): Int {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val px = measureStatusBarHeightPx(context, anchorView)
        return (px / density).roundToInt().coerceIn(0, 96)
    }

    /** 完整偵測裝置型號、通知列與挖孔對齊建議 */
    fun detect(context: Context, anchorView: View? = null): DeviceCutoutProfile {
        val metrics = context.resources.displayMetrics
        val density = metrics.density.coerceAtLeast(1f)
        val screenWidthPx = resolveScreenWidthPx(context, metrics.widthPixels)
        val screenHeightPx = resolveScreenHeightPx(context, metrics.heightPixels)
        val statusBarHeightPx = measureStatusBarHeightPx(context, anchorView)
        val statusBarHeightDp = (statusBarHeightPx / density).roundToInt().coerceIn(0, 96)
        val cutout = extractDisplayCutout(context, anchorView)
        val bounds = extractCutoutBoundsPx(cutout, screenHeightPx)

        return computeProfile(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            deviceCode = Build.DEVICE.orEmpty(),
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
            density = density,
            smallestScreenWidthDp = context.resources.configuration.smallestScreenWidthDp,
            statusBarHeightDp = statusBarHeightDp,
            cutoutBounds = bounds,
        )
    }

    /** 純 Kotlin 計算核心：融合機型資料庫與硬體挖孔邊界 */
    fun computeProfile(
        manufacturer: String,
        brand: String,
        model: String,
        deviceCode: String,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        smallestScreenWidthDp: Int,
        statusBarHeightDp: Int,
        cutoutBounds: CutoutBoundsPx?,
    ): DeviceCutoutProfile {
        val safeDensity = density.coerceAtLeast(1f)
        val safeWidthPx = screenWidthPx.coerceAtLeast(1)
        val matched = matchModelSpec(manufacturer, brand, model, deviceCode)
        val lowerModel = "$brand $model $deviceCode".lowercase()

        val formFactor = when {
            matched != null -> matched.formFactor
            smallestScreenWidthDp >= 600 ||
                lowerModel.contains("tab") ||
                lowerModel.contains("pad") ||
                lowerModel.contains("tablet") -> DeviceFormFactor.TABLET
            lowerModel.contains("fold") ||
                lowerModel.contains("flip") ||
                lowerModel.contains("razr") -> DeviceFormFactor.FOLDABLE
            else -> DeviceFormFactor.PHONE
        }

        val resolvedStatusBarDp = when {
            statusBarHeightDp > 0 -> statusBarHeightDp.coerceIn(16, 80)
            formFactor == DeviceFormFactor.TABLET -> 28
            else -> 36
        }

        val displayBrand = brand.ifBlank { manufacturer }.trim()
        val displayName = when {
            displayBrand.isNotBlank() && model.startsWith(displayBrand, ignoreCase = true) -> model.trim()
            displayBrand.isNotBlank() && model.isNotBlank() -> "$displayBrand ${model.trim()}"
            model.isNotBlank() -> model.trim()
            else -> "Android 裝置"
        }

        val validBounds = cutoutBounds?.takeIf {
            it.right > it.left && it.bottom > it.top &&
                it.top < screenHeightPx.coerceAtLeast(1) * 0.25f
        }

        if (validBounds != null) {
            val cutoutW = (validBounds.right - validBounds.left) / safeDensity
            val cutoutH = (validBounds.bottom - validBounds.top) / safeDensity
            val cutoutTopDp = (validBounds.top / safeDensity).roundToInt().coerceAtLeast(0)
            val cutoutBottomDp = (validBounds.bottom / safeDensity).roundToInt().coerceAtLeast(0)
            val centerX = (validBounds.left + validBounds.right) / 2f
            val relX = centerX / safeWidthPx

            val position = when {
                relX < 0.36f -> CutoutPosition.LEFT_PUNCH
                relX > 0.64f -> CutoutPosition.RIGHT_PUNCH
                cutoutW >= 46f && cutoutTopDp > 2 -> CutoutPosition.CENTER_PILL
                (validBounds.fromExactPath && cutoutTopDp <= 1) ||
                    (!validBounds.fromExactPath && matched?.position == CutoutPosition.TOP_NOTCH) ||
                    cutoutW >= 72f -> CutoutPosition.TOP_NOTCH
                else -> CutoutPosition.CENTER_PUNCH
            }

            val alignment: Int
            val horizontalOffsetDp: Int
            when (position) {
                CutoutPosition.LEFT_PUNCH -> {
                    alignment = 0
                    horizontalOffsetDp = ((validBounds.left / safeDensity) - 10f).roundToInt().coerceIn(0, 80)
                }
                CutoutPosition.RIGHT_PUNCH -> {
                    alignment = 2
                    val rightInsetDp = (safeWidthPx - validBounds.right) / safeDensity
                    horizontalOffsetDp = -(rightInsetDp - 10f).roundToInt().coerceIn(0, 80)
                }
                CutoutPosition.CENTER_PUNCH,
                CutoutPosition.CENTER_PILL,
                CutoutPosition.TOP_NOTCH,
                CutoutPosition.BEZEL_NO_CUTOUT,
                -> {
                    alignment = 1
                    horizontalOffsetDp = ((centerX - safeWidthPx / 2f) / safeDensity).roundToInt().coerceIn(-40, 40)
                }
            }

            val pillH: Int
            val topOffset: Int
            if (validBounds.fromExactPath) {
                pillH = (cutoutH + 12f).roundToInt().coerceIn(30, maxOf(resolvedStatusBarDp, 38).coerceAtMost(42))
                topOffset = if (position == CutoutPosition.TOP_NOTCH) {
                    0
                } else {
                    val centerYDp = (validBounds.top + validBounds.bottom) / (2f * safeDensity)
                    (centerYDp - pillH / 2f).roundToInt()
                        .coerceIn(0, (resolvedStatusBarDp - pillH).coerceAtLeast(12))
                }
            } else {
                if (position == CutoutPosition.TOP_NOTCH) {
                    pillH = cutoutBottomDp.coerceIn(30, 40)
                    topOffset = 0
                } else {
                    val basePillH = matched?.defaultPillHeightDp ?: (cutoutBottomDp - 2)
                    pillH = basePillH.coerceIn(30, 38)
                    val centeredTop = (cutoutBottomDp - pillH).coerceAtLeast(0) / 2
                    topOffset = if (matched != null && matched.defaultTopOffsetDp + pillH <= resolvedStatusBarDp + 2) {
                        ((centeredTop + matched.defaultTopOffsetDp) / 2).coerceIn(0, 14)
                    } else {
                        centeredTop.coerceIn(0, 14)
                    }
                }
            }

            return DeviceCutoutProfile(
                brand = displayBrand,
                model = model.trim(),
                deviceCode = deviceCode.trim(),
                displayName = displayName,
                formFactor = formFactor,
                cutoutPosition = position,
                matchedModelProfile = matched?.name,
                usedHardwareCutout = true,
                statusBarHeightDp = resolvedStatusBarDp,
                cutoutTopDp = cutoutTopDp,
                cutoutBottomDp = cutoutBottomDp,
                cutoutWidthDp = cutoutW.roundToInt().coerceAtLeast(0),
                cutoutHeightDp = cutoutH.roundToInt().coerceAtLeast(0),
                recommendedTopOffsetDp = topOffset,
                recommendedHorizontalOffsetDp = horizontalOffsetDp,
                recommendedAlignment = alignment,
                recommendedPillHeightDp = pillH,
            )
        }

        // 無硬體挖孔資訊（多半為平板、邊框鏡頭機型、屏下鏡頭或系統隱藏挖孔）
        val fallbackPosition = matched?.position ?: if (formFactor == DeviceFormFactor.TABLET) {
            CutoutPosition.BEZEL_NO_CUTOUT
        } else {
            CutoutPosition.CENTER_PUNCH
        }
        val pillH = when {
            matched != null -> matched.defaultPillHeightDp.coerceIn(28, 42)
            formFactor == DeviceFormFactor.TABLET -> resolvedStatusBarDp.coerceIn(28, 34)
            else -> 34
        }
        val topOffset = when {
            matched != null -> matched.defaultTopOffsetDp.coerceIn(0, 24)
            formFactor == DeviceFormFactor.TABLET -> ((resolvedStatusBarDp - pillH) / 2).coerceAtLeast(0)
            else -> ((resolvedStatusBarDp - 34) / 2).coerceIn(2, 10)
        }
        val alignment = when (fallbackPosition) {
            CutoutPosition.LEFT_PUNCH -> 0
            CutoutPosition.RIGHT_PUNCH -> 2
            else -> 1
        }
        val horizontalOffset = when (fallbackPosition) {
            CutoutPosition.LEFT_PUNCH -> 4
            CutoutPosition.RIGHT_PUNCH -> -4
            else -> 0
        }

        val fallbackWidthDp = when (fallbackPosition) {
            CutoutPosition.CENTER_PILL -> 52
            CutoutPosition.CENTER_PUNCH,
            CutoutPosition.LEFT_PUNCH,
            CutoutPosition.RIGHT_PUNCH,
            CutoutPosition.TOP_NOTCH,
            -> 24
            CutoutPosition.BEZEL_NO_CUTOUT -> 0
        }
        val fallbackHeightDp = if (fallbackPosition == CutoutPosition.BEZEL_NO_CUTOUT) 0 else 22

        return DeviceCutoutProfile(
            brand = displayBrand,
            model = model.trim(),
            deviceCode = deviceCode.trim(),
            displayName = displayName,
            formFactor = formFactor,
            cutoutPosition = fallbackPosition,
            matchedModelProfile = matched?.name,
            usedHardwareCutout = false,
            statusBarHeightDp = resolvedStatusBarDp,
            cutoutTopDp = 0,
            cutoutBottomDp = if (fallbackPosition == CutoutPosition.BEZEL_NO_CUTOUT) 0 else resolvedStatusBarDp,
            cutoutWidthDp = fallbackWidthDp,
            cutoutHeightDp = fallbackHeightDp,
            recommendedTopOffsetDp = topOffset,
            recommendedHorizontalOffsetDp = horizontalOffset,
            recommendedAlignment = alignment,
            recommendedPillHeightDp = pillH,
        )
    }

    /** 依品牌與型號前綴比對內建手機 / 摺疊機 / 平板挖孔資料庫 */
    fun matchModelSpec(
        manufacturer: String,
        brand: String,
        model: String,
        deviceCode: String,
    ): ModelCutoutSpec? {
        val mfr = "$manufacturer $brand".uppercase()
        val m = model.trim().uppercase()
        val d = deviceCode.trim().uppercase()
        val combined = "$mfr $m $d"

        fun startsAny(vararg prefixes: String): Boolean =
            prefixes.any { m.startsWith(it) || d.startsWith(it) }

        fun containsAny(vararg tokens: String): Boolean =
            tokens.any { combined.contains(it) }

        // Samsung
        if (containsAny("SAMSUNG") || m.startsWith("SM-")) {
            return when {
                startsAny("SM-X90", "SM-X91", "SM-X92") ->
                    ModelCutoutSpec("Samsung Galaxy Tab Ultra", DeviceFormFactor.TABLET, CutoutPosition.TOP_NOTCH, 0, 32)
                startsAny("SM-X", "SM-T", "SM-P") ->
                    ModelCutoutSpec("Samsung Galaxy Tab", DeviceFormFactor.TABLET, CutoutPosition.BEZEL_NO_CUTOUT, 2, 32)
                startsAny("SM-F9") ->
                    ModelCutoutSpec("Samsung Galaxy Z Fold", DeviceFormFactor.FOLDABLE, CutoutPosition.CENTER_PUNCH, 6, 34)
                startsAny("SM-F7") ->
                    ModelCutoutSpec("Samsung Galaxy Z Flip", DeviceFormFactor.FOLDABLE, CutoutPosition.CENTER_PUNCH, 6, 34)
                startsAny("SM-G970", "SM-G973", "SM-G975") ->
                    ModelCutoutSpec("Samsung Galaxy S10 系列", DeviceFormFactor.PHONE, CutoutPosition.RIGHT_PUNCH, 6, 34)
                startsAny("SM-G99", "SM-S90", "SM-S91", "SM-S92", "SM-S93", "SM-S94", "SM-S71", "SM-S72", "SM-S73") ->
                    ModelCutoutSpec("Samsung Galaxy S21–S26 / FE 系列", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PUNCH, 6, 34)
                startsAny("SM-N97", "SM-N98") ->
                    ModelCutoutSpec("Samsung Galaxy Note 10/20", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PUNCH, 6, 34)
                startsAny("SM-A", "SM-M", "SM-E") ->
                    ModelCutoutSpec("Samsung Galaxy A/M/F 系列", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PUNCH, 6, 34)
                else -> null
            }
        }

        // Google Pixel
        if (containsAny("GOOGLE", "PIXEL", "TANGORPRO")) {
            return when {
                containsAny("PIXEL TABLET", "TANGORPRO") ->
                    ModelCutoutSpec("Google Pixel Tablet", DeviceFormFactor.TABLET, CutoutPosition.BEZEL_NO_CUTOUT, 2, 32)
                containsAny("PIXEL FOLD") || (containsAny("PIXEL") && containsAny("FOLD")) ->
                    ModelCutoutSpec("Google Pixel Fold", DeviceFormFactor.FOLDABLE, CutoutPosition.CENTER_PUNCH, 8, 36)
                containsAny("PIXEL 4A", "PIXEL 5") ->
                    ModelCutoutSpec("Google Pixel 4a/5 系列", DeviceFormFactor.PHONE, CutoutPosition.LEFT_PUNCH, 6, 34)
                containsAny("PIXEL 6", "PIXEL 7", "PIXEL 8", "PIXEL 9", "PIXEL 10") ->
                    ModelCutoutSpec("Google Pixel 6–10 系列", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PUNCH, 8, 36)
                else -> null
            }
        }

        // Xiaomi / Redmi / POCO
        if (containsAny("XIAOMI", "REDMI", "POCO")) {
            return when {
                containsAny("PAD") || startsAny("21051182", "23043RP34", "24018RPAC", "2410CRP4") ->
                    ModelCutoutSpec("Xiaomi / Redmi Pad", DeviceFormFactor.TABLET, CutoutPosition.BEZEL_NO_CUTOUT, 2, 32)
                containsAny("CIVI", "13 LITE") || startsAny("2209129", "2210129", "23046PNC", "24053PY0") ->
                    ModelCutoutSpec("Xiaomi Civi / 13 Lite", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PILL, 6, 36)
                containsAny("MI 10", "MI 11", "REDMI NOTE 9") || startsAny("M20", "M21") ->
                    ModelCutoutSpec("Xiaomi 10/11 系列", DeviceFormFactor.PHONE, CutoutPosition.LEFT_PUNCH, 6, 34)
                containsAny("XIAOMI 12", "XIAOMI 13", "XIAOMI 14", "XIAOMI 15", "REDMI NOTE 1", "POCO F", "POCO X") ||
                    containsAny("K50", "K60", "K70", "K80") ->
                    ModelCutoutSpec("Xiaomi / Redmi / POCO 置中挖孔", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PUNCH, 6, 34)
                else -> null
            }
        }

        // OnePlus / OPPO / Realme
        if (containsAny("ONEPLUS", "OPPO", "REALME")) {
            return when {
                startsAny("OPD2") || containsAny("PAD") ->
                    ModelCutoutSpec("OPPO / OnePlus / Realme Pad", DeviceFormFactor.TABLET, CutoutPosition.BEZEL_NO_CUTOUT, 2, 32)
                startsAny("IN20", "LE21", "NE22", "CPH2447", "CPH2449", "PHB110") ||
                    containsAny("ONEPLUS 8", "ONEPLUS 9", "ONEPLUS 10", "ONEPLUS 11") ->
                    ModelCutoutSpec("OnePlus 8–11 系列", DeviceFormFactor.PHONE, CutoutPosition.LEFT_PUNCH, 6, 34)
                startsAny("CPH25", "CPH26", "PJD110", "PJZ110", "PGZ110") ||
                    containsAny("ONEPLUS 12", "ONEPLUS 13", "ACE", "NORD 3", "NORD 4") ->
                    ModelCutoutSpec("OnePlus 12/13 / Ace / Nord", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PUNCH, 6, 34)
                startsAny("CPH21", "CPH22", "CPH23", "PEEM00", "PFEM10") ||
                    containsAny("FIND X3", "FIND X5", "RENO 5", "RENO 6", "RENO 7", "RENO 8", "RENO 9") ->
                    ModelCutoutSpec("OPPO Find X3–X5 / Reno 5–9", DeviceFormFactor.PHONE, CutoutPosition.LEFT_PUNCH, 6, 34)
                containsAny("FIND X6", "FIND X7", "FIND X8", "RENO 10", "RENO 11", "RENO 12", "RENO 13", "REALME GT") ->
                    ModelCutoutSpec("OPPO / Realme 置中挖孔", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PUNCH, 6, 34)
                else -> null
            }
        }

        // vivo / iQOO
        if (containsAny("VIVO", "IQOO")) {
            return when {
                startsAny("PA2") || containsAny("PAD") ->
                    ModelCutoutSpec("vivo / iQOO Pad", DeviceFormFactor.TABLET, CutoutPosition.BEZEL_NO_CUTOUT, 2, 32)
                startsAny("V21", "V22", "V23", "V24") ->
                    ModelCutoutSpec("vivo / iQOO 置中挖孔", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PUNCH, 6, 34)
                else -> null
            }
        }

        // ASUS ROG / Zenfone
        if (containsAny("ASUS") || startsAny("ASUS_")) {
            return when {
                startsAny("ASUS_I005", "ASUS_AI2201", "ASUS_AI2205") ->
                    ModelCutoutSpec("ASUS ROG Phone 5–7", DeviceFormFactor.PHONE, CutoutPosition.BEZEL_NO_CUTOUT, 2, 34)
                startsAny("ASUS_AI2401_H", "ASUS_AI2501_H") ->
                    ModelCutoutSpec("ASUS Zenfone 11/12", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PUNCH, 6, 34)
                startsAny("ASUS_AI2401", "ASUS_AI2501") ->
                    ModelCutoutSpec("ASUS ROG Phone 8/9", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PUNCH, 6, 34)
                startsAny("ASUS_I006", "ASUS_AI2202", "ASUS_AI2302") ->
                    ModelCutoutSpec("ASUS Zenfone 8–10", DeviceFormFactor.PHONE, CutoutPosition.LEFT_PUNCH, 6, 34)
                else -> null
            }
        }

        // Sony Xperia
        if (containsAny("SONY", "XPERIA") || startsAny("XQ-", "SO-", "SOG")) {
            return ModelCutoutSpec("Sony Xperia", DeviceFormFactor.PHONE, CutoutPosition.BEZEL_NO_CUTOUT, 2, 32)
        }

        // Nothing / CMF
        if (containsAny("NOTHING", "CMF") || startsAny("A063", "A065", "A142", "A015", "A059")) {
            return when {
                startsAny("A063") ->
                    ModelCutoutSpec("Nothing Phone (1)", DeviceFormFactor.PHONE, CutoutPosition.LEFT_PUNCH, 6, 34)
                else ->
                    ModelCutoutSpec("Nothing / CMF Phone", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PUNCH, 6, 34)
            }
        }

        // Honor / Huawei / Motorola / Lenovo
        return when {
            startsAny("PGT-", "BVL-", "PTP-") ->
                ModelCutoutSpec("Honor Magic Pro 系列", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PILL, 6, 36)
            containsAny("MATEPAD") ->
                ModelCutoutSpec("Huawei MatePad", DeviceFormFactor.TABLET, CutoutPosition.BEZEL_NO_CUTOUT, 2, 32)
            containsAny("LEGION Y700") || (containsAny("LENOVO") && startsAny("TB")) ->
                ModelCutoutSpec("Lenovo Tab / Legion Y700", DeviceFormFactor.TABLET, CutoutPosition.BEZEL_NO_CUTOUT, 2, 32)
            containsAny("RAZR") ->
                ModelCutoutSpec("Motorola Razr", DeviceFormFactor.FOLDABLE, CutoutPosition.CENTER_PUNCH, 6, 34)
            containsAny("MOTOROLA") && containsAny("EDGE") ->
                ModelCutoutSpec("Motorola Edge", DeviceFormFactor.PHONE, CutoutPosition.CENTER_PUNCH, 6, 34)
            else -> null
        }
    }

    private fun measureStatusBarHeightPx(context: Context, anchorView: View?): Int {
        val insets = anchorView?.rootWindowInsets
            ?: (context as? Activity)?.window?.decorView?.rootWindowInsets
            ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching {
                    context.getSystemService(WindowManager::class.java)
                        ?.currentWindowMetrics?.windowInsets
                }.getOrNull()
            } else {
                null
            }

        val fromInsets = if (insets != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
            } else {
                @Suppress("DEPRECATION")
                insets.systemWindowInsetTop
            }
        } else {
            0
        }
        if (fromInsets > 0) return fromInsets

        @Suppress("DiscouragedApi")
        @android.annotation.SuppressLint("InternalInsetResource", "DiscouragedApi")
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
    }

    private fun resolveScreenWidthPx(context: Context, fallback: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val w = runCatching {
                context.getSystemService(WindowManager::class.java)?.currentWindowMetrics?.bounds?.width()
            }.getOrNull()
            if (w != null && w > 0) return w
        }
        return fallback.coerceAtLeast(1)
    }

    private fun resolveScreenHeightPx(context: Context, fallback: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val h = runCatching {
                context.getSystemService(WindowManager::class.java)?.currentWindowMetrics?.bounds?.height()
            }.getOrNull()
            if (h != null && h > 0) return h
        }
        return fallback.coerceAtLeast(1)
    }

    private fun extractDisplayCutout(context: Context, anchorView: View?): DisplayCutout? {
        anchorView?.rootWindowInsets?.displayCutout?.let { return it }
        (context as? Activity)?.window?.decorView?.rootWindowInsets?.displayCutout?.let { return it }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                context.getSystemService(WindowManager::class.java)
                    ?.currentWindowMetrics?.windowInsets?.displayCutout
            }.getOrNull()?.let { return it }
        }
        return null
    }

    private fun extractCutoutBoundsPx(cutout: DisplayCutout?, screenHeightPx: Int): CutoutBoundsPx? {
        if (cutout == null) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val pathBounds = runCatching {
                val path = cutout.cutoutPath ?: return@runCatching null
                val rf = RectF()
                path.computeBounds(rf, true)
                if (rf.width() > 0f && rf.height() > 0f && rf.top < screenHeightPx * 0.25f) {
                    CutoutBoundsPx(rf.left, rf.top, rf.right, rf.bottom, fromExactPath = true)
                } else {
                    null
                }
            }.getOrNull()
            if (pathBounds != null) return pathBounds
        }
        val rect = cutout.boundingRectTop
        if (rect.width() > 0 && rect.height() > 0 && rect.top < screenHeightPx * 0.25f) {
            return CutoutBoundsPx(
                left = rect.left.toFloat(),
                top = rect.top.toFloat(),
                right = rect.right.toFloat(),
                bottom = rect.bottom.toFloat(),
                fromExactPath = false,
            )
        }
        return null
    }
}
