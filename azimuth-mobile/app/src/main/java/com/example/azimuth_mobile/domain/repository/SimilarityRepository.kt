package com.example.azimuth_mobile.domain.repository

import com.example.azimuth_mobile.domain.model.CountrySimilarityResult

/**
 * Поиск стран, похожих на заданную.
 */
interface SimilarityRepository {
    /** Возвращает страны, наиболее похожие на страну с кодом [referenceCountryCode]. */
    suspend fun findSimilarCountries(
        referenceCountryCode: String,
        limit: Int = 5
    ): CountrySimilarityResult
}
