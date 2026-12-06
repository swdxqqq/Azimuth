package com.example.azimuth_mobile.domain.repository

import com.example.azimuth_mobile.domain.model.CountrySimilarityResult

interface SimilarityRepository {
    suspend fun findSimilarCountries(
        referenceCountryCode: String,
        limit: Int = 5
    ): CountrySimilarityResult
}
