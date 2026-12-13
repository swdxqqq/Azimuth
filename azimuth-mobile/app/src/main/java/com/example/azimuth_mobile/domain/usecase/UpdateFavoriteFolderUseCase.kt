package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.UserRepository
import javax.inject.Inject

/**
 * Переименовывает папку избранного.
 */
class UpdateFavoriteFolderUseCase @Inject constructor(
    private val repository: UserRepository
) {
    /** Сохраняет название [name] без пробелов по краям для папки [folderId]. */
    suspend operator fun invoke(folderId: Int, name: String) =
        repository.updateFavoriteFolder(folderId, name.trim())
}
