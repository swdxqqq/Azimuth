package com.example.azimuth_mobile.presentation.detail

import com.example.azimuth_mobile.FakeCountryRepository
import com.example.azimuth_mobile.FakeDataRepository
import com.example.azimuth_mobile.TestData
import com.example.azimuth_mobile.domain.model.CountryDetails
import com.example.azimuth_mobile.domain.model.CountryEconomy
import com.example.azimuth_mobile.domain.model.EconomicHistoryPoint
import com.example.azimuth_mobile.domain.model.NewsArticle
import com.example.azimuth_mobile.domain.usecase.GetCountryDetailsUseCase
import com.example.azimuth_mobile.domain.usecase.GetCountryEconomyUseCase
import com.example.azimuth_mobile.domain.usecase.GetCurrencyRateUseCase
import com.example.azimuth_mobile.domain.usecase.GetNewsUseCase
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
class CountryDetailViewModelTest {

    private lateinit var fakeCountry: FakeCountryRepository
    private lateinit var fakeData: FakeDataRepository
    private lateinit var viewModel: CountryDetailViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        fakeCountry = FakeCountryRepository()
        fakeData = FakeDataRepository()
        viewModel = CountryDetailViewModel(
            getCountryDetails = GetCountryDetailsUseCase(fakeCountry),
            getCurrencyRate = GetCurrencyRateUseCase(fakeData),
            getCountryEconomy = GetCountryEconomyUseCase(fakeData),
            getNews = GetNewsUseCase(fakeData)
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadCountrySuccessLoadsDetailsCurrencyAndEconomy() = runTest {
        fakeCountry.detailResult = CountryDetails(
            country = TestData.country(1, "Switzerland"),
            metrics = null,
            economicIndicators = null,
            news = null
        )
        fakeData.economyResult = CountryEconomy(
            countryId = 1,
            year = 2025,
            gdpPerCapita = 100_000.0,
            inflation = null,
            unemployment = 5.0,
            history = listOf(
                EconomicHistoryPoint(year = 2023, gdpPerCapita = 90_000.0, inflation = 2.0, unemployment = 4.0),
                EconomicHistoryPoint(year = 2021, gdpPerCapita = 80_000.0, inflation = 1.5, unemployment = 3.5)
            ),
            isEstimate = false
        )

        viewModel.loadCountry(1)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Switzerland", state.details?.country?.name)
        assertNull(state.error)
        assertFalse(state.isLoading)
        assertFalse(state.isCurrencyLoading)
        assertFalse(state.isEconomyLoading)
        assertEquals(1.0, state.currencyRate?.rateToUsd!!, 0.0001)
        // The latest indicators are merged into the country details.
        val indicators = state.details?.economicIndicators.orEmpty()
        assertTrue(indicators.containsKey("gdp_per_capita"))
        assertTrue(indicators.containsKey("unemployment"))
        assertEquals(100_000.0, indicators.getValue("gdp_per_capita").value, 0.0001)
        // Chart points are sorted by year.
        assertEquals(listOf(2021, 2023), state.economicHistory.map { it.year })
    }

    @Test
    fun loadCountryMapsIoExceptionToNoInternet() = runTest {
        fakeCountry.detailError = IOException("offline")

        viewModel.loadCountry(1)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(CountryDetailError.NoInternet, state.error)
        assertFalse(state.isLoading)
        assertFalse(state.isCurrencyLoading)
        assertFalse(state.isEconomyLoading)
    }

    @Test
    fun loadCountryMapsGenericErrorToGeneral() = runTest {
        fakeCountry.detailError = IllegalStateException("boom")

        viewModel.loadCountry(1)
        advanceUntilIdle()

        assertEquals(CountryDetailError.General, viewModel.uiState.value.error)
    }

    @Test
    fun economyFailureIsSwallowed() = runTest {
        fakeCountry.detailResult = CountryDetails(
            country = TestData.country(1, "Switzerland"),
            metrics = null,
            economicIndicators = null,
            news = null
        )
        fakeData.economyError = IllegalStateException("boom")

        viewModel.loadCountry(1)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        // Details still load; the economy block degrades to empty values.
        assertEquals("Switzerland", state.details?.country?.name)
        assertNull(state.error)
        assertTrue(state.economicHistory.isEmpty())
        assertFalse(state.isEconomyLoading)
    }

    @Test
    fun loadNewsSuccessStoresArticles() = runTest {
        fakeCountry.detailResult = CountryDetails(
            country = TestData.country(1, "Switzerland"),
            metrics = null,
            economicIndicators = null,
            news = null
        )
        fakeData.newsResult = listOf(
            NewsArticle(title = "News 1", description = null, url = "u1", category = null, publishedAt = "p1", source = null),
            NewsArticle(title = "News 2", description = null, url = "u2", category = null, publishedAt = "p2", source = null)
        )

        viewModel.loadCountry(1)
        advanceUntilIdle()
        viewModel.loadNews()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.news.size)
        assertEquals("News 1", state.news.first().title)
        assertFalse(state.isNewsLoading)
        assertNull(state.newsError)
        assertEquals(listOf("Switzerland" to 10), fakeData.newsCalls)
    }

    @Test
    fun loadNewsMapsIoExceptionToNoInternet() = runTest {
        fakeCountry.detailResult = CountryDetails(
            country = TestData.country(1, "Switzerland"),
            metrics = null,
            economicIndicators = null,
            news = null
        )
        fakeData.newsError = IOException("offline")

        viewModel.loadCountry(1)
        advanceUntilIdle()
        viewModel.loadNews()
        advanceUntilIdle()

        assertEquals(NewsLoadError.NoInternet, viewModel.uiState.value.newsError)
        assertFalse(viewModel.uiState.value.isNewsLoading)
    }

    @Test
    fun loadNewsNotRepeatedAfterSuccess() = runTest {
        fakeCountry.detailResult = CountryDetails(
            country = TestData.country(1, "Switzerland"),
            metrics = null,
            economicIndicators = null,
            news = null
        )
        fakeData.newsResult = listOf(
            NewsArticle(title = "News 1", description = null, url = "u1", category = null, publishedAt = "p1", source = null)
        )

        viewModel.loadCountry(1)
        advanceUntilIdle()
        viewModel.loadNews()
        advanceUntilIdle()
        viewModel.loadNews()
        advanceUntilIdle()

        // The second call is ignored because news were already loaded.
        assertEquals(1, fakeData.newsCalls.size)
    }
}
