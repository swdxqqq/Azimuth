package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.model.AuthToken
import com.example.azimuth_mobile.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * Регистрирует нового пользователя.
 */
class RegisterUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    /** Создаёт аккаунт с указанными email и паролем и возвращает токен доступа. */
    suspend operator fun invoke(email: String, password: String): AuthToken {
        return repository.register(email, password)
    }
}
