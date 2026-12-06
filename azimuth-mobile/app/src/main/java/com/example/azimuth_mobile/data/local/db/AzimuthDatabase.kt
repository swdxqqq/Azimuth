package com.example.azimuth_mobile.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.azimuth_mobile.data.local.dao.CountryDao
import com.example.azimuth_mobile.data.local.dao.FavoriteDao
import com.example.azimuth_mobile.data.local.dao.FavoriteFolderDao
import com.example.azimuth_mobile.data.local.entity.CountryEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderCountryEntity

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
abstract class AzimuthDatabase : RoomDatabase() {
    abstract fun countryDao(): CountryDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun favoriteFolderDao(): FavoriteFolderDao
}
