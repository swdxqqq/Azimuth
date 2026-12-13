package com.example.azimuth_mobile.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.azimuth_mobile.domain.model.AuthToken
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Хранит токен доступа и данные сессии пользователя в DataStore.
 */
@Singleton
class AuthTokenStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    /** Сохраняет токен, email и вычисленный срок действия сессии. */
    suspend fun save(token: AuthToken, email: String) {
        dataStore.edit { preferences ->
            preferences[ACCESS_TOKEN] = token.accessToken
            preferences[TOKEN_TYPE] = token.tokenType
            preferences[USER_ID] = token.userId
            preferences[EMAIL] = email
            preferences[EXPIRES_AT] = System.currentTimeMillis() + token.expiresIn.toLong() * 1_000L
        }
    }

    /** Возвращает заголовок Authorization ("Bearer ...") или null, если сессия истекла. */
    suspend fun getAuthorizationHeader(): String? {
        val preferences = dataStore.data.first()
        val accessToken = preferences[ACCESS_TOKEN]
        if (accessToken.isNullOrBlank()) return null
        val expiresAt = preferences[EXPIRES_AT]
        if (expiresAt == null || expiresAt <= System.currentTimeMillis()) {
            clear()
            return null
        }
        // The backend uses HTTP Bearer authentication. Normalize the value from
        // the response so a malformed or differently cased token_type cannot
        // make an otherwise valid token unusable on follow-up requests.
        return "Bearer $accessToken"
    }

    /** Проверяет, что токен существует и не истёк; иначе очищает сессию. */
    suspend fun hasValidSession(): Boolean {
        val preferences = dataStore.data.first()
        val accessToken = preferences[ACCESS_TOKEN]
        val expiresAt = preferences[EXPIRES_AT]
        val isValid = !accessToken.isNullOrBlank() &&
            expiresAt != null &&
            expiresAt > System.currentTimeMillis()
        if (!isValid) clear()
        return isValid
    }

    /** Очищает сохранённую сессию. */
    suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.remove(ACCESS_TOKEN)
            preferences.remove(TOKEN_TYPE)
            preferences.remove(USER_ID)
            preferences.remove(EMAIL)
            preferences.remove(EXPIRES_AT)
        }
    }

    /** Возвращает идентификатор пользователя из сессии. */
    suspend fun getUserId(): Int? = dataStore.data.first()[USER_ID]

    /** Возвращает email пользователя из сессии. */
    suspend fun getEmail(): String? = dataStore.data.first()[EMAIL]

    /** Обновляет сохранённый email пользователя. */
    suspend fun saveEmail(email: String) {
        dataStore.edit { preferences -> preferences[EMAIL] = email }
    }

    /** Ключи DataStore для хранения сессии. */
    companion object {
        private val ACCESS_TOKEN = stringPreferencesKey("access_token")
        private val TOKEN_TYPE = stringPreferencesKey("token_type")
        private val USER_ID = intPreferencesKey("user_id")
        private val EMAIL = stringPreferencesKey("user_email")
        private val EXPIRES_AT = longPreferencesKey("expires_at")
    }
}
