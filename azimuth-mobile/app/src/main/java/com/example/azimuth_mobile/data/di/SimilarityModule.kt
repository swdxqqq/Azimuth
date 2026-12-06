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

@Module
@InstallIn(SingletonComponent::class)
abstract class SimilarityModule {
    @Binds
    @Singleton
    abstract fun bindSimilarityRepository(
        implementation: SimilarityRepositoryImpl
    ): SimilarityRepository

    @Binds
    @Singleton
    abstract fun bindCurrentCountryRepository(
        implementation: CurrentCountryRepositoryImpl
    ): CurrentCountryRepository
}
