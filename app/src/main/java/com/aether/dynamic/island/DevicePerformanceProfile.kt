package com.aether.dynamic.island

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.Display
import androidx.compose.runtime.Immutable

/** User-selectable render quality policy for adaptive visual degradation. */
enum class RenderQualityMode {
    AUTO,
    HIGH,
    BALANCED,
    ECO,
}

/** Resolved runtime rendering tier derived from mode, power-save state, and device RAM. */
enum class RenderTier {
    HIGH,
    BALANCED,
    ECO,
}

/**
 * Snapshot of display refresh rate and hardware performance constraints used to tune
 * spring stiffness, optical blur, ambient glow pulses, and waveform motion.
 */
@Immutable
data class DevicePerformanceProfile(
    val refreshRateHz: Float,
    val refreshBucketHz: Int,
    val isLowRamDevice: Boolean,
    val isPowerSaveMode: Boolean,
    val effectiveTier: RenderTier,
    val allowBlur: Boolean,
    val allowAuraAnimation: Boolean,
    val allowGlowPulse: Boolean,
    val allowWaveformMotion: Boolean,
    val springStiffnessScale: Float,
    val isReduceMotion: Boolean = false,
) {
    companion object {
        val DEFAULT = DevicePerformanceProfile(
            refreshRateHz = 60f,
            refreshBucketHz = 60,
            isLowRamDevice = false,
            isPowerSaveMode = false,
            effectiveTier = RenderTier.HIGH,
            allowBlur = true,
            allowAuraAnimation = true,
            allowGlowPulse = true,
            allowWaveformMotion = true,
            springStiffnessScale = 1.0f,
            isReduceMotion = false,
        )

        /** Pure JVM-testable tier and capability resolver. */
        fun resolve(
            mode: RenderQualityMode,
            refreshRateHz: Float,
            isLowRamDevice: Boolean,
            isPowerSaveMode: Boolean,
            sdkInt: Int,
            isReduceMotion: Boolean = false,
            isSoftwareRenderer: Boolean = false,
        ): DevicePerformanceProfile {
            val safeHz = if (refreshRateHz.isFinite() && refreshRateHz >= 30f) refreshRateHz else 60f
            val bucket = when {
                safeHz >= 135f -> 144
                safeHz >= 105f -> 120
                safeHz >= 75f -> 90
                else -> 60
            }
            val effectiveTier = when (mode) {
                RenderQualityMode.ECO -> RenderTier.ECO
                RenderQualityMode.BALANCED -> RenderTier.BALANCED
                RenderQualityMode.HIGH -> RenderTier.HIGH
                RenderQualityMode.AUTO -> when {
                    isPowerSaveMode -> RenderTier.ECO
                    isLowRamDevice || isSoftwareRenderer -> RenderTier.BALANCED
                    else -> RenderTier.HIGH
                }
            }
            val stiffnessScale = if (isReduceMotion) {
                1.0f
            } else {
                when (bucket) {
                    144, 120 -> 1.08f
                    90 -> 1.04f
                    else -> 1.0f
                }
            }
            return DevicePerformanceProfile(
                refreshRateHz = safeHz,
                refreshBucketHz = bucket,
                isLowRamDevice = isLowRamDevice,
                isPowerSaveMode = isPowerSaveMode,
                effectiveTier = effectiveTier,
                allowBlur = effectiveTier == RenderTier.HIGH && sdkInt >= 31,
                allowAuraAnimation = !isReduceMotion && effectiveTier != RenderTier.ECO,
                allowGlowPulse = !isReduceMotion && effectiveTier == RenderTier.HIGH,
                allowWaveformMotion = !isReduceMotion && effectiveTier != RenderTier.ECO,
                springStiffnessScale = stiffnessScale,
                isReduceMotion = isReduceMotion,
            )
        }

        /** Pure JVM-testable check identifying Android emulators that rely on software GPU rendering. */
        fun isEmulatorBuild(
            fingerprint: String,
            hardware: String,
            model: String,
            product: String,
        ): Boolean {
            val fp = fingerprint.lowercase()
            val hw = hardware.lowercase()
            val md = model.lowercase()
            val pr = product.lowercase()
            return hw.contains("ranchu") ||
                hw.contains("goldfish") ||
                fp.startsWith("generic") ||
                fp.startsWith("unknown") ||
                fp.contains("emulator") ||
                md.contains("emulator") ||
                md.contains("android sdk built for") ||
                pr.contains("sdk_gphone") ||
                pr.contains("emulator") ||
                pr.contains("vbox86p")
        }

        fun isSoftwareRendererDevice(): Boolean = isEmulatorBuild(
            fingerprint = Build.FINGERPRINT.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            model = Build.MODEL.orEmpty(),
            product = Build.PRODUCT.orEmpty(),
        )

        /** Reads live display refresh rate, low-RAM flag, battery saver, reduce-motion, and renderer state on Android. */
        fun detect(context: Context, mode: RenderQualityMode): DevicePerformanceProfile {
            val hz = readRefreshRateHz(context)
            val lowRam = isLowRam(context)
            val powerSave = isPowerSave(context)
            val reduceMotion = readReduceMotion(context)
            return resolve(
                mode = mode,
                refreshRateHz = hz,
                isLowRamDevice = lowRam,
                isPowerSaveMode = powerSave,
                sdkInt = Build.VERSION.SDK_INT,
                isReduceMotion = reduceMotion,
                isSoftwareRenderer = isSoftwareRendererDevice(),
            )
        }

        fun readRefreshRateHz(context: Context): Float = runCatching {
            val dm = context.getSystemService(DisplayManager::class.java)
            val rate = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 60f
            if (rate.isFinite() && rate >= 30f) rate else 60f
        }.getOrDefault(60f)

        fun isLowRam(context: Context): Boolean = runCatching {
            context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true
        }.getOrDefault(false)

        fun isPowerSave(context: Context): Boolean = runCatching {
            context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        }.getOrDefault(false)

        fun readReduceMotion(context: Context): Boolean = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}
