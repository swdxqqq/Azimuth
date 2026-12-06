package com.example.azimuth_mobile.domain.repository

interface CurrentCountryRepository {
    suspend fun getCurrentCountryCode(): String
}
