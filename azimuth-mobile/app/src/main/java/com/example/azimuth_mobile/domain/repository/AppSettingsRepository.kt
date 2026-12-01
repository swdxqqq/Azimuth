package com.example.azimuth_mobile.domain.repository

import com.example.azimuth_mobile.domain.model.AppLanguage
import com.example.azimuth_mobile.domain.model.AppSettings
import com.example.azimuth_mobile.domain.model.AppTheme
import kotlinx.coroutines.flow.Flow

interface AppSettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setLanguage(language: AppLanguage)

    suspend fun setTheme(theme: AppTheme)
}
