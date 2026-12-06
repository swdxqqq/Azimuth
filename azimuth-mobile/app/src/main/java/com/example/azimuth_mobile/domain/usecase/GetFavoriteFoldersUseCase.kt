package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.UserRepository
import javax.inject.Inject

class GetFavoriteFoldersUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke() = repository.getFavoriteFolders()
}
