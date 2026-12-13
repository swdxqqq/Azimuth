package com.example.azimuth_mobile.domain.repository

import com.example.azimuth_mobile.domain.model.Preference
import com.example.azimuth_mobile.domain.model.RecommendationResult
import com.example.azimuth_mobile.domain.model.TemperaturePreference

/**
 * Получение рекомендаций стран на основе предпочтений пользователя.
 */
interface RecommendationRepository {
    /** Возвращает подборку рекомендаций для заданных предпочтений и температуры. */
    suspend fun getRecommendations(
        preferences: List<Preference>,
        temperaturePreference: TemperaturePreference?,
        topN: Int
    ): RecommendationResult
}
