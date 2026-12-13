package com.example.azimuth_mobile.domain.repository

import com.example.azimuth_mobile.domain.model.AppLanguage
import com.example.azimuth_mobile.domain.model.AppSettings
import com.example.azimuth_mobile.domain.model.AppTheme
import kotlinx.coroutines.flow.Flow

/**
 * Хранилище пользовательских настроек приложения: языка и темы.
 */
interface AppSettingsRepository {
    /** Поток актуальных настроек приложения. */
    val settings: Flow<AppSettings>

    /** Сохраняет выбранный язык интерфейса. */
    suspend fun setLanguage(language: AppLanguage)

    /** Сохраняет выбранную тему оформления. */
    suspend fun setTheme(theme: AppTheme)
}
