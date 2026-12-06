package com.example.azimuth_mobile.domain.repository

import com.example.azimuth_mobile.domain.model.FavoriteCountry
import com.example.azimuth_mobile.domain.model.FavoriteFolder
import com.example.azimuth_mobile.domain.model.PagedResult
import com.example.azimuth_mobile.domain.model.Preference
import com.example.azimuth_mobile.domain.model.PreferencesUpdateRequest
import com.example.azimuth_mobile.domain.model.TemperaturePreference
import com.example.azimuth_mobile.domain.model.UserPreferences

interface UserRepository {
    suspend fun getFavorites(): PagedResult<FavoriteCountry>
    suspend fun addFavorite(countryId: Int)
    suspend fun removeFavorite(countryId: Int)
    suspend fun getFavoriteFolders(): List<FavoriteFolder>
    suspend fun createFavoriteFolder(name: String): FavoriteFolder
    suspend fun updateFavoriteFolder(folderId: Int, name: String): FavoriteFolder
    suspend fun deleteFavoriteFolder(folderId: Int)
    suspend fun addCountryToFolder(folderId: Int, countryId: Int)
    suspend fun removeCountryFromFolder(folderId: Int, countryId: Int)
    suspend fun getPreferences(): UserPreferences
    suspend fun updatePreferences(request: PreferencesUpdateRequest): UserPreferences
}
