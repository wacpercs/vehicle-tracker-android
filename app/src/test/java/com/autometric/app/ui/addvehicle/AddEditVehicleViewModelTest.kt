package com.autometric.app.ui.addvehicle

import app.cash.turbine.test
import com.autometric.app.domain.model.FuelType
import com.autometric.app.domain.model.VehicleMake
import com.autometric.app.domain.model.VehicleModel
import com.autometric.app.domain.model.VinDecodedInfo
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
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddEditVehicleViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var garageRepository: GarageRepository
    private lateinit var catalogRepository: VehicleCatalogRepository

    @Before
    fun setUp() {
        garageRepository = mockk(relaxed = true)
        catalogRepository = mockk(relaxed = true)

        every { catalogRepository.observeMakes(any()) } returns flowOf(
            AppResult.Success(listOf(VehicleMake(482, "Toyota")), isFromCache = true)
        )
        every { catalogRepository.observeModelsForMake("Toyota", any()) } returns flowOf(
            AppResult.Success(listOf(VehicleModel(1, "TOYOTA", "Camry")), isFromCache = false)
        )
    }

    @Test
    fun `decodeVin fills make model year and fuelType from NHTSA`() = runTest {
        coEvery { catalogRepository.decodeVin("1HGCM82633A004352") } returns AppResult.Success(
            VinDecodedInfo(
                vin = "1HGCM82633A004352",
                make = "Honda",
                model = "Accord",
                year = 2003,
                bodyClass = "Sedan",
                engineInfo = "2.4 л • 4 цил.",
                fuelType = FuelType.AI_95,
                driveType = "FWD",
                transmission = "Automatic",
                plantCountry = "UNITED STATES"
            )
        )
        every { catalogRepository.observeModelsForMake("Honda", any()) } returns flowOf(
            AppResult.Success(listOf(VehicleModel(2, "HONDA", "Accord")), isFromCache = false)
        )

        val viewModel = AddEditVehicleViewModel(
            vehicleId = null,
            garageRepository = garageRepository,
            catalogRepository = catalogRepository
        )

        viewModel.onEvent(AddEditVehicleEvent.OnVinChanged("1hgcm82633a004352"))
        viewModel.onEvent(AddEditVehicleEvent.OnDecodeVinClick)

        val state = viewModel.uiState.value
        assertEquals("Honda", state.make)
        assertEquals("Accord", state.model)
        assertEquals("2003", state.yearText)
        assertEquals("2.4 л • 4 цил.", state.engineInfo)
    }

    @Test
    fun `saveClick validates empty fields and persists valid vehicle`() = runTest {
        coEvery { garageRepository.saveVehicle(any()) } returns 5L
        val viewModel = AddEditVehicleViewModel(
            vehicleId = null,
            garageRepository = garageRepository,
            catalogRepository = catalogRepository
        )

        viewModel.onEvent(AddEditVehicleEvent.OnSaveClick)
        assertNotNull(viewModel.uiState.value.makeError)
        assertNotNull(viewModel.uiState.value.modelError)

        viewModel.onEvent(AddEditVehicleEvent.OnMakeSelected(VehicleMake(482, "Toyota")))
        viewModel.onEvent(AddEditVehicleEvent.OnModelSelected(VehicleModel(1, "TOYOTA", "Camry")))
        viewModel.onEvent(AddEditVehicleEvent.OnYearChanged("2021"))
        viewModel.onEvent(AddEditVehicleEvent.OnOdometerChanged("32000"))

        viewModel.effects.test {
            viewModel.onEvent(AddEditVehicleEvent.OnSaveClick)
            val effect = awaitItem()
            assertTrue(effect is AddEditVehicleEffect.NavigateBackWithSaved)
            assertEquals(5L, (effect as AddEditVehicleEffect.NavigateBackWithSaved).vehicleId)
            coVerify(exactly = 1) { garageRepository.saveVehicle(any()) }
            cancelAndIgnoreRemainingEvents()
        }
    }
}
