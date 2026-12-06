package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.UserRepository
import javax.inject.Inject

class UpdateFavoriteFolderUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(folderId: Int, name: String) =
        repository.updateFavoriteFolder(folderId, name.trim())
}
