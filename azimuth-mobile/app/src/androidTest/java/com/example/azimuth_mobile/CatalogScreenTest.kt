package com.example.azimuth_mobile

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.io.IOException
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class CatalogScreenTest {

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
    fun catalogShowsLoadedCountries() {
        UiTestHelpers.login(composeRule)
        composeRule.onNodeWithText("Find your country").assertExists()
        composeRule.onNodeWithText("Search countries…").assertExists()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Country 1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Country 2").assertExists()
        composeRule.onNodeWithText("Country 3").assertExists()
    }

    @Test
    fun catalogWithoutNetworkShowsFailureState() {
        TestFakes.country.countriesError = IOException()
        UiTestHelpers.login(composeRule)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("No internet connection").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Check your connection and try again").assertExists()
        composeRule.onNodeWithText("Retry").assertExists()
    }
}
