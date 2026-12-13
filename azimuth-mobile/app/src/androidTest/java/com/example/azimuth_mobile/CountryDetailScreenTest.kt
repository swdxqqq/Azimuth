package com.example.azimuth_mobile

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.azimuth_mobile.domain.model.CountryDetails
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class CountryDetailScreenTest {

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
    fun detailShowsCountryInformation() {
        TestFakes.country.detailResult = CountryDetails(
            country = TestData.country(1, "Country 1"),
            metrics = null,
            economicIndicators = null,
            news = null
        )
        UiTestHelpers.openDetail(composeRule)
        // "Country 1" встречается и в карточке каталога, и в заголовке деталей.
        composeRule.onAllNodesWithText("Country 1").onFirst().assertExists()
        composeRule.onNodeWithText("Similar").assertExists()
        // Кнопка новостей находится ниже видимой области LazyColumn.
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Latest news"))
        composeRule.onNodeWithText("Latest news").assertExists()
    }

    @Test
    fun detailLoadFailureShowsErrorState() {
        TestFakes.country.detailError = RuntimeException("detail unavailable")
        UiTestHelpers.login(composeRule)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Country 1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Country 1").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Failed to load country").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("We couldn’t load the country details. Please try again.").assertExists()
    }
}
