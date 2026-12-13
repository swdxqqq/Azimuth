package com.example.azimuth_mobile.data.repository

import com.example.azimuth_mobile.data.remote.AzimuthApi
import com.example.azimuth_mobile.data.remote.dto.CountryCurrencyRateResponseDto
import com.example.azimuth_mobile.data.remote.dto.EconomyHistoryPointDto
import com.example.azimuth_mobile.data.remote.dto.EconomyResponseDto
import com.example.azimuth_mobile.data.remote.dto.NewsArticleDto
import com.example.azimuth_mobile.data.remote.dto.NewsListResponseDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DataRepositoryImplTest {

    private lateinit var api: AzimuthApi
    private lateinit var repository: DataRepositoryImpl

    @Before
    fun setUp() {
        api = mockk()
        repository = DataRepositoryImpl(api)
    }

    @Test
    fun getCurrencyRateDelegatesToApi() = runTest {
        coEvery { api.getCurrencyRate("Switzerland") } returns CountryCurrencyRateResponseDto(
            country = "Switzerland",
            currencyCode = "CHF",
            rateToUsd = 1.1
        )

        val rate = repository.getCurrencyRate("Switzerland")

        assertEquals("Switzerland", rate.country)
        assertEquals("CHF", rate.currencyCode)
        assertEquals(1.1, rate.rateToUsd, 0.0001)
        coVerify(exactly = 1) { api.getCurrencyRate("Switzerland") }
    }

    @Test
    fun getCountryEconomyDelegatesToApi() = runTest {
        coEvery { api.getCountryEconomy("Switzerland") } returns EconomyResponseDto(
            countryId = 1,
            year = 2025,
            gdpPerCapita = 100_000.0,
            inflation = 1.2,
            unemployment = 3.0,
            history = listOf(
                EconomyHistoryPointDto(year = 2023, gdpPerCapita = 90_000.0, inflation = 2.0, unemployment = 3.2),
                EconomyHistoryPointDto(year = 2021, gdpPerCapita = 80_000.0, inflation = 1.5, unemployment = 3.5)
            ),
            isEstimate = true
        )

        val economy = repository.getCountryEconomy("Switzerland")

        assertEquals(1, economy.countryId)
        assertEquals(2025, economy.year)
        assertEquals(100_000.0, economy.gdpPerCapita!!, 0.0001)
        assertEquals(true, economy.isEstimate)
        // The mapper keeps the history in the provided order;
        // year sorting is applied later by chartPoints() (covered in CountryEconomyTest).
        assertEquals(2, economy.history.size)
        assertEquals(listOf(2023, 2021), economy.history.map { it.year })
    }

    @Test
    fun getNewsDelegatesToApiWithLimit() = runTest {
        coEvery { api.getNews("Switzerland", 5) } returns NewsListResponseDto(
            country = "Switzerland",
            count = 1,
            articles = listOf(
                NewsArticleDto(
                    title = "Swiss economy grows",
                    description = null,
                    url = "https://example.com/news/1",
                    category = "economy",
                    publishedAt = "2026-01-01",
                    source = "Example"
                )
            )
        )

        val news = repository.getNews("Switzerland", limit = 5)

        assertEquals(1, news.size)
        assertEquals("Swiss economy grows", news.first().title)
        assertEquals("Example", news.first().source)
        coVerify(exactly = 1) { api.getNews("Switzerland", 5) }
    }
}
