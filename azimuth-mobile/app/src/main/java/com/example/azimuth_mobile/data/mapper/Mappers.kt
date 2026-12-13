package com.example.azimuth_mobile.data.mapper

import com.example.azimuth_mobile.data.local.entity.CountryEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderCountryEntity
import com.example.azimuth_mobile.data.local.entity.FavoriteFolderEntity
import com.example.azimuth_mobile.data.remote.BackendConfig
import com.example.azimuth_mobile.data.remote.dto.AuthResponseDto
import com.example.azimuth_mobile.data.remote.dto.CountryCurrencyRateResponseDto
import com.example.azimuth_mobile.data.remote.dto.CountryDetailResponseDto
import com.example.azimuth_mobile.data.remote.dto.CountryListItemDto
import com.example.azimuth_mobile.data.remote.dto.CountryMetricsDto
import com.example.azimuth_mobile.data.remote.dto.EconomyHistoryPointDto
import com.example.azimuth_mobile.data.remote.dto.EconomyResponseDto
import com.example.azimuth_mobile.data.remote.dto.FavoriteCountryDto
import com.example.azimuth_mobile.data.remote.dto.FavoriteFolderDto
import com.example.azimuth_mobile.data.remote.dto.NewsArticleDto
import com.example.azimuth_mobile.data.remote.dto.PreferenceDto
import com.example.azimuth_mobile.data.remote.dto.RecommendationCriterionExplanationDto
import com.example.azimuth_mobile.data.remote.dto.RecommendationDto
import com.example.azimuth_mobile.data.remote.dto.RecommendationExplanationDto
import com.example.azimuth_mobile.data.remote.dto.RecommendationTemperatureExplanationDto
import com.example.azimuth_mobile.data.remote.dto.TemperaturePreferenceDto
import com.example.azimuth_mobile.data.remote.dto.UserPreferencesResponseDto
import com.example.azimuth_mobile.domain.model.AuthToken
import com.example.azimuth_mobile.domain.model.Country
import com.example.azimuth_mobile.domain.model.CountryCurrencyRate
import com.example.azimuth_mobile.domain.model.CountryDetails
import com.example.azimuth_mobile.domain.model.CountryEconomy
import com.example.azimuth_mobile.domain.model.CountryListItem
import com.example.azimuth_mobile.domain.model.CountryMetrics
import com.example.azimuth_mobile.domain.model.EconomicHistoryPoint
import com.example.azimuth_mobile.domain.model.EconomicIndicatorDetail
import com.example.azimuth_mobile.domain.model.FavoriteCountry
import com.example.azimuth_mobile.domain.model.FavoriteFolder
import com.example.azimuth_mobile.domain.model.NewsArticle
import com.example.azimuth_mobile.domain.model.Preference
import com.example.azimuth_mobile.domain.model.Recommendation
import com.example.azimuth_mobile.domain.model.RecommendationCriterionExplanation
import com.example.azimuth_mobile.domain.model.RecommendationExplanation
import com.example.azimuth_mobile.domain.model.RecommendationTemperatureExplanation
import com.example.azimuth_mobile.domain.model.TemperaturePreference
import com.example.azimuth_mobile.domain.model.UserPreferences

// CountryListItem
/**
 * Преобразует DTO элемента каталога в доменную модель [CountryListItem].
 */
fun CountryListItemDto.toDomain(): CountryListItem = CountryListItem(
    country = Country(
        id = id,
        name = name,
        code = code,
        capital = capital,
        region = region,
        flagUrl = BackendConfig.resolveAssetUrl(flagUrl)
    ),
    metrics = metrics?.toDomain(),
    metricsYear = metricsYear
)

// CountryMetrics
/**
 * Преобразует DTO метрик страны в доменную модель [CountryMetrics].
 */
fun CountryMetricsDto.toDomain(): CountryMetrics = CountryMetrics(
    costOfLiving = costOfLiving,
    rentIndex = rentIndex,
    safety = safety,
    healthCare = healthcare,
    pollution = pollution,
    qualityOfLife = qualityOfLife,
    climate = climate,
    purchasingPower = purchasingPower,
    propertyPriceToIncome = propertyPriceToIncome,
    visaScore = visaScore,
    internetSpeed = internetSpeed,
    traffic = traffic,
    costOfLivingPlusRent = costOfLivingPlusRent,
    hdi = hdi,
    purchasingPowerRank = purchasingPowerRank,
    purchasingPowerRankTotal = purchasingPowerRankTotal,
    hdiRank = hdiRank,
    hdiRankTotal = hdiRankTotal,
    hdiCategory = hdiCategory
)

// CountryDetail
/**
 * Преобразует DTO подробной карточки в доменную модель [CountryDetails].
 */
