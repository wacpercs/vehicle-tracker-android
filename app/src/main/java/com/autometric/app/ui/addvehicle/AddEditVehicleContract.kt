package com.autometric.app.ui.addvehicle

import androidx.compose.runtime.Immutable
import com.autometric.app.domain.model.FuelType
import com.autometric.app.domain.model.VehicleMake
import com.autometric.app.domain.model.VehicleModel

@Immutable
data class AddEditVehicleUiState(
    val vehicleId: Long? = null,
    val vin: String = "",
    val make: String = "",
    val model: String = "",
    val yearText: String = "2020",
    val nickname: String = "",
    val licensePlate: String = "",
    val odometerText: String = "0",
    val fuelType: FuelType = FuelType.AI_95,
    val tankCapacityText: String = "",
    val bodyClass: String? = null,
    val engineInfo: String? = null,
    val driveType: String? = null,
    val transmission: String? = null,
    val makeError: String? = null,
    val modelError: String? = null,
    val yearError: String? = null,
    val odometerError: String? = null,
    val makes: List<VehicleMake> = emptyList(),
    val isLoadingMakes: Boolean = false,
    val isMakesFromCache: Boolean = true,
    val makesError: String? = null,
    val models: List<VehicleModel> = emptyList(),
    val isLoadingModels: Boolean = false,
    val isModelsFromCache: Boolean = true,
    val modelsError: String? = null,
    val isDecodingVin: Boolean = false,
    val vinStatusMessage: String? = null,
    val vinError: String? = null,
    val isSaving: Boolean = false
) {
    val isEditMode: Boolean
        get() = vehicleId != null
}

sealed interface AddEditVehicleEvent {
    data class OnVinChanged(val value: String) : AddEditVehicleEvent
    data object OnDecodeVinClick : AddEditVehicleEvent
    data class OnMakeChanged(val value: String) : AddEditVehicleEvent
    data class OnMakeSelected(val make: VehicleMake) : AddEditVehicleEvent
    data object OnRetryLoadMakes : AddEditVehicleEvent
    data class OnModelChanged(val value: String) : AddEditVehicleEvent
    data class OnModelSelected(val model: VehicleModel) : AddEditVehicleEvent
    data object OnRetryLoadModels : AddEditVehicleEvent
    data class OnYearChanged(val value: String) : AddEditVehicleEvent
    data class OnNicknameChanged(val value: String) : AddEditVehicleEvent
    data class OnLicensePlateChanged(val value: String) : AddEditVehicleEvent
    data class OnOdometerChanged(val value: String) : AddEditVehicleEvent
    data class OnFuelTypeSelected(val fuelType: FuelType) : AddEditVehicleEvent
    data class OnTankCapacityChanged(val value: String) : AddEditVehicleEvent
    data object OnSaveClick : AddEditVehicleEvent
}

sealed interface AddEditVehicleEffect {
    data class NavigateBackWithSaved(val vehicleId: Long) : AddEditVehicleEffect
    data class ShowSnackbar(val message: String) : AddEditVehicleEffect
}
