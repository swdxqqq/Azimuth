package com.example.azimuth_mobile.presentation.similarity

import com.example.azimuth_mobile.FakeCurrentCountryRepository
import com.example.azimuth_mobile.FakeSimilarityRepository
import com.example.azimuth_mobile.domain.usecase.FindSimilarCountriesUseCase
import com.example.azimuth_mobile.domain.usecase.GetCurrentCountryCodeUseCase
import com.example.azimuth_mobile.testutil.httpError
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SimilarityViewModelTest {

    private lateinit var fakeSimilarity: FakeSimilarityRepository
    private lateinit var fakeCurrentCountry: FakeCurrentCountryRepository
    private lateinit var viewModel: SimilarityViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        fakeSimilarity = FakeSimilarityRepository()
        fakeCurrentCountry = FakeCurrentCountryRepository()
        viewModel = SimilarityViewModel(
            findSimilarCountries = FindSimilarCountriesUseCase(fakeSimilarity),
            getCurrentCountryCode = GetCurrentCountryCodeUseCase(fakeCurrentCountry)
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadCountrySuccessSetsResult() = runTest {
        viewModel.loadCountry("CH")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.result)
        assertEquals("CH", state.result?.referenceCountry?.code)
        assertNull(state.error)
        assertFalse(state.isLoading)
        assertEquals(listOf("CH" to 5), fakeSimilarity.calls)
    }

    @Test
    fun loadCountryUnavailableOnHttp404() = runTest {
        fakeSimilarity.error = httpError(404)

        viewModel.loadCountry("XX")
        advanceUntilIdle()

        assertEquals(SimilarityError.COUNTRY_UNAVAILABLE, viewModel.uiState.value.error)
    }

    @Test
    fun loadCountryUnavailableOnHttp422() = runTest {
        fakeSimilarity.error = httpError(422)

        viewModel.loadCountry("XX")
        advanceUntilIdle()

        assertEquals(SimilarityError.COUNTRY_UNAVAILABLE, viewModel.uiState.value.error)
    }

    @Test
    fun loadCountryNetworkOnOtherHttp() = runTest {
        fakeSimilarity.error = httpError(500)

        viewModel.loadCountry("CH")
        advanceUntilIdle()

        assertEquals(SimilarityError.NETWORK, viewModel.uiState.value.error)
    }

    @Test
    fun loadCountryNetworkOnIoException() = runTest {
        fakeSimilarity.error = IOException("offline")

        viewModel.loadCountry("CH")
        advanceUntilIdle()

        assertEquals(SimilarityError.NETWORK, viewModel.uiState.value.error)
    }

    @Test
    fun loadCountryGeneralOnOtherErrors() = runTest {
        fakeSimilarity.error = IllegalStateException("boom")

        viewModel.loadCountry("CH")
        advanceUntilIdle()

        assertEquals(SimilarityError.GENERAL, viewModel.uiState.value.error)
    }

    @Test
    fun loadCurrentCountryUsesRepositoryCode() = runTest {
        viewModel.loadCurrentCountry()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.result)
        assertNull(state.error)
        assertEquals("CH", state.result?.referenceCountry?.code)
        assertEquals(1, fakeCurrentCountry.calls.size)
    }

    @Test
    fun loadCurrentCountryPermissionDenied() = runTest {
        fakeCurrentCountry.error = SecurityException("no permission")

        viewModel.loadCurrentCountry()
        advanceUntilIdle()

        assertEquals(SimilarityError.LOCATION_PERMISSION, viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.result)
    }

    @Test
    fun loadCurrentCountryUnavailableOnIo() = runTest {
        fakeCurrentCountry.error = IOException("offline")

        viewModel.loadCurrentCountry()
        advanceUntilIdle()

        assertEquals(SimilarityError.LOCATION_UNAVAILABLE, viewModel.uiState.value.error)
    }

    @Test
    fun onLocationPermissionDeniedSetsError() = runTest {
        viewModel.loadCountry("CH")
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.result)

        viewModel.onLocationPermissionDenied()

        val state = viewModel.uiState.value
        assertEquals(SimilarityError.LOCATION_PERMISSION, state.error)
        assertNull(state.result)
        assertFalse(state.isLoading)
    }
}
