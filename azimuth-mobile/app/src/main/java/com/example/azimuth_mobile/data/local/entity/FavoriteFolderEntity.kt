package com.example.azimuth_mobile.data.local.entity

import androidx.room.Entity

@Entity(tableName = "favorite_folders")
data class FavoriteFolderEntity(
    @androidx.room.PrimaryKey val id: Int,
    val name: String,
    val createdAt: String
)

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
