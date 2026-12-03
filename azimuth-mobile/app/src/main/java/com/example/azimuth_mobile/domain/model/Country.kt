package com.example.azimuth_mobile.domain.model

data class Country(
    val id: Int,
    val name: String,
    val code: String,
    val capital: String?,
    val region: String,
    val flagUrl: String?,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

data class CountryMetrics(
    val costOfLiving: Double?,
    val rentIndex: Double?,
    val safety: Double?,
    val healthCare: Double?,
    val pollution: Double?,
    val qualityOfLife: Double?,
    val climate: Double?,
    val purchasingPower: Double?,
    val propertyPriceToIncome: Double?,
    val visaScore: Int?,
    val internetSpeed: Double?,
    val traffic: Double? = null,
    val costOfLivingPlusRent: Double? = null,
    val hdi: Double? = null,
    val purchasingPowerRank: Int? = null,
    val purchasingPowerRankTotal: Int? = null,
    val hdiRank: Int? = null,
    val hdiRankTotal: Int? = null,
    val hdiCategory: String? = null
)

data class CountryListItem(
    val country: Country,
    val metrics: CountryMetrics?,
    val metricsYear: Int? = null
)

data class EconomicIndicatorDetail(
    val value: Double,
    val year: Int,
    val source: String?
)

data class EconomicHistoryPoint(
    val year: Int,
    val gdpPerCapita: Double?,
    val inflation: Double?,
    val unemployment: Double?,
    val isEstimate: Boolean = false
)

data class CountryEconomy(
    val countryId: Int,
    val year: Int,
    val gdpPerCapita: Double?,
    val inflation: Double?,
    val unemployment: Double?,
    val history: List<EconomicHistoryPoint>,
    val isEstimate: Boolean = false
) {
    private val source: String
        get() = if (isEstimate) "IMF WEO estimate" else "IMF WEO"

    fun chartPoints(): List<EconomicHistoryPoint> {
        val points = history.toMutableList()
        if (isEstimate) {
            points.removeAll { it.year == year }
            points += EconomicHistoryPoint(
                year = year,
                gdpPerCapita = gdpPerCapita,
                inflation = inflation,
                unemployment = unemployment,
                isEstimate = true
            )
        }
        return points.distinctBy { it.year }.sortedBy { it.year }
    }

    fun latestIndicators(): Map<String, EconomicIndicatorDetail> = buildMap {
        gdpPerCapita?.let {
            put("gdp_per_capita", EconomicIndicatorDetail(it, year, source))
        }
        inflation?.let { put("inflation", EconomicIndicatorDetail(it, year, source)) }
        unemployment?.let { put("unemployment", EconomicIndicatorDetail(it, year, source)) }
    }
}

data class NewsArticle(
    val title: String,
    val description: String?,
    val url: String,
    val category: String?,
    val publishedAt: String,
    val source: String?
)

data class CountryDetails(
    val country: Country,
    val metrics: CountryMetrics?,
    val economicIndicators: Map<String, EconomicIndicatorDetail>?,
    val news: List<NewsArticle>?,
    val population: Long? = null,
    val languages: List<String>? = null,
    val timezone: String? = null,
    val metricsYear: Int? = null
)
