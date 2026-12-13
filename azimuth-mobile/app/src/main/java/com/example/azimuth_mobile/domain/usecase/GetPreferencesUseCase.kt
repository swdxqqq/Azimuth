package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.model.UserPreferences
import com.example.azimuth_mobile.domain.repository.UserRepository
import javax.inject.Inject

/**
 * Загружает предпочтения пользователя.
 */
class GetPreferencesUseCase @Inject constructor(
    private val repository: UserRepository
) {
    /** Возвращает сохранённые предпочтения. */
    suspend operator fun invoke(): UserPreferences {
        return repository.getPreferences()
    }
}
