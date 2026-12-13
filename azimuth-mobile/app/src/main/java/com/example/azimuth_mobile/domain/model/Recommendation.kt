package com.example.azimuth_mobile.domain.model

/**
 * Рекомендованная страна с итоговым баллом.
 *
 * @property countryId Идентификатор страны.
 * @property name Название страны.
 * @property score Итоговый балл, рассчитанный backend.
 * @property breakdown Вклад критериев в балл по ключам.
 * @property confidence Уверенность рекомендации, если рассчитана.
 * @property explanation Подробное объяснение, если предоставлено.
 */
data class Recommendation(
    val countryId: Int,
    val name: String,
    val score: Double,
    val breakdown: Map<String, Double>,
    val confidence: Double?,
    val explanation: RecommendationExplanation? = null
)

/**
 * Объяснение рекомендации: вклад критериев, температуры и краткое резюме.
 *
 * @property criteria Объяснения по каждому критерию.
 * @property temperature Объяснение вклада температуры, если она учитывалась.
 * @property summary Текстовая сводка.
 */
data class RecommendationExplanation(
    val criteria: List<RecommendationCriterionExplanation>,
    val temperature: RecommendationTemperatureExplanation?,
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
 * @property weight Итоговый вес критерия.
 * @property direction Направление влияния метрики.
 * @property weightedLogContribution Взвешенный логарифмический вклад в балл.
 */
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

/**
 * Вклад температурного предпочтения в рекомендацию.
 *
 * @property target Желаемая температура.
 * @property fit Насколько температура страны близка к желаемой.
 * @property weight Вес температурного критерия.
 */
data class RecommendationTemperatureExplanation(
    val target: Double,
    val fit: Double,
    val weight: Double
)

/**
 * Результат подбора рекомендаций.
 *
 * @property recommendations Отсортированные рекомендации.
 * @property algorithm Название использованного алгоритма.
 * @property parameters Параметры расчёта.
 */
data class RecommendationResult(
    val recommendations: List<Recommendation>,
    val algorithm: String,
    val parameters: Map<String, Double>
)
