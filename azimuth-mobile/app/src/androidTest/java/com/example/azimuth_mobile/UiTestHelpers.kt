package com.example.azimuth_mobile

import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.rules.ActivityScenarioRule

object UiTestHelpers {

    fun login(rule: AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>) {
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("Welcome back").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Email address").performTextInput("user@example.com")
        rule.onNodeWithText("Password").performTextInput("password123")
        rule.onNodeWithText("Sign in").performClick()
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithText("Find your country").fetchSemanticsNodes().isNotEmpty()
        }
    }

    fun openDetail(rule: AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>, countryName: String = "Country 1") {
        login(rule)
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText(countryName).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText(countryName).performClick()
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithText("Similar").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
