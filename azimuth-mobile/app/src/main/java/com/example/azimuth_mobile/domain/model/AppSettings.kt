package com.example.azimuth_mobile.domain.model

/**
 * Язык интерфейса приложения.
 *
 * @property languageTag Код языка, сохраняемый в настройках ("en" или "ru").
 */
enum class AppLanguage(val languageTag: String) {
    ENGLISH("en"),
    RUSSIAN("ru")
}

/**
 * Тема оформления приложения.
 */
enum class AppTheme {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * Пользовательские настройки приложения.
 *
 * @property language Выбранный язык интерфейса.
 * @property theme Выбранная тема оформления.
 */
data class AppSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val theme: AppTheme = AppTheme.SYSTEM
)
