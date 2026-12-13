package com.example.azimuth_mobile.domain.repository

import com.example.azimuth_mobile.domain.model.FavoriteCountry
import com.example.azimuth_mobile.domain.model.FavoriteFolder
import com.example.azimuth_mobile.domain.model.PagedResult
import com.example.azimuth_mobile.domain.model.PreferencesUpdateRequest
import com.example.azimuth_mobile.domain.model.UserPreferences

/**
 * Избранное, папки избранного и предпочтения пользователя.
 */
interface UserRepository {
    /** Возвращает избранные страны. */
    suspend fun getFavorites(): PagedResult<FavoriteCountry>

    /** Добавляет страну в избранное. */
    suspend fun addFavorite(countryId: Int)

    /** Удаляет страну из избранного. */
    suspend fun removeFavorite(countryId: Int)

    /** Возвращает папки избранного вместе со странами. */
    suspend fun getFavoriteFolders(): List<FavoriteFolder>

    /** Создаёт папку избранного с указанным названием. */
    suspend fun createFavoriteFolder(name: String): FavoriteFolder

    /** Переименовывает папку избранного. */
    suspend fun updateFavoriteFolder(folderId: Int, name: String): FavoriteFolder

    /** Удаляет папку избранного. */
    suspend fun deleteFavoriteFolder(folderId: Int)

    /** Добавляет страну в папку избранного. */
    suspend fun addCountryToFolder(folderId: Int, countryId: Int)

    /** Удаляет страну из папки избранного. */
    suspend fun removeCountryFromFolder(folderId: Int, countryId: Int)

    /** Возвращает сохранённые предпочтения пользователя. */
    suspend fun getPreferences(): UserPreferences

    /** Сохраняет предпочтения пользователя и возвращает актуальное состояние. */
    suspend fun updatePreferences(request: PreferencesUpdateRequest): UserPreferences
}
