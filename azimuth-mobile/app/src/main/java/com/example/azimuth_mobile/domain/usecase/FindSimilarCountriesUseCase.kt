package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.model.CountrySimilarityResult
import com.example.azimuth_mobile.domain.repository.SimilarityRepository
import javax.inject.Inject

class FindSimilarCountriesUseCase @Inject constructor(
    private val repository: SimilarityRepository
) {
    suspend operator fun invoke(
        referenceCountryCode: String,
        limit: Int = 5
    ): CountrySimilarityResult = repository.findSimilarCountries(referenceCountryCode, limit)
}
