package com.example.azimuth_mobile.domain.model

data class Recommendation(
    val countryId: Int,
    val name: String,
    val score: Double,
    val breakdown: Map<String, Double>,
    val confidence: Double?,
    val explanation: RecommendationExplanation? = null
)

data class RecommendationExplanation(
    val criteria: List<RecommendationCriterionExplanation>,
    val temperature: RecommendationTemperatureExplanation?,
    val summary: String
)

data class RecommendationCriterionExplanation(
    val metricKey: String,
    val group: String,
    val rawValue: Double,
    val normalizedScore: Double,
    val priority: Int,
    val weight: Double,
    val direction: String,
    val weightedLogContribution: Double
)

data class RecommendationTemperatureExplanation(
    val target: Double,
    val fit: Double,
    val weight: Double
)

data class RecommendationResult(
    val recommendations: List<Recommendation>,
    val algorithm: String,
    val parameters: Map<String, Double>
)
