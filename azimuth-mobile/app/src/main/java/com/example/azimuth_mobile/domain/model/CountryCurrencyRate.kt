package com.example.azimuth_mobile.domain.model

/**
 * Курс валюты страны по отношению к доллару США.
 *
 * @property country Название страны.
 * @property currencyCode Код валюты, если определён.
 * @property rateToUsd Сколько единиц валюты соответствует одному доллару США.
 */
data class CountryCurrencyRate(
    val country: String,
    val currencyCode: String?,
    val rateToUsd: Double
)
