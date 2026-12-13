package com.example.azimuth_mobile.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.azimuth_mobile.data.local.dao.CountryDao
import com.example.azimuth_mobile.data.local.dao.FavoriteDao
import com.example.azimuth_mobile.data.local.dao.FavoriteFolderDao
import com.example.azimuth_mobile.data.local.entity.CountryEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderCountryEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderEntity

@Database(
    entities = [
        CountryEntity::class,
        FavoriteEntity::class,
        FavoriteFolderEntity::class,
        FavoriteFolderCountryEntity::class
    ],
    version = 5,
    exportSchema = false
)
/**
 * Локальная база данных Room: кэш стран, избранное и папки избранного.
 */
abstract class AzimuthDatabase : RoomDatabase() {
    /** Возвращает DAO для работы с кэшем стран. */
    abstract fun countryDao(): CountryDao

    /** Возвращает DAO для работы с избранными странами. */
    abstract fun favoriteDao(): FavoriteDao

    /** Возвращает DAO для работы с папками избранного. */
    abstract fun favoriteFolderDao(): FavoriteFolderDao
}
