package com.example.azimuth_mobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Запрос поиска стран, похожих на опорную.
 *
 * @property referenceCountryCode Код опорной страны.
 * @property limit Максимальное число результатов.
 */
data class SimilaritySearchRequestDto(
    @SerializedName("reference_country_code") val referenceCountryCode: String,
    val limit: Int = 5
)

/**
 * Краткие сведения о стране в результатах сравнения.
 *
 * @property id Идентификатор страны.
 * @property name Название страны.
 * @property capital Столица, если известна.
 * @property code Двухбуквенный код страны.
 * @property region Регион мира.
 * @property flagUrl Ссылка на флаг.
 */
data class SimilarityCountryIdentityDto(
    val id: Int,
    val name: String,
    val capital: String? = null,
    val code: String,
    val region: String,
    @SerializedName("flag_url") val flagUrl: String
)

/**
 * Сравнение одной метрики между опорной и кандидатной странами.
 *
 * @property metricKey Ключ метрики.
 * @property group Группа метрики.
 * @property referenceValue Значение у опорной страны.
 * @property candidateValue Значение у страны-кандидата.
 * @property normalizedDifference Нормализованная разница.
 */
data class SimilarityFeatureComparisonDto(
    @SerializedName("metric_key") val metricKey: String,
    val group: String,
    @SerializedName("reference_value") val referenceValue: Double,
    @SerializedName("candidate_value") val candidateValue: Double,
    @SerializedName("normalized_difference") val normalizedDifference: Double
)

/**
 * Похожая страна в ответе backend.
 *
 * @property country Краткие сведения о стране.
 * @property similarityScore Оценка сходства.
 * @property distance Общая дистанция.
 * @property groupDistances Дистанции по группам метрик.
 * @property closestFeatures Наиболее близкие метрики.
 * @property largestDifferences Метрики с наибольшими различиями.
 */
data class SimilarCountryDto(
    val country: SimilarityCountryIdentityDto,
    @SerializedName("similarity_score") val similarityScore: Double,
    val distance: Double,
    @SerializedName("group_distances") val groupDistances: Map<String, Double>,
    @SerializedName("closest_features") val closestFeatures: List<SimilarityFeatureComparisonDto>,
    @SerializedName("largest_differences") val largestDifferences: List<SimilarityFeatureComparisonDto>
)

/**
 * Ответ backend с результатами поиска похожих стран.
 *
 * @property referenceCountry Опорная страна.
 * @property metricsYear Год метрик.
 * @property results Похожие страны.
 * @property disclaimer Пояснение о методике сравнения.
 */
data class CountrySimilarityResponseDto(
    @SerializedName("reference_country") val referenceCountry: SimilarityCountryIdentityDto,
    @SerializedName("metrics_year") val metricsYear: Int,
    val results: List<SimilarCountryDto>,
    val disclaimer: String
)
