package com.example.azimuth_mobile.domain.repository

/**
 * Определение страны, в которой находится пользователь.
 */
interface CurrentCountryRepository {
    /** Возвращает двухбуквенный код текущей страны по геолокации. */
    suspend fun getCurrentCountryCode(): String
}
