package com.example.azimuth_mobile.presentation.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.azimuth_mobile.domain.usecase.LoginUseCase
import com.example.azimuth_mobile.domain.usecase.RegisterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val isRegister: Boolean = false,
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val login: LoginUseCase,
    private val register: RegisterUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState = _uiState.asStateFlow()

    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(email = email, error = null) }
    }

    fun onPasswordChanged(password: String) {
        _uiState.update { it.copy(password = password, error = null) }
    }

    fun toggleMode() {
        _uiState.update { it.copy(isRegister = !it.isRegister, error = null) }
    }

    fun submit() {
        val form = _uiState.value
        if (form.isLoading) return

        val email = form.email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.update { it.copy(error = "Enter a valid email address.") }
            return
        }
        if (form.password.isBlank()) {
            _uiState.update { it.copy(error = "Enter your password.") }
            return
        }
        if (form.isRegister && form.password.length < 8) {
            _uiState.update { it.copy(error = "Password must be at least 8 characters.") }
            return
        }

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
                    it.copy(isLoading = false, error = "No internet connection. Please try again.")
                }
            } catch (exception: HttpException) {
                val message = when (exception.code()) {
                    401 -> "Email or password is incorrect."
                    409 -> "An account with this email already exists."
                    422 -> "Check your email and password, then try again."
                    else -> "Couldn't complete your request. Please try again."
                }
                _uiState.update { it.copy(isLoading = false, error = message) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = "Couldn't complete your request. Please try again.")
                }
            }
        }
    }
}
