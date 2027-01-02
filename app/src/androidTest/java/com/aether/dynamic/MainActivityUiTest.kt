package com.aether.dynamic

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end Compose UI instrumentation tests for [MainActivity] navigation
 * and the v0.5.0 Material Debug Lab.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeDisplaysBrandAndStartButton() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Aether Dynamic").assertExists()
        composeRule.onNode(
            hasText("Start Dynamic Island") or hasText("啟動動態島"),
        ).assertExists()
    }

    @Test
    fun navigateAcrossTabsAndOpenCloseMaterialDebugLab() {
        composeRule.waitForIdle()

        // Switch to Apps tab
        composeRule.onNode(
            hasText("Apps") or hasText("應用"),
            useUnmergedTree = true,
        ).performClick()
        composeRule.waitForIdle()

        // Switch to Style / Appearance tab
        composeRule.onNode(
            hasText("Style") or hasText("外觀"),
            useUnmergedTree = true,
        ).performClick()
        composeRule.waitForIdle()

        // Open Material Debug Lab
        composeRule.onNode(
            hasText("Open Lab") or hasText("進入實驗室"),
        ).performScrollTo().performClick()
        composeRule.waitForIdle()

        // Verify diagnostics header & reset control are present
        composeRule.onNode(
            hasText("Pipeline Diagnostics") or hasText("渲染管線與降級診斷"),
        ).assertExists()

        // Return to Style tab
        composeRule.onNode(
            hasContentDescription("Back") or hasContentDescription("返回"),
        ).performClick()
        composeRule.waitForIdle()

        // Switch to System / Behavior tab
        composeRule.onNode(
            hasText("System") or hasText("互動"),
            useUnmergedTree = true,
        ).performClick()
        composeRule.waitForIdle()

        composeRule.onNode(
            hasText("Settings Backup") or hasText("設定備份與還原"),
        ).performScrollTo().assertExists()
    }
}
