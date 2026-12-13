package com.example.azimuth_mobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Курс валюты страны в ответе backend.
 *
 * @property country Название страны.
 * @property currencyCode Код валюты, если определён.
 * @property rateToUsd Курс валюты к доллару США.
 */
data class CountryCurrencyRateResponseDto(
    val country: String,
    @SerializedName("currency_code") val currencyCode: String? = null,
    @SerializedName("rate_to_usd") val rateToUsd: Double
)

/**
 * Экономические показатели страны в ответе backend.
 *
 * @property countryId Идентификатор страны.
 * @property year Год показателей.
 * @property gdpPerCapita ВВП на душу населения.
 * @property inflation Инфляция.
 * @property unemployment Уровень безработицы.
 * @property history История показателей по годам.
 * @property isEstimate Признак прогнозных значений.
 */
data class EconomyResponseDto(
    @SerializedName("country_id") val countryId: Int,
    val year: Int,
    @SerializedName("gdp_per_capita") val gdpPerCapita: Double?,
    val inflation: Double?,
    val unemployment: Double?,
    val history: List<EconomyHistoryPointDto>? = null,
    @SerializedName("is_estimate") val isEstimate: Boolean = false
)

/**
 * Точка исторического ряда экономических показателей.
 *
 * @property year Год.
 * @property gdpPerCapita ВВП на душу населения.
 * @property inflation Инфляция.
 * @property unemployment Уровень безработицы.
 */
data class EconomyHistoryPointDto(
    val year: Int,
    @SerializedName("gdp_per_capita") val gdpPerCapita: Double?,
    val inflation: Double?,
    val unemployment: Double?
)

/**
 * Список новостей о стране в ответе backend.
 *
 * @property country Название страны.
 * @property count Количество статей.
 * @property articles Статьи.
 */
data class NewsListResponseDto(
    val country: String,
    val count: Int,
    val articles: List<NewsArticleDto>
)
