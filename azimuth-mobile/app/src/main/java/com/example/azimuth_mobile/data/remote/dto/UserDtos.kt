package com.example.azimuth_mobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Запрос аутентификации с email и паролем.
 *
 * @property email Email пользователя.
 * @property password Пароль.
 */
data class AuthRequestDto(
    val email: String,
    val password: String
)

/**
 * Ответ backend с токеном доступа.
 *
 * @property accessToken JWT-токен.
 * @property tokenType Тип токена.
 * @property expiresIn Время жизни токена в секундах.
 * @property userId Идентификатор пользователя.
 */
data class AuthResponseDto(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String,
    @SerializedName("expires_in") val expiresIn: Int,
    @SerializedName("user_id") val userId: Int
)

/**
 * Профиль пользователя в ответе backend.
 *
 * @property email Email пользователя.
 */
data class UserProfileDto(
    val email: String
)

/**
 * Список избранных стран в ответе backend.
 *
 * @property favorites Избранные страны.
 * @property total Общее количество.
 */
data class FavoriteListResponseDto(
    val favorites: List<FavoriteCountryDto>,
    val total: Int
)

/**
 * Избранная страна в ответе backend.
 *
 * @property id Идентификатор страны.
 * @property name Название страны.
 * @property code Двухбуквенный код страны.
 * @property capital Столица.
 * @property flagUrl Ссылка на флаг.
 * @property addedAt Время добавления в избранное.
 * @property region Регион мира.
 */
data class FavoriteCountryDto(
    val id: Int,
    val name: String,
    val code: String,
    val capital: String,
    @SerializedName("flag_url") val flagUrl: String,
    @SerializedName("added_at") val addedAt: String,
    val region: String = ""
)

/**
 * Ответ backend со списком папок избранного.
 *
 * @property folders Папки избранного.
 */
data class FavoriteFoldersResponseDto(
    val folders: List<FavoriteFolderDto>
)

/**
 * Папка избранного в ответе backend.
 *
 * @property id Идентификатор папки.
 * @property name Название папки.
 * @property countries Страны в папке.
 * @property total Общее количество стран.
 * @property createdAt Время создания папки.
 */
data class FavoriteFolderDto(
    val id: Int,
    val name: String,
    val countries: List<FavoriteCountryDto>,
    val total: Int,
    @SerializedName("created_at") val createdAt: String? = null
)

/**
 * Запрос на создание папки избранного.
 *
 * @property name Название новой папки.
 */
data class CreateFavoriteFolderRequestDto(val name: String)

/**
 * Запрос на переименование папки избранного.
 *
 * @property name Новое название папки.
 */
data class UpdateFavoriteFolderRequestDto(val name: String)

/**
 * Ответ backend на удаление папки избранного.
 *
 * @property message Сообщение об операции.
 * @property folderId Идентификатор удалённой папки.
 */
data class FavoriteFolderDeleteResponseDto(
    val message: String,
    @SerializedName("folder_id") val folderId: Int
)

/**
 * Ответ backend на добавление или удаление избранного.
 *
 * @property message Сообщение об операции.
 * @property countryId Идентификатор страны.
 * @property addedAt Время добавления, если возвращено.
 */
data class FavoriteResponseDto(
    val message: String,
    @SerializedName("country_id") val countryId: Int,
    @SerializedName("added_at") val addedAt: String? = null
)

/**
 * Предпочтения пользователя в ответе backend.
 *
 * @property preferences Предпочтения по критериям.
 * @property temperaturePreference Предпочтение по температуре.
 * @property updatedAt Время последнего обновления.
 */
data class UserPreferencesResponseDto(
    val preferences: List<PreferenceDto>,
    @SerializedName("temperature_preference") val temperaturePreference: TemperaturePreferenceDto?,
    @SerializedName("updated_at") val updatedAt: String?
)

/**
 * Запрос на обновление предпочтений пользователя.
 *
 * @property preferences Новые предпочтения по критериям.
 * @property temperaturePreference Предпочтение по температуре.
 */
data class PreferencesUpdateRequestDto(
    val preferences: List<PreferenceDto>,
    @SerializedName("temperature_preference") val temperaturePreference: TemperaturePreferenceDto?
)
