package com.example.azimuth_mobile.domain.model

/**
 * Предпочтение пользователя по одному критерию рекомендаций.
 *
 * @property metric Ключ метрики (критерия).
 * @property priority Приоритет критерия: чем больше, тем важнее.
 * @property enabled Учитывать ли критерий при подборе.
 */
data class Preference(
    val metric: String,
    val priority: Int,
    val enabled: Boolean
)

/**
 * Предпочтение по среднегодовой температуре.
 *
 * @property target Желаемая среднегодовая температура.
 * @property enabled Учитывать ли температуру при подборе.
 */
data class TemperaturePreference(
    val target: Double,
    val enabled: Boolean
)

/**
 * Сохранённые предпочтения пользователя.
 *
 * @property preferences Список предпочтений по критериям.
 * @property temperaturePreference Предпочтение по температуре, если задано.
 * @property updatedAt Время последнего обновления в строковом виде.
 */
data class UserPreferences(
    val preferences: List<Preference>,
    val temperaturePreference: TemperaturePreference?,
    val updatedAt: String?
)

/**
 * Запрос на обновление предпочтений пользователя.
 *
 * @property preferences Новый список предпочтений по критериям.
 * @property temperaturePreference Предпочтение по температуре, если задано.
 */
data class PreferencesUpdateRequest(
    val preferences: List<Preference>,
    val temperaturePreference: TemperaturePreference?
)
