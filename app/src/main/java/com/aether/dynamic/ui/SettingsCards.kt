package com.aether.dynamic.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.dynamic.BuildConfig
import com.aether.dynamic.island.AppThemeMode
import com.aether.dynamic.island.DevicePerformanceProfile
import com.aether.dynamic.island.GameModeAction
import com.aether.dynamic.island.IslandBus
import com.aether.dynamic.island.IslandSettings
import com.aether.dynamic.island.RenderQualityMode
import com.aether.dynamic.island.SettingsBackup

/** App theme (system / dark / light) selector. */
@Composable
fun ThemeModeCard(
    settings: IslandSettings,
    strings: AppStrings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
) {
    LiquidGlassCard(title = strings.appThemeCardTitle, subtitle = strings.appThemeCardSubtitle) {
        LiquidGlassChipRow(
            items = AppThemeMode.entries,
            selected = settings.appThemeMode,
            labelOf = strings::appThemeLabel,
            onSelect = { m -> onUpdateSettings { it.copy(appThemeMode = m) } },
        )
    }
}

/** Render quality tier with live refresh-rate / power-save diagnostics. */
@Composable
fun RenderQualityCard(
    settings: IslandSettings,
    strings: AppStrings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
) {
    val hz by IslandBus.displayRefreshRateHz.collectAsState()
    val powerSave by IslandBus.powerSaveActive.collectAsState()
    val context = LocalContext.current
    val isSoftwareRenderer = remember { DevicePerformanceProfile.isSoftwareRendererDevice() }
    val profile = remember(settings.renderQualityMode, hz, powerSave, isSoftwareRenderer) {
        DevicePerformanceProfile.resolve(
            mode = settings.renderQualityMode,
            refreshRateHz = hz,
            isLowRamDevice = DevicePerformanceProfile.isLowRam(context),
            isPowerSaveMode = powerSave,
            sdkInt = android.os.Build.VERSION.SDK_INT,
            isReduceMotion = DevicePerformanceProfile.readReduceMotion(context),
            isSoftwareRenderer = isSoftwareRenderer,
        )
    }
    LiquidGlassCard(
        title = strings.performanceCardTitle,
        subtitle = strings.performanceCardSubtitle,
        trailingBadge = { LiquidGlassCapsule(text = strings.displayRefreshBadge(profile.refreshBucketHz), active = true) },
    ) {
        LiquidGlassChipRow(
            items = RenderQualityMode.entries,
            selected = settings.renderQualityMode,
            labelOf = strings::renderQualityLabel,
            onSelect = { m -> onUpdateSettings { it.copy(renderQualityMode = m) } },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            strings.renderQualityDesc(settings.renderQualityMode),
            color = AetherGlassTheme.palette.textSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            strings.renderTierStatusLine(profile.effectiveTier, profile.isPowerSaveMode, profile.isLowRamDevice),
            color = AetherGlassTheme.palette.textTertiary,
            fontSize = 11.5.sp,
        )
    }
}

/** Game Mode: hide or minimise the island while a game is in the foreground. */
@Composable
fun GameModeCard(
    settings: IslandSettings,
    strings: AppStrings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
) {
    val foregroundGame by IslandBus.foregroundGameActive.collectAsState()
    val manual by IslandBus.manualGameModeActive.collectAsState()
    var showPicker by remember { mutableStateOf(false) }
    val active = settings.gameModeEnabled && (foregroundGame || manual)

    LiquidGlassCard(
        title = strings.gameModeCardTitle,
        subtitle = strings.gameModeCardSubtitle,
        trailingBadge = {
            LiquidGlassStatusPill(
                text = if (active) strings.gameModeActiveBadge else strings.gameModeInactiveBadge,
                active = active,
            )
        },
    ) {
        LiquidGlassToggleRow(
            title = strings.gameModeToggleTitle,
            description = strings.gameModeToggleDesc,
            checked = settings.gameModeEnabled,
        ) { v -> onUpdateSettings { it.copy(gameModeEnabled = v) } }
        if (settings.gameModeEnabled) {
            Text(
                strings.gameModeActionHeader,
                color = AetherGlassTheme.palette.textPrimary,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(6.dp))
            LiquidGlassChipRow(
                items = GameModeAction.entries,
                selected = settings.gameModeAction,
                labelOf = strings::gameModeActionLabel,
                onSelect = { a -> onUpdateSettings { it.copy(gameModeAction = a) } },
            )
            Spacer(Modifier.height(6.dp))
            LiquidGlassToggleRow(
                title = strings.gameModeManualTitle,
                description = strings.gameModeManualDesc,
                checked = manual,
            ) { IslandBus.setManualGameModeActive(it) }
            Spacer(Modifier.height(4.dp))
            LiquidGlassButton(
                text = strings.gameModePackagesButton(settings.gamePackages.size),
                onClick = { showPicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                strings.gameModeLimitationNote,
                color = AetherGlassTheme.palette.textTertiary,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
        }
    }
    if (showPicker) {
        AppPickerSheet(
            title = strings.gameModePickerTitle,
            subtitle = strings.gameModePickerSubtitle,
            selectedPackages = settings.gamePackages,
            strings = strings,
            onSelectionChanged = { next -> onUpdateSettings { it.copy(gamePackages = next) } },
            onDismiss = { showPicker = false },
        )
    }
}

/** Settings export / import through the Storage Access Framework (local only). */
@Composable
fun BackupCard(
    strings: AppStrings,
    onApplyImported: (IslandSettings) -> Unit,
    sidebarMode: NavigationSidebarMode? = null,
    onApplySidebarMode: (NavigationSidebarMode) -> Unit = {},
) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                val json = SettingsBackup.exportJson(
                    settings = IslandBus.settings.value,
                    appVersion = BuildConfig.VERSION_NAME,
                    sidebarMode = sidebarMode,
                )
                context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    ?: error("no stream")
            }.isSuccess
            message = if (ok) strings.exportSuccessMsg else strings.exportFailedMsg
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                } ?: error("no stream")
                SettingsBackup.importJson(raw, IslandBus.settings.value).getOrThrow()
            }
            message = result.fold(
                onSuccess = {
                    onApplyImported(it.settings)
                    it.sidebarMode?.let(onApplySidebarMode)
                    if (it.warnings.isEmpty()) strings.importSuccessMsg
                    else strings.importSuccessWithWarningsMsg(it.warnings.size)
                },
                onFailure = { strings.importFailedMsg(it.message ?: "?") },
            )
        }
    }

    LiquidGlassCard(title = strings.backupCardTitle, subtitle = strings.backupCardSubtitle) {
        Text(
            strings.backupCardDesc,
            color = AetherGlassTheme.palette.textSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            LiquidGlassButton(
                text = strings.exportSettingsButton,
                onClick = { exportLauncher.launch("aether-dynamic-settings.json") },
                modifier = Modifier.weight(1f),
            )
            LiquidGlassButton(
                text = strings.importSettingsButton,
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                modifier = Modifier.weight(1f),
            )
        }
        message?.let {
            Spacer(Modifier.height(8.dp))
            LiquidGlassInfoBanner(text = it)
        }
    }
}
