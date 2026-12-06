package com.example.azimuth_mobile.data.repository

import com.example.azimuth_mobile.data.local.dao.CountryDao
import com.example.azimuth_mobile.data.local.dao.FavoriteDao
import com.example.azimuth_mobile.data.local.dao.FavoriteFolderDao
import com.example.azimuth_mobile.data.local.entity.FavoriteEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderCountryEntity
import com.example.azimuth_mobile.data.mapper.toDomain
import com.example.azimuth_mobile.data.mapper.toDto
import com.example.azimuth_mobile.data.mapper.toCountryEntities
import com.example.azimuth_mobile.data.mapper.toFolderEntity
import com.example.azimuth_mobile.data.remote.AzimuthApi
import com.example.azimuth_mobile.data.remote.dto.PreferencesUpdateRequestDto
import com.example.azimuth_mobile.data.remote.dto.CreateFavoriteFolderRequestDto
import com.example.azimuth_mobile.data.remote.dto.UpdateFavoriteFolderRequestDto
import com.example.azimuth_mobile.domain.model.FavoriteCountry
import com.example.azimuth_mobile.domain.model.FavoriteFolder
import com.example.azimuth_mobile.domain.model.PagedResult
import com.example.azimuth_mobile.domain.model.Preference
import com.example.azimuth_mobile.domain.model.PreferencesUpdateRequest
import com.example.azimuth_mobile.domain.model.TemperaturePreference
import com.example.azimuth_mobile.domain.model.UserPreferences
import com.example.azimuth_mobile.domain.repository.UserRepository
import com.example.azimuth_mobile.data.mapper.toDomain as folderToDomain
import java.io.IOException
import javax.inject.Inject
import retrofit2.HttpException