fun CountryDetailResponseDto.toDomain(): CountryDetails = CountryDetails(
    country = Country(
        id = id,
        name = name,
        code = code,
        capital = capital,
        region = region,
        flagUrl = BackendConfig.resolveAssetUrl(flagUrl),
        latitude = latitude,
        longitude = longitude
    ),
    metrics = metrics?.toDomain(),
    economicIndicators = economicIndicators?.mapValues { (_, detail) ->
        EconomicIndicatorDetail(
            value = detail.value,
            year = detail.year,
            source = detail.source
        )
    },
    news = news?.map { it.toDomain() },
    population = population,
    languages = languages,
    timezone = timezone,
    metricsYear = metricsYear
)

/**
 * Преобразует DTO точки истории в доменную модель [EconomicHistoryPoint].
 */
fun EconomyHistoryPointDto.toDomain(): EconomicHistoryPoint = EconomicHistoryPoint(
    year = year,
    gdpPerCapita = gdpPerCapita,
    inflation = inflation,
    unemployment = unemployment
)

/**
 * Преобразует DTO экономики страны в доменную модель [CountryEconomy].
 */
fun EconomyResponseDto.toDomainEconomy(): CountryEconomy = CountryEconomy(
    countryId = countryId,
    year = year,
    gdpPerCapita = gdpPerCapita,
    inflation = inflation,
    unemployment = unemployment,
    history = history.orEmpty().map { it.toDomain() },
    isEstimate = isEstimate
)

// NewsArticle
/**
 * Преобразует DTO новости в доменную модель [NewsArticle].
 */
fun NewsArticleDto.toDomain(): NewsArticle = NewsArticle(
    title = title,
    description = description,
    url = url,
    category = category,
    publishedAt = publishedAt,
    source = source
)

// CountryListItem → CountryEntity (для кэширования)
/**
 * Преобразует DTO элемента каталога в Room-сущность [CountryEntity] для кэширования.
 */
fun CountryListItemDto.toEntity(): CountryEntity = CountryEntity(
    id = id,
    name = name,
    code = code,
    capital = capital,
    region = region,
    flagUrl = flagUrl,
    costOfLiving = metrics?.costOfLiving,
    rentIndex = metrics?.rentIndex,
    safety = metrics?.safety,
    healthcare = metrics?.healthcare,
    pollution = metrics?.pollution,
    qualityOfLife = metrics?.qualityOfLife,
    climate = metrics?.climate,
    purchasingPower = metrics?.purchasingPower,
    propertyPriceToIncome = metrics?.propertyPriceToIncome,
    visaScore = metrics?.visaScore,
    internetSpeed = metrics?.internetSpeed,
    costOfLivingPlusRent = metrics?.costOfLivingPlusRent,
    hdi = metrics?.hdi,
    metricsYear = metricsYear
)

// CountryEntity → CountryListItem (из кэша)
/**
 * Преобразует Room-сущность [CountryEntity] в элемент каталога [CountryListItem].
 */
fun CountryEntity.toDomainListItem(): CountryListItem = CountryListItem(
    country = Country(
        id = id,
        name = name,
        code = code,
        capital = capital,
        region = region,
        flagUrl = BackendConfig.resolveAssetUrl(flagUrl),
        latitude = latitude,
        longitude = longitude
    ),
    metricsYear = metricsYear,
    metrics = CountryMetrics(
        costOfLiving = costOfLiving,
        rentIndex = rentIndex,
        safety = safety,
        healthCare = healthcare,
        pollution = pollution,
        qualityOfLife = qualityOfLife,
        climate = climate,
        purchasingPower = purchasingPower,
        propertyPriceToIncome = propertyPriceToIncome,
        visaScore = visaScore,
        internetSpeed = internetSpeed,
        costOfLivingPlusRent = costOfLivingPlusRent,
        hdi = hdi
    )
)

// FavoriteCountry
/**
 * Преобразует DTO избранной страны в доменную модель [FavoriteCountry].
 */
fun FavoriteCountryDto.toDomain(): FavoriteCountry = FavoriteCountry(
    id = id,
    name = name,
    code = code,
    capital = capital,
    flagUrl = BackendConfig.resolveAssetUrl(flagUrl).orEmpty(),
    addedAt = addedAt,
    region = region
)

/**
 * Преобразует Room-сущность избранного в доменную модель [FavoriteCountry].
 */
fun FavoriteEntity.toDomain(): FavoriteCountry = FavoriteCountry(
    id = countryId,
    name = name,
    code = code,
    capital = capital,
    flagUrl = BackendConfig.resolveAssetUrl(flagUrl).orEmpty(),
    addedAt = addedAt
)

/**
 * Преобразует DTO папки избранного в доменную модель [FavoriteFolder].
 */
