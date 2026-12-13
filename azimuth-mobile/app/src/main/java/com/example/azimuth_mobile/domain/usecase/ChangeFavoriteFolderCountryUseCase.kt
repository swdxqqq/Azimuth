package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.UserRepository
import javax.inject.Inject

/**
 * Добавляет страну в папку избранного или удаляет её оттуда.
 */
class ChangeFavoriteFolderCountryUseCase @Inject constructor(
    private val repository: UserRepository
) {
    /** Добавляет страну [countryId] в папку [folderId]. */
    suspend fun add(folderId: Int, countryId: Int) =
        repository.addCountryToFolder(folderId, countryId)

    /** Удаляет страну [countryId] из папки [folderId]. */
    suspend fun remove(folderId: Int, countryId: Int) =
        repository.removeCountryFromFolder(folderId, countryId)
}
