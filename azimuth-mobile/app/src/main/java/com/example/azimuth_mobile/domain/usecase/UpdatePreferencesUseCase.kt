package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.model.PreferencesUpdateRequest
import com.example.azimuth_mobile.domain.model.UserPreferences
import com.example.azimuth_mobile.domain.repository.UserRepository
import javax.inject.Inject

/**
 * Сохраняет предпочтения пользователя.
 */
class UpdatePreferencesUseCase @Inject constructor(
    private val repository: UserRepository
) {
    /** Отправляет [request] и возвращает сохранённые предпочтения. */
    suspend operator fun invoke(
        request: PreferencesUpdateRequest
    ): UserPreferences {
        return repository.updatePreferences(request)
    }
}
