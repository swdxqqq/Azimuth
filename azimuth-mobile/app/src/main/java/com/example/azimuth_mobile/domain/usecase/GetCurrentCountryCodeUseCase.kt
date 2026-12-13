package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.CurrentCountryRepository
import javax.inject.Inject

/**
 * Определяет код текущей страны пользователя.
 */
class GetCurrentCountryCodeUseCase @Inject constructor(
    private val repository: CurrentCountryRepository
) {
    /** Возвращает двухбуквенный код страны, в которой находится пользователь. */
    suspend operator fun invoke(): String = repository.getCurrentCountryCode()
}
