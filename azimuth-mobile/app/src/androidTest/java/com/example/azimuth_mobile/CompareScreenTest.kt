package com.example.azimuth_mobile

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class CompareScreenTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        hiltRule.inject()
        TestFakes.reset()
        TestFakes.seedCatalog()
    }

    @Test
    fun compareEmptyStateShowsHint() {
        UiTestHelpers.login(composeRule)
        composeRule.onNodeWithText("Compare").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("No countries selected").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Add countries to compare them side by side").assertExists()
    }

    @Test
    fun compareAddsCountryFromBottomSheet() {
        UiTestHelpers.login(composeRule)
        composeRule.onNodeWithText("Compare").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("No countries selected").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Add Country").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Country 1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Add Country 1 to compare").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Visual Comparison").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Country 1").assertExists()
    }
}
