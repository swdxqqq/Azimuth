package com.example.azimuth_mobile.data.repository

import com.example.azimuth_mobile.data.local.dao.CountryDao
import com.example.azimuth_mobile.data.local.entity.CountryEntity
import com.example.azimuth_mobile.data.remote.AzimuthApi
import com.example.azimuth_mobile.data.remote.dto.CountryDetailResponseDto
import com.example.azimuth_mobile.data.remote.dto.CountryListItemDto
import com.example.azimuth_mobile.data.remote.dto.CountryListResponseDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class CountryRepositoryImplTest {

    private lateinit var api: AzimuthApi
    private lateinit var countryDao: CountryDao
    private lateinit var repository: CountryRepositoryImpl

    @Before
    fun setUp() {
        api = mockk()
        countryDao = mockk(relaxed = true)
        repository = CountryRepositoryImpl(api, countryDao)
    }

    @Test
    fun getCountriesFromApiUpdatesRoomCache() = runTest {
        val dto = CountryListItemDto(
            id = 1,
            name = "Switzerland",
            code = "CH",
            capital = "Bern",
            region = "Europe",
            flagUrl = "https://example.com/ch.png",
            metrics = null,
            metricsYear = 2026
        )
        coEvery { api.getCountries(1, 100, null) } returns CountryListResponseDto(
            countries = listOf(dto),
            total = 88,
            page = 1,
            limit = 100
        )

        val result = repository.getCountries(page = 1, limit = 100, region = null)

        assertEquals(1, result.items.size)
        assertEquals("Switzerland", result.items.first().country.name)
        assertEquals(88, result.total)

        val cached = slot<List<CountryEntity>>()
        coVerify { countryDao.insertAll(capture(cached)) }
        assertEquals(1, cached.captured.size)
        assertEquals("Switzerland", cached.captured.first().name)
        // The entity keeps the raw flag URL; resolution happens in the domain mapper.
        assertEquals("https://example.com/ch.png", cached.captured.first().flagUrl)
    }

    @Test
    fun getCountriesFallbackReturnsCachedOnIoException() = runTest {
        coEvery { api.getCountries(1, 2, "Europe") } throws IOException("offline")
        coEvery { countryDao.getAll() } returns listOf(
            CountryEntity(
                id = 2,
                name = "Belgium",
                code = "BE",
                capital = "Brussels",
                region = "Europe",
                flagUrl = ""
            ),
            CountryEntity(
                id = 1,
                name = "Albania",
                code = "AL",
                capital = "Tirana",
                region = "Europe",
                flagUrl = ""
            ),
            CountryEntity(
                id = 3,
                name = "Japan",
                code = "JP",
                capital = "Tokyo",
                region = "Asia",
                flagUrl = ""
            )
        )

        val result = repository.getCountries(page = 1, limit = 2, region = "Europe")

        // Region filter, name sort and pagination are applied to the cache.
        assertEquals(listOf("Albania", "Belgium"), result.items.map { it.country.name })
        assertEquals(2, result.total)
        assertEquals(1, result.page)
        // Empty flag URL resolves to null and does not break the mapping.
        assertEquals(null, result.items.first().country.flagUrl)
    }

    @Test
    fun getCountriesFallbackRethrowsWhenCacheEmpty() = runTest {
        coEvery { api.getCountries(1, 20, null) } throws IOException("offline")
        coEvery { countryDao.getAll() } returns emptyList()

        val result = runCatching { repository.getCountries(page = 1, limit = 20, region = null) }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test
    fun getCountryDetailDelegatesToApi() = runTest {
        coEvery { api.getCountryDetail(7) } returns CountryDetailResponseDto(
            id = 7,
            name = "Portugal",
            code = "PT",
            capital = "Lisbon",
            region = "Europe",
            flagUrl = "https://example.com/pt.png",
            latitude = 38.7,
            longitude = -9.1,
            population = 10_000_000L,
            languages = listOf("Portuguese"),
            timezone = "Europe/Lisbon",
            metrics = null,
            economicIndicators = null,
            news = null,
            metricsYear = 2026
        )

        val details = repository.getCountryDetail(7)

        assertEquals("Portugal", details.country.name)
        assertEquals(listOf("Portuguese"), details.languages)
        assertEquals(2026, details.metricsYear)
        coVerify(exactly = 0) { countryDao.getAll() }
    }

    @Test
    fun getCountryDetailPropagatesApiErrors() = runTest {
        coEvery { api.getCountryDetail(7) } throws IOException("offline")

        val result = runCatching { repository.getCountryDetail(7) }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }
}
