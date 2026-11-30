package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.model.CountryEconomy
import com.example.azimuth_mobile.domain.repository.DataRepository
import javax.inject.Inject

class GetCountryEconomyUseCase @Inject constructor(
    private val repository: DataRepository
) {
    suspend operator fun invoke(countryName: String): CountryEconomy =
        repository.getCountryEconomy(countryName)
}
