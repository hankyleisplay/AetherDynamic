package com.aether.dynamic

import com.aether.dynamic.island.AnimationStyle
import com.aether.dynamic.island.AppLanguage
import com.aether.dynamic.island.IdleStyle
import com.aether.dynamic.island.IslandThemeStyle
import com.aether.dynamic.island.PersistenceMode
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
        }

        assertTrue("Found forbidden brand wording:\n${violations.joinToString("\n")}", violations.isEmpty())
    }
}
