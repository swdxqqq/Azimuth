package com.example.azimuth_mobile.presentation.similarity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.azimuth_mobile.domain.model.CountrySimilarityResult
import com.example.azimuth_mobile.domain.usecase.FindSimilarCountriesUseCase
import com.example.azimuth_mobile.domain.usecase.GetCurrentCountryCodeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

enum class SimilarityError {
    LOCATION_PERMISSION,
    LOCATION_UNAVAILABLE,
    COUNTRY_UNAVAILABLE,
    NETWORK,
    GENERAL
}

data class SimilarityUiState(
    val isLoading: Boolean = false,
    val result: CountrySimilarityResult? = null,
    val error: SimilarityError? = null
)

@HiltViewModel
class SimilarityViewModel @Inject constructor(
    private val findSimilarCountries: FindSimilarCountriesUseCase,
    private val getCurrentCountryCode: GetCurrentCountryCodeUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(SimilarityUiState())
    val uiState = _uiState.asStateFlow()
    private var loadJob: Job? = null

    fun loadCountry(countryCode: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = SimilarityUiState(isLoading = true)
            loadResult(countryCode)
        }
    }

    fun loadCurrentCountry() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = SimilarityUiState(isLoading = true)
            val countryCode = try {
                getCurrentCountryCode()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: SecurityException) {
                _uiState.value = SimilarityUiState(error = SimilarityError.LOCATION_PERMISSION)
                return@launch
            } catch (_: IOException) {
                _uiState.value = SimilarityUiState(error = SimilarityError.LOCATION_UNAVAILABLE)
                return@launch
            } catch (_: Exception) {
                _uiState.value = SimilarityUiState(error = SimilarityError.LOCATION_UNAVAILABLE)
                return@launch
            }
            loadResult(countryCode)
        }
    }

    fun onLocationPermissionDenied() {
        _uiState.update {
            it.copy(isLoading = false, result = null, error = SimilarityError.LOCATION_PERMISSION)
        }
    }

    private suspend fun loadResult(countryCode: String) {
        try {
            _uiState.value = SimilarityUiState(result = findSimilarCountries(countryCode))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: HttpException) {
            _uiState.value = SimilarityUiState(
                error = if (error.code() == 404 || error.code() == 422) {
                    SimilarityError.COUNTRY_UNAVAILABLE
                } else {
                    SimilarityError.NETWORK
                }
            )
        } catch (_: IOException) {
            _uiState.value = SimilarityUiState(error = SimilarityError.NETWORK)
        } catch (_: Exception) {
            _uiState.value = SimilarityUiState(error = SimilarityError.GENERAL)
        }
    }
}
