package com.example.azimuth_mobile.domain.model

data class SimilarityCountryIdentity(
    val id: Int,
    val name: String,
    val capital: String?,
    val code: String,
    val region: String,
    val flagUrl: String
)

data class SimilarityFeatureComparison(
    val metricKey: String,
    val group: String,
    val referenceValue: Double,
    val candidateValue: Double,
    val normalizedDifference: Double
)

data class SimilarCountry(
    val country: SimilarityCountryIdentity,
    val similarityScore: Double,
    val distance: Double,
    val groupDistances: Map<String, Double>,
    val closestFeatures: List<SimilarityFeatureComparison>,
    val largestDifferences: List<SimilarityFeatureComparison>
)

data class CountrySimilarityResult(
    val referenceCountry: SimilarityCountryIdentity,
    val metricsYear: Int,
    val results: List<SimilarCountry>,
    val disclaimer: String
)
