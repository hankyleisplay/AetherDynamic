package com.aether.dynamic

import com.aether.dynamic.island.AnimationStyle
import com.aether.dynamic.island.AppLanguage
import com.aether.dynamic.island.AppThemeMode
import com.aether.dynamic.island.GameModeAction
import com.aether.dynamic.island.IdleStyle
import com.aether.dynamic.island.IslandPhase
import com.aether.dynamic.island.IslandThemeStyle
import com.aether.dynamic.island.PersistenceMode
import com.aether.dynamic.island.RenderQualityMode
import com.aether.dynamic.island.RenderTier
import com.aether.dynamic.ui.AppStrings
import com.aether.dynamic.ui.Strings
import com.aether.dynamic.ui.isEnglishActive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Modifier
import java.util.Locale

class AppStringsTest {

    @Test
    fun resolvesEnglishPreferenceAndSystemLocale() {
        assertTrue(isEnglishActive(AppLanguage.EN, Locale.TAIWAN))
        assertFalse(isEnglishActive(AppLanguage.ZH_TW, Locale.US))
        assertTrue(isEnglishActive(AppLanguage.SYSTEM, Locale.US))
        assertFalse(isEnglishActive(AppLanguage.SYSTEM, Locale.TAIWAN))
        assertFalse(isEnglishActive(AppLanguage.SYSTEM, Locale.TRADITIONAL_CHINESE))
    }

