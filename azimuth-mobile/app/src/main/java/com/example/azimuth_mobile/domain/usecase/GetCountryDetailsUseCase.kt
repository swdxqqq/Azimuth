package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.model.CountryDetails
import com.example.azimuth_mobile.domain.repository.CountryRepository
import javax.inject.Inject

/**
 * Загружает подробную информацию о стране.
 */
class GetCountryDetailsUseCase @Inject constructor(
    private val repository: CountryRepository
) {
    /** Возвращает подробности страны с идентификатором [id]. */
    suspend operator fun invoke(id: Int): CountryDetails {
        return repository.getCountryDetail(id)
    }
}
