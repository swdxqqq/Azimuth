package com.example.azimuth_mobile.presentation.profile

import com.example.azimuth_mobile.FakeAppSettingsRepository
import com.example.azimuth_mobile.FakeAuthRepository
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.data.local.datastore.AuthTokenStore
import com.example.azimuth_mobile.domain.model.AppLanguage
import com.example.azimuth_mobile.domain.model.AppSettings
import com.example.azimuth_mobile.domain.model.AppTheme
import com.example.azimuth_mobile.domain.usecase.GetCurrentUserEmailUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private lateinit var tokenStore: AuthTokenStore
    private lateinit var fakeAuth: FakeAuthRepository
    private lateinit var fakeSettings: FakeAppSettingsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        tokenStore = mockk(relaxed = true)
        fakeAuth = FakeAuthRepository()
        fakeSettings = FakeAppSettingsRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): ProfileViewModel = ProfileViewModel(
        tokenStore = tokenStore,
        getCurrentUserEmail = GetCurrentUserEmailUseCase(fakeAuth),
        appSettingsRepository = fakeSettings
    )

    @Test
    fun initLoadsEmailFromTokenStore() = runTest {
        coEvery { tokenStore.getEmail() } returns "stored@example.com"

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("stored@example.com", viewModel.uiState.value.email)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun blankStoredEmailFallsBackToRepository() = runTest {
        coEvery { tokenStore.getEmail() } returns "   "

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("user@example.com", viewModel.uiState.value.email)
    }

    @Test
    fun missingStoredEmailFallsBackToRepository() = runTest {
        coEvery { tokenStore.getEmail() } returns null

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("user@example.com", viewModel.uiState.value.email)
    }

    @Test
    fun settingsFlowCollectedIntoState() = runTest {
        fakeSettings.settings.value = AppSettings(language = AppLanguage.RUSSIAN, theme = AppTheme.DARK)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val settings = viewModel.uiState.value.settings
        assertEquals(AppLanguage.RUSSIAN, settings.language)
        assertEquals(AppTheme.DARK, settings.theme)
    }

    @Test
    fun setLanguageDelegatesToRepository() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.setLanguage(AppLanguage.RUSSIAN)
        advanceUntilIdle()

        assertEquals(listOf(AppLanguage.RUSSIAN), fakeSettings.languageCalls)
    }

    @Test
    fun setThemeDelegatesToRepository() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.setTheme(AppTheme.DARK)
        advanceUntilIdle()

        assertEquals(listOf(AppTheme.DARK), fakeSettings.themeCalls)
    }

    @Test
    fun logoutClearsSessionAndMarksLoggedOut() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.logout()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.hasLoggedOut)
        assertFalse(state.isLoggingOut)
        coVerify { tokenStore.clear() }
    }

    @Test
    fun logoutFailureSetsError() = runTest {
        coEvery { tokenStore.clear() } throws IllegalStateException("clear failed")

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.logout()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.hasLoggedOut)
        assertFalse(state.isLoggingOut)
        assertEquals(R.string.sign_out_failed, state.error)
    }
}
