package com.example.azimuth_mobile.data.repository

import com.example.azimuth_mobile.data.local.dao.FavoriteDao
import com.example.azimuth_mobile.data.local.datastore.AuthTokenStore
import com.example.azimuth_mobile.data.mapper.toDomain
import com.example.azimuth_mobile.data.remote.AzimuthApi
import com.example.azimuth_mobile.data.remote.dto.AuthRequestDto
import com.example.azimuth_mobile.domain.model.AuthToken
import com.example.azimuth_mobile.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * Реализация [AuthRepository] поверх API и локального хранилища сессии.
 */
class AuthRepositoryImpl @Inject constructor(
    private val api: AzimuthApi,
    private val authTokenStore: AuthTokenStore,
    private val favoriteDao: FavoriteDao
) : AuthRepository {

    override suspend fun login(email: String, password: String): AuthToken {
        return persistSession(api.login(AuthRequestDto(email, password)).toDomain(), email)
    }

    override suspend fun register(email: String, password: String): AuthToken {
        return persistSession(api.register(AuthRequestDto(email, password)).toDomain(), email)
    }

    override suspend fun getCurrentUserEmail(): String {
        val email = api.getUserProfile().email
        authTokenStore.saveEmail(email)
        return email
    }

    private suspend fun persistSession(token: AuthToken, email: String): AuthToken {
        val previousUserId = try {
            authTokenStore.getUserId()
        } catch (_: Exception) {
            null
        }
        authTokenStore.save(token, email)
        try {
            if (previousUserId != null && previousUserId != token.userId) {
                favoriteDao.deleteAll()
            }
        } catch (_: Exception) {
            // A stale local favorites cache must not invalidate a successful login.
        }
        return token
    }
}
