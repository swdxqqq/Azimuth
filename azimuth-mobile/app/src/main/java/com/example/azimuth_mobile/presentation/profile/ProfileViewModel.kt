package com.example.azimuth_mobile.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.azimuth_mobile.data.local.datastore.AuthTokenStore
import com.example.azimuth_mobile.domain.usecase.GetCurrentUserEmailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val email: String? = null,
    val isLoading: Boolean = true,
    val isLoggingOut: Boolean = false,
    val hasLoggedOut: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val tokenStore: AuthTokenStore,
    private val getCurrentUserEmail: GetCurrentUserEmailUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    init {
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
                        error = "Couldn't sign out. Please try again."
                    )
                }
            }
        }
    }
}
