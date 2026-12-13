package com.example.azimuth_mobile.presentation.catalog

import com.example.azimuth_mobile.FakeCountryRepository
import com.example.azimuth_mobile.FakeRecommendationRepository
import com.example.azimuth_mobile.FakeUserRepository
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.TestData
import com.example.azimuth_mobile.domain.model.PagedResult
import com.example.azimuth_mobile.domain.model.Preference
import com.example.azimuth_mobile.domain.model.Recommendation
import com.example.azimuth_mobile.domain.model.RecommendationExplanation
import com.example.azimuth_mobile.domain.model.RecommendationResult
import com.example.azimuth_mobile.domain.usecase.ChangeFavoriteFolderCountryUseCase
import com.example.azimuth_mobile.domain.usecase.CreateFavoriteFolderUseCase
import com.example.azimuth_mobile.domain.usecase.DeleteFavoriteFolderUseCase
import com.example.azimuth_mobile.domain.usecase.GetCountriesUseCase
import com.example.azimuth_mobile.domain.usecase.GetFavoriteFoldersUseCase
import com.example.azimuth_mobile.domain.usecase.GetFavoritesUseCase
import com.example.azimuth_mobile.domain.usecase.GetRecommendationsUseCase
import com.example.azimuth_mobile.domain.usecase.ToggleFavoriteUseCase
import com.example.azimuth_mobile.domain.usecase.UpdateFavoriteFolderUseCase
import com.example.azimuth_mobile.testutil.httpError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {

    private lateinit var fakeCountry: FakeCountryRepository
    private lateinit var fakeRecommendations: FakeRecommendationRepository
    private lateinit var fakeUser: FakeUserRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        fakeCountry = FakeCountryRepository()
        fakeRecommendations = FakeRecommendationRepository()
        fakeUser = FakeUserRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): CatalogViewModel = CatalogViewModel(
        getCountries = GetCountriesUseCase(fakeCountry),
        getRecommendations = GetRecommendationsUseCase(fakeRecommendations),
        getFavorites = GetFavoritesUseCase(fakeUser),
        toggleFavoriteUseCase = ToggleFavoriteUseCase(fakeUser),
        getFavoriteFolders = GetFavoriteFoldersUseCase(fakeUser),
        createFavoriteFolder = CreateFavoriteFolderUseCase(fakeUser),
        changeFavoriteFolderCountry = ChangeFavoriteFolderCountryUseCase(fakeUser),
        updateFavoriteFolder = UpdateFavoriteFolderUseCase(fakeUser),
        deleteFavoriteFolder = DeleteFavoriteFolderUseCase(fakeUser)
    )

    @Test
    fun initLoadsCountriesAndFavorites() = runTest {
        fakeCountry.countriesResult = PagedResult(
            items = listOf(
                TestData.listItem(1, "France"),
                TestData.listItem(2, "Japan"),
                TestData.listItem(3, "United States", region = "North America")
            ),
            total = 3,
            page = 1
        )
        fakeUser.favoriteIds += 1

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3, state.countries.size)
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(listOf(1), state.favoriteIds)
        assertEquals(listOf(Triple(1, 100, null)), fakeCountry.calls)
    }

    @Test
    fun loadCountriesMapsIoExceptionToNoInternet() = runTest {
        fakeCountry.countriesError = IOException("offline")

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(CatalogError.NoInternet, viewModel.uiState.value.error)
        // Favorites still load even when the catalog request fails.
        assertTrue(fakeUser.getFavoritesCalled)
    }

    @Test
    fun loadCountriesMapsHttpExceptionToGeneral() = runTest {
        fakeCountry.countriesError = httpError(500)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(CatalogError.General, viewModel.uiState.value.error)
        assertTrue(fakeUser.getFavoritesCalled)
    }

    @Test
    fun http401SkipsFavoriteLoad() = runTest {
        fakeCountry.countriesError = httpError(401)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(CatalogError.General, viewModel.uiState.value.error)
        assertFalse(fakeUser.getFavoritesCalled)
    }

    @Test
    fun visibleCountriesFiltersByRegionAndQuery() = runTest {
        fakeCountry.countriesResult = PagedResult(
            items = listOf(
                TestData.listItem(1, "France", region = "Europe"),
                TestData.listItem(2, "Japan", region = "Asia"),
                TestData.listItem(3, "United States", region = "North America"),
                TestData.listItem(4, "Finland", region = "Europe")
            ),
            total = 4,
            page = 1
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onRegionSelected("Europe")
        assertEquals(
            listOf("France", "Finland"),
            viewModel.uiState.value.visibleCountries.map { it.country.name }
        )

        viewModel.onRegionSelected("America")
        assertEquals(
            listOf("United States"),
            viewModel.uiState.value.visibleCountries.map { it.country.name }
        )

        viewModel.onRegionSelected("All")
        viewModel.onQueryChanged("land")
        assertEquals(
            listOf("Finland"),
            viewModel.uiState.value.visibleCountries.map { it.country.name }
        )
    }

    @Test
    fun createFolderValidatesLength() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.createFolder("   ")
        assertEquals(
            "Folder names must be 1–20 characters.",
            viewModel.uiState.value.folderActionError
        )

        viewModel.createFolder("x".repeat(21))
        assertEquals(
            "Folder names must be 1–20 characters.",
            viewModel.uiState.value.folderActionError
        )

        viewModel.createFolder("Travel")
        val state = viewModel.uiState.value
        assertNull(state.folderActionError)
        assertEquals(1, state.favoriteFolders.size)
        assertEquals("Travel", state.favoriteFolders.first().name)
        assertEquals(1, state.selectedFavoriteFolderId)
    }

    @Test
    fun selectFavoriteFolderOnlyForExisting() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.createFolder("Travel")
        viewModel.selectFavoriteFolder(1)
        assertEquals(1, viewModel.uiState.value.selectedFavoriteFolderId)

        viewModel.selectFavoriteFolder(99)
        assertEquals(1, viewModel.uiState.value.selectedFavoriteFolderId)
    }

    @Test
    fun deleteFolderIgnoresSystemFolder() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.deleteFolder(0)

        assertTrue(fakeUser.deletedFolderIds.isEmpty())
    }

    @Test
    fun addCountryToSystemFolderUpdatesFavorites() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.addCountryToFolder(0, 5)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.favoriteIds.contains(5))
        assertEquals(listOf(0 to 5), fakeUser.folderCountryAdds)
    }

    @Test
    fun toggleFavoriteAddsAndRemoves() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleFavorite(5)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.favoriteIds.contains(5))
        assertTrue(fakeUser.addedFavoriteIds.contains(5))

        viewModel.toggleFavorite(5)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.favoriteIds.contains(5))
        assertTrue(fakeUser.removedFavoriteIds.contains(5))
    }

    @Test
    fun deleteFolderRemovesFolder() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.createFolder("Travel")
        viewModel.createFolder("Work")
        viewModel.selectFavoriteFolder(2)

        viewModel.deleteFolder(2)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("Travel"), state.favoriteFolders.map { it.name })
        assertEquals(0, state.selectedFavoriteFolderId)
        assertNull(state.folderActionError)
    }

    @Test
    fun renameFolderValidatesLengthAndSystemFolder() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.createFolder("Travel")

        viewModel.renameFolder(0, "New name")
        assertEquals(
            "Folder names must be 1–20 characters.",
            viewModel.uiState.value.folderActionError
        )

        viewModel.renameFolder(1, "x".repeat(21))
        assertEquals(
            "Folder names must be 1–20 characters.",
            viewModel.uiState.value.folderActionError
        )
    }

    @Test
    fun renameFolderUpdatesFolderName() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.createFolder("Travel")

        viewModel.renameFolder(1, "  Trips  ")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.folderActionError)
        assertEquals("Trips", state.favoriteFolders.first().name)
        assertEquals(listOf(1 to "Trips"), fakeUser.updatedFolders)
    }

    @Test
    fun loadFavoritesErrorSetsActionError() = runTest {
        fakeCountry.countriesResult = PagedResult(
            items = listOf(TestData.listItem(1, "France")),
            total = 1,
            page = 1
        )
        fakeUser.favoritesError = httpError(500)

        val viewModel = createViewModel()
        advanceUntilIdle()

        // The catalog still loads; the favorite failure surfaces as an action error.
        assertNull(viewModel.uiState.value.error)
        assertEquals(
            R.string.favorite_action_error,
            viewModel.uiState.value.favoriteActionError
        )
    }

    @Test
    fun compareTogglesWithoutDuplicates() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.addToCompare(1)
        viewModel.addToCompare(1)

        assertEquals(listOf(1), viewModel.uiState.value.compareIds)

        viewModel.removeFromCompare(1)

        assertTrue(viewModel.uiState.value.compareIds.isEmpty())
    }

    @Test
    fun loadRecommendationsRanksCountriesAndCarriesExplanation() = runTest {
        fakeCountry.countriesResult = PagedResult(
            items = listOf(TestData.listItem(1, "Switzerland")),
            total = 1,
            page = 1
        )
        fakeRecommendations.result = RecommendationResult(
            recommendations = listOf(
                Recommendation(
                    countryId = 1,
                    name = "Switzerland",
                    score = 0.9,
                    breakdown = emptyMap(),
                    confidence = 1.0,
                    explanation = RecommendationExplanation(
                        criteria = emptyList(),
                        temperature = null,
                        summary = "s"
                    )
                )
            ),
            algorithm = "geometric_mean",
            parameters = emptyMap()
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.loadRecommendations(
            preferences = listOf(Preference(metric = "safety", priority = 8, enabled = true)),
            temperaturePreference = null
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.recommendationCountries.size)
        assertEquals(1, state.recommendationCountries.first().rank)
        assertEquals("Switzerland", state.recommendationCountries.first().item.country.name)
        assertEquals(0.9, state.recommendationCountries.first().score, 0.0001)
        assertEquals("s", state.recommendationCountries.first().explanation?.summary)
        assertFalse(state.isRecommendationsLoading)
        assertNull(state.recommendationsError)
    }

    @Test
    fun loadRecommendationsReportsMissingCatalog() = runTest {
        fakeRecommendations.result = RecommendationResult(
            recommendations = listOf(
                Recommendation(
                    countryId = 999,
                    name = "Nowhere",
                    score = 0.5,
                    breakdown = emptyMap(),
                    confidence = 1.0,
                    explanation = null
                )
            ),
            algorithm = "geometric_mean",
            parameters = emptyMap()
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.loadRecommendations(
            preferences = listOf(Preference(metric = "safety", priority = 8, enabled = true)),
            temperaturePreference = null
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.recommendationCountries.isEmpty())
        assertEquals(
            "The recommended countries are not in the loaded catalog.",
            state.recommendationsError
        )
        assertFalse(state.isRecommendationsLoading)
    }

    @Test
    fun loadRecommendationsMapsIoException() = runTest {
        fakeRecommendations.error = IOException("offline")
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.loadRecommendations(
            preferences = listOf(Preference(metric = "safety", priority = 8, enabled = true)),
            temperaturePreference = null
        )
        advanceUntilIdle()

        assertEquals(
            "No internet connection. Please try again.",
            viewModel.uiState.value.recommendationsError
        )
    }
}
