package com.example.azimuth_mobile

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.azimuth_mobile.domain.model.Recommendation
import com.example.azimuth_mobile.domain.model.RecommendationResult
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.io.IOException
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class RecommendationsScreenTest {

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
    fun recommendationsShowRankedCountries() {
        TestFakes.recommendation.result = RecommendationResult(
            recommendations = listOf(
                Recommendation(
                    countryId = 1,
                    name = "Country 1",
                    score = 0.85,
                    breakdown = emptyMap(),
                    confidence = 1.0,
                    explanation = null
                )
            ),
            algorithm = "geometric_mean",
            parameters = emptyMap()
        )
        UiTestHelpers.login(composeRule)
        composeRule.onNodeWithContentDescription("Set priorities").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Show recommendations").fetchSemanticsNodes().isNotEmpty()
        }
        val showButton = composeRule.onNodeWithText("Show recommendations")
        try {
            showButton.performScrollTo()
        } catch (ignored: AssertionError) {
            // The apply button is already visible when the sheet fits the screen.
        }
        showButton.performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Your recommendations").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Countries matched to your priorities").assertExists()
        composeRule.onNodeWithText("Country 1").assertExists()
        composeRule.onNodeWithText("Score 0.850").assertExists()
    }

    @Test
    fun recommendationsFailureShowsErrorState() {
        TestFakes.recommendation.error = IOException()
        UiTestHelpers.login(composeRule)
        composeRule.onNodeWithContentDescription("Set priorities").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Show recommendations").fetchSemanticsNodes().isNotEmpty()
        }
        val showButton = composeRule.onNodeWithText("Show recommendations")
        try {
            showButton.performScrollTo()
        } catch (ignored: AssertionError) {
            // The apply button is already visible when the sheet fits the screen.
        }
        showButton.performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Couldn’t load recommendations").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("No internet connection. Please try again.").assertExists()
        composeRule.onNodeWithText("Try again").assertExists()
    }
}
