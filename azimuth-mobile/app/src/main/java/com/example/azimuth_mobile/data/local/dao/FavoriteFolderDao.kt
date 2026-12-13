package com.example.azimuth_mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderCountryEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderEntity

/**
 * DAO для папок избранного и стран внутри них.
 */
@Dao
abstract class FavoriteFolderDao {
    /** Возвращает все папки избранного, упорядоченные по идентификатору. */
    @Query("SELECT * FROM favorite_folders ORDER BY id")
    abstract suspend fun getFolders(): List<FavoriteFolderEntity>

    /** Возвращает страны папки [folderId], упорядоченные по названию. */
    @Query("SELECT * FROM favorite_folder_countries WHERE folderId = :folderId ORDER BY name")
    abstract suspend fun getCountries(folderId: Int): List<FavoriteFolderCountryEntity>

    /** Вставляет или заменяет папки избранного. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertFolders(folders: List<FavoriteFolderEntity>)

    /** Вставляет или заменяет страны внутри папок. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertCountries(countries: List<FavoriteFolderCountryEntity>)

    /** Удаляет страну [countryId] из папки [folderId]. */
    @Query("DELETE FROM favorite_folder_countries WHERE folderId = :folderId AND countryId = :countryId")
    abstract suspend fun deleteCountry(folderId: Int, countryId: Int)

    /** Обновляет название папки [folderId]. */
    @Query("UPDATE favorite_folders SET name = :name WHERE id = :folderId")
    abstract suspend fun updateFolderName(folderId: Int, name: String)

    /** Удаляет все страны папки [folderId]. */
    @Query("DELETE FROM favorite_folder_countries WHERE folderId = :folderId")
    abstract suspend fun deleteFolderCountries(folderId: Int)

    /** Удаляет папку [folderId]. */
    @Query("DELETE FROM favorite_folders WHERE id = :folderId")
    abstract suspend fun deleteFolder(folderId: Int)

    /** Очищает таблицу стран внутри папок. */
    @Query("DELETE FROM favorite_folder_countries")
    abstract suspend fun clearCountries()

    /** Очищает таблицу папок избранного. */
    @Query("DELETE FROM favorite_folders")
    abstract suspend fun clearFolders()

    /** Полностью заменяет локальный кэш папок и их стран в одной транзакции. */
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

    /** Вставляет или обновляет одну папку. */
    @Transaction
    open suspend fun upsertFolder(folder: FavoriteFolderEntity) {
        insertFolders(listOf(folder))
    }

    /** Заменяет папку и список её стран. */
    @Transaction
    open suspend fun replaceFolder(
        folder: FavoriteFolderEntity,
        countries: List<FavoriteFolderCountryEntity>
    ) {
        insertFolders(listOf(folder))
        deleteFolderCountries(folder.id)
        if (countries.isNotEmpty()) insertCountries(countries)
    }

    /** Удаляет папку вместе со всеми её странами. */
    @Transaction
    open suspend fun removeFolder(folderId: Int) {
        deleteFolderCountries(folderId)
        deleteFolder(folderId)
    }
}
