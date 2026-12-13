package com.example.azimuth_mobile.domain.repository

import com.example.azimuth_mobile.domain.model.CountryCurrencyRate
import com.example.azimuth_mobile.domain.model.CountryEconomy
import com.example.azimuth_mobile.domain.model.NewsArticle

/**
 * Дополнительные данные о стране: курс валюты, экономика и новости.
 */
interface DataRepository {
    /** Возвращает курс валюты страны по её названию. */
    suspend fun getCurrencyRate(countryName: String): CountryCurrencyRate

    /** Возвращает экономические показатели страны по её названию. */
    suspend fun getCountryEconomy(countryName: String): CountryEconomy

    /** Возвращает последние новости о стране, не более [limit] штук. */
    suspend fun getNews(countryName: String, limit: Int): List<NewsArticle>
}
