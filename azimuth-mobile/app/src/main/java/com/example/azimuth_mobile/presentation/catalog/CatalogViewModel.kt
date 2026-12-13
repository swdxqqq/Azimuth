package com.example.azimuth_mobile.presentation.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.domain.model.CountryListItem
import com.example.azimuth_mobile.domain.model.FavoriteFolder
import com.example.azimuth_mobile.domain.model.Preference
import com.example.azimuth_mobile.domain.model.RecommendationExplanation
import com.example.azimuth_mobile.domain.model.TemperaturePreference
import com.example.azimuth_mobile.domain.usecase.ChangeFavoriteFolderCountryUseCase
import com.example.azimuth_mobile.domain.usecase.CreateFavoriteFolderUseCase
import com.example.azimuth_mobile.domain.usecase.DeleteFavoriteFolderUseCase
import com.example.azimuth_mobile.domain.usecase.GetCountriesUseCase
import com.example.azimuth_mobile.domain.usecase.GetFavoriteFoldersUseCase
import com.example.azimuth_mobile.domain.usecase.GetFavoritesUseCase
import com.example.azimuth_mobile.domain.usecase.GetRecommendationsUseCase
import com.example.azimuth_mobile.domain.usecase.ToggleFavoriteUseCase
import com.example.azimuth_mobile.domain.usecase.UpdateFavoriteFolderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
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
import java.io.IOException
import javax.inject.Inject

/** Ошибки загрузки каталога стран. */
enum class CatalogError {
    NoInternet,
    General
}

/** Страна в списке рекомендаций с позицией, score и пояснением от backend. */
data class RecommendedCountry(
    val item: CountryListItem,
    val rank: Int,
    val score: Double,
    val explanation: RecommendationExplanation?
)

