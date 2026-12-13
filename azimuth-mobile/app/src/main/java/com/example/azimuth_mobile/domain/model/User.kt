package com.example.azimuth_mobile.domain.model

/**
 * Токен доступа авторизованного пользователя.
 *
 * @property accessToken JWT-токен доступа.
 * @property tokenType Тип токена, указанный backend.
 * @property expiresIn Время жизни токена в секундах.
 * @property userId Идентификатор пользователя.
 */
data class AuthToken(
    val accessToken: String,
    val tokenType: String,
    val expiresIn: Int,
    val userId: Int
)

/**
 * Избранная страна пользователя.
 *
 * @property id Идентификатор страны.
 * @property name Название страны.
 * @property code Двухбуквенный код страны.
 * @property capital Столица.
 * @property flagUrl Ссылка на изображение флага.
 * @property addedAt Время добавления в избранное.
 * @property region Регион мира.
 */
data class FavoriteCountry(
    val id: Int,
    val name: String,
    val code: String,
    val capital: String,
    val flagUrl: String,
    val addedAt: String,
    val region: String = ""
)

/**
 * Папка избранного со странами.
 *
 * @property id Идентификатор папки.
 * @property name Название папки.
 * @property countries Страны, добавленные в папку.
 * @property createdAt Время создания папки.
 */
data class FavoriteFolder(
    val id: Int,
    val name: String,
    val countries: List<FavoriteCountry>,
    val createdAt: String = ""
)
