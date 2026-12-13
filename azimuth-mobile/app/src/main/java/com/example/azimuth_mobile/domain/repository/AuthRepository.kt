package com.example.azimuth_mobile.domain.repository

import com.example.azimuth_mobile.domain.model.AuthToken

/**
 * Аутентификация пользователя и доступ к данным текущей сессии.
 */
interface AuthRepository {
    /** Выполняет вход по email и паролю и возвращает токен доступа. */
    suspend fun login(email: String, password: String): AuthToken

    /** Регистрирует нового пользователя и возвращает токен доступа. */
    suspend fun register(email: String, password: String): AuthToken

    /** Возвращает email текущего авторизованного пользователя. */
    suspend fun getCurrentUserEmail(): String
}
