package com.example.azimuth_mobile

import com.example.azimuth_mobile.domain.model.AppLanguage
import com.example.azimuth_mobile.domain.model.AppSettings
import com.example.azimuth_mobile.domain.model.AppTheme
import com.example.azimuth_mobile.domain.model.AuthToken
import com.example.azimuth_mobile.domain.model.Country
import com.example.azimuth_mobile.domain.model.CountryCurrencyRate
import com.example.azimuth_mobile.domain.model.CountryDetails
import com.example.azimuth_mobile.domain.model.CountryEconomy
import com.example.azimuth_mobile.domain.model.CountryListItem
import com.example.azimuth_mobile.domain.model.CountrySimilarityResult
import com.example.azimuth_mobile.domain.model.FavoriteCountry
import com.example.azimuth_mobile.domain.model.FavoriteFolder
import com.example.azimuth_mobile.domain.model.NewsArticle
import com.example.azimuth_mobile.domain.model.PagedResult
import com.example.azimuth_mobile.domain.model.Preference
import com.example.azimuth_mobile.domain.model.PreferencesUpdateRequest
import com.example.azimuth_mobile.domain.model.RecommendationResult
import com.example.azimuth_mobile.domain.model.SimilarityCountryIdentity
import com.example.azimuth_mobile.domain.model.TemperaturePreference
import com.example.azimuth_mobile.domain.model.UserPreferences
import com.example.azimuth_mobile.domain.repository.AppSettingsRepository
import com.example.azimuth_mobile.domain.repository.AuthRepository
import com.example.azimuth_mobile.domain.repository.CountryRepository
import com.example.azimuth_mobile.domain.repository.CurrentCountryRepository
import com.example.azimuth_mobile.domain.repository.DataRepository
import com.example.azimuth_mobile.domain.repository.RecommendationRepository
import com.example.azimuth_mobile.domain.repository.SimilarityRepository
import com.example.azimuth_mobile.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeCountryRepository : CountryRepository {
    val calls = mutableListOf<Triple<Int, Int, String?>>()
    var countriesResult: PagedResult<CountryListItem> =
        PagedResult(items = emptyList(), total = 0, page = 1)
    var countriesError: Exception? = null
    var detailResult: CountryDetails? = null
    var detailError: Exception? = null
    val detailCalls = mutableListOf<Int>()

    override suspend fun getCountries(
        page: Int,
        limit: Int,
        region: String?
    ): PagedResult<CountryListItem> {
        calls += Triple(page, limit, region)
        countriesError?.let { throw it }
        return countriesResult.copy(page = page)
    }

    override suspend fun getCountryDetail(id: Int): CountryDetails {
        detailCalls += id
        detailError?.let { throw it }
        return detailResult ?: throw NoSuchElementException("No country with id $id")
    }
}

class FakeUserRepository : UserRepository {
    var favoritesError: Exception? = null
    var getFavoritesCalled = false
    var getFavoriteFoldersCalled = false
    var getPreferencesCalled = false
    val favoriteIds = mutableSetOf<Int>()
    val addedFavoriteIds = mutableListOf<Int>()
    val removedFavoriteIds = mutableListOf<Int>()

    var foldersError: Exception? = null
    val folders = mutableListOf<FavoriteFolder>()
    val createdFolderNames = mutableListOf<String>()
    var createFolderError: Exception? = null
    val updatedFolders = mutableListOf<Pair<Int, String>>()
    val deletedFolderIds = mutableListOf<Int>()
    val folderCountryAdds = mutableListOf<Pair<Int, Int>>()
    val folderCountryRemoves = mutableListOf<Pair<Int, Int>>()

    var preferences: UserPreferences =
        UserPreferences(preferences = emptyList(), temperaturePreference = null, updatedAt = null)
    val updatePreferencesCalls = mutableListOf<PreferencesUpdateRequest>()

    override suspend fun getFavorites(): PagedResult<FavoriteCountry> {
        getFavoritesCalled = true
        favoritesError?.let { throw it }
        val items = favoriteIds.sorted().map { id ->
            FavoriteCountry(
                id = id,
                name = "Country $id",
                code = "C$id",
                capital = "Capital $id",
                flagUrl = "",
                addedAt = "0"
            )
        }
        return PagedResult(items = items, total = items.size, page = 1)
    }

    override suspend fun addFavorite(countryId: Int) {
        addedFavoriteIds += countryId
        favoriteIds += countryId
    }

    override suspend fun removeFavorite(countryId: Int) {
        removedFavoriteIds += countryId
        favoriteIds -= countryId
    }

    override suspend fun getFavoriteFolders(): List<FavoriteFolder> {
        getFavoriteFoldersCalled = true
        foldersError?.let { throw it }
        return folders.toList()
    }

    override suspend fun createFavoriteFolder(name: String): FavoriteFolder {
        createFolderError?.let { throw it }
        createdFolderNames += name
        val folder = FavoriteFolder(
            id = folders.size + 1,
            name = name,
            countries = emptyList(),
            createdAt = "0"
        )
        folders += folder
        return folder
    }

    override suspend fun updateFavoriteFolder(folderId: Int, name: String): FavoriteFolder {
        val index = folders.indexOfFirst { it.id == folderId }
        if (index == -1) throw IllegalStateException("Folder $folderId not found")
        updatedFolders += folderId to name
        val updated = folders[index].copy(name = name)
        folders[index] = updated
        return updated
    }

    override suspend fun deleteFavoriteFolder(folderId: Int) {
        deletedFolderIds += folderId
        folders.removeAll { it.id == folderId }
    }

