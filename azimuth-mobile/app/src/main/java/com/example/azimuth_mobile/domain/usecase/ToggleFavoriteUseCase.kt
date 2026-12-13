package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.UserRepository
import javax.inject.Inject

/**
 * Добавляет страну в избранное или удаляет её оттуда.
 */
class ToggleFavoriteUseCase @Inject constructor(
    private val repository: UserRepository
) {
    /** Добавляет страну [countryId] в избранное. */
    suspend fun add(countryId: Int) = repository.addFavorite(countryId)

    /** Удаляет страну [countryId] из избранного. */
    suspend fun remove(countryId: Int) = repository.removeFavorite(countryId)
}
