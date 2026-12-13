package com.example.azimuth_mobile

import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
class ProfileScreenTest {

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
    fun profileShowsAccountInformation() {
        UiTestHelpers.login(composeRule)
        composeRule.onNodeWithContentDescription("Account").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Account information").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("user@example.com").assertExists()
        composeRule.onNodeWithText("Language").assertExists()
        composeRule.onNodeWithText("Theme").assertExists()
    }

    @Test
    fun signOutReturnsToAuthScreen() {
        UiTestHelpers.login(composeRule)
        composeRule.onNodeWithContentDescription("Account").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Sign out").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Sign out").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Welcome back").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
