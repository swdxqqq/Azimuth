package com.example.azimuth_mobile.data.repository

import com.example.azimuth_mobile.data.local.dao.CountryDao
import com.example.azimuth_mobile.data.local.dao.FavoriteDao
import com.example.azimuth_mobile.data.local.dao.FavoriteFolderDao
import com.example.azimuth_mobile.data.local.entity.CountryEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderCountryEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderEntity
import com.example.azimuth_mobile.data.remote.AzimuthApi
import com.example.azimuth_mobile.data.remote.dto.FavoriteCountryDto
import com.example.azimuth_mobile.data.remote.dto.FavoriteFolderDto
import com.example.azimuth_mobile.data.remote.dto.FavoriteFoldersResponseDto
import com.example.azimuth_mobile.data.remote.dto.FavoriteListResponseDto
import com.example.azimuth_mobile.data.remote.dto.FavoriteResponseDto
import com.example.azimuth_mobile.data.remote.dto.PreferenceDto
import com.example.azimuth_mobile.data.remote.dto.PreferencesUpdateRequestDto
import com.example.azimuth_mobile.data.remote.dto.UserPreferencesResponseDto
import com.example.azimuth_mobile.domain.model.PreferencesUpdateRequest
import com.example.azimuth_mobile.domain.model.Preference
import com.example.azimuth_mobile.testutil.httpError
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException

class UserRepositoryImplTest {

    private lateinit var api: AzimuthApi
    private lateinit var favoriteDao: FavoriteDao
    private lateinit var countryDao: CountryDao
    private lateinit var favoriteFolderDao: FavoriteFolderDao
    private lateinit var repository: UserRepositoryImpl

    @Before
    fun setUp() {
        api = mockk()
        favoriteDao = mockk(relaxed = true)
        countryDao = mockk(relaxed = true)
        favoriteFolderDao = mockk(relaxed = true)
        repository = UserRepositoryImpl(api, favoriteDao, countryDao, favoriteFolderDao)
    }

    @Test
    fun getFavoritesFromApiReplacesRoomCache() = runTest {
        coEvery { api.getFavorites() } returns FavoriteListResponseDto(
            favorites = listOf(
                FavoriteCountryDto(
                    id = 5,
                    name = "Switzerland",
                    code = "CH",
                    capital = "Bern",
                    flagUrl = "",
                    addedAt = "10",
                    region = "Europe"
                )
            ),
            total = 1
        )

        val result = repository.getFavorites()

        assertEquals(1, result.items.size)
        assertEquals(5, result.items.first().id)
        assertEquals(1, result.total)
        coVerify { favoriteDao.deleteAll() }
        val cached = slot<List<FavoriteEntity>>()
        coVerify { favoriteDao.insertAll(capture(cached)) }
        assertEquals(5, cached.captured.first().countryId)
        assertEquals("Bern", cached.captured.first().capital)
    }

    @Test
    fun getFavoritesFallbackReturnsCachedOnIoException() = runTest {
        coEvery { api.getFavorites() } throws IOException("offline")
        coEvery { favoriteDao.getAll() } returns listOf(
            FavoriteEntity(
                countryId = 5,
                name = "Switzerland",
                code = "CH",
                capital = "Bern",
                flagUrl = "",
                addedAt = "10"
            )
        )

        val result = repository.getFavorites()

        assertEquals(1, result.items.size)
        assertEquals(5, result.items.first().id)
        assertEquals("Switzerland", result.items.first().name)
    }

    @Test
    fun getFavoritesFallbackRethrowsWhenCacheEmpty() = runTest {
        coEvery { api.getFavorites() } throws IOException("offline")
        coEvery { favoriteDao.getAll() } returns emptyList()

        val result = runCatching { repository.getFavorites() }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test
    fun addFavoriteTreatsConflictAsIdempotent() = runTest {
        coEvery { api.addFavorite(5) } throws httpError(409)
        coEvery { countryDao.getById(5) } returns CountryEntity(
            id = 5,
            name = "Switzerland",
            code = "CH",
            capital = "Bern",
            region = "Europe",
            flagUrl = ""
        )

        // A duplicate favorite must not surface as a failure to the caller.
        repository.addFavorite(5)

        coVerify { favoriteDao.insert(any()) }
    }

    @Test
    fun addFavoriteRethrowsOtherHttpErrors() = runTest {
        coEvery { api.addFavorite(5) } throws httpError(500)

        val result = runCatching { repository.addFavorite(5) }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is HttpException)
        coVerify(exactly = 0) { favoriteDao.insert(any()) }
    }

