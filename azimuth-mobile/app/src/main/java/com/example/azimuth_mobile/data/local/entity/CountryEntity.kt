package com.example.azimuth_mobile.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Страна с метриками в локальном кэше Room.
 *
 * @property id Идентификатор страны (первичный ключ).
 * @property name Название страны.
 * @property code Двухбуквенный код страны.
 * @property capital Столица.
 * @property region Регион мира.
 * @property flagUrl Ссылка на флаг.
 * @property latitude Широта.
 * @property longitude Долгота.
 * @property costOfLiving Индекс стоимости жизни.
 * @property rentIndex Индекс аренды.
 * @property safety Индекс безопасности.
 * @property healthcare Индекс здравоохранения.
 * @property pollution Индекс загрязнения.
 * @property qualityOfLife Индекс качества жизни.
 * @property climate Индекс климата.
 * @property purchasingPower Индекс покупательной способности.
 * @property propertyPriceToIncome Отношение цены недвижимости к доходу.
 * @property visaScore Оценка визового доступа.
 * @property internetSpeed Скорость интернета.
 * @property costOfLivingPlusRent Стоимость жизни с учётом аренды.
 * @property hdi Индекс человеческого развития.
 * @property metricsYear Год, к которому относятся метрики.
 */
@Entity(tableName = "countries")
data class CountryEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val code: String,
    val capital: String,
    val region: String,
    val flagUrl: String,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val costOfLiving: Double? = null,
    val rentIndex: Double? = null,
    val safety: Double? = null,
    val healthcare: Double? = null,
    val pollution: Double? = null,
    val qualityOfLife: Double? = null,
    val climate: Double? = null,
    val purchasingPower: Double? = null,
    val propertyPriceToIncome: Double? = null,
    val visaScore: Int? = null,
    val internetSpeed: Double? = null,
    val costOfLivingPlusRent: Double? = null,
    val hdi: Double? = null,
    @ColumnInfo(defaultValue = "2025") val metricsYear: Int? = 2025
)
