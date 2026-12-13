package com.example.azimuth_mobile

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.example.azimuth_mobile.data.di.AppSettingsRepositoryModule
import com.example.azimuth_mobile.data.di.DataStoreModule
import com.example.azimuth_mobile.data.di.RepositoryModule
import com.example.azimuth_mobile.data.di.SimilarityModule
import com.example.azimuth_mobile.domain.model.AppSettings
import com.example.azimuth_mobile.domain.model.CountrySimilarityResult
import com.example.azimuth_mobile.domain.model.PagedResult
import com.example.azimuth_mobile.domain.model.RecommendationResult
import com.example.azimuth_mobile.domain.model.SimilarityCountryIdentity
import com.example.azimuth_mobile.domain.model.UserPreferences
import com.example.azimuth_mobile.domain.repository.AppSettingsRepository
import com.example.azimuth_mobile.domain.repository.AuthRepository
import com.example.azimuth_mobile.domain.repository.CountryRepository
import com.example.azimuth_mobile.domain.repository.CurrentCountryRepository
import com.example.azimuth_mobile.domain.repository.DataRepository
import com.example.azimuth_mobile.domain.repository.RecommendationRepository
import com.example.azimuth_mobile.domain.repository.SimilarityRepository
import com.example.azimuth_mobile.domain.repository.UserRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.io.File
import javax.inject.Singleton

object TestFakes {
    val country = FakeCountryRepository()
    val user = FakeUserRepository()
    val data = FakeDataRepository()
    val auth = FakeAuthRepository()
    val similarity = FakeSimilarityRepository()
    val recommendation = FakeRecommendationRepository()
    val currentCountry = FakeCurrentCountryRepository()
    val appSettings = FakeAppSettingsRepository()

    fun reset() {
        country.calls.clear()
        country.countriesResult = PagedResult(items = emptyList(), total = 0, page = 1)
        country.countriesError = null
        country.detailResult = null
        country.detailError = null
        country.detailCalls.clear()

        user.favoritesError = null
        user.getFavoritesCalled = false
        user.getFavoriteFoldersCalled = false
        user.getPreferencesCalled = false
        user.favoriteIds.clear()
        user.addedFavoriteIds.clear()
        user.removedFavoriteIds.clear()
        user.foldersError = null
        user.folders.clear()
        user.createdFolderNames.clear()
        user.createFolderError = null
        user.updatedFolders.clear()
        user.deletedFolderIds.clear()
        user.folderCountryAdds.clear()
        user.folderCountryRemoves.clear()
        user.preferences = UserPreferences(preferences = emptyList(), temperaturePreference = null, updatedAt = null)
        user.updatePreferencesCalls.clear()

        data.currencyResult = null
        data.currencyError = null
        data.currencyCalls.clear()
        data.economyResult = null
        data.economyError = null
        data.economyCalls.clear()
        data.newsResult = emptyList()
        data.newsError = null
        data.newsCalls.clear()

        auth.logins.clear()
        auth.registrations.clear()
        auth.error = null
        auth.email = "user@example.com"

        similarity.result = CountrySimilarityResult(
            referenceCountry = SimilarityCountryIdentity(
                id = 1,
                name = "Switzerland",
                capital = "Bern",
                code = "CH",
                region = "Europe",
                flagUrl = ""
            ),
            metricsYear = 2026,
            results = emptyList(),
            disclaimer = ""
        )
        similarity.error = null
        similarity.calls.clear()

        recommendation.result = RecommendationResult(
            recommendations = emptyList(),
            algorithm = "geometric_mean",
            parameters = emptyMap()
        )
        recommendation.error = null
        recommendation.calls.clear()

        currentCountry.code = "CH"
        currentCountry.error = null
        currentCountry.calls.clear()

        appSettings.settings.value = AppSettings()
        appSettings.languageCalls.clear()
        appSettings.themeCalls.clear()
    }

    fun seedCatalog() {
        country.countriesResult = PagedResult(
            items = (1..3).map { TestData.listItem(it) },
            total = 3,
            page = 1
        )
    }
}

@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [
        RepositoryModule::class,
        SimilarityModule::class,
        AppSettingsRepositoryModule::class,
        DataStoreModule::class
    ]
)
object TestAppModule {

    @Provides
    @Singleton
    fun provideCountryRepository(): CountryRepository = TestFakes.country

    @Provides
    @Singleton
    fun provideUserRepository(): UserRepository = TestFakes.user

    @Provides
    @Singleton
    fun provideDataRepository(): DataRepository = TestFakes.data

    @Provides
    @Singleton
    fun provideAuthRepository(): AuthRepository = TestFakes.auth

    @Provides
    @Singleton
    fun provideRecommendationRepository(): RecommendationRepository = TestFakes.recommendation

    @Provides
    @Singleton
    fun provideSimilarityRepository(): SimilarityRepository = TestFakes.similarity

    @Provides
    @Singleton
    fun provideCurrentCountryRepository(): CurrentCountryRepository = TestFakes.currentCountry

    @Provides
    @Singleton
    fun provideAppSettingsRepository(): AppSettingsRepository = TestFakes.appSettings

    @Provides
    @Singleton
    fun provideAuthDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test_auth_${System.nanoTime()}.preferences_pb") }
        )
}
