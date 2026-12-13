package com.example.azimuth_mobile.data.mapper

import com.example.azimuth_mobile.data.local.entity.FavoriteFolderCountryEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderEntity
import com.example.azimuth_mobile.data.remote.dto.AuthResponseDto
import com.example.azimuth_mobile.data.remote.dto.CountryCurrencyRateResponseDto
import com.example.azimuth_mobile.data.remote.dto.CountryDetailResponseDto
import com.example.azimuth_mobile.data.remote.dto.CountryListItemDto
import com.example.azimuth_mobile.data.remote.dto.CountryMetricsDto
import com.example.azimuth_mobile.data.remote.dto.EconomicIndicatorDetailDto
import com.example.azimuth_mobile.data.remote.dto.EconomyHistoryPointDto
import com.example.azimuth_mobile.data.remote.dto.EconomyResponseDto
import com.example.azimuth_mobile.data.remote.dto.FavoriteCountryDto
import com.example.azimuth_mobile.data.remote.dto.FavoriteFolderDto
import com.example.azimuth_mobile.data.remote.dto.NewsArticleDto
import com.example.azimuth_mobile.data.remote.dto.PreferenceDto
import com.example.azimuth_mobile.data.remote.dto.RecommendationCriterionExplanationDto
import com.example.azimuth_mobile.data.remote.dto.RecommendationDto
import com.example.azimuth_mobile.data.remote.dto.RecommendationExplanationDto
import com.example.azimuth_mobile.data.remote.dto.TemperaturePreferenceDto
import com.example.azimuth_mobile.data.remote.dto.UserPreferencesResponseDto
import com.example.azimuth_mobile.domain.model.AppLanguage
import com.example.azimuth_mobile.domain.model.Preference
import com.example.azimuth_mobile.domain.model.TemperaturePreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MappersTest {

    private fun metricsDto() = CountryMetricsDto(
        costOfLiving = 65.4,
        rentIndex = 30.1,
        safety = 72.6,
        healthcare = 71.2,
        pollution = 24.3,
        qualityOfLife = 180.2,
        climate = 88.0,
        purchasingPower = 170.6,
        propertyPriceToIncome = 9.5,
        visaScore = 3,
        internetSpeed = 45.6
    )

    @Test
    fun countryListItemDtoToDomainMapsIdentityFields() {
        val dto = CountryListItemDto(
            id = 1,
            name = "Switzerland",
            code = "CH",
            capital = "Bern",
            region = "Europe",
            flagUrl = "https://example.com/ch.png",
            metrics = metricsDto(),
            metricsYear = 2026
        )
        val domain = dto.toDomain()
        assertEquals(1, domain.country.id)
        assertEquals("Switzerland", domain.country.name)
        assertEquals("Bern", domain.country.capital)
        assertEquals("Europe", domain.country.region)
        assertEquals("https://example.com/ch.png", domain.country.flagUrl)
        assertEquals(2026, domain.metricsYear)
        assertNotNull(domain.metrics)
    }

    @Test
    fun countryMetricsDtoToDomainRenamesHealthcare() {
        val domain = metricsDto().toDomain()
        assertEquals(65.4, domain.costOfLiving!!, 0.001)
        assertEquals(71.2, domain.healthCare!!, 0.001)
        assertEquals(72.6, domain.safety!!, 0.001)
        assertEquals(3, domain.visaScore)
        assertEquals(45.6, domain.internetSpeed!!, 0.001)
        assertNull(domain.traffic)
        assertNull(domain.hdi)
    }

    @Test
    fun countryListItemDtoToEntityKeepsRawFlagUrlAndMetricFields() {
        val dto = CountryListItemDto(
            id = 7,
            name = "Portugal",
            code = "PT",
            capital = "Lisbon",
            region = "Europe",
            flagUrl = "/assets/flags/pt.png",
            metrics = metricsDto(),
            metricsYear = 2026
        )
        val entity = dto.toEntity()
        assertEquals(7, entity.id)
        assertEquals("Portugal", entity.name)
        assertEquals("/assets/flags/pt.png", entity.flagUrl)
        assertEquals(65.4, entity.costOfLiving!!, 0.001)
        assertEquals(71.2, entity.healthcare!!, 0.001)
        assertEquals(2026, entity.metricsYear)
    }

    @Test
    fun countryDetailResponseDtoToDomainMapsIndicatorsAndNews() {
        val dto = CountryDetailResponseDto(
            id = 1,
            name = "Switzerland",
            code = "CH",
            capital = "Bern",
            region = "Europe",
            flagUrl = "",
            latitude = 46.9,
            longitude = 7.4,
            population = 8_700_000L,
            languages = listOf("German", "French"),
            timezone = "Europe/Zurich",
            metrics = metricsDto(),
            economicIndicators = mapOf(
                "gdp_per_capita" to EconomicIndicatorDetailDto(value = 90000.0, year = 2025, source = "IMF WEO estimate")
            ),
            news = listOf(
                NewsArticleDto(
                    title = "Title",
                    description = "Description",
                    url = "https://news.example.com/1",
                    category = "economy",
                    publishedAt = "2026-01-02T10:00:00Z",
                    source = "Example"
                )
            ),
            metricsYear = 2026
        )
        val domain = dto.toDomain()
        assertEquals(8_700_000L, domain.population)
        assertEquals(listOf("German", "French"), domain.languages)
        assertEquals("Europe/Zurich", domain.timezone)
        val indicator = domain.economicIndicators?.get("gdp_per_capita")
        assertNotNull(indicator)
        assertEquals(90000.0, indicator!!.value, 0.001)
        assertEquals(2025, indicator.year)
        assertEquals(1, domain.news?.size)
        assertEquals("Title", domain.news!![0].title)
    }

    @Test
    fun economyResponseDtoToDomainKeepsHistoryAndEstimateFlag() {
        val dto = EconomyResponseDto(
            countryId = 1,
            year = 2025,
            gdpPerCapita = 90000.0,
            inflation = 1.2,
            unemployment = 2.0,
            history = listOf(
                EconomyHistoryPointDto(year = 2023, gdpPerCapita = 80000.0, inflation = 2.5, unemployment = 2.2),
                EconomyHistoryPointDto(year = 2024, gdpPerCapita = 85000.0, inflation = 1.8, unemployment = 2.1)
            ),
            isEstimate = true
        )
        val domain = dto.toDomainEconomy()
        assertEquals(1, domain.countryId)
        assertEquals(2025, domain.year)
        assertEquals(90000.0, domain.gdpPerCapita!!, 0.001)
        assertEquals(2, domain.history.size)
        assertTrue(domain.isEstimate)
        val points = domain.chartPoints()
        assertEquals(3, points.size)
        assertTrue(points.last().isEstimate)
    }

    @Test
    fun recommendationDtoToDomainKeepsExplanation() {
        val criterion = RecommendationCriterionExplanationDto(
            metricKey = "safety",
            group = "Safety & Health",
            rawValue = 72.6,
            normalizedScore = 91.0,
            priority = 8,
            weight = 0.62,
            direction = "higher",
            weightedLogContribution = -0.059
        )
        val dto = RecommendationDto(
            countryId = 1,
            name = "Switzerland",
            score = 84.3,
            breakdown = mapOf("safety" to 91.0),
            confidence = 1.0,
            explanation = RecommendationExplanationDto(
                criteria = listOf(criterion),
                temperature = null,
                summary = "Calculated from the enabled priorities and their weights."
            )
        )
        val domain = dto.toDomain()
        assertEquals(1, domain.countryId)
        assertEquals(84.3, domain.score, 0.001)
        assertEquals(mapOf("safety" to 91.0), domain.breakdown)
        assertNotNull(domain.explanation)
        assertEquals("safety", domain.explanation!!.criteria[0].metricKey)
        assertEquals(8, domain.explanation!!.criteria[0].priority)
        assertEquals(0.62, domain.explanation!!.criteria[0].weight, 0.0001)
        assertNull(domain.explanation!!.temperature)
    }

    @Test
    fun recommendationDtoToDomainAllowsMissingExplanation() {
        val dto = RecommendationDto(
            countryId = 2,
            name = "Portugal",
            score = 70.0,
            breakdown = emptyMap(),
            confidence = null,
            explanation = null
        )
        val domain = dto.toDomain()
        assertNull(domain.explanation)
        assertNull(domain.confidence)
    }

    @Test
    fun preferenceRoundTripKeepsFields() {
        val domain = Preference(metric = "safety", priority = 8, enabled = true)
        val dto = domain.toDto()
        assertEquals("safety", dto.metric)
        assertEquals(8, dto.priority)
        assertTrue(dto.enabled)
        val back = dto.toDomain()
        assertEquals(domain, back)
    }

    @Test
    fun temperaturePreferenceRoundTripKeepsFields() {
        val domain = TemperaturePreference(target = 20.0, enabled = true)
        val dto = domain.toDto()
        assertEquals(20.0, dto.target, 0.001)
        assertTrue(dto.enabled)
        val back = dto.toDomain()
        assertEquals(domain, back)
    }

    @Test
    fun userPreferencesResponseDtoToDomainMapsPreferences() {
        val dto = UserPreferencesResponseDto(
            preferences = listOf(PreferenceDto(metric = "safety", priority = 8, enabled = true)),
            temperaturePreference = TemperaturePreferenceDto(target = 20.0, enabled = true),
            updatedAt = "2026-12-01T10:00:00Z"
        )
        val domain = dto.toDomain()
        assertEquals(1, domain.preferences.size)
        assertEquals("safety", domain.preferences[0].metric)
        assertEquals(20.0, domain.temperaturePreference!!.target, 0.001)
    }

    @Test
    fun favoriteCountryDtoToDomainHandlesBlankFlagUrl() {
        val dto = FavoriteCountryDto(
            id = 5,
            name = "Japan",
            code = "JP",
            capital = "Tokyo",
            flagUrl = "",
            addedAt = "100"
        )
        val domain = dto.toDomain()
        assertEquals(5, domain.id)
        assertEquals("Japan", domain.name)
        assertEquals("", domain.flagUrl)
    }

    @Test
    fun favoriteFolderDtoMappingsCoverEntityVariants() {
        val countryDto = FavoriteCountryDto(
            id = 1,
            name = "Switzerland",
            code = "CH",
            capital = "Bern",
            flagUrl = "",
            addedAt = "50",
            region = "Europe"
        )
        val folderDto = FavoriteFolderDto(
            id = 3,
            name = "Winter options",
            countries = listOf(countryDto),
            total = 1,
            createdAt = "10"
        )
        val domain = folderDto.toDomain()
        assertEquals(3, domain.id)
        assertEquals("Winter options", domain.name)
        assertEquals(1, domain.countries.size)

        val entity = folderDto.toFolderEntity()
        assertEquals(3, entity.id)
        assertEquals("Winter options", entity.name)

        val countryEntities = folderDto.toCountryEntities()
        assertEquals(1, countryEntities.size)
        assertEquals(3, countryEntities[0].folderId)
        assertEquals(1, countryEntities[0].countryId)
    }

    @Test
    fun favoriteFolderEntityToDomainWrapsCountries() {
        val folderEntity = FavoriteFolderEntity(id = 4, name = "Asia", createdAt = "20")
        val countryEntity = FavoriteFolderCountryEntity(
            folderId = 4,
            countryId = 9,
            name = "Japan",
            code = "JP",
            capital = "Tokyo",
            region = "Asia",
            flagUrl = "",
            addedAt = "30"
        )
        val domain = folderEntity.toDomain(listOf(countryEntity))
        assertEquals(4, domain.id)
        assertEquals("Asia", domain.name)
        assertEquals(1, domain.countries.size)
        assertEquals(9, domain.countries[0].id)
    }

    @Test
    fun currencyRateDtoToDomainKeepsValues() {
        val dto = CountryCurrencyRateResponseDto(
            country = "Switzerland",
            currencyCode = "CHF",
            rateToUsd = 1.12
        )
        val domain = dto.toDomain()
        assertEquals("Switzerland", domain.country)
        assertEquals("CHF", domain.currencyCode)
        assertEquals(1.12, domain.rateToUsd, 0.001)
    }

    @Test
    fun authResponseDtoToDomainBuildsToken() {
        val dto = AuthResponseDto(
            accessToken = "token",
            tokenType = "bearer",
            expiresIn = 86400,
            userId = 42
        )
        val domain = dto.toDomain()
        assertEquals("token", domain.accessToken)
        assertEquals("bearer", domain.tokenType)
        assertEquals(86400, domain.expiresIn)
        assertEquals(42, domain.userId)
    }
}