fun FavoriteFolderDto.toDomain(): FavoriteFolder = FavoriteFolder(
    id = id,
    name = name,
    countries = countries.map { it.toDomain() },
    createdAt = createdAt.orEmpty()
)

/**
 * Преобразует DTO папки в Room-сущность [FavoriteFolderEntity].
 */
fun FavoriteFolderDto.toFolderEntity(): FavoriteFolderEntity = FavoriteFolderEntity(
    id = id,
    name = name,
    createdAt = createdAt.orEmpty()
)

/**
 * Преобразует страны DTO папки в Room-сущности [FavoriteFolderCountryEntity].
 */
fun FavoriteFolderDto.toCountryEntities(): List<FavoriteFolderCountryEntity> =
    countries.map { country ->
        FavoriteFolderCountryEntity(
            folderId = id,
            countryId = country.id,
            name = country.name,
            code = country.code,
            capital = country.capital,
            region = country.region,
            flagUrl = country.flagUrl,
            addedAt = country.addedAt
        )
    }

/**
 * Преобразует Room-сущность папки и её стран в доменную модель [FavoriteFolder].
 */
fun FavoriteFolderEntity.toDomain(countries: List<FavoriteFolderCountryEntity>): FavoriteFolder =
    FavoriteFolder(
        id = id,
        name = name,
        createdAt = createdAt,
        countries = countries.map { country ->
            FavoriteCountry(
                id = country.countryId,
                name = country.name,
                code = country.code,
                capital = country.capital,
                flagUrl = BackendConfig.resolveAssetUrl(country.flagUrl).orEmpty(),
                addedAt = country.addedAt,
                region = country.region
            )
        }
    )

// Recommendation
/**
 * Преобразует DTO рекомендации в доменную модель [Recommendation].
 */
fun RecommendationDto.toDomain(): Recommendation = Recommendation(
    countryId = countryId,
    name = name,
    score = score,
    breakdown = breakdown,
    confidence = confidence,
    explanation = explanation?.toDomain()
)

private fun RecommendationExplanationDto.toDomain(): RecommendationExplanation =
    RecommendationExplanation(
        criteria = criteria.map { it.toDomain() },
        temperature = temperature?.toDomain(),
        summary = summary
    )

private fun RecommendationCriterionExplanationDto.toDomain(): RecommendationCriterionExplanation =
    RecommendationCriterionExplanation(
        metricKey = metricKey,
        group = group,
        rawValue = rawValue,
        normalizedScore = normalizedScore,
        priority = priority,
        weight = weight,
        direction = direction,
        weightedLogContribution = weightedLogContribution
    )

private fun RecommendationTemperatureExplanationDto.toDomain(): RecommendationTemperatureExplanation =
    RecommendationTemperatureExplanation(
        target = target,
        fit = fit,
        weight = weight
    )

// Preference
/**
 * Преобразует доменное предпочтение в DTO [PreferenceDto].
 */
fun Preference.toDto(): PreferenceDto = PreferenceDto(
    metric = metric,
    priority = priority,
    enabled = enabled
)

/**
 * Преобразует DTO предпочтения в доменную модель [Preference].
 */
fun PreferenceDto.toDomain(): Preference = Preference(
    metric = metric,
    priority = priority,
    enabled = enabled
)

// TemperaturePreference
/**
 * Преобразует температурное предпочтение в DTO [TemperaturePreferenceDto].
 */
fun TemperaturePreference.toDto(): TemperaturePreferenceDto = TemperaturePreferenceDto(
    target = target,
    enabled = enabled
)

/**
 * Преобразует DTO температурного предпочтения в доменную модель [TemperaturePreference].
 */
fun TemperaturePreferenceDto.toDomain(): TemperaturePreference = TemperaturePreference(
    target = target,
    enabled = enabled
)

// CurrencyRate
/**
 * Преобразует DTO курса валюты в доменную модель [CountryCurrencyRate].
 */
fun CountryCurrencyRateResponseDto.toDomain(): CountryCurrencyRate = CountryCurrencyRate(
    country = country,
    currencyCode = currencyCode,
    rateToUsd = rateToUsd
)

// UserPreferences
/**
 * Преобразует DTO предпочтений пользователя в доменную модель [UserPreferences].
 */
fun UserPreferencesResponseDto.toDomain(): UserPreferences = UserPreferences(
    preferences = preferences.map { it.toDomain() },
    temperaturePreference = temperaturePreference?.toDomain(),
    updatedAt = updatedAt
)

// AuthToken
/**
 * Преобразует DTO ответа аутентификации в доменную модель [AuthToken].
 */
fun AuthResponseDto.toDomain(): AuthToken = AuthToken(
    accessToken = accessToken,
    tokenType = tokenType,
    expiresIn = expiresIn,
    userId = userId
)
