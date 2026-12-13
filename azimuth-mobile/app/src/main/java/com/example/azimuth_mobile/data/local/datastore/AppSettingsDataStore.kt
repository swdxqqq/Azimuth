package com.example.azimuth_mobile.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.azimuth_mobile.domain.model.AppLanguage
import com.example.azimuth_mobile.domain.model.AppSettings
import com.example.azimuth_mobile.domain.model.AppTheme
import com.example.azimuth_mobile.domain.repository.AppSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * Реализация [AppSettingsRepository] поверх DataStore: язык и тема приложения.
 */
@Singleton
class AppSettingsDataStore @Inject constructor(
    @Named("app_settings") private val dataStore: DataStore<Preferences>
) : AppSettingsRepository {
    override val settings: Flow<AppSettings> = dataStore.data.map { preferences ->
        AppSettings(
            language = preferences[LANGUAGE]
                ?.let { saved -> AppLanguage.entries.firstOrNull { it.languageTag == saved } }
                ?: AppLanguage.ENGLISH,
            theme = preferences[THEME]
                ?.let { saved -> AppTheme.entries.firstOrNull { it.name == saved } }
                ?: AppTheme.SYSTEM
        )
    }

    override suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[LANGUAGE] = language.languageTag }
    }

    override suspend fun setTheme(theme: AppTheme) {
        dataStore.edit { it[THEME] = theme.name }
    }

    private companion object {
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME = stringPreferencesKey("app_theme")
    }
}
