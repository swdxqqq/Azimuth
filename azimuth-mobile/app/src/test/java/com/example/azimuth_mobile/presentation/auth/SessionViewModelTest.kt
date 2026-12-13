package com.example.azimuth_mobile.presentation.auth

import com.example.azimuth_mobile.data.local.datastore.AuthTokenStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {

    private lateinit var tokenStore: AuthTokenStore

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        tokenStore = mockk()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun validSessionAuthenticatesUser() = runTest {
        coEvery { tokenStore.hasValidSession() } returns true

        val viewModel = SessionViewModel(tokenStore)

        val state = viewModel.uiState.value
        assertFalse(state.isChecking)
        assertTrue(state.isAuthenticated)
    }

    @Test
    fun missingOrExpiredSessionRoutesToAuth() = runTest {
        // hasValidSession itself clears an expired session from the local store.
        coEvery { tokenStore.hasValidSession() } returns false

        val viewModel = SessionViewModel(tokenStore)

        val state = viewModel.uiState.value
        assertFalse(state.isChecking)
        assertFalse(state.isAuthenticated)
    }

    @Test
    fun storeFailureStillCompletesCheck() = runTest {
        coEvery { tokenStore.hasValidSession() } throws IllegalStateException("store failure")

        val viewModel = SessionViewModel(tokenStore)

        val state = viewModel.uiState.value
        assertFalse(state.isChecking)
        assertFalse(state.isAuthenticated)
        coVerify(exactly = 1) { tokenStore.hasValidSession() }
    }
}
