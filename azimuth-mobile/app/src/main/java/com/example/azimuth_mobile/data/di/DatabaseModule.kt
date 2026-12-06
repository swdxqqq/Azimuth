package com.example.azimuth_mobile.data.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.azimuth_mobile.data.local.dao.CountryDao
import com.example.azimuth_mobile.data.local.dao.FavoriteDao
import com.example.azimuth_mobile.data.local.dao.FavoriteFolderDao
import com.example.azimuth_mobile.data.local.db.AzimuthDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE countries ADD COLUMN costOfLivingPlusRent REAL"
            )
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE countries ADD COLUMN hdi REAL")
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE countries ADD COLUMN metricsYear INTEGER NOT NULL DEFAULT 2025"
            )
        }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS favorite_folders (" +
                    "id INTEGER NOT NULL PRIMARY KEY, name TEXT NOT NULL, createdAt TEXT NOT NULL)"
            )
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS favorite_folder_countries (" +
                    "folderId INTEGER NOT NULL, countryId INTEGER NOT NULL, name TEXT NOT NULL, " +
                    "code TEXT NOT NULL, capital TEXT NOT NULL, region TEXT NOT NULL, " +
                    "flagUrl TEXT NOT NULL, addedAt TEXT NOT NULL, " +
                    "PRIMARY KEY(folderId, countryId))"
            )
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AzimuthDatabase {
        return Room.databaseBuilder(
            context,
            AzimuthDatabase::class.java,
            "azimuth_database"
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build()
    }

    @Provides
    fun provideCountryDao(database: AzimuthDatabase): CountryDao {
        return database.countryDao()
    }

    @Provides
    fun provideFavoriteDao(database: AzimuthDatabase): FavoriteDao {
        return database.favoriteDao()
    }

    @Provides
    fun provideFavoriteFolderDao(database: AzimuthDatabase): FavoriteFolderDao {
        return database.favoriteFolderDao()
    }
}
