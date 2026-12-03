package com.example.azimuth_mobile.data.remote.dto

import com.google.gson.annotations.SerializedName

data class CountryListResponseDto(
    val countries: List<CountryListItemDto>,
    val total: Int,
    val page: Int,
    val limit: Int
)

data class CountryListItemDto(
    val id: Int,
    val name: String,
    val code: String,
    val capital: String,
    val region: String,
    @SerializedName("flag_url") val flagUrl: String,
    val metrics: CountryMetricsDto? = null,
    @SerializedName("metrics_year") val metricsYear: Int? = null
)

data class CountryMetricsDto(
    @SerializedName("cost_of_living") val costOfLiving: Double?,
    @SerializedName(value = "rent_index", alternate = ["rent"]) val rentIndex: Double?,
    val safety: Double?,
    val healthcare: Double?,
    @SerializedName(value = "cleanliness", alternate = ["pollution"]) val pollution: Double?,
    @SerializedName("quality_of_life") val qualityOfLife: Double?,
    val climate: Double?,
    @SerializedName("purchasing_power") val purchasingPower: Double?,
    @SerializedName("property_price_to_income") val propertyPriceToIncome: Double?,
    @SerializedName("visa_score") val visaScore: Int?,
    @SerializedName("internet_speed") val internetSpeed: Double?,
    @SerializedName("traffic") val traffic: Double? = null,
    @SerializedName("cost_of_living_plus_rent") val costOfLivingPlusRent: Double? = null,
    @SerializedName("hdi") val hdi: Double? = null,
    @SerializedName("purchasing_power_rank") val purchasingPowerRank: Int? = null,
    @SerializedName("purchasing_power_rank_total") val purchasingPowerRankTotal: Int? = null,
    @SerializedName("hdi_rank") val hdiRank: Int? = null,
    @SerializedName("hdi_rank_total") val hdiRankTotal: Int? = null,
    @SerializedName("hdi_category") val hdiCategory: String? = null
)

data class CountryDetailResponseDto(
    val id: Int,
    val name: String,
    val code: String,
    val capital: String,
    val region: String,
    @SerializedName("flag_url") val flagUrl: String,
    val latitude: Double,
    val longitude: Double,
    val population: Long? = null,
    val languages: List<String>? = null,
    val timezone: String? = null,
    val metrics: CountryMetricsDto?,
    @SerializedName("economic_indicators") val economicIndicators: Map<String, EconomicIndicatorDetailDto>?,
    val news: List<NewsArticleDto>?,
    @SerializedName("metrics_year") val metricsYear: Int? = null
)

data class EconomicIndicatorDetailDto(
    val value: Double,
    val year: Int,
    val source: String?
)

data class NewsArticleDto(
    val title: String,
    val description: String?,
    val url: String,
    val category: String?,
    @SerializedName("published_at") val publishedAt: String,
    val source: String?
)
