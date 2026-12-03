package com.example.azimuth_mobile.presentation.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.domain.model.CountryListItem
import com.example.azimuth_mobile.domain.model.Preference
import com.example.azimuth_mobile.domain.model.TemperaturePreference
import com.example.azimuth_mobile.domain.usecase.GetCountriesUseCase
import com.example.azimuth_mobile.domain.usecase.GetFavoritesUseCase
import com.example.azimuth_mobile.domain.usecase.GetRecommendationsUseCase
import com.example.azimuth_mobile.domain.usecase.ToggleFavoriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import retrofit2.HttpException

enum class CatalogError {
    NoInternet,
    General
}

data class RecommendedCountry(
    val item: CountryListItem,
    val rank: Int,
    val score: Double
)

data class CatalogUiState(
    val countries: List<CountryListItem> = emptyList(),
    val countryTotal: Int = 0,
    val query: String = "",
    val selectedRegion: String = "All",
    val favoriteIds: List<Int> = emptyList(),
    val pendingFavoriteIds: Set<Int> = emptySet(),
    val favoriteActionError: Int? = null,
    val compareIds: List<Int> = emptyList(),
    val isLoading: Boolean = true,
    val error: CatalogError? = null,
    val recommendationCountries: List<RecommendedCountry> = emptyList(),
    val isRecommendationsLoading: Boolean = false,
    val recommendationsError: String? = null
) {
    val visibleCountries: List<CountryListItem>
        get() = countries.filter { item ->
            val regionMatches = when (selectedRegion) {
                "All" -> true
                "America" -> item.country.region.contains("America", ignoreCase = true)
                else -> item.country.region.equals(selectedRegion, ignoreCase = true)
            }
            val searchMatches = query.isBlank() || listOfNotNull(
                item.country.name,
                item.country.capital,
                item.country.region,
                item.country.code
            ).any { value -> value.contains(query.trim(), ignoreCase = true) }

            regionMatches && searchMatches
        }
}