    @Test
    fun englishAndChinesePacksProvideDistinctNonBlankLabels() {
        val en = Strings.of(AppLanguage.EN)
        val zh = Strings.of(AppLanguage.ZH_TW)

        assertEquals("Start Dynamic Island", en.startButton)
        assertEquals("啟動動態島", zh.startButton)
        assertEquals("Active", en.statusRunning)
        assertEquals("運作中", zh.statusRunning)
        assertEquals("Stop", en.stopButton)
        assertEquals("停止", zh.stopButton)
        assertEquals("Standby", en.statusStandby)
        assertEquals("待命", zh.statusStandby)
        assertNotEquals(en.sceneStopwatch, zh.sceneStopwatch)
        assertTrue(en.tabHome.isNotBlank())
        assertTrue(zh.tabHome.isNotBlank())
        assertNotEquals(en.audioOutputPhone, zh.audioOutputPhone)
        assertNotEquals(en.audioOutputUsb, zh.audioOutputUsb)
        assertNotEquals(en.audioOutputWired, zh.audioOutputWired)
        assertNotEquals(en.audioOutputCast, zh.audioOutputCast)
        assertNotEquals(en.cdShuffle, zh.cdShuffle)
        assertNotEquals(en.cdFavorite, zh.cdFavorite)
        assertNotEquals(en.cdRepeat, zh.cdRepeat)
        assertNotEquals(en.cdAudioOutput, zh.cdAudioOutput)

        fun assertDistinct(label: String, enVal: String, zhVal: String) {
            assertTrue("$label (EN) blank", enVal.isNotBlank())
            assertTrue("$label (ZH) blank", zhVal.isNotBlank())
            assertNotEquals("$label must differ between EN and ZH", enVal, zhVal)
        }

        AppThemeMode.entries.forEach { assertDistinct("appThemeLabel($it)", en.appThemeLabel(it), zh.appThemeLabel(it)) }
        RenderQualityMode.entries.forEach {
            assertDistinct("renderQualityLabel($it)", en.renderQualityLabel(it), zh.renderQualityLabel(it))
            assertDistinct("renderQualityDesc($it)", en.renderQualityDesc(it), zh.renderQualityDesc(it))
        }
        RenderTier.entries.forEach { assertDistinct("renderTierLabel($it)", en.renderTierLabel(it), zh.renderTierLabel(it)) }
        GameModeAction.entries.forEach { assertDistinct("gameModeActionLabel($it)", en.gameModeActionLabel(it), zh.gameModeActionLabel(it)) }
        IslandPhase.entries.forEach { assertDistinct("phaseLabel($it)", en.phaseLabel(it), zh.phaseLabel(it)) }

        assertTrue(en.displayRefreshBadge(120).contains("120"))
        assertTrue(zh.displayRefreshBadge(120).contains("120"))
        assertDistinct(
            "renderTierStatusLine",
            en.renderTierStatusLine(RenderTier.HIGH, powerSave = false, lowRam = false),
            zh.renderTierStatusLine(RenderTier.HIGH, powerSave = false, lowRam = false),
        )
        assertDistinct("gameModePackagesButton", en.gameModePackagesButton(3), zh.gameModePackagesButton(3))
        assertDistinct("importSuccessWithWarningsMsg", en.importSuccessWithWarningsMsg(2), zh.importSuccessWithWarningsMsg(2))
        assertDistinct("importFailedMsg", en.importFailedMsg("bad"), zh.importFailedMsg("bad"))
        assertDistinct("accessibilityPrivacyBanner", en.accessibilityPrivacyBanner, zh.accessibilityPrivacyBanner)
        assertDistinct("sandboxTapHint", en.sandboxTapHint, zh.sandboxTapHint)
        assertDistinct("idlePreviewHint", en.idlePreviewHint, zh.idlePreviewHint)
        assertDistinct("dashboardPreviewTitle", en.dashboardPreviewTitle, zh.dashboardPreviewTitle)
        assertDistinct("quickActionsTitle", en.quickActionsTitle, zh.quickActionsTitle)
        assertDistinct("quickActionGameMode", en.quickActionGameMode, zh.quickActionGameMode)
        assertDistinct("quickActionTimer5m", en.quickActionTimer5m, zh.quickActionTimer5m)
        assertDistinct("quickActionTheme", en.quickActionTheme, zh.quickActionTheme)
        assertDistinct("quickActionAlign", en.quickActionAlign, zh.quickActionAlign)
        assertDistinct("statusSummaryTitle", en.statusSummaryTitle, zh.statusSummaryTitle)
        assertDistinct("metricOverlayLabel", en.metricOverlayLabel, zh.metricOverlayLabel)
        assertDistinct("metricOverlayEnhanced", en.metricOverlayEnhanced, zh.metricOverlayEnhanced)
        assertDistinct("metricOverlayStandard", en.metricOverlayStandard, zh.metricOverlayStandard)
        assertDistinct("metricDisplayLabel", en.metricDisplayLabel, zh.metricDisplayLabel)
        assertDistinct("metricActivityLabel", en.metricActivityLabel, zh.metricActivityLabel)
        assertDistinct("metricActivityPlaying", en.metricActivityPlaying, zh.metricActivityPlaying)
        assertDistinct("metricActivityIdle", en.metricActivityIdle, zh.metricActivityIdle)
        assertDistinct("metricActivityCount", en.metricActivityCount(3), zh.metricActivityCount(3))
        assertDistinct("permSummaryTitle", en.permSummaryTitle, zh.permSummaryTitle)
        assertDistinct("permSummaryReady", en.permSummaryReady(4, 6), zh.permSummaryReady(4, 6))
        assertDistinct("permSummaryMissingCore", en.permSummaryMissingCore, zh.permSummaryMissingCore)
        assertDistinct("permSummaryManageButton", en.permSummaryManageButton, zh.permSummaryManageButton)
        assertDistinct("permScreenTitle", en.permScreenTitle, zh.permScreenTitle)
        assertDistinct("permScreenBackDesc", en.permScreenBackDesc, zh.permScreenBackDesc)
        assertDistinct("permCoreGroupTitle", en.permCoreGroupTitle, zh.permCoreGroupTitle)
        assertDistinct("permOptionalGroupTitle", en.permOptionalGroupTitle, zh.permOptionalGroupTitle)
        assertDistinct("permChipOverlay", en.permChipOverlay, zh.permChipOverlay)
        assertDistinct("permChipNotif", en.permChipNotif, zh.permChipNotif)
        assertDistinct("permChipAccess", en.permChipAccess, zh.permChipAccess)
        assertDistinct("permChipBattery", en.permChipBattery, zh.permChipBattery)
        assertDistinct("alignedToastMsg", en.alignedToastMsg(12), zh.alignedToastMsg(12))
        assertDistinct("sidebarExpandDesc", en.sidebarExpandDesc, zh.sidebarExpandDesc)
        assertDistinct("sidebarCompactDesc", en.sidebarCompactDesc, zh.sidebarCompactDesc)
        assertDistinct("sidebarCollapseDesc", en.sidebarCollapseDesc, zh.sidebarCollapseDesc)
        assertDistinct("sidebarOpenDesc", en.sidebarOpenDesc, zh.sidebarOpenDesc)
    }

