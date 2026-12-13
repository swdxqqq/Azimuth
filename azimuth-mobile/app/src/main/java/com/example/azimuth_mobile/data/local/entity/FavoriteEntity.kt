package com.example.azimuth_mobile.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Избранная страна в локальной базе Room.
 *
 * @property countryId Идентификатор страны (первичный ключ).
 * @property name Название страны.
 * @property code Двухбуквенный код страны.
 * @property capital Столица.
 * @property flagUrl Ссылка на флаг.
 * @property addedAt Время добавления в избранное.
 */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val countryId: Int,
    val name: String,
    val code: String,
    val capital: String,
    val flagUrl: String,
    val addedAt: String
)
