package com.example.azimuth_mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.azimuth_mobile.data.local.entity.CountryEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO для кэша стран в локальной базе Room.
 */
@Dao
interface CountryDao {
    /** Наблюдает за всеми странами в кэше. */
    @Query("SELECT * FROM countries")
    fun observeAll(): Flow<List<CountryEntity>>

    /** Возвращает все страны из кэша. */
    @Query("SELECT * FROM countries")
    suspend fun getAll(): List<CountryEntity>

    /** Возвращает страну [id] или null, если её нет в кэше. */
    @Query("SELECT * FROM countries WHERE id = :id")
    suspend fun getById(id: Int): CountryEntity?

    /** Наблюдает за странами региона [region]. */
    @Query("SELECT * FROM countries WHERE region = :region")
    fun getByRegion(region: String): Flow<List<CountryEntity>>

    /** Вставляет или заменяет список стран в кэше. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(countries: List<CountryEntity>)

    /** Очищает кэш стран. */
    @Query("DELETE FROM countries")
    suspend fun deleteAll()
}
