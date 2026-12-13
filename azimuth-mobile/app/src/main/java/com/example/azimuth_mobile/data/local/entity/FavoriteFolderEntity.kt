package com.example.azimuth_mobile.data.local.entity

import androidx.room.Entity

/**
 * Папка избранного в локальной базе Room.
 *
 * @property id Идентификатор папки.
 * @property name Название папки.
 * @property createdAt Время создания папки.
 */
@Entity(tableName = "favorite_folders")
data class FavoriteFolderEntity(
    @androidx.room.PrimaryKey val id: Int,
    val name: String,
    val createdAt: String
)

/**
 * Страна, входящая в папку избранного (кэш Room).
 *
 * @property folderId Идентификатор папки.
 * @property countryId Идентификатор страны.
 * @property name Название страны.
 * @property code Двухбуквенный код страны.
 * @property capital Столица.
 * @property region Регион мира.
 * @property flagUrl Ссылка на флаг.
 * @property addedAt Время добавления в папку.
 */
@Entity(
    tableName = "favorite_folder_countries",
    primaryKeys = ["folderId", "countryId"]
)
data class FavoriteFolderCountryEntity(
    val folderId: Int,
    val countryId: Int,
    val name: String,
    val code: String,
    val capital: String,
    val region: String,
    val flagUrl: String,
    val addedAt: String
)
