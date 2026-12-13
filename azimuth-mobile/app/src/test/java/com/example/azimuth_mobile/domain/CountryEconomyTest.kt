package com.example.azimuth_mobile.domain

import com.example.azimuth_mobile.domain.model.CountryEconomy
import com.example.azimuth_mobile.domain.model.EconomicHistoryPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CountryEconomyTest {

    private fun point(
        year: Int,
        gdp: Double? = null,
        inflation: Double? = null,
        unemployment: Double? = null,
        isEstimate: Boolean = false
    ) = EconomicHistoryPoint(
        year = year,
        gdpPerCapita = gdp,
        inflation = inflation,
        unemployment = unemployment,
        isEstimate = isEstimate
    )

    @Test
    fun chartPointsReturnsHistorySortedByYear() {
        val economy = CountryEconomy(
            countryId = 1,
            year = 2025,
            gdpPerCapita = 100.0,
            inflation = 2.0,
            unemployment = 3.0,
            history = listOf(point(2023, gdp = 90.0), point(2021, gdp = 70.0), point(2022, gdp = 80.0)),
            isEstimate = false
        )

        val points = economy.chartPoints()

        assertEquals(listOf(2021, 2022, 2023), points.map { it.year })
        assertFalse(points.any { it.isEstimate })
    }

    @Test
    fun chartPointsDeduplicatesYearsKeepingFirstOccurrence() {
        val first = point(2022, gdp = 80.0)
        val duplicate = point(2022, gdp = 85.0)
        val economy = CountryEconomy(
            countryId = 1,
            year = 2025,
            gdpPerCapita = 100.0,
            inflation = 2.0,
            unemployment = 3.0,
            history = listOf(first, duplicate, point(2023, gdp = 90.0)),
            isEstimate = false
        )

        val points = economy.chartPoints()

        assertEquals(2, points.size)
        val year2022 = points.first { it.year == 2022 }
        assertEquals(first.gdpPerCapita, year2022.gdpPerCapita)
    }

    @Test
    fun chartPointsReplacesSameYearPointWithEstimate() {
        val economy = CountryEconomy(
            countryId = 1,
            year = 2025,
            gdpPerCapita = 100.0,
            inflation = 2.0,
            unemployment = 3.0,
            history = listOf(point(2024, gdp = 90.0), point(2025, gdp = 95.0), point(2023, gdp = 80.0)),
            isEstimate = true
        )

        val points = economy.chartPoints()

        assertEquals(listOf(2023, 2024, 2025), points.map { it.year })
        val estimate = points.last { it.year == 2025 }
        assertTrue(estimate.isEstimate)
        assertEquals(100.0, estimate.gdpPerCapita)
        assertEquals(2.0, estimate.inflation)
        assertEquals(3.0, estimate.unemployment)
    }

    @Test
    fun chartPointsWithEmptyHistoryReturnsSingleEstimatePoint() {
        val economy = CountryEconomy(
            countryId = 1,
            year = 2025,
            gdpPerCapita = 100.0,
            inflation = 2.0,
            unemployment = 3.0,
            history = emptyList(),
            isEstimate = true
        )

        val points = economy.chartPoints()

        assertEquals(1, points.size)
        val estimate = points.single()
        assertEquals(2025, estimate.year)
        assertTrue(estimate.isEstimate)
        assertEquals(100.0, estimate.gdpPerCapita)
    }

    @Test
    fun latestIndicatorsIncludeOnlyNonNullFields() {
        val economy = CountryEconomy(
            countryId = 1,
            year = 2025,
            gdpPerCapita = 100.0,
            inflation = null,
            unemployment = 5.0,
            history = emptyList(),
            isEstimate = false
        )

        val indicators = economy.latestIndicators()

        assertEquals(setOf("gdp_per_capita", "unemployment"), indicators.keys)
        val gdp = indicators.getValue("gdp_per_capita")
        assertEquals(100.0, gdp.value, 0.001)
        assertEquals(2025, gdp.year)
        assertEquals("IMF WEO", gdp.source)
        val unemployment = indicators.getValue("unemployment")
        assertEquals(5.0, unemployment.value, 0.001)
        assertEquals("IMF WEO", unemployment.source)
    }

    @Test
    fun latestIndicatorsEmptyWhenAllFieldsNull() {
        val economy = CountryEconomy(
            countryId = 1,
            year = 2025,
            gdpPerCapita = null,
            inflation = null,
            unemployment = null,
            history = emptyList(),
            isEstimate = false
        )

        assertTrue(economy.latestIndicators().isEmpty())
    }
}
