package com.example.azimuth_mobile.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.authDataStore by preferencesDataStore(name = "azimuth_auth")

/**
 * Hilt-модуль, предоставляющий DataStore для хранения сессии пользователя.
 */
@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {

    /** Создаёт DataStore с токеном и данными сессии. */
    @Provides
    @Singleton
    fun provideAuthDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> = context.authDataStore
}
