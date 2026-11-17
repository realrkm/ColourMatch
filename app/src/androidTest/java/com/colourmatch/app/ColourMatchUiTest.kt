package com.colourmatch.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ColourMatchUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun bottomNavigation_displaysAllFourTabs() {
        composeRule.onNodeWithText("Scan").assertIsDisplayed()
        composeRule.onNodeWithText("Visualizer").assertIsDisplayed()
        composeRule.onNodeWithText("Catalog").assertIsDisplayed()
        composeRule.onNodeWithText("Boards").assertIsDisplayed()
    }

    @Test
    fun catalogTab_searchAndOpenColorDetailSheet() {
        composeRule.onNodeWithText("Catalog").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Sherwin-Williams").fetchSemanticsNodes().isNotEmpty()
        }

        // Search for Alabaster
        composeRule.onNodeWithText("Search paint name, code, or #HEX…")
            .performTextInput("Alabaster")

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("SW 7008", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Tap the Alabaster swatch card to open ColorDetailBottomSheet
        composeRule.onAllNodesWithText("SW 7008", substring = true).onFirst().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Lighting & Sheen Simulator").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("HEX").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun visualizerTab_opensUseCasesModalSheet() {
        composeRule.onNodeWithText("Visualizer").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Use Cases").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Use Cases").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Ideal Use Cases & Presets").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Ideal Use Cases & Presets").assertIsDisplayed()
        composeRule.onNodeWithText("Organic Living Room (60-30-10)").assertIsDisplayed()
    }

    @Test
    fun boardsTab_canOpenCreateBoardDialog() {
        composeRule.onNodeWithText("Boards").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("New Room Board").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onAllNodesWithText("New Room Board").onFirst().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("New Room Mood Board").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("New Room Mood Board").assertIsDisplayed()
        composeRule.onNodeWithText("Create Board").assertIsDisplayed()
    }
}
