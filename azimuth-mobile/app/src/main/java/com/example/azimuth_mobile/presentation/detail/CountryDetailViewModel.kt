package com.example.azimuth_mobile.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.azimuth_mobile.domain.model.CountryCurrencyRate
import com.example.azimuth_mobile.domain.model.CountryDetails
import com.example.azimuth_mobile.domain.model.EconomicHistoryPoint
import com.example.azimuth_mobile.domain.model.NewsArticle
import com.example.azimuth_mobile.domain.usecase.GetCountryDetailsUseCase
import com.example.azimuth_mobile.domain.usecase.GetCurrencyRateUseCase
import com.example.azimuth_mobile.domain.usecase.GetCountryEconomyUseCase
import com.example.azimuth_mobile.domain.usecase.GetNewsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CountryDetailError {
    NoInternet,
    General
}

enum class NewsLoadError {
    NoInternet,
    General
}

data class CountryDetailUiState(
    val countryId: Int? = null,
    val details: CountryDetails? = null,
    val currencyRate: CountryCurrencyRate? = null,
    val economicHistory: List<EconomicHistoryPoint> = emptyList(),
    val news: List<NewsArticle> = emptyList(),
    val isLoading: Boolean = true,
    val isCurrencyLoading: Boolean = false,
    val isEconomyLoading: Boolean = false,
    val error: CountryDetailError? = null,
    val newsRequested: Boolean = false,
    val isNewsLoading: Boolean = false,
    val newsError: NewsLoadError? = null
)

@HiltViewModel
class CountryDetailViewModel @Inject constructor(
    private val getCountryDetails: GetCountryDetailsUseCase,
    private val getCurrencyRate: GetCurrencyRateUseCase,
    private val getCountryEconomy: GetCountryEconomyUseCase,
    private val getNews: GetNewsUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(CountryDetailUiState())
    val uiState = _uiState.asStateFlow()
    private var loadJob: Job? = null
    private var newsJob: Job? = null

    fun loadCountry(countryId: Int) {
        loadJob?.cancel()
        newsJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = CountryDetailUiState(countryId = countryId)
            try {
                val details = getCountryDetails(countryId)
                _uiState.update {
                    it.copy(
                        details = details,
                        isLoading = false,
                        isCurrencyLoading = true,
                        isEconomyLoading = true
                    )
                }

                val (rate, economy) = coroutineScope {
                    val rateRequest = async {
                        optionalRequest { getCurrencyRate(details.country) }
                    }
                    val economyRequest = async {
                        optionalRequest { getCountryEconomy(details.country.name) }
                    }
                    rateRequest.await() to economyRequest.await()
                }
                _uiState.update {
                    it.copy(
                        details = details.copy(
                            economicIndicators = details.economicIndicators.orEmpty() +
                                economy?.latestIndicators().orEmpty()
                        ),
                        currencyRate = rate,
                        economicHistory = economy?.chartPoints().orEmpty(),
                        isCurrencyLoading = false,
                        isEconomyLoading = false
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isCurrencyLoading = false,
                        isEconomyLoading = false,
                        error = CountryDetailError.NoInternet
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isCurrencyLoading = false,
                        isEconomyLoading = false,
                        error = CountryDetailError.General
                    )
                }
            }
        }
    }

    fun loadNews() {
        val currentState = _uiState.value
        val country = currentState.details?.country ?: return
        if (currentState.isNewsLoading) return
        if (currentState.newsRequested && currentState.newsError == null) return

        _uiState.update {
            it.copy(newsRequested = true, isNewsLoading = true, newsError = null)
        }
        newsJob = viewModelScope.launch {
            try {
                val articles = getNews(country, limit = 10)
                _uiState.update {
                    it.copy(news = articles, isNewsLoading = false, newsError = null)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(isNewsLoading = false, newsError = NewsLoadError.NoInternet)
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isNewsLoading = false, newsError = NewsLoadError.General)
                }
            }
        }
    }

    private suspend fun <T> optionalRequest(request: suspend () -> T): T? = try {
        request()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }
}
