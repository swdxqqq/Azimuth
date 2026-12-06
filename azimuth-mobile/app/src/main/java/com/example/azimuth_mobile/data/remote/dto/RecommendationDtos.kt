package com.example.azimuth_mobile.data.remote.dto

import com.google.gson.annotations.SerializedName

data class RecommendationRequestDto(
    val preferences: List<PreferenceDto>,
    @SerializedName("temperature_preference") val temperaturePreference: TemperaturePreferenceDto?,
    @SerializedName("top_n") val topN: Int
)

data class PreferenceDto(
    val metric: String,
    val priority: Int,
    val enabled: Boolean
)

data class TemperaturePreferenceDto(
    val target: Double,
    val enabled: Boolean
)

data class RecommendationResponseDto(
    val recommendations: List<RecommendationDto>,
    val algorithm: String,
    val parameters: Map<String, Double>
)

data class RecommendationDto(
    @SerializedName("country_id") val countryId: Int,
    val name: String,
    val score: Double,
    val breakdown: Map<String, Double>,
    val confidence: Double?,
    val explanation: RecommendationExplanationDto? = null
)

data class RecommendationExplanationDto(
    val criteria: List<RecommendationCriterionExplanationDto>,
    val temperature: RecommendationTemperatureExplanationDto?,
    val summary: String
)

data class RecommendationCriterionExplanationDto(
    @SerializedName("metric_key") val metricKey: String,
    val group: String,
    @SerializedName("raw_value") val rawValue: Double,
    @SerializedName("normalized_score") val normalizedScore: Double,
    val priority: Int,
    val weight: Double,
    val direction: String,
    @SerializedName("weighted_log_contribution") val weightedLogContribution: Double
)

data class RecommendationTemperatureExplanationDto(
    val target: Double,
    val fit: Double,
    val weight: Double
)
