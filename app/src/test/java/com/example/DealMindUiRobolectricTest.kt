package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DealMindUiRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `command center renders acme corp and comparison arena`() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Acme Corp — Enterprise Data Platform").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("command_center_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("command_center_screen").performScrollToNode(hasText("Before vs. After Memory Arena"))
        composeRule.onNodeWithText("Before vs. After Memory Arena").assertIsDisplayed()
    }

    @Test
    fun `settings dialog opens and displays engine options`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("API & Hindsight Settings").assertIsDisplayed()
        composeRule.onNodeWithTag("test_connection_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("close_settings_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `navigate to ingest and load sample call 5`() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Acme Corp — Enterprise Data Platform").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("bottom_nav_ingest").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ingest_retain_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("load_sample_call_5_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("retain_and_learn_button").performScrollTo().assertIsDisplayed()
    }
}