    @Test
    fun removeFavoriteDeletesCacheEntry() = runTest {
        coEvery { api.removeFavorite(5) } returns FavoriteResponseDto(
            message = "removed",
            countryId = 5,
            addedAt = null
        )

        repository.removeFavorite(5)

        coVerify { favoriteDao.deleteByCountryId(5) }
    }

    @Test
    fun getFavoriteFoldersSuccessCaches() = runTest {
        coEvery { api.getFavoriteFolders() } returns FavoriteFoldersResponseDto(
            folders = listOf(
                FavoriteFolderDto(
                    id = 3,
                    name = "Travel",
                    countries = listOf(
                        FavoriteCountryDto(
                            id = 5,
                            name = "Switzerland",
                            code = "CH",
                            capital = "Bern",
                            flagUrl = "",
                            addedAt = "10",
                            region = "Europe"
                        )
                    ),
                    total = 1,
                    createdAt = "0"
                )
            )
        )

        val folders = repository.getFavoriteFolders()

        assertEquals(1, folders.size)
        assertEquals("Travel", folders.first().name)
        assertEquals(5, folders.first().countries.first().id)
        coVerify { favoriteFolderDao.replaceAll(any(), any()) }
    }

    @Test
    fun getFavoriteFoldersFallbackReturnsCachedOnIoException() = runTest {
        coEvery { api.getFavoriteFolders() } throws IOException("offline")
        coEvery { favoriteFolderDao.getFolders() } returns listOf(
            FavoriteFolderEntity(id = 3, name = "Travel", createdAt = "0")
        )
        coEvery { favoriteFolderDao.getCountries(3) } returns listOf(
            FavoriteFolderCountryEntity(
                folderId = 3,
                countryId = 5,
                name = "Switzerland",
                code = "CH",
                capital = "Bern",
                region = "Europe",
                flagUrl = "",
                addedAt = "10"
            )
        )

        val folders = repository.getFavoriteFolders()

        assertEquals(1, folders.size)
        assertEquals("Travel", folders.first().name)
        assertEquals(5, folders.first().countries.first().id)
    }

    @Test
    fun getFavoriteFoldersFallbackRethrowsWhenCacheEmpty() = runTest {
        coEvery { api.getFavoriteFolders() } throws IOException("offline")
        coEvery { favoriteFolderDao.getFolders() } returns emptyList()

        val result = runCatching { repository.getFavoriteFolders() }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test
    fun getPreferencesDelegatesToApi() = runTest {
        coEvery { api.getPreferences() } returns UserPreferencesResponseDto(
            preferences = listOf(PreferenceDto(metric = "safety", priority = 8, enabled = true)),
            temperaturePreference = null,
            updatedAt = null
        )

        val preferences = repository.getPreferences()

        assertEquals(1, preferences.preferences.size)
        assertEquals("safety", preferences.preferences.first().metric)
        assertEquals(8, preferences.preferences.first().priority)
        assertTrue(preferences.preferences.first().enabled)
    }

    @Test
    fun updatePreferencesDelegatesToApi() = runTest {
        coEvery { api.updatePreferences(any()) } returns UserPreferencesResponseDto(
            preferences = listOf(PreferenceDto(metric = "safety", priority = 8, enabled = true)),
            temperaturePreference = null,
            updatedAt = "now"
        )

        val result = repository.updatePreferences(
            PreferencesUpdateRequest(
                preferences = listOf(Preference(metric = "safety", priority = 8, enabled = true)),
                temperaturePreference = null
            )
        )

        assertEquals("safety", result.preferences.first().metric)
        assertEquals("now", result.updatedAt)
        coVerify { api.updatePreferences(any()) }
    }

    @Test
    fun preferencesDoNotFallBackToCacheOnError() = runTest {
        coEvery { api.getPreferences() } throws httpError(500)

        // Preferences are API-only: there is no local fallback.
        val result = runCatching { repository.getPreferences() }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is HttpException)
    }
}
