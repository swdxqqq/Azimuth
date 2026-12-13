package com.example.azimuth_mobile.presentation.auth

import com.example.azimuth_mobile.FakeAuthRepository
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.domain.usecase.LoginUseCase
import com.example.azimuth_mobile.domain.usecase.RegisterUseCase
import com.example.azimuth_mobile.testutil.httpError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private lateinit var fakeAuth: FakeAuthRepository
    private lateinit var viewModel: AuthViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        fakeAuth = FakeAuthRepository()
        viewModel = AuthViewModel(LoginUseCase(fakeAuth), RegisterUseCase(fakeAuth))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onEmailChangedUpdatesStateAndClearsError() {
        viewModel.onEmailChanged("user@example.com")

        assertEquals("user@example.com", viewModel.uiState.value.email)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun onPasswordChangedClearsError() {
        viewModel.submit()
        val error = viewModel.uiState.value.error
        assertTrue(error != null)

        viewModel.onPasswordChanged("password123")

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun toggleModeSwitchesRegisterAndClearsError() {
        assertFalse(viewModel.uiState.value.isRegister)

        viewModel.toggleMode()

        assertTrue(viewModel.uiState.value.isRegister)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun submitShowsErrorForInvalidEmail() {
        viewModel.onEmailChanged("invalid-email")
        viewModel.onPasswordChanged("password123")

        viewModel.submit()

        assertEquals(R.string.auth_invalid_email, viewModel.uiState.value.error)
        assertTrue(fakeAuth.logins.isEmpty())
        assertTrue(fakeAuth.registrations.isEmpty())
    }

    @Test
    fun submitShowsErrorForBlankPassword() {
        viewModel.onEmailChanged("user@example.com")
        viewModel.onPasswordChanged("")

        viewModel.submit()

        assertEquals(R.string.auth_password_required, viewModel.uiState.value.error)
        assertTrue(fakeAuth.logins.isEmpty())
    }

    @Test
    fun submitShowsErrorForShortRegisterPassword() {
        viewModel.toggleMode()
        viewModel.onEmailChanged("user@example.com")
        viewModel.onPasswordChanged("short")

        viewModel.submit()

        assertEquals(R.string.auth_password_too_short, viewModel.uiState.value.error)
        assertTrue(fakeAuth.registrations.isEmpty())
    }

    @Test
    fun submitSuccessCallsLoginWithTrimmedEmail() = runTest {
        viewModel.onEmailChanged("  user@example.com  ")
        viewModel.onPasswordChanged("password123")

        viewModel.submit()

        val state = viewModel.uiState.value
        assertTrue(state.isAuthenticated)
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(listOf("user@example.com" to "password123"), fakeAuth.logins)
    }

    @Test
    fun submitSuccessCallsRegisterInRegisterMode() = runTest {
        viewModel.toggleMode()
        viewModel.onEmailChanged("user@example.com")
        viewModel.onPasswordChanged("password123")

        viewModel.submit()

        val state = viewModel.uiState.value
        assertTrue(state.isAuthenticated)
        assertTrue(fakeAuth.logins.isEmpty())
        assertEquals(listOf("user@example.com" to "password123"), fakeAuth.registrations)
    }

    @Test
    fun submitMapsIoExceptionToNoInternet() = runTest {
        fakeAuth.error = IOException("offline")
        viewModel.onEmailChanged("user@example.com")
        viewModel.onPasswordChanged("password123")

        viewModel.submit()

        assertEquals(R.string.auth_no_internet, viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isAuthenticated)
    }

    @Test
    fun submitMapsHttp401ToInvalidCredentials() = runTest {
        fakeAuth.error = httpError(401)
        viewModel.onEmailChanged("user@example.com")
        viewModel.onPasswordChanged("password123")

        viewModel.submit()

        assertEquals(R.string.auth_invalid_credentials, viewModel.uiState.value.error)
    }

    @Test
    fun submitMapsHttp409ToAccountExists() = runTest {
        fakeAuth.error = httpError(409)
        viewModel.onEmailChanged("user@example.com")
        viewModel.onPasswordChanged("password123")

        viewModel.submit()

        assertEquals(R.string.auth_account_exists, viewModel.uiState.value.error)
    }

    @Test
    fun submitMapsHttp422ToInvalidForm() = runTest {
        fakeAuth.error = httpError(422)
        viewModel.onEmailChanged("user@example.com")
        viewModel.onPasswordChanged("password123")

        viewModel.submit()

        assertEquals(R.string.auth_invalid_form, viewModel.uiState.value.error)
    }

    @Test
    fun submitMapsOtherHttpErrorsToRequestFailed() = runTest {
        fakeAuth.error = httpError(500)
        viewModel.onEmailChanged("user@example.com")
        viewModel.onPasswordChanged("password123")

        viewModel.submit()

        assertEquals(R.string.auth_request_failed, viewModel.uiState.value.error)
    }

    @Test
    fun submitMapsGenericExceptionToRequestFailed() = runTest {
        fakeAuth.error = IllegalStateException("boom")
        viewModel.onEmailChanged("user@example.com")
        viewModel.onPasswordChanged("password123")

        viewModel.submit()

        assertEquals(R.string.auth_request_failed, viewModel.uiState.value.error)
    }
}
