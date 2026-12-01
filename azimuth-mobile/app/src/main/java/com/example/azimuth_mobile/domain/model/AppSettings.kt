package com.example.azimuth_mobile.domain.model

enum class AppLanguage(val languageTag: String) {
    ENGLISH("en"),
    RUSSIAN("ru")
}

enum class AppTheme {
    SYSTEM,
    LIGHT,
    DARK
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val theme: AppTheme = AppTheme.SYSTEM
)
