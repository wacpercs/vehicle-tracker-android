package com.autometric.app.ui.garage

import app.cash.turbine.test
import com.autometric.app.domain.model.CacheStats
import com.autometric.app.domain.model.UserPreferences
import com.autometric.app.domain.model.Vehicle
import com.autometric.app.domain.model.VehicleMake
import com.autometric.app.domain.model.VehicleStatistics
import com.autometric.app.domain.model.VehicleSummary
import com.autometric.app.domain.repository.GarageRepository
import com.autometric.app.domain.repository.VehicleCatalogRepository
import com.autometric.app.domain.util.AppResult
import com.autometric.app.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GarageViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var garageRepository: GarageRepository
    private lateinit var catalogRepository: VehicleCatalogRepository

    private val sampleSummary = VehicleSummary(
        vehicle = Vehicle(
            id = 10L,
            make = "BMW",
            model = "X5",
            year = 2019,
            initialOdometerKm = 40_000,
            currentOdometerKm = 42_500
        ),
        statistics = VehicleStatistics(
            totalTrackedDistanceKm = 2_500,
            totalFuelCost = 15_000.0
        )
    )

    @Before
    fun setUp() {
        garageRepository = mockk(relaxed = true)
        catalogRepository = mockk(relaxed = true)

        every { garageRepository.observeVehicleSummaries() } returns flowOf(listOf(sampleSummary))
        every { catalogRepository.observeUserPreferences() } returns flowOf(UserPreferences())
        every { catalogRepository.observeCacheStats() } returns flowOf(CacheStats(makesCount = 50))
        every { catalogRepository.observeMakes(any()) } returns flowOf(
            AppResult.Success(listOf(VehicleMake(452, "BMW")), isFromCache = false)
        )
    }

    @Test
    fun `uiState reflects garage vehicles and aggregated stats`() = runTest {
        val viewModel = GarageViewModel(garageRepository, catalogRepository)

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(1, state.vehicles.size)
            assertEquals("BMW", state.vehicles.first().vehicle.make)
            assertEquals(2_500, state.totalGarageDistanceKm)
            assertEquals(15_000.0, state.totalGarageFuelCost, 0.001)
            assertEquals(50, state.cachedMakesCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `requesting and confirming delete calls repository and emits snackbar`() = runTest {
        val viewModel = GarageViewModel(garageRepository, catalogRepository)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.effects.test {
            viewModel.onEvent(GarageEvent.OnRequestDeleteVehicle(sampleSummary))
            assertEquals(sampleSummary, viewModel.uiState.value.vehiclePendingDelete)

            viewModel.onEvent(GarageEvent.OnConfirmDeleteVehicle)
            assertNull(viewModel.uiState.value.vehiclePendingDelete)

            val effect = awaitItem()
            assertEquals(
                GarageEffect.ShowSnackbar("«BMW X5» удалён из гаража"),
                effect
            )
            coVerify(exactly = 1) { garageRepository.deleteVehicle(10L) }
            cancelAndIgnoreRemainingEvents()
        }
        collectJob.cancel()
    }

    @Test
    fun `refresh catalog emits snackbar when network fails`() = runTest {
        every { catalogRepository.observeMakes(forceRefresh = true) } returns flowOf(
            AppResult.Error("Нет подключения к интернету.")
        )
        val viewModel = GarageViewModel(garageRepository, catalogRepository)

        viewModel.effects.test {
            viewModel.onEvent(GarageEvent.OnRefreshCatalog)
            val effect = awaitItem()
            assertEquals(
                GarageEffect.ShowSnackbar("Нет подключения к интернету."),
                effect
            )
            cancelAndIgnoreRemainingEvents()
        }
    }
}
