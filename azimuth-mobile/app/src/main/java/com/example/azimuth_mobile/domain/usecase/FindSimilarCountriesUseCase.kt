package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.model.CountrySimilarityResult
import com.example.azimuth_mobile.domain.repository.SimilarityRepository
import javax.inject.Inject

/**
 * Ищет страны, похожие на заданную.
 */
class FindSimilarCountriesUseCase @Inject constructor(
    private val repository: SimilarityRepository
) {
    /** Возвращает не более [limit] стран, похожих на страну с кодом [referenceCountryCode]. */
    suspend operator fun invoke(
        referenceCountryCode: String,
        limit: Int = 5
    ): CountrySimilarityResult = repository.findSimilarCountries(referenceCountryCode, limit)
}
