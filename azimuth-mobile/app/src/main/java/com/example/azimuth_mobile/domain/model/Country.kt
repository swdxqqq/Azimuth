package com.example.azimuth_mobile.domain.model

/**
 * Страна с базовой информацией каталога.
 *
 * @property id Уникальный идентификатор страны.
 * @property name Название страны.
 * @property code Двухбуквенный код страны (ISO 3166-1 alpha-2).
 * @property capital Столица страны, если известна.
 * @property region Регион мира.
 * @property flagUrl Ссылка на изображение флага.
 * @property latitude Широта для отображения на карте.
 * @property longitude Долгота для отображения на карте.
 */
data class Country(
    val id: Int,
    val name: String,
    val code: String,
    val capital: String?,
    val region: String,
    val flagUrl: String?,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

/**
 * Сравнительные метрики страны, по которым строятся рейтинги и рекомендации.
 *
 * @property costOfLiving Индекс стоимости жизни.
 * @property rentIndex Индекс аренды.
 * @property safety Индекс безопасности.
 * @property healthCare Индекс здравоохранения.
 * @property pollution Индекс загрязнения (источник показателя чистоты).
 * @property qualityOfLife Индекс качества жизни.
 * @property climate Индекс климата.
 * @property purchasingPower Индекс покупательной способности.
 * @property propertyPriceToIncome Отношение цены недвижимости к доходу.
 * @property visaScore Оценка визового доступа.
 * @property internetSpeed Скорость интернета.
 * @property traffic Индекс трафика.
 * @property costOfLivingPlusRent Стоимость жизни с учётом аренды.
 * @property hdi Индекс человеческого развития (0–1).
 * @property purchasingPowerRank Место страны по покупательной способности в мире.
 * @property purchasingPowerRankTotal Общее число стран в рейтинге покупательной способности.
 * @property hdiRank Место страны по HDI в мире.
 * @property hdiRankTotal Общее число стран в рейтинге HDI.
 * @property hdiCategory Категория HDI по классификации UNDP.
 */
data class CountryMetrics(
    val costOfLiving: Double?,
    val rentIndex: Double?,
    val safety: Double?,
    val healthCare: Double?,
    val pollution: Double?,
    val qualityOfLife: Double?,
    val climate: Double?,
    val purchasingPower: Double?,
    val propertyPriceToIncome: Double?,
    val visaScore: Int?,
    val internetSpeed: Double?,
    val traffic: Double? = null,
    val costOfLivingPlusRent: Double? = null,
    val hdi: Double? = null,
    val purchasingPowerRank: Int? = null,
    val purchasingPowerRankTotal: Int? = null,
    val hdiRank: Int? = null,
    val hdiRankTotal: Int? = null,
    val hdiCategory: String? = null
)

/**
 * Элемент списка стран: страна и её метрики.
 *
 * @property country Базовая информация о стране.
 * @property metrics Метрики страны, если загружены.
 * @property metricsYear Год, к которому относятся метрики.
 */
data class CountryListItem(
    val country: Country,
    val metrics: CountryMetrics?,
    val metricsYear: Int? = null
)

/**
 * Значение экономического показателя с годом и источником.
 *
 * @property value Значение показателя.
 * @property year Год значения.
 * @property source Источник данных (например, IMF WEO).
 */
data class EconomicIndicatorDetail(
    val value: Double,
    val year: Int,
    val source: String?
)

/**
 * Точка исторического ряда экономических показателей.
 *
 * @property year Год.
 * @property gdpPerCapita ВВП на душу населения.
 * @property inflation Инфляция.
 * @property unemployment Уровень безработицы.
 * @property isEstimate Признак прогнозной (оценочной) точки.
 */
data class EconomicHistoryPoint(
    val year: Int,
    val gdpPerCapita: Double?,
    val inflation: Double?,
    val unemployment: Double?,
    val isEstimate: Boolean = false
)

/**
 * Экономика страны за год вместе с историческим рядом.
 *
 * @property countryId Идентификатор страны.
 * @property year Год основных показателей.
 * @property gdpPerCapita ВВП на душу населения.
 * @property inflation Инфляция.
 * @property unemployment Уровень безработицы.
 * @property history История показателей по годам.
 * @property isEstimate Признак того, что показатели за [year] являются прогнозом.
 */
data class CountryEconomy(
    val countryId: Int,
    val year: Int,
    val gdpPerCapita: Double?,
    val inflation: Double?,
    val unemployment: Double?,
    val history: List<EconomicHistoryPoint>,
    val isEstimate: Boolean = false
) {
    private val source: String
        get() = if (isEstimate) "IMF WEO estimate" else "IMF WEO"

    /**
     * Возвращает точки истории для графика: при прогнозе заменяет точку текущего года
     * оценкой и сортирует результат по году.
     */
    fun chartPoints(): List<EconomicHistoryPoint> {
        val points = history.toMutableList()
        if (isEstimate) {
            points.removeAll { it.year == year }
            points += EconomicHistoryPoint(
                year = year,
                gdpPerCapita = gdpPerCapita,
                inflation = inflation,
                unemployment = unemployment,
                isEstimate = true
            )
        }
        return points.distinctBy { it.year }.sortedBy { it.year }
    }

    /**
     * Возвращает доступные показатели последнего года в виде словаря
     * "ключ показателя → значение с годом и источником".
     */
    fun latestIndicators(): Map<String, EconomicIndicatorDetail> = buildMap {
        gdpPerCapita?.let {
            put("gdp_per_capita", EconomicIndicatorDetail(it, year, source))
        }
        inflation?.let { put("inflation", EconomicIndicatorDetail(it, year, source)) }
        unemployment?.let { put("unemployment", EconomicIndicatorDetail(it, year, source)) }
    }
}

/**
 * Новость о стране.
 *
 * @property title Заголовок.
 * @property description Краткое описание, если есть.
 * @property url Ссылка на материал.
 * @property category Категория новости.
 * @property publishedAt Дата публикации в строковом виде.
 * @property source Источник публикации.
 */
data class NewsArticle(
    val title: String,
    val description: String?,
    val url: String,
    val category: String?,
    val publishedAt: String,
    val source: String?
)

/**
 * Подробная информация о стране для экрана деталей.
 *
 * @property country Базовая информация о стране.
 * @property metrics Метрики страны, если загружены.
 * @property economicIndicators Экономические показатели по ключам.
 * @property news Список новостей, если загружен.
 * @property population Население.
 * @property languages Языки страны.
 * @property timezone Часовой пояс.
 * @property metricsYear Год, к которому относятся метрики.
 */
data class CountryDetails(
    val country: Country,
    val metrics: CountryMetrics?,
    val economicIndicators: Map<String, EconomicIndicatorDetail>?,
    val news: List<NewsArticle>?,
    val population: Long? = null,
    val languages: List<String>? = null,
    val timezone: String? = null,
    val metricsYear: Int? = null
)
