package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.UserRepository
import javax.inject.Inject

/**
 * Создаёт папку избранного.
 */
class CreateFavoriteFolderUseCase @Inject constructor(
    private val repository: UserRepository
) {
    /** Создаёт папку с названием [name] без пробелов по краям. */
    suspend operator fun invoke(name: String) = repository.createFavoriteFolder(name.trim())
}
