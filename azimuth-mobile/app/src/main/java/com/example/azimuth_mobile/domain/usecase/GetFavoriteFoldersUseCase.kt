package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.UserRepository
import javax.inject.Inject

/**
 * Загружает папки избранного пользователя.
 */
class GetFavoriteFoldersUseCase @Inject constructor(
    private val repository: UserRepository
) {
    /** Возвращает список папок избранного со странами. */
    suspend operator fun invoke() = repository.getFavoriteFolders()
}
