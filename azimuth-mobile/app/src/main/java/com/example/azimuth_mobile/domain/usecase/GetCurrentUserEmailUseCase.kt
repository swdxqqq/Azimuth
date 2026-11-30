package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.AuthRepository
import javax.inject.Inject

class GetCurrentUserEmailUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): String = repository.getCurrentUserEmail()
}
