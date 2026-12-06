package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.UserRepository
import javax.inject.Inject

class ChangeFavoriteFolderCountryUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend fun add(folderId: Int, countryId: Int) =
        repository.addCountryToFolder(folderId, countryId)

    suspend fun remove(folderId: Int, countryId: Int) =
        repository.removeCountryFromFolder(folderId, countryId)
}
