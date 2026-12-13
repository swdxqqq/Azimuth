package com.example.azimuth_mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.azimuth_mobile.data.local.entity.FavoriteEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO для избранных стран в локальной базе Room.
 */
@Dao
interface FavoriteDao {
    /** Наблюдает за списком избранных стран. */
    @Query("SELECT * FROM favorites")
    fun observeAll(): Flow<List<FavoriteEntity>>

    /** Вставляет или заменяет избранную страну. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteEntity)

    /** Вставляет или заменяет список избранных стран. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(favorites: List<FavoriteEntity>)

    /** Возвращает все избранные страны. */
    @Query("SELECT * FROM favorites")
    suspend fun getAll(): List<FavoriteEntity>

    /** Удаляет всё избранное. */
    @Query("DELETE FROM favorites")
    suspend fun deleteAll()

    /** Удаляет страну [countryId] из избранного. */
    @Query("DELETE FROM favorites WHERE countryId = :countryId")
    suspend fun deleteByCountryId(countryId: Int)

    /** Проверяет, находится ли страна [countryId] в избранном. */
    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE countryId = :countryId)")
    suspend fun isFavorite(countryId: Int): Boolean
}