    override suspend fun addCountryToFolder(folderId: Int, countryId: Int) {
        folderCountryAdds += folderId to countryId
    }

    override suspend fun removeCountryFromFolder(folderId: Int, countryId: Int) {
        folderCountryRemoves += folderId to countryId
    }

    override suspend fun getPreferences(): UserPreferences {
        getPreferencesCalled = true
        return preferences
    }

    override suspend fun updatePreferences(request: PreferencesUpdateRequest): UserPreferences {
        updatePreferencesCalls += request
        return UserPreferences(
            preferences = request.preferences,
            temperaturePreference = request.temperaturePreference,
            updatedAt = "now"
        )
    }
}

class FakeDataRepository : DataRepository {
    var currencyResult: CountryCurrencyRate? = null
    var currencyError: Exception? = null
    val currencyCalls = mutableListOf<String>()

    var economyResult: CountryEconomy? = null
    var economyError: Exception? = null
    val economyCalls = mutableListOf<String>()

    var newsResult: List<NewsArticle> = emptyList()
    var newsError: Exception? = null
    val newsCalls = mutableListOf<Pair<String, Int>>()

    override suspend fun getCurrencyRate(countryName: String): CountryCurrencyRate {
        currencyCalls += countryName
        currencyError?.let { throw it }
        return currencyResult ?: CountryCurrencyRate(
            country = countryName,
            currencyCode = "USD",
            rateToUsd = 1.0
        )
    }

    override suspend fun getCountryEconomy(countryName: String): CountryEconomy {
        economyCalls += countryName
        economyError?.let { throw it }
        return economyResult ?: CountryEconomy(
            countryId = 0,
            year = 2025,
            gdpPerCapita = null,
            inflation = null,
            unemployment = null,
            history = emptyList(),
            isEstimate = false
        )
    }

    override suspend fun getNews(countryName: String, limit: Int): List<NewsArticle> {
        newsCalls += countryName to limit
        newsError?.let { throw it }
        return newsResult
    }
}

class FakeAuthRepository : AuthRepository {
    val logins = mutableListOf<Pair<String, String>>()
    val registrations = mutableListOf<Pair<String, String>>()
    var loginResult: AuthToken =
        AuthToken(accessToken = "login-token", tokenType = "bearer", expiresIn = 86400, userId = 1)
    var registerResult: AuthToken =
        AuthToken(accessToken = "register-token", tokenType = "bearer", expiresIn = 86400, userId = 2)
    var error: Exception? = null
    var email: String = "user@example.com"

    override suspend fun login(email: String, password: String): AuthToken {
        logins += email to password
        error?.let { throw it }
        return loginResult
    }

    override suspend fun register(email: String, password: String): AuthToken {
        registrations += email to password
        error?.let { throw it }
        return registerResult
    }

    override suspend fun getCurrentUserEmail(): String = email
}

class FakeSimilarityRepository : SimilarityRepository {
    var result: CountrySimilarityResult = CountrySimilarityResult(
        referenceCountry = SimilarityCountryIdentity(
            id = 1,
            name = "Switzerland",
            capital = "Bern",
            code = "CH",
            region = "Europe",
            flagUrl = ""
        ),
        metricsYear = 2026,
        results = emptyList(),
        disclaimer = ""
    )
    var error: Exception? = null
    val calls = mutableListOf<Pair<String, Int>>()

    override suspend fun findSimilarCountries(
        referenceCountryCode: String,
        limit: Int
    ): CountrySimilarityResult {
        calls += referenceCountryCode to limit
        error?.let { throw it }
        return result
    }
}

class FakeRecommendationRepository : RecommendationRepository {
    var result: RecommendationResult = RecommendationResult(
        recommendations = emptyList(),
        algorithm = "geometric_mean",
        parameters = emptyMap()
    )
    var error: Exception? = null
    val calls = mutableListOf<Triple<List<Preference>, TemperaturePreference?, Int>>()

    override suspend fun getRecommendations(
        preferences: List<Preference>,
        temperaturePreference: TemperaturePreference?,
        topN: Int
    ): RecommendationResult {
        calls += Triple(preferences, temperaturePreference, topN)
        error?.let { throw it }
        return result
    }
}

class FakeCurrentCountryRepository : CurrentCountryRepository {
    var code: String = "CH"
    var error: Exception? = null
    val calls = mutableListOf<Unit>()

    override suspend fun getCurrentCountryCode(): String {
        calls += Unit
        error?.let { throw it }
        return code
    }
}

class FakeAppSettingsRepository : AppSettingsRepository {
    override val settings: MutableStateFlow<AppSettings> = MutableStateFlow(AppSettings())
    val languageCalls = mutableListOf<AppLanguage>()
    val themeCalls = mutableListOf<AppTheme>()

    override suspend fun setLanguage(language: AppLanguage) {
        languageCalls += language
        settings.value = settings.value.copy(language = language)
    }

    override suspend fun setTheme(theme: AppTheme) {
        themeCalls += theme
        settings.value = settings.value.copy(theme = theme)
    }
}

object TestData {
    fun country(
        id: Int,
        name: String = "Country $id",
        code: String = "C$id",
        region: String = "Europe"
    ): Country = Country(
        id = id,
        name = name,
        code = code,
        capital = null,
        region = region,
        flagUrl = null
    )

    fun listItem(
        id: Int,
        name: String = "Country $id",
        code: String = "C$id",
        region: String = "Europe"
    ): CountryListItem = CountryListItem(
        country = country(id, name, code, region),
        metrics = null,
        metricsYear = 2026
    )
}
