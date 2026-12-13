package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * Возвращает email текущего пользователя.
 */
class GetCurrentUserEmailUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    /** Возвращает email авторизованного пользователя. */
    suspend operator fun invoke(): String = repository.getCurrentUserEmail()
}