/** Состояние каталога: страны, фильтры, избранное, папки, сравнение и рекомендации. */
data class CatalogUiState(
    val countries: List<CountryListItem> = emptyList(),
    val countryTotal: Int = 0,
    val query: String = "",
    val selectedRegion: String = "All",
    val favoriteIds: List<Int> = emptyList(),
    val favoriteFolders: List<FavoriteFolder> = emptyList(),
    val selectedFavoriteFolderId: Int = 0,
    val folderActionError: String? = null,
    val pendingFavoriteIds: Set<Int> = emptySet(),
    val favoriteActionError: Int? = null,
    val compareIds: List<Int> = emptyList(),
    val isLoading: Boolean = true,
    val error: CatalogError? = null,
    val recommendationCountries: List<RecommendedCountry> = emptyList(),
    val isRecommendationsLoading: Boolean = false,
    val recommendationsError: String? = null
) {
    /** Страны, отфильтрованные по выбранному региону и поисковому запросу. */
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

/** ViewModel каталога: загружает страны и управляет избранным, папками, сравнением и рекомендациями. */
@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val getCountries: GetCountriesUseCase,
    private val getRecommendations: GetRecommendationsUseCase,
    private val getFavorites: GetFavoritesUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val getFavoriteFolders: GetFavoriteFoldersUseCase,
    private val createFavoriteFolder: CreateFavoriteFolderUseCase,
    private val changeFavoriteFolderCountry: ChangeFavoriteFolderCountryUseCase,
    private val updateFavoriteFolder: UpdateFavoriteFolderUseCase,
    private val deleteFavoriteFolder: DeleteFavoriteFolderUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(CatalogUiState())

    /** Поток состояния каталога для подписки из UI. */
    val uiState = _uiState.asStateFlow()
    private var lastRecommendationInput: Pair<List<Preference>, TemperaturePreference?>? = null
    private val favoriteActionsMutex = Mutex()
    private val pendingFavoriteGenerations = mutableMapOf<Int, Long>()
    private val favoriteActionJobs = mutableSetOf<Job>()
    private var countriesLoadJob: Job? = null
    private var favoritesLoadJob: Job? = null
    private var favoriteSessionGeneration = 0L
    private var foldersLoadJob: Job? = null

    init {
        loadCountries()
    }

    /** Загружает первую страницу стран и следом избранное. */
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
        loadFavoriteFolders()
    }

    private fun loadFavoriteFolders() {
        foldersLoadJob?.cancel()
        val generation = favoriteSessionGeneration
        foldersLoadJob = viewModelScope.launch {
            try {
                val folders = getFavoriteFolders()
                if (generation == favoriteSessionGeneration) {
                    _uiState.update { state ->
                        val selected = state.selectedFavoriteFolderId
                        state.copy(
                            favoriteFolders = folders,
                            selectedFavoriteFolderId = if (folders.any { it.id == selected }) selected else 0,
                            folderActionError = null
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (generation == favoriteSessionGeneration) {
                    _uiState.update { it.copy(folderActionError = "Could not load folders.") }
                }
            }
        }
    }

    /** Выбирает папку избранного для просмотра. */
    fun selectFavoriteFolder(folderId: Int) {
        _uiState.update { state ->
            if (state.favoriteFolders.any { it.id == folderId }) {
                state.copy(selectedFavoriteFolderId = folderId)
            } else {
                state
            }
        }
    }

    /** Создаёт папку избранного с проверкой длины имени. */
    fun createFolder(name: String) {
        val cleanName = name.trim()
        if (cleanName.length !in 1..20) {
            _uiState.update { it.copy(folderActionError = "Folder names must be 1–20 characters.") }
            return
        }
        val generation = favoriteSessionGeneration
        viewModelScope.launch {
            try {
                val folder = createFavoriteFolder(cleanName)
                if (generation == favoriteSessionGeneration) {
                    _uiState.update {
                        it.copy(
                            favoriteFolders = it.favoriteFolders + folder,
                            selectedFavoriteFolderId = folder.id,
                            folderActionError = null
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (generation == favoriteSessionGeneration) {
                    _uiState.update {
                        it.copy(folderActionError = error.message ?: "Could not create folder.")
                    }
                }
            }
        }
    }

    /** Переименовывает папку избранного с проверкой длины имени. */
    fun renameFolder(folderId: Int, name: String) {
        val cleanName = name.trim()
        if (folderId == 0 || cleanName.length !in 1..20) {
            _uiState.update { it.copy(folderActionError = "Folder names must be 1–20 characters.") }
            return
        }
        val generation = favoriteSessionGeneration
        viewModelScope.launch {
            try {
                val folder = updateFavoriteFolder(folderId, cleanName)
                if (generation == favoriteSessionGeneration) {
                    _uiState.update { state ->
                        state.copy(
                            favoriteFolders = state.favoriteFolders.map {
                                if (it.id == folderId) folder else it
                            },
                            folderActionError = null
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (generation == favoriteSessionGeneration) {
                    _uiState.update {
                        it.copy(folderActionError = error.message ?: "Could not rename folder.")
                    }
                }
            }
        }
    }

    /** Удаляет папку избранного и сбрасывает выбор, если удалена текущая. */
    fun deleteFolder(folderId: Int) {
        if (folderId == 0) return
        val generation = favoriteSessionGeneration
        viewModelScope.launch {
            try {
                deleteFavoriteFolder(folderId)
                if (generation == favoriteSessionGeneration) {
                    _uiState.update { state ->
                        state.copy(
                            favoriteFolders = state.favoriteFolders.filterNot { it.id == folderId },
                            selectedFavoriteFolderId = if (state.selectedFavoriteFolderId == folderId) {
                                0
                            } else {
                                state.selectedFavoriteFolderId
                            },
                            folderActionError = null
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (generation == favoriteSessionGeneration) {
                    _uiState.update {
                        it.copy(folderActionError = error.message ?: "Could not delete folder.")
                    }
                }
            }
        }
    }

    /** Добавляет страну в указанную папку избранного. */
    fun addCountryToFolder(folderId: Int, countryId: Int) {
        updateFolderCountry(folderId, countryId, add = true)
    }

    /** Удаляет страну из указанной папки избранного. */
    fun removeCountryFromFolder(folderId: Int, countryId: Int) {
        updateFolderCountry(folderId, countryId, add = false)
    }

    private fun updateFolderCountry(folderId: Int, countryId: Int, add: Boolean) {
        val generation = favoriteSessionGeneration
        viewModelScope.launch {
            try {
                if (add) {
                    changeFavoriteFolderCountry.add(folderId, countryId)
                } else {
                    changeFavoriteFolderCountry.remove(folderId, countryId)
                }
                if (generation == favoriteSessionGeneration) {
                    if (folderId == 0) {
                        _uiState.update { state ->
                            val ids = if (add) {
                                (state.favoriteIds + countryId).distinct()
                            } else {
                                state.favoriteIds - countryId
                            }
                            state.copy(favoriteIds = ids, folderActionError = null)
                        }
                    }
                    loadFavoriteFolders()
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (generation == favoriteSessionGeneration) {
                    _uiState.update { it.copy(folderActionError = "Could not update folder.") }
                }
            }
        }
    }

    /** Сбрасывает ошибку операций с папками. */
    fun clearFolderActionError() {
        _uiState.update { it.copy(folderActionError = null) }
    }

    /** Очищает избранное и папки при выходе из аккаунта, отменяя активные операции. */
    fun clearFavorites() {
        favoriteSessionGeneration += 1
        countriesLoadJob?.cancel()
        favoritesLoadJob?.cancel()
        foldersLoadJob?.cancel()
        favoriteActionJobs.toList().forEach(Job::cancel)
        favoriteActionJobs.clear()
        pendingFavoriteGenerations.clear()
        _uiState.update {
            it.copy(
                favoriteIds = emptyList(),
                favoriteFolders = emptyList(),
                selectedFavoriteFolderId = 0,
                folderActionError = null,
                pendingFavoriteIds = emptySet(),
                favoriteActionError = null
            )
        }
    }

    /** Сбрасывает ошибку операций с избранным. */
    fun clearFavoriteActionError() {
        _uiState.update { it.copy(favoriteActionError = null) }
    }

    /** Обновляет поисковый запрос каталога. */
    fun onQueryChanged(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    /** Обновляет выбранный регион каталога. */
    fun onRegionSelected(region: String) {
        _uiState.update { it.copy(selectedRegion = region) }
    }

    /** Добавляет страну в избранное или убирает её оттуда, защищаясь от повторных нажатий. */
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
                if (generation == favoriteSessionGeneration) {
                    loadFavoriteFolders()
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

    /** Добавляет страну в список сравнения. */
    fun addToCompare(countryId: Int) {
        _uiState.update { state ->
            if (countryId in state.compareIds) {
                state
            } else {
                state.copy(compareIds = state.compareIds + countryId)
            }
        }
    }

    /** Убирает страну из списка сравнения. */
    fun removeFromCompare(countryId: Int) {
        _uiState.update { state ->
            state.copy(compareIds = state.compareIds - countryId)
        }
    }

    /** Запрашивает рекомендации backend по приоритетам и температуре, подгружая недостающие страны. */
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
                            score = recommendation.score,
                            explanation = recommendation.explanation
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

    /** Повторяет последний запрос рекомендаций с теми же приоритетами. */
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
