package com.aether.dynamic

import com.aether.dynamic.island.AnimationStyle
import com.aether.dynamic.island.AppThemeMode
import com.aether.dynamic.island.GameModeAction
import com.aether.dynamic.island.IslandSettings
import com.aether.dynamic.island.IslandThemeStyle
import com.aether.dynamic.island.RenderQualityMode
import com.aether.dynamic.island.SettingsBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupTest {
    @Test fun roundTripPreservesValues() {
        val s = IslandSettings(
            appThemeMode = AppThemeMode.LIGHT,
            renderQualityMode = RenderQualityMode.ECO,
            gameModeEnabled = true,
            gameModeAction = GameModeAction.MINIMAL_COMPACT,
            gamePackages = setOf("com.game.a", "com.game.b"),
            favoritePackages = listOf("a.b", "c\"d\\e"),
        )
        val json = SettingsBackup.exportJson(s, "1.0", 123L)
        val res = SettingsBackup.importJson(json, IslandSettings()).getOrThrow()
        assertEquals(AppThemeMode.LIGHT, res.settings.appThemeMode)
        assertEquals(RenderQualityMode.ECO, res.settings.renderQualityMode)
        assertEquals(GameModeAction.MINIMAL_COMPACT, res.settings.gameModeAction)
        assertEquals(s.gamePackages, res.settings.gamePackages)
        assertEquals(s.favoritePackages, res.settings.favoritePackages)
        assertTrue(res.settings.gameModeEnabled)
    }

    @Test fun importKeepsCurrentEnabledFlag() {
        val json = SettingsBackup.exportJson(IslandSettings(enabled = false), "1", 1L)
        val res = SettingsBackup.importJson(json, IslandSettings(enabled = true)).getOrThrow()
        assertTrue(res.settings.enabled)
    }

    @Test fun rejectsMalformedAndFutureSchema() {
        assertTrue(SettingsBackup.importJson("not json", IslandSettings()).isFailure)
        assertTrue(SettingsBackup.importJson("", IslandSettings()).isFailure)
        assertTrue(SettingsBackup.importJson("{\"schemaVersion\": 99}", IslandSettings()).isFailure)
    }

    @Test fun migratesLegacyEnumNames() {
        val json = """
            {
              "schemaVersion": 1,
              "settings": {
                "themeStyle": "APPLE_OLED",
                "animationStyle": "IOS_SPRING"
              }
            }
        """.trimIndent()
        val res = SettingsBackup.importJson(json, IslandSettings()).getOrThrow()
        assertEquals(IslandThemeStyle.OBSIDIAN_OLED, res.settings.themeStyle)
        assertEquals(AnimationStyle.FLUID_SPRING, res.settings.animationStyle)
    }

    @Test fun clampsOutOfRangeValuesAndRecordsWarnings() {
        val json = """
            {
              "schemaVersion": 1,
              "settings": {
                "topOffsetDp": 999,
                "pillHeightDp": 5,
                "scale": 9.0,
                "favoritePackages": ["p1", "p2", "p3", "p4", "p5", "p6", "p7"],
                "appThemeMode": "UNKNOWN_MODE",
                "gameModeEnabled": "not-a-bool"
              }
            }
        """.trimIndent()
        val res = SettingsBackup.importJson(json, IslandSettings()).getOrThrow()
        assertEquals(96, res.settings.topOffsetDp)
        assertEquals(28, res.settings.pillHeightDp)
        assertEquals(1.3f, res.settings.scale, 0.0001f)
        assertEquals(5, res.settings.favoritePackages.size)
        assertTrue("Expected warnings for unknown enum and invalid boolean", res.warnings.isNotEmpty())
    }
}
