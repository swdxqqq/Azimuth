package com.example.azimuth_mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderCountryEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderEntity

@Dao
abstract class FavoriteFolderDao {
    @Query("SELECT * FROM favorite_folders ORDER BY id")
    abstract suspend fun getFolders(): List<FavoriteFolderEntity>

    @Query("SELECT * FROM favorite_folder_countries WHERE folderId = :folderId ORDER BY name")
    abstract suspend fun getCountries(folderId: Int): List<FavoriteFolderCountryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertFolders(folders: List<FavoriteFolderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertCountries(countries: List<FavoriteFolderCountryEntity>)

    @Query("DELETE FROM favorite_folder_countries WHERE folderId = :folderId AND countryId = :countryId")
    abstract suspend fun deleteCountry(folderId: Int, countryId: Int)

    @Query("UPDATE favorite_folders SET name = :name WHERE id = :folderId")
    abstract suspend fun updateFolderName(folderId: Int, name: String)

    @Query("DELETE FROM favorite_folder_countries WHERE folderId = :folderId")
    abstract suspend fun deleteFolderCountries(folderId: Int)

    @Query("DELETE FROM favorite_folders WHERE id = :folderId")
    abstract suspend fun deleteFolder(folderId: Int)

    @Query("DELETE FROM favorite_folder_countries")
    abstract suspend fun clearCountries()

    @Query("DELETE FROM favorite_folders")
    abstract suspend fun clearFolders()

    @Transaction
    open suspend fun replaceAll(
        folders: List<FavoriteFolderEntity>,
        countries: List<FavoriteFolderCountryEntity>
    ) {
        clearCountries()
        clearFolders()
        insertFolders(folders)
        if (countries.isNotEmpty()) insertCountries(countries)
    }

    @Transaction
    open suspend fun upsertFolder(folder: FavoriteFolderEntity) {
        insertFolders(listOf(folder))
    }

    @Transaction
    open suspend fun replaceFolder(
        folder: FavoriteFolderEntity,
        countries: List<FavoriteFolderCountryEntity>
    ) {
        insertFolders(listOf(folder))
        deleteFolderCountries(folder.id)
        if (countries.isNotEmpty()) insertCountries(countries)
    }

    @Transaction
    open suspend fun removeFolder(folderId: Int) {
        deleteFolderCountries(folderId)
        deleteFolder(folderId)
    }
}
