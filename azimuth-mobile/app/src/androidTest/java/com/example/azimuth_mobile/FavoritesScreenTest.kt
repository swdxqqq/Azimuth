package com.example.azimuth_mobile

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.azimuth_mobile.domain.model.FavoriteCountry
import com.example.azimuth_mobile.domain.model.FavoriteFolder
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class FavoritesScreenTest {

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
    fun favoritesEmptyStateShowsHint() {
        UiTestHelpers.login(composeRule)
        composeRule.onNodeWithText("Favorites").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("No countries in Favorites yet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Start adding countries to your favorites to see them here").assertExists()
    }

    @Test
    fun favoritesShowSeededCountryAndFolder() {
        TestFakes.user.favoriteIds.add(1)
        TestFakes.user.folders.add(
            FavoriteFolder(
                id = 0,
                name = "Favorites",
                countries = listOf(
                    FavoriteCountry(
                        id = 1,
                        name = "Country 1",
                        code = "C1",
                        capital = "Capital 1",
                        flagUrl = "",
                        addedAt = "0"
                    )
                ),
                createdAt = "0"
            )
        )
        TestFakes.user.folders.add(
            FavoriteFolder(id = 1, name = "Trips", countries = emptyList(), createdAt = "0")
        )
        UiTestHelpers.login(composeRule)
        composeRule.onNodeWithText("Favorites").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Country 1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Trips").assertExists()
    }
}
