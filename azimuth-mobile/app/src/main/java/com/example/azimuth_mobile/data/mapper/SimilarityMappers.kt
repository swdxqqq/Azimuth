package com.example.azimuth_mobile.data.mapper

import com.example.azimuth_mobile.data.remote.BackendConfig
import com.example.azimuth_mobile.data.remote.dto.CountrySimilarityResponseDto
import com.example.azimuth_mobile.data.remote.dto.SimilarCountryDto
import com.example.azimuth_mobile.data.remote.dto.SimilarityCountryIdentityDto
import com.example.azimuth_mobile.data.remote.dto.SimilarityFeatureComparisonDto
import com.example.azimuth_mobile.domain.model.CountrySimilarityResult
import com.example.azimuth_mobile.domain.model.SimilarCountry
import com.example.azimuth_mobile.domain.model.SimilarityCountryIdentity
import com.example.azimuth_mobile.domain.model.SimilarityFeatureComparison

/**
 * Преобразует DTO ответа о похожих странах в доменную модель [CountrySimilarityResult].
 */
fun CountrySimilarityResponseDto.toDomain() = CountrySimilarityResult(
    referenceCountry = referenceCountry.toDomain(),
    metricsYear = metricsYear,
    results = results.map(SimilarCountryDto::toDomain),
    disclaimer = disclaimer
)

private fun SimilarCountryDto.toDomain() = SimilarCountry(
    country = country.toDomain(),
    similarityScore = similarityScore,
    distance = distance,
    groupDistances = groupDistances,
    closestFeatures = closestFeatures.map(SimilarityFeatureComparisonDto::toDomain),
    largestDifferences = largestDifferences.map(SimilarityFeatureComparisonDto::toDomain)
)

private fun SimilarityCountryIdentityDto.toDomain() = SimilarityCountryIdentity(
    id = id,
    name = name,
    capital = capital,
    code = code,
    region = region,
    flagUrl = BackendConfig.resolveAssetUrl(flagUrl).orEmpty()
)

private fun SimilarityFeatureComparisonDto.toDomain() = SimilarityFeatureComparison(
    metricKey = metricKey,
    group = group,
    referenceValue = referenceValue,
    candidateValue = candidateValue,
    normalizedDifference = normalizedDifference
)
