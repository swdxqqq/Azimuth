package com.example.azimuth_mobile.data.repository

import com.example.azimuth_mobile.data.mapper.toDomain
import com.example.azimuth_mobile.data.remote.AzimuthApi
import com.example.azimuth_mobile.data.remote.dto.SimilaritySearchRequestDto
import com.example.azimuth_mobile.domain.model.CountrySimilarityResult
import com.example.azimuth_mobile.domain.repository.SimilarityRepository
import javax.inject.Inject

/**
 * Реализация [SimilarityRepository] поверх [AzimuthApi].
 */
class SimilarityRepositoryImpl @Inject constructor(
    private val api: AzimuthApi
) : SimilarityRepository {
    override suspend fun findSimilarCountries(
        referenceCountryCode: String,
        limit: Int
    ): CountrySimilarityResult = api.findSimilarCountries(
        SimilaritySearchRequestDto(
            referenceCountryCode = referenceCountryCode.uppercase(),
            limit = limit.coerceIn(3, 5)
        )
    ).toDomain()
}
