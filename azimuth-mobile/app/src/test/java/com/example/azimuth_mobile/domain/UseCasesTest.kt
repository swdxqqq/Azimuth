package com.example.azimuth_mobile.domain

import com.example.azimuth_mobile.FakeAuthRepository
import com.example.azimuth_mobile.FakeCountryRepository
import com.example.azimuth_mobile.FakeCurrentCountryRepository
import com.example.azimuth_mobile.FakeDataRepository
import com.example.azimuth_mobile.FakeRecommendationRepository
import com.example.azimuth_mobile.FakeSimilarityRepository
import com.example.azimuth_mobile.FakeUserRepository
import com.example.azimuth_mobile.TestData
import com.example.azimuth_mobile.domain.model.CountryDetails
import com.example.azimuth_mobile.domain.model.Preference
import com.example.azimuth_mobile.domain.model.PreferencesUpdateRequest
import com.example.azimuth_mobile.domain.model.TemperaturePreference
import com.example.azimuth_mobile.domain.usecase.ChangeFavoriteFolderCountryUseCase
import com.example.azimuth_mobile.domain.usecase.CreateFavoriteFolderUseCase
import com.example.azimuth_mobile.domain.usecase.DeleteFavoriteFolderUseCase
import com.example.azimuth_mobile.domain.usecase.FindSimilarCountriesUseCase
import com.example.azimuth_mobile.domain.usecase.GetCountriesUseCase
import com.example.azimuth_mobile.domain.usecase.GetCountryDetailsUseCase
import com.example.azimuth_mobile.domain.usecase.GetCountryEconomyUseCase
import com.example.azimuth_mobile.domain.usecase.GetCurrencyRateUseCase
import com.example.azimuth_mobile.domain.usecase.GetCurrentCountryCodeUseCase
import com.example.azimuth_mobile.domain.usecase.GetCurrentUserEmailUseCase
import com.example.azimuth_mobile.domain.usecase.GetFavoriteFoldersUseCase
import com.example.azimuth_mobile.domain.usecase.GetFavoritesUseCase
import com.example.azimuth_mobile.domain.usecase.GetNewsUseCase
import com.example.azimuth_mobile.domain.usecase.GetPreferencesUseCase
import com.example.azimuth_mobile.domain.usecase.GetRecommendationsUseCase
import com.example.azimuth_mobile.domain.usecase.LoginUseCase
import com.example.azimuth_mobile.domain.usecase.RegisterUseCase
import com.example.azimuth_mobile.domain.usecase.ToggleFavoriteUseCase
import com.example.azimuth_mobile.domain.usecase.UpdateFavoriteFolderUseCase
import com.example.azimuth_mobile.domain.usecase.UpdatePreferencesUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UseCasesTest {

    // --- CountryRepository-based use cases ---

    @Test
    fun `GetCountries passes page, limit and region to repository`() = runTest {
        val repo = FakeCountryRepository()
        val useCase = GetCountriesUseCase(repo)

        useCase(page = 3, limit = 50, region = "Europe")

        assertEquals(listOf(Triple(3, 50, "Europe")), repo.calls)
    }

    @Test
    fun `GetCountries uses default page=1, limit=20, region=null`() = runTest {
        val repo = FakeCountryRepository()
        val useCase = GetCountriesUseCase(repo)

        useCase()

        assertEquals(listOf(Triple(1, 20, null)), repo.calls)
    }

    @Test
    fun `GetCountryDetails delegates to repository`() = runTest {
        val repo = FakeCountryRepository()
        repo.detailResult = CountryDetails(
            country = TestData.country(42),
            metrics = null,
            economicIndicators = null,
            news = null
        )
        val useCase = GetCountryDetailsUseCase(repo)

        useCase(42)

        assertEquals(42, repo.detailCalls.single())
    }

    // --- DataRepository-based use cases ---

    @Test
    fun `GetCurrencyRate uses country name`() = runTest {
        val repo = FakeDataRepository()
        val useCase = GetCurrencyRateUseCase(repo)

        useCase(TestData.country(1, "Switzerland", "CH"))

        assertEquals(listOf("Switzerland"), repo.currencyCalls)
    }

    @Test
    fun `GetCountryEconomy delegates to repository`() = runTest {
        val repo = FakeDataRepository()
        val useCase = GetCountryEconomyUseCase(repo)

        useCase("Switzerland")

        assertEquals(listOf("Switzerland"), repo.economyCalls)
    }

    @Test
    fun `GetNews uses country name and default limit=10`() = runTest {
        val repo = FakeDataRepository()
        val useCase = GetNewsUseCase(repo)

        useCase(TestData.country(1, "Switzerland", "CH"))

        assertEquals(listOf("Switzerland" to 10), repo.newsCalls)
    }

    @Test
    fun `GetNews passes custom limit`() = runTest {
        val repo = FakeDataRepository()
        val useCase = GetNewsUseCase(repo)

        useCase(TestData.country(1, "Switzerland", "CH"), limit = 5)

        assertEquals(listOf("Switzerland" to 5), repo.newsCalls)
    }

    // --- AuthRepository-based use cases ---

    @Test
    fun `Login delegates email and password`() = runTest {
        val repo = FakeAuthRepository()
        val useCase = LoginUseCase(repo)

        useCase("user@example.com", "password123")

        assertEquals(listOf("user@example.com" to "password123"), repo.logins)
    }

    @Test
    fun `Register delegates email and password`() = runTest {
        val repo = FakeAuthRepository()
        val useCase = RegisterUseCase(repo)

        useCase("user@example.com", "password123")

        assertEquals(listOf("user@example.com" to "password123"), repo.registrations)
    }

    @Test
    fun `GetCurrentUserEmail delegates to repository`() = runTest {
        val repo = FakeAuthRepository()
        val useCase = GetCurrentUserEmailUseCase(repo)

        val email = useCase()

        assertEquals("user@example.com", email)
    }

    // --- UserRepository-based use cases ---

    @Test
    fun `GetFavorites delegates to repository`() = runTest {
        val repo = FakeUserRepository()
        val useCase = GetFavoritesUseCase(repo)

        useCase()

        // FakeUserRepository returns favorites from favoriteIds; empty by default.
        assertTrue(repo.getFavoritesCalled)
    }

    @Test
    fun `ToggleFavorite add delegates to repository`() = runTest {
        val repo = FakeUserRepository()
        val useCase = ToggleFavoriteUseCase(repo)

        useCase.add(5)

        assertEquals(listOf(5), repo.addedFavoriteIds)
    }

    @Test
    fun `ToggleFavorite remove delegates to repository`() = runTest {
        val repo = FakeUserRepository()
        val useCase = ToggleFavoriteUseCase(repo)

        useCase.remove(5)

        assertEquals(listOf(5), repo.removedFavoriteIds)
    }

    @Test
    fun `GetFavoriteFolders delegates to repository`() = runTest {
        val repo = FakeUserRepository()
        val useCase = GetFavoriteFoldersUseCase(repo)

        useCase()

        assertTrue(repo.getFavoriteFoldersCalled)
    }

    @Test
    fun `CreateFavoriteFolder trims folder name`() = runTest {
        val repo = FakeUserRepository()
        val useCase = CreateFavoriteFolderUseCase(repo)

        useCase("  My folder  ")

        assertEquals(listOf("My folder"), repo.createdFolderNames)
    }

    @Test
    fun `UpdateFavoriteFolder trims folder name`() = runTest {
        val repo = FakeUserRepository()
        repeat(3) { index -> repo.createFavoriteFolder("Folder ${index + 1}") }
        val useCase = UpdateFavoriteFolderUseCase(repo)

        useCase(3, "  Renamed  ")

        assertEquals(listOf(3 to "Renamed"), repo.updatedFolders)
    }

    @Test
    fun `DeleteFavoriteFolder delegates to repository`() = runTest {
        val repo = FakeUserRepository()
        val useCase = DeleteFavoriteFolderUseCase(repo)

        useCase(7)

        assertEquals(listOf(7), repo.deletedFolderIds)
    }

    @Test
    fun `ChangeFavoriteFolderCountry add delegates`() = runTest {
        val repo = FakeUserRepository()
        val useCase = ChangeFavoriteFolderCountryUseCase(repo)

        useCase.add(2, 9)

        assertEquals(listOf(2 to 9), repo.folderCountryAdds)
    }

    @Test
    fun `ChangeFavoriteFolderCountry remove delegates`() = runTest {
        val repo = FakeUserRepository()
        val useCase = ChangeFavoriteFolderCountryUseCase(repo)

        useCase.remove(2, 9)

        assertEquals(listOf(2 to 9), repo.folderCountryRemoves)
    }

    @Test
    fun `GetPreferences delegates to repository`() = runTest {
        val repo = FakeUserRepository()
        val useCase = GetPreferencesUseCase(repo)

        useCase()

        assertTrue(repo.getPreferencesCalled)
    }

    @Test
    fun `UpdatePreferences delegates request to repository`() = runTest {
        val repo = FakeUserRepository()
        val useCase = UpdatePreferencesUseCase(repo)
        val request = PreferencesUpdateRequest(
            preferences = listOf(Preference("safety", 8, true)),
            temperaturePreference = null
        )

        useCase(request)

        assertEquals(1, repo.updatePreferencesCalls.size)
    }

    // --- Similarity / Recommendation / CurrentCountry ---

    @Test
    fun `FindSimilarCountries uses default limit=5`() = runTest {
        val repo = FakeSimilarityRepository()
        val useCase = FindSimilarCountriesUseCase(repo)

        useCase("CH")

        assertEquals(listOf("CH" to 5), repo.calls)
    }

    @Test
    fun `FindSimilarCountries passes custom limit`() = runTest {
        val repo = FakeSimilarityRepository()
        val useCase = FindSimilarCountriesUseCase(repo)

        useCase("CH", limit = 3)

        assertEquals(listOf("CH" to 3), repo.calls)
    }

    @Test
    fun `GetRecommendations uses default topN=10 and null temperature`() = runTest {
        val repo = FakeRecommendationRepository()
        val useCase = GetRecommendationsUseCase(repo)
        val prefs = listOf(Preference("safety", 8, true))

        useCase(prefs)

        val (recordedPrefs, recordedTemp, recordedTopN) = repo.calls.single()
        assertEquals(prefs, recordedPrefs)
        assertNull(recordedTemp)
        assertEquals(10, recordedTopN)
    }

    @Test
    fun `GetRecommendations passes temperature preference and custom topN`() = runTest {
        val repo = FakeRecommendationRepository()
        val useCase = GetRecommendationsUseCase(repo)
        val prefs = listOf(Preference("safety", 8, true))
        val temp = TemperaturePreference(target = 20.0, enabled = true)

        useCase(prefs, temp, topN = 25)

        val (recordedPrefs, recordedTemp, recordedTopN) = repo.calls.single()
        assertEquals(prefs, recordedPrefs)
        assertEquals(temp, recordedTemp)
        assertEquals(25, recordedTopN)
    }

    @Test
    fun `GetCurrentCountryCode delegates to repository`() = runTest {
        val repo = FakeCurrentCountryRepository()
        val useCase = GetCurrentCountryCodeUseCase(repo)

        val code = useCase()

        assertEquals("CH", code)
    }
}
