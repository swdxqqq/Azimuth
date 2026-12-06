package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.CurrentCountryRepository
import javax.inject.Inject

class GetCurrentCountryCodeUseCase @Inject constructor(
    private val repository: CurrentCountryRepository
) {
    suspend operator fun invoke(): String = repository.getCurrentCountryCode()
}
