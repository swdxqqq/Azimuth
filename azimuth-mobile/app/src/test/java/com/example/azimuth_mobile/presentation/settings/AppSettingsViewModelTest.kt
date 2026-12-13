package com.example.azimuth_mobile.presentation.settings

import app.cash.turbine.test
import com.example.azimuth_mobile.FakeAppSettingsRepository
import com.example.azimuth_mobile.domain.model.AppLanguage
import com.example.azimuth_mobile.domain.model.AppSettings
import com.example.azimuth_mobile.domain.model.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppSettingsViewModelTest {

    private lateinit var fakeSettings: FakeAppSettingsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        fakeSettings = FakeAppSettingsRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun settingsEmitsInitialAndUpdatedValues() = runTest {
        val viewModel = AppSettingsViewModel(fakeSettings)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            // drop(1) skips the nullable initial value produced by stateIn.
            viewModel.settings.drop(1).test {
                assertEquals(AppSettings(), awaitItem())
                fakeSettings.setLanguage(AppLanguage.RUSSIAN)
                assertEquals(
                    AppSettings(language = AppLanguage.RUSSIAN, theme = AppTheme.SYSTEM),
                    awaitItem()
                )
            }
        }
        advanceUntilIdle()
    }

    @Test
    fun setLanguageDelegatesToRepository() = runTest {
        val viewModel = AppSettingsViewModel(fakeSettings)

        viewModel.setLanguage(AppLanguage.RUSSIAN)
        advanceUntilIdle()

        assertEquals(listOf(AppLanguage.RUSSIAN), fakeSettings.languageCalls)
    }

    @Test
    fun setThemeDelegatesToRepository() = runTest {
        val viewModel = AppSettingsViewModel(fakeSettings)

        viewModel.setTheme(AppTheme.DARK)
        advanceUntilIdle()

        assertEquals(listOf(AppTheme.DARK), fakeSettings.themeCalls)
    }
}
