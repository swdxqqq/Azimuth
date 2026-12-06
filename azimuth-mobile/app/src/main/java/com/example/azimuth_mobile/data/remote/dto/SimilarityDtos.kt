package com.example.azimuth_mobile.data.remote.dto

import com.google.gson.annotations.SerializedName

data class SimilaritySearchRequestDto(
    @SerializedName("reference_country_code") val referenceCountryCode: String,
    val limit: Int = 5
)

data class SimilarityCountryIdentityDto(
    val id: Int,
    val name: String,
    val capital: String? = null,
    val code: String,
    val region: String,
    @SerializedName("flag_url") val flagUrl: String
)

data class SimilarityFeatureComparisonDto(
    @SerializedName("metric_key") val metricKey: String,
    val group: String,
    @SerializedName("reference_value") val referenceValue: Double,
    @SerializedName("candidate_value") val candidateValue: Double,
    @SerializedName("normalized_difference") val normalizedDifference: Double
)

data class SimilarCountryDto(
    val country: SimilarityCountryIdentityDto,
    @SerializedName("similarity_score") val similarityScore: Double,
    val distance: Double,
    @SerializedName("group_distances") val groupDistances: Map<String, Double>,
    @SerializedName("closest_features") val closestFeatures: List<SimilarityFeatureComparisonDto>,
    @SerializedName("largest_differences") val largestDifferences: List<SimilarityFeatureComparisonDto>
)

data class CountrySimilarityResponseDto(
    @SerializedName("reference_country") val referenceCountry: SimilarityCountryIdentityDto,
    @SerializedName("metrics_year") val metricsYear: Int,
    val results: List<SimilarCountryDto>,
    val disclaimer: String
)
