package com.example.azimuth_mobile.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.data.local.datastore.AuthTokenStore
import com.example.azimuth_mobile.domain.model.AppLanguage
import com.example.azimuth_mobile.domain.model.AppSettings
import com.example.azimuth_mobile.domain.model.AppTheme
import com.example.azimuth_mobile.domain.repository.AppSettingsRepository
import com.example.azimuth_mobile.domain.usecase.GetCurrentUserEmailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Состояние экрана профиля: email, настройки, процесс выхода и ошибки. */
data class ProfileUiState(
    val email: String? = null,
    val isLoading: Boolean = true,
    val isLoggingOut: Boolean = false,
    val hasLoggedOut: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val error: Int? = null
)

/** ViewModel профиля: загружает email пользователя, хранит настройки и выполняет выход. */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val tokenStore: AuthTokenStore,
    private val getCurrentUserEmail: GetCurrentUserEmailUseCase,
    private val appSettingsRepository: AppSettingsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())

    /** Поток состояния профиля для подписки из UI. */
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            appSettingsRepository.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            try {
                val email = tokenStore.getEmail()?.takeIf(String::isNotBlank)
                    ?: getCurrentUserEmail()
                _uiState.update { it.copy(email = email, isLoading = false) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    /** Сохраняет выбранный язык интерфейса. */
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { appSettingsRepository.setLanguage(language) }
    }

    /** Сохраняет выбранную тему оформления. */
    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { appSettingsRepository.setTheme(theme) }
    }

    /** Очищает сессию и сообщает о завершении выхода через состояние. */
    fun logout() {
        if (_uiState.value.isLoggingOut) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingOut = true, error = null) }
            try {
                tokenStore.clear()
                _uiState.update { it.copy(isLoggingOut = false, hasLoggedOut = true) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoggingOut = false,
                        error = R.string.sign_out_failed
                    )
                }
            }
        }
    }
}
