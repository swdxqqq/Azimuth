package com.example.azimuth_mobile.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.domain.usecase.LoginUseCase
import com.example.azimuth_mobile.domain.usecase.RegisterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/** Состояние формы входа и регистрации. */
data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val isRegister: Boolean = false,
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val error: Int? = null
)

/** ViewModel авторизации: валидирует форму и выполняет вход или регистрацию. */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val login: LoginUseCase,
    private val register: RegisterUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())

    /** Поток состояния формы для подписки из UI. */
    val uiState = _uiState.asStateFlow()
    private var isSubmitting = false

    /** Обновляет email в форме и сбрасывает ошибку. */
    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(email = email, error = null) }
    }

    /** Обновляет пароль в форме и сбрасывает ошибку. */
    fun onPasswordChanged(password: String) {
        _uiState.update { it.copy(password = password, error = null) }
    }

    /** Переключает режим между входом и регистрацией. */
    fun toggleMode() {
        _uiState.update { it.copy(isRegister = !it.isRegister, error = null) }
    }

    /** Проверяет форму и отправляет запрос входа или регистрации. */
    fun submit() {
        val form = _uiState.value
        if (form.isLoading || isSubmitting) return

        val email = form.email.trim()
        if (!EMAIL_REGEX.matches(email)) {
            _uiState.update { it.copy(error = R.string.auth_invalid_email) }
            return
        }
        if (form.password.isBlank()) {
            _uiState.update { it.copy(error = R.string.auth_password_required) }
            return
        }
        if (form.isRegister && form.password.length < 8) {
            _uiState.update { it.copy(error = R.string.auth_password_too_short) }
            return
        }

        isSubmitting = true
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                if (form.isRegister) {
                    register(email, form.password)
                } else {
                    login(email, form.password)
                }
                _uiState.update { it.copy(isLoading = false, isAuthenticated = true) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(isLoading = false, error = R.string.auth_no_internet)
                }
            } catch (exception: HttpException) {
                val message = when (exception.code()) {
                    401 -> R.string.auth_invalid_credentials
                    409 -> R.string.auth_account_exists
                    422 -> R.string.auth_invalid_form
                    else -> R.string.auth_request_failed
                }
                _uiState.update { it.copy(isLoading = false, error = message) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = R.string.auth_request_failed)
                }
            } finally {
                isSubmitting = false
            }
        }
    }

    /** Вспомогательные константы для валидации формы авторизации. */
    private companion object {
        val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
