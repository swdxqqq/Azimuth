package com.example.azimuth_mobile

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.azimuth_mobile.testutil.httpError
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class AuthScreenTest {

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
    fun authFormShowsLoginElements() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Welcome back").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Email address").assertExists()
        composeRule.onNodeWithText("Password").assertExists()
        composeRule.onNodeWithText("Sign in").assertExists()
        composeRule.onNodeWithText("Create account").assertExists()
    }

    @Test
    fun invalidEmailShowsValidationError() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Welcome back").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Email address").performTextInput("not-an-email")
        composeRule.onNodeWithText("Password").performTextInput("password123")
        composeRule.onNodeWithText("Sign in").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Enter a valid email address.").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(TestFakes.auth.logins.isEmpty())
    }

    @Test
    fun successfulLoginOpensCatalog() {
        UiTestHelpers.login(composeRule)
        composeRule.onNodeWithText("Find your country").assertExists()
        composeRule.onNodeWithText("Search countries…").assertExists()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Country 1").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun wrongCredentialsShowError() {
        TestFakes.auth.error = httpError(401)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Welcome back").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Email address").performTextInput("user@example.com")
        composeRule.onNodeWithText("Password").performTextInput("password123")
        composeRule.onNodeWithText("Sign in").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Email or password is incorrect.").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
