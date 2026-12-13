package com.example.azimuth_mobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Ответ backend со страницей каталога стран.
 *
 * @property countries Страны текущей страницы.
 * @property total Общее количество стран.
 * @property page Номер страницы.
 * @property limit Размер страницы.
 */
data class CountryListResponseDto(
    val countries: List<CountryListItemDto>,
    val total: Int,
    val page: Int,
    val limit: Int
)

/**
 * Элемент каталога стран в ответе backend.
 *
 * @property id Идентификатор страны.
 * @property name Название страны.
 * @property code Двухбуквенный код страны.
 * @property capital Столица.
 * @property region Регион мира.
 * @property flagUrl Ссылка на флаг.
 * @property metrics Метрики страны, если загружены.
 * @property metricsYear Год метрик.
 */
data class CountryListItemDto(
    val id: Int,
    val name: String,
    val code: String,
    val capital: String,
    val region: String,
    @SerializedName("flag_url") val flagUrl: String,
    val metrics: CountryMetricsDto? = null,
    @SerializedName("metrics_year") val metricsYear: Int? = null
)

/**
 * Метрики страны в ответе backend.
 *
 * @property costOfLiving Индекс стоимости жизни.
 * @property rentIndex Индекс аренды (принимает и legacy-ключ "rent").
 * @property safety Индекс безопасности.
 * @property healthcare Индекс здравоохранения.
 * @property pollution Значение чистоты (принимает и legacy-ключ "pollution").
 * @property qualityOfLife Индекс качества жизни.
 * @property climate Индекс климата.
 * @property purchasingPower Индекс покупательной способности.
 * @property propertyPriceToIncome Отношение цены недвижимости к доходу.
 * @property visaScore Оценка визового доступа.
 * @property internetSpeed Скорость интернета.
 * @property traffic Индекс трафика.
 * @property costOfLivingPlusRent Стоимость жизни с учётом аренды.
 * @property hdi Индекс человеческого развития.
 * @property purchasingPowerRank Место по покупательной способности.
 * @property purchasingPowerRankTotal Общее число стран в рейтинге покупательной способности.
 * @property hdiRank Место по HDI.
 * @property hdiRankTotal Общее число стран в рейтинге HDI.
 * @property hdiCategory Категория HDI по UNDP.
 */
data class CountryMetricsDto(
    @SerializedName("cost_of_living") val costOfLiving: Double?,
    @SerializedName(value = "rent_index", alternate = ["rent"]) val rentIndex: Double?,
    val safety: Double?,
    val healthcare: Double?,
    @SerializedName(value = "cleanliness", alternate = ["pollution"]) val pollution: Double?,
    @SerializedName("quality_of_life") val qualityOfLife: Double?,
    val climate: Double?,
    @SerializedName("purchasing_power") val purchasingPower: Double?,
    @SerializedName("property_price_to_income") val propertyPriceToIncome: Double?,
    @SerializedName("visa_score") val visaScore: Int?,
    @SerializedName("internet_speed") val internetSpeed: Double?,
    @SerializedName("traffic") val traffic: Double? = null,
    @SerializedName("cost_of_living_plus_rent") val costOfLivingPlusRent: Double? = null,
    @SerializedName("hdi") val hdi: Double? = null,
    @SerializedName("purchasing_power_rank") val purchasingPowerRank: Int? = null,
    @SerializedName("purchasing_power_rank_total") val purchasingPowerRankTotal: Int? = null,
    @SerializedName("hdi_rank") val hdiRank: Int? = null,
    @SerializedName("hdi_rank_total") val hdiRankTotal: Int? = null,
    @SerializedName("hdi_category") val hdiCategory: String? = null
)

/**
 * Подробная информация о стране в ответе backend.
 *
 * @property id Идентификатор страны.
 * @property name Название страны.
 * @property code Двухбуквенный код страны.
 * @property capital Столица.
 * @property region Регион мира.
 * @property flagUrl Ссылка на флаг.
 * @property latitude Широта.
 * @property longitude Долгота.
 * @property population Население.
 * @property languages Языки страны.
 * @property timezone Часовой пояс.
 * @property metrics Метрики страны.
 * @property economicIndicators Экономические показатели по ключам.
 * @property news Новости о стране.
 * @property metricsYear Год метрик.
 */
data class CountryDetailResponseDto(
    val id: Int,
    val name: String,
    val code: String,
    val capital: String,
    val region: String,
    @SerializedName("flag_url") val flagUrl: String,
    val latitude: Double,
    val longitude: Double,
    val population: Long? = null,
    val languages: List<String>? = null,
    val timezone: String? = null,
    val metrics: CountryMetricsDto?,
    @SerializedName("economic_indicators") val economicIndicators: Map<String, EconomicIndicatorDetailDto>?,
    val news: List<NewsArticleDto>?,
    @SerializedName("metrics_year") val metricsYear: Int? = null
)

/**
 * Значение экономического показателя с годом и источником.
 *
 * @property value Значение показателя.
 * @property year Год значения.
 * @property source Источник данных.
 */
data class EconomicIndicatorDetailDto(
    val value: Double,
    val year: Int,
    val source: String?
)

/**
 * Новость о стране в ответе backend.
 *
 * @property title Заголовок.
 * @property description Краткое описание.
 * @property url Ссылка на материал.
 * @property category Категория.
 * @property publishedAt Дата публикации.
 * @property source Источник.
 */
data class NewsArticleDto(
    val title: String,
    val description: String?,
    val url: String,
    val category: String?,
    @SerializedName("published_at") val publishedAt: String,
    val source: String?
)
