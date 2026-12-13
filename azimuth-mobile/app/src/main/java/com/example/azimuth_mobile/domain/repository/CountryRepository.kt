package com.example.azimuth_mobile.domain.repository

import com.example.azimuth_mobile.domain.model.CountryDetails
import com.example.azimuth_mobile.domain.model.CountryListItem
import com.example.azimuth_mobile.domain.model.PagedResult

/**
 * Источник данных о странах: каталог и подробная карточка.
 */
interface CountryRepository {
    /** Возвращает страницу стран с метриками, опционально отфильтрованную по региону. */
    suspend fun getCountries(page: Int, limit: Int, region: String?): PagedResult<CountryListItem>

    /** Возвращает подробную информацию о стране по её идентификатору. */
    suspend fun getCountryDetail(id: Int): CountryDetails
}
