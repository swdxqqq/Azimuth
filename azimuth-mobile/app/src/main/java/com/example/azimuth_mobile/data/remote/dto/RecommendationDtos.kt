package com.example.azimuth_mobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Запрос рекомендаций: предпочтения, температурное предпочтение и число результатов.
 *
 * @property preferences Список предпочтений по критериям.
 * @property temperaturePreference Предпочтение по температуре, если задано.
 * @property topN Максимальное число рекомендаций.
 */
data class RecommendationRequestDto(
    val preferences: List<PreferenceDto>,
    @SerializedName("temperature_preference") val temperaturePreference: TemperaturePreferenceDto?,
    @SerializedName("top_n") val topN: Int
)

/**
 * Предпочтение по одному критерию в API-формате.
 *
 * @property metric Ключ метрики.
 * @property priority Приоритет критерия.
 * @property enabled Учитывать ли критерий.
 */
data class PreferenceDto(
    val metric: String,
    val priority: Int,
    val enabled: Boolean
)

/**
 * Температурное предпочтение в API-формате.
 *
 * @property target Желаемая среднегодовая температура.
 * @property enabled Учитывать ли температуру.
 */
data class TemperaturePreferenceDto(
    val target: Double,
    val enabled: Boolean
)

/**
 * Ответ backend со списком рекомендаций.
 *
 * @property recommendations Отсортированные рекомендации.
 * @property algorithm Название использованного алгоритма.
 * @property parameters Параметры расчёта.
 */
data class RecommendationResponseDto(
    val recommendations: List<RecommendationDto>,
    val algorithm: String,
    val parameters: Map<String, Double>
)

/**
 * Одна рекомендованная страна в ответе backend.
 *
 * @property countryId Идентификатор страны.
 * @property name Название страны.
 * @property score Итоговый балл.
 * @property breakdown Вклад критериев в балл.
 * @property confidence Уверенность рекомендации.
 * @property explanation Подробное объяснение, если предоставлено.
 */
data class RecommendationDto(
    @SerializedName("country_id") val countryId: Int,
    val name: String,
    val score: Double,
    val breakdown: Map<String, Double>,
    val confidence: Double?,
    val explanation: RecommendationExplanationDto? = null
)

/**
 * Объяснение рекомендации в ответе backend.
 *
 * @property criteria Объяснения по критериям.
 * @property temperature Объяснение вклада температуры.
 * @property summary Текстовая сводка.
 */
data class RecommendationExplanationDto(
    val criteria: List<RecommendationCriterionExplanationDto>,
    val temperature: RecommendationTemperatureExplanationDto?,
    val summary: String
)

/**
 * Вклад одного критерия в рекомендацию.
 *
 * @property metricKey Ключ метрики.
 * @property group Группа метрики.
 * @property rawValue Исходное значение метрики.
 * @property normalizedScore Нормализованная оценка.
 * @property priority Приоритет критерия.
 * @property weight Вес критерия.
 * @property direction Направление влияния метрики.
 * @property weightedLogContribution Взвешенный логарифмический вклад в балл.
 */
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

/**
 * Вклад температурного предпочтения в рекомендацию.
 *
 * @property target Желаемая температура.
 * @property fit Степень соответствия температуре страны.
 * @property weight Вес температурного критерия.
 */
data class RecommendationTemperatureExplanationDto(
    val target: Double,
    val fit: Double,
    val weight: Double
)
