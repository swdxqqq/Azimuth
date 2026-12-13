package com.example.azimuth_mobile.data.di

import com.example.azimuth_mobile.data.repository.CurrentCountryRepositoryImpl
import com.example.azimuth_mobile.data.repository.SimilarityRepositoryImpl
import com.example.azimuth_mobile.domain.repository.CurrentCountryRepository
import com.example.azimuth_mobile.domain.repository.SimilarityRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt-модуль, связывающий репозитории сходства стран и текущей страны с реализациями.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class SimilarityModule {
    /** Связывает [SimilarityRepository] с [SimilarityRepositoryImpl]. */
    @Binds
    @Singleton
    abstract fun bindSimilarityRepository(
        implementation: SimilarityRepositoryImpl
    ): SimilarityRepository

    /** Связывает [CurrentCountryRepository] с [CurrentCountryRepositoryImpl]. */
    @Binds
    @Singleton
    abstract fun bindCurrentCountryRepository(
        implementation: CurrentCountryRepositoryImpl
    ): CurrentCountryRepository
}
