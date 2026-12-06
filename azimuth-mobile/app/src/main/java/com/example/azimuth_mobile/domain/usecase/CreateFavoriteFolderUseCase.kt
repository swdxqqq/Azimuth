package com.example.azimuth_mobile.domain.usecase

import com.example.azimuth_mobile.domain.repository.UserRepository
import javax.inject.Inject

class CreateFavoriteFolderUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(name: String) = repository.createFavoriteFolder(name.trim())
}