    @Test
    fun noThirdPartyBrandWordingInUserFacingStrings() {
        val forbidden = listOf(
            "apple",
            "ios",
            "iphone",
            "airpods",
            "magsafe",
            "truedepth",
            "dynamicspot",
            "one ui",
        )
        val violations = mutableListOf<String>()

        fun checkText(source: String, value: String) {
            val lower = value.lowercase(Locale.ROOT)
            forbidden.forEach { term ->
                if (lower.contains(term)) {
                    violations += "$source contains '$term': $value"
                }
            }
        }

        val getters = AppStrings::class.java.declaredMethods.filter { m ->
            Modifier.isPublic(m.modifiers) &&
                !Modifier.isStatic(m.modifiers) &&
                m.parameterCount == 0 &&
                m.returnType == String::class.java &&
                m.name.startsWith("get")
        }
        assertTrue("Expected AppStrings getters to be discovered", getters.size > 20)

        listOf("en" to Strings.of(AppLanguage.EN), "zhTw" to Strings.of(AppLanguage.ZH_TW)).forEach { (lang, pack) ->
            getters.forEach { getter ->
                val value = getter.invoke(pack) as String
                checkText("$lang.${getter.name}", value)
            }
            IslandThemeStyle.entries.forEach {
                checkText("$lang.themeLabel(${it.name})", pack.themeLabel(it))
                checkText("$lang.themeDesc(${it.name})", pack.themeDesc(it))
                checkText("enum.${it.name}.label", it.label)
                checkText("enum.${it.name}.description", it.description)
            }
            AnimationStyle.entries.forEach {
                checkText("$lang.animationLabel(${it.name})", pack.animationLabel(it))
                checkText("enum.${it.name}.label", it.label)
            }
            PersistenceMode.entries.forEach {
                checkText("$lang.persistenceLabel(${it.name})", pack.persistenceLabel(it))
                checkText("enum.${it.name}.label", it.label)
            }
            IdleStyle.entries.forEach {
                checkText("$lang.idleStyleLabel(${it.name})", pack.idleStyleLabel(it))
                checkText("enum.${it.name}.label", it.label)
            }
            AppThemeMode.entries.forEach {
                checkText("$lang.appThemeLabel(${it.name})", pack.appThemeLabel(it))
            }
            RenderQualityMode.entries.forEach {
                checkText("$lang.renderQualityLabel(${it.name})", pack.renderQualityLabel(it))
                checkText("$lang.renderQualityDesc(${it.name})", pack.renderQualityDesc(it))
            }
            RenderTier.entries.forEach {
                checkText("$lang.renderTierLabel(${it.name})", pack.renderTierLabel(it))
            }
            GameModeAction.entries.forEach {
                checkText("$lang.gameModeActionLabel(${it.name})", pack.gameModeActionLabel(it))
            }
            IslandPhase.entries.forEach {
                checkText("$lang.phaseLabel(${it.name})", pack.phaseLabel(it))
            }
        }

        assertTrue("Found forbidden brand wording:\n${violations.joinToString("\n")}", violations.isEmpty())
    }
}
