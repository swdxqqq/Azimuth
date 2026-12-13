package com.example.azimuth_mobile.domain.model

/**
 * Краткие сведения о стране в результатах сравнения.
 *
 * @property id Идентификатор страны.
 * @property name Название страны.
 * @property capital Столица, если известна.
 * @property code Двухбуквенный код страны.
 * @property region Регион мира.
 * @property flagUrl Ссылка на изображение флага.
 */
data class SimilarityCountryIdentity(
    val id: Int,
    val name: String,
    val capital: String?,
    val code: String,
    val region: String,
    val flagUrl: String
)

/**
 * Сравнение одной метрики между опорной и кандидатной странами.
 *
 * @property metricKey Ключ метрики.
 * @property group Группа метрики.
 * @property referenceValue Значение у опорной страны.
 * @property candidateValue Значение у страны-кандидата.
 * @property normalizedDifference Нормализованная разница значений.
 */
data class SimilarityFeatureComparison(
    val metricKey: String,
    val group: String,
    val referenceValue: Double,
    val candidateValue: Double,
    val normalizedDifference: Double
)

/**
 * Похожая страна с оценкой сходства.
 *
 * @property country Краткие сведения о стране.
 * @property similarityScore Оценка сходства (чем больше, тем ближе).
 * @property distance Общая дистанция между странами.
 * @property groupDistances Дистанции по группам метрик.
 * @property closestFeatures Наиболее близкие метрики.
 * @property largestDifferences Метрики с наибольшими различиями.
 */
data class SimilarCountry(
    val country: SimilarityCountryIdentity,
    val similarityScore: Double,
    val distance: Double,
    val groupDistances: Map<String, Double>,
    val closestFeatures: List<SimilarityFeatureComparison>,
    val largestDifferences: List<SimilarityFeatureComparison>
)

/**
 * Результат поиска стран, похожих на опорную.
 *
 * @property referenceCountry Опорная страна.
 * @property metricsYear Год, к которому относятся метрики.
 * @property results Похожие страны, отсортированные по сходству.
 * @property disclaimer Пояснительный текст о методике сравнения.
 */
data class CountrySimilarityResult(
    val referenceCountry: SimilarityCountryIdentity,
    val metricsYear: Int,
    val results: List<SimilarCountry>,
    val disclaimer: String
)
