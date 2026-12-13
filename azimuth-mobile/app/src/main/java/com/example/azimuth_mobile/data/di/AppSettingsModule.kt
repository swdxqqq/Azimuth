package com.example.azimuth_mobile.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.example.azimuth_mobile.data.local.datastore.AppSettingsDataStore
import com.example.azimuth_mobile.domain.repository.AppSettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton

private val Context.settingsDataStore by preferencesDataStore(name = "azimuth_settings")

/**
 * Hilt-модуль, предоставляющий DataStore для настроек приложения.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppSettingsDataStoreModule {
    /** Создаёт DataStore с настройками приложения. */
    @Provides
    @Singleton
    @Named("app_settings")
    fun provideAppSettingsDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> = context.settingsDataStore
}

/**
 * Hilt-модуль, связывающий [AppSettingsRepository] с реализацией [AppSettingsDataStore].
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class AppSettingsRepositoryModule {
    /** Предоставляет [AppSettingsDataStore] как реализацию [AppSettingsRepository]. */
    @Binds
    @Singleton
    abstract fun bindAppSettingsRepository(
        implementation: AppSettingsDataStore
    ): AppSettingsRepository
}