@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val getCountries: GetCountriesUseCase,
    private val getRecommendations: GetRecommendationsUseCase,
    private val getFavorites: GetFavoritesUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(CatalogUiState())
    val uiState = _uiState.asStateFlow()
    private var lastRecommendationInput: Pair<List<Preference>, TemperaturePreference?>? = null
    private val favoriteActionsMutex = Mutex()
    private val pendingFavoriteGenerations = mutableMapOf<Int, Long>()
    private val favoriteActionJobs = mutableSetOf<Job>()
    private var countriesLoadJob: Job? = null
    private var favoritesLoadJob: Job? = null
    private var favoriteSessionGeneration = 0L

    init {
        loadCountries()
    }

    fun loadCountries() {
        countriesLoadJob?.cancel()
        countriesLoadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val result = getCountries(page = 1, limit = 100)
                _uiState.update {
                    it.copy(
                        countries = result.items,
                        countryTotal = result.total,
                        isLoading = false,
                        error = null
                    )
                }
                loadFavorites()
            } catch (error: CancellationException) {
                throw error
            } catch (_: IOException) {
                _uiState.update { it.copy(isLoading = false, error = CatalogError.NoInternet) }
                loadFavorites()
            } catch (error: HttpException) {
                _uiState.update { it.copy(isLoading = false, error = CatalogError.General) }
                if (error.code() != 401 && error.code() != 403) loadFavorites()
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, error = CatalogError.General) }
                loadFavorites()
            }
        }
    }

    private fun loadFavorites() {
        favoritesLoadJob?.cancel()
        val generation = favoriteSessionGeneration
        favoritesLoadJob = viewModelScope.launch {
            try {
                val favoriteIds = favoriteActionsMutex.withLock {
                    getFavorites().items.map { it.id }.distinct()
                }
                if (generation != favoriteSessionGeneration) return@launch
                _uiState.update {
                    it.copy(
                        favoriteIds = favoriteIds,
                        favoriteActionError = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: HttpException) {
                if (generation == favoriteSessionGeneration &&
                    error.code() != 401 && error.code() != 403
                ) {
                    _uiState.update {
                        it.copy(favoriteActionError = R.string.favorite_action_error)
                    }
                }
            } catch (_: Exception) {
                if (generation == favoriteSessionGeneration) {
                    _uiState.update {
                        it.copy(favoriteActionError = R.string.favorite_action_error)
                    }
                }
            }
        }
    }

    fun clearFavorites() {
        favoriteSessionGeneration += 1
        countriesLoadJob?.cancel()
        favoritesLoadJob?.cancel()
        favoriteActionJobs.toList().forEach(Job::cancel)
        favoriteActionJobs.clear()
        pendingFavoriteGenerations.clear()
        _uiState.update {
            it.copy(
                favoriteIds = emptyList(),
                pendingFavoriteIds = emptySet(),
                favoriteActionError = null
            )
        }
    }

    fun clearFavoriteActionError() {
        _uiState.update { it.copy(favoriteActionError = null) }
    }

    fun onQueryChanged(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun onRegionSelected(region: String) {
        _uiState.update { it.copy(selectedRegion = region) }
    }

    fun toggleFavorite(countryId: Int) {
        val generation = favoriteSessionGeneration
        if (pendingFavoriteGenerations[countryId] == generation) return
        pendingFavoriteGenerations[countryId] = generation
        _uiState.update {
            it.copy(
                pendingFavoriteIds = it.pendingFavoriteIds + countryId,
                favoriteActionError = null
            )
        }
        val actionJob = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                favoriteActionsMutex.withLock {
                    if (generation != favoriteSessionGeneration) return@withLock
                    val shouldAdd = countryId !in _uiState.value.favoriteIds
                    if (shouldAdd) {
                        toggleFavoriteUseCase.add(countryId)
                    } else {
                        toggleFavoriteUseCase.remove(countryId)
                    }
                    _uiState.update { state ->
                        val favorites = if (shouldAdd) {
                            (state.favoriteIds + countryId).distinct()
                        } else {
                            state.favoriteIds - countryId
                        }
                        if (generation == favoriteSessionGeneration) {
                            state.copy(favoriteIds = favorites, favoriteActionError = null)
                        } else {
                            state
                        }
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (generation == favoriteSessionGeneration) {
                    _uiState.update {
                        it.copy(favoriteActionError = R.string.favorite_action_error)
                    }
                }
            } finally {
                if (pendingFavoriteGenerations[countryId] == generation) {
                    pendingFavoriteGenerations.remove(countryId)
                    if (generation == favoriteSessionGeneration) {
                        _uiState.update {
                            it.copy(pendingFavoriteIds = it.pendingFavoriteIds - countryId)
                        }
                    }
                }
            }
        }
        favoriteActionJobs += actionJob
        actionJob.invokeOnCompletion { favoriteActionJobs.remove(actionJob) }
        actionJob.start()
    }

    fun addToCompare(countryId: Int) {
        _uiState.update { state ->
            if (countryId in state.compareIds) state
            else state.copy(compareIds = state.compareIds + countryId)
        }
    }

    fun removeFromCompare(countryId: Int) {
        _uiState.update { state ->
            state.copy(compareIds = state.compareIds - countryId)
        }
    }

    fun loadRecommendations(
        preferences: List<Preference>,
        temperaturePreference: TemperaturePreference?
    ) {
        lastRecommendationInput = preferences to temperaturePreference
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRecommendationsLoading = true,
                    recommendationsError = null,
                    recommendationCountries = emptyList()
                )
            }
            try {
                val response = getRecommendations(
                    preferences = preferences,
                    temperaturePreference = temperaturePreference,
                    topN = 10
                )
                val currentState = _uiState.value
                val countriesById = currentState.countries
                    .associateBy { it.country.id }
                    .toMutableMap()
                val hasUnloadedCountries = response.recommendations.any {
                    it.countryId !in countriesById
                }
                if (hasUnloadedCountries) {
                    var page = 2
                    while (
                        countriesById.size < currentState.countryTotal &&
                        response.recommendations.any { it.countryId !in countriesById }
                    ) {
                        val nextPage = getCountries(page = page, limit = 100)
                        countriesById.putAll(nextPage.items.associateBy { it.country.id })
                        if (nextPage.items.isEmpty()) break
                        page++
                    }
                }
                val orderedCountries = response.recommendations.mapIndexedNotNull { index, recommendation ->
                    countriesById[recommendation.countryId]?.let { item ->
                        RecommendedCountry(
                            item = item,
                            rank = index + 1,
                            score = recommendation.score
                        )
                    }
                }
                _uiState.update {
                    it.copy(
                        recommendationCountries = orderedCountries,
                        isRecommendationsLoading = false,
                        recommendationsError = if (
                            response.recommendations.isNotEmpty() && orderedCountries.isEmpty()
                        ) {
                            "The recommended countries are not in the loaded catalog."
                        } else {
                            null
                        }
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(
                        isRecommendationsLoading = false,
                        recommendationsError = "No internet connection. Please try again."
                    )
                }
            } catch (exception: HttpException) {
                _uiState.update {
                    it.copy(
                        isRecommendationsLoading = false,
                        recommendationsError = exception.toApiMessage()
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isRecommendationsLoading = false,
                        recommendationsError = "Couldn't load recommendations. Please try again."
                    )
                }
            }
        }
    }

    fun retryRecommendations() {
        val input = lastRecommendationInput ?: return
        loadRecommendations(input.first, input.second)
    }
}

private fun HttpException.toApiMessage(): String {
    val detail = runCatching {
        JSONObject(response()?.errorBody()?.string().orEmpty()).optString("detail")
    }.getOrNull()?.takeIf { it.isNotBlank() && it != "null" }
    return detail ?: "The server couldn't calculate recommendations (HTTP ${code()}). Please try again."
}