class UserRepositoryImpl @Inject constructor(
    private val api: AzimuthApi,
    private val favoriteDao: FavoriteDao,
    private val countryDao: CountryDao,
    private val favoriteFolderDao: FavoriteFolderDao
) : UserRepository {

    override suspend fun getFavorites(): PagedResult<FavoriteCountry> {
        return try {
            val response = api.getFavorites()
            val favorites = response.favorites.map { favorite ->
                FavoriteEntity(
                    countryId = favorite.id,
                    name = favorite.name,
                    code = favorite.code,
                    capital = favorite.capital,
                    flagUrl = favorite.flagUrl,
                    addedAt = favorite.addedAt
                )
            }
            try {
                favoriteDao.deleteAll()
                favoriteDao.insertAll(favorites)
            } catch (_: Exception) {
                // The server response remains authoritative when an old local
                // cache cannot be refreshed on this device.
            }

            PagedResult(
                items = response.favorites.map { it.toDomain() },
                total = response.total,
                page = 1
            )
        } catch (error: IOException) {
            val cached = favoriteDao.getAll()
            if (cached.isEmpty()) throw error

            PagedResult(
                items = cached.map { it.toDomain() },
                total = cached.size,
                page = 1
            )
        }
    }

    override suspend fun addFavorite(countryId: Int) {
        val response = try {
            api.addFavorite(countryId)
        } catch (error: HttpException) {
            // The backend treats an already existing favorite as a conflict.
            // Make the client operation idempotent so a repeated tap or a
            // stale local state does not surface as a sync failure.
            if (error.code() == 409) {
                null
            } else {
                throw error
            }
        }
        try {
            val country = countryDao.getById(countryId)
            val addedAt = response?.addedAt ?: System.currentTimeMillis().toString()
            if (country != null) {
                favoriteDao.insert(
                    FavoriteEntity(
                        countryId = country.id,
                        name = country.name,
                        code = country.code,
                        capital = country.capital,
                        flagUrl = country.flagUrl,
                        addedAt = addedAt
                    )
                )
            }
        } catch (_: Exception) {
            // The favorite was already added remotely; local cache sync is
            // retried by the next favorites load.
        }
    }

    override suspend fun removeFavorite(countryId: Int) {
        api.removeFavorite(countryId)
        try {
            favoriteDao.deleteByCountryId(countryId)
        } catch (_: Exception) {
            // The remote deletion succeeded; a stale local cache is harmless.
        }
    }

    override suspend fun getFavoriteFolders(): List<FavoriteFolder> {
        return try {
            val folders = api.getFavoriteFolders().folders
            runCatching {
                favoriteFolderDao.replaceAll(
                    folders.map { it.toFolderEntity() },
                    folders.flatMap { it.toCountryEntities() }
                )
            }
            folders.map { it.folderToDomain() }
        } catch (error: IOException) {
            val cachedFolders = favoriteFolderDao.getFolders()
            if (cachedFolders.isEmpty()) throw error
            cachedFolders.map { folder ->
                folder.folderToDomain(favoriteFolderDao.getCountries(folder.id))
            }
        }
    }

    override suspend fun createFavoriteFolder(name: String): FavoriteFolder {
        val response = api.createFavoriteFolder(CreateFavoriteFolderRequestDto(name.trim()))
        val folder = response.folderToDomain()
        runCatching { favoriteFolderDao.upsertFolder(response.toFolderEntity()) }
        return folder
    }

    override suspend fun updateFavoriteFolder(folderId: Int, name: String): FavoriteFolder {
        val response = api.updateFavoriteFolder(
            folderId,
            UpdateFavoriteFolderRequestDto(name.trim())
        )
        val folder = response.folderToDomain()
        runCatching {
            favoriteFolderDao.replaceFolder(
                response.toFolderEntity(),
                response.toCountryEntities()
            )
        }
        return folder
    }

    override suspend fun deleteFavoriteFolder(folderId: Int) {
        api.deleteFavoriteFolder(folderId)
        runCatching { favoriteFolderDao.removeFolder(folderId) }
    }

    override suspend fun addCountryToFolder(folderId: Int, countryId: Int) {
        api.addCountryToFolder(folderId, countryId)
        if (folderId == 0) {
            runCatching {
                val country = countryDao.getById(countryId) ?: return@runCatching
                favoriteDao.insert(
                    FavoriteEntity(
                        countryId = country.id,
                        name = country.name,
                        code = country.code,
                        capital = country.capital,
                        flagUrl = country.flagUrl,
                        addedAt = System.currentTimeMillis().toString()
                    )
                )
            }
            return
        }
        try {
            val folder = favoriteFolderDao.getFolders().firstOrNull { it.id == folderId }
            val country = countryDao.getById(countryId)
            if (folder != null && country != null) {
                favoriteFolderDao.insertCountries(
                    listOf(
                        FavoriteFolderCountryEntity(
                            folderId = folderId,
                            countryId = countryId,
                            name = country.name,
                            code = country.code,
                            capital = country.capital,
                            region = country.region,
                            flagUrl = country.flagUrl,
                            addedAt = System.currentTimeMillis().toString()
                        )
                    )
                )
            }
        } catch (_: Exception) {
            // The server remains authoritative and the next folder load refreshes the cache.
        }
    }

    override suspend fun removeCountryFromFolder(folderId: Int, countryId: Int) {
        api.removeCountryFromFolder(folderId, countryId)
        if (folderId == 0) {
            runCatching { favoriteDao.deleteByCountryId(countryId) }
        } else {
            runCatching { favoriteFolderDao.deleteCountry(folderId, countryId) }
        }
    }

    override suspend fun getPreferences(): UserPreferences {
        return api.getPreferences().toDomain()
    }

    override suspend fun updatePreferences(request: PreferencesUpdateRequest): UserPreferences {
        val requestDto = PreferencesUpdateRequestDto(
            preferences = request.preferences.map { it.toDto() },
            temperaturePreference = request.temperaturePreference?.toDto()
        )
        return api.updatePreferences(requestDto).toDomain()
    }
}
