package com.example.azimuth_mobile.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.azimuth_mobile.data.local.datastore.AuthTokenStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Состояние проверки сохранённой сессии: идёт проверка и результат авторизации. */
data class SessionUiState(
    val isChecking: Boolean = true,
    val isAuthenticated: Boolean = false
)

/** ViewModel, проверяющий валидность сохранённого JWT при старте приложения. */
@HiltViewModel
class SessionViewModel @Inject constructor(
    private val tokenStore: AuthTokenStore
) : ViewModel() {
    private val _uiState = MutableStateFlow(SessionUiState())

    /** Поток состояния проверки сессии для подписки из UI. */
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val isAuthenticated = tokenStore.hasValidSession()
                _uiState.value = SessionUiState(
                    isChecking = false,
                    isAuthenticated = isAuthenticated
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.value = SessionUiState(isChecking = false)
            }
        }
    }
}
