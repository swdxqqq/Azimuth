package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.UserRepository
import javax.inject.Inject

/**
 * Удаляет папку избранного.
 */
class DeleteFavoriteFolderUseCase @Inject constructor(
    private val repository: UserRepository
) {
    /** Удаляет папку с идентификатором [folderId]. */
    suspend operator fun invoke(folderId: Int) = repository.deleteFavoriteFolder(folderId)
}
