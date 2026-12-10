package com.autometric.app.ui.detail

import app.cash.turbine.test
import com.autometric.app.domain.model.NoteCategory
import com.autometric.app.domain.model.RecallFeed
import com.autometric.app.domain.model.UserPreferences
import com.autometric.app.domain.model.Vehicle
import com.autometric.app.domain.model.VehicleStatistics
import com.autometric.app.domain.repository.GarageRepository
import com.autometric.app.domain.repository.VehicleCatalogRepository
import com.autometric.app.domain.util.AppResult
import com.autometric.app.util.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VehicleDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var garageRepository: GarageRepository
    private lateinit var catalogRepository: VehicleCatalogRepository

    private val sampleVehicle = Vehicle(
        id = 7L,
        make = "Honda",
        model = "Accord",
        year = 2018,
        initialOdometerKm = 80_000,
        currentOdometerKm = 85_000
    )

    @Before
    fun setUp() {
        garageRepository = mockk(relaxed = true)
        catalogRepository = mockk(relaxed = true)

        every { garageRepository.observeVehicle(7L) } returns flowOf(sampleVehicle)
        every { garageRepository.observeVehicleStatistics(7L) } returns flowOf(VehicleStatistics())
        every { garageRepository.observeMileageRecords(7L) } returns flowOf(emptyList())
        every { garageRepository.observeRefuelings(7L) } returns flowOf(emptyList())
        every { garageRepository.observeNotes(7L) } returns flowOf(emptyList())
        every { catalogRepository.observeUserPreferences() } returns flowOf(UserPreferences())
        every { catalogRepository.observeRecalls("Honda", "Accord", 2018, any()) } returns flowOf(
            AppResult.Success(
                RecallFeed(recalls = emptyList(), lastSyncedAtMs = 1_000L, isFromCache = false)
            )
        )
    }

    @Test
    fun `viewModel loads vehicle and delegates add mileage and save note events`() = runTest {
        val viewModel = VehicleDetailViewModel(
            vehicleId = 7L,
            garageRepository = garageRepository,
            catalogRepository = catalogRepository
        )
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        assertEquals("Honda", viewModel.uiState.value.vehicle?.make)

        viewModel.effects.test {
            viewModel.onEvent(VehicleDetailEvent.OnAddMileage(85_400, "Поездка"))
            assertEquals(VehicleDetailEffect.ShowSnackbar("Пробег обновлён"), awaitItem())
            coVerify(exactly = 1) {
                garageRepository.addMileageRecord(7L, 85_400, "Поездка", any())
            }

            viewModel.onEvent(
                VehicleDetailEvent.OnSaveNote(
                    noteId = null,
                    category = NoteCategory.MAINTENANCE,
                    title = "Замена масла",
                    content = "0W-20",
                    odometerKm = 85_400,
                    cost = 4_500.0,
                    isPinned = true
                )
            )
            assertEquals(VehicleDetailEffect.ShowSnackbar("Заметка добавлена"), awaitItem())
            coVerify(exactly = 1) { garageRepository.saveNote(any()) }

            cancelAndIgnoreRemainingEvents()
        }
        collectJob.cancel()
    }
}
