package com.example.azimuth_mobile.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.azimuth_mobile.domain.model.AppLanguage
import com.example.azimuth_mobile.domain.model.AppSettings
import com.example.azimuth_mobile.domain.model.AppTheme
import com.example.azimuth_mobile.domain.repository.AppSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** ViewModel общих настроек приложения: язык интерфейса и тема оформления. */
@HiltViewModel
class AppSettingsViewModel @Inject constructor(
    private val appSettingsRepository: AppSettingsRepository
) : ViewModel() {
    /** Текущие настройки приложения или null, пока они не загружены. */
    val settings = appSettingsRepository.settings
        .map<AppSettings, AppSettings?> { it }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    /** Сохраняет выбранный язык интерфейса. */
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { appSettingsRepository.setLanguage(language) }
    }

    /** Сохраняет выбранную тему оформления. */
    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { appSettingsRepository.setTheme(theme) }
    }
}
