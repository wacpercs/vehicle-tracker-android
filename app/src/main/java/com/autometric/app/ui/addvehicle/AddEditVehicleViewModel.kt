package com.autometric.app.ui.addvehicle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autometric.app.domain.model.Vehicle
import com.autometric.app.domain.model.VehicleMake
import com.autometric.app.domain.repository.GarageRepository
import com.autometric.app.domain.repository.VehicleCatalogRepository
import com.autometric.app.domain.util.AppResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel(assistedFactory = AddEditVehicleViewModel.Factory::class)
class AddEditVehicleViewModel @AssistedInject constructor(
    @Assisted private val vehicleId: Long?,
    private val garageRepository: GarageRepository,
    private val catalogRepository: VehicleCatalogRepository
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(vehicleId: Long?): AddEditVehicleViewModel
    }

    private var existingVehicle: Vehicle? = null
    private var makesJob: Job? = null
    private var modelsJob: Job? = null

    private val _uiState = MutableStateFlow(AddEditVehicleUiState(vehicleId = vehicleId))
    val uiState: StateFlow<AddEditVehicleUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<AddEditVehicleEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<AddEditVehicleEffect> = _effects.asSharedFlow()

    init {
        loadMakes(forceRefresh = false)
        vehicleId?.let { id ->
            loadExistingVehicle(id)
        }
    }

    fun onEvent(event: AddEditVehicleEvent) {
        when (event) {
            is AddEditVehicleEvent.OnVinChanged -> {
                _uiState.update {
                    it.copy(
                        vin = event.value.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '*' }.take(17),
                        vinError = null,
                        vinStatusMessage = null
                    )
                }
            }
            AddEditVehicleEvent.OnDecodeVinClick -> decodeVin()
            is AddEditVehicleEvent.OnMakeChanged -> {
                _uiState.update {
                    it.copy(make = event.value, makeError = null)
                }
            }
            is AddEditVehicleEvent.OnMakeSelected -> {
                selectMake(event.make)
            }
            AddEditVehicleEvent.OnRetryLoadMakes -> loadMakes(forceRefresh = true)
            is AddEditVehicleEvent.OnModelChanged -> {
                _uiState.update { it.copy(model = event.value, modelError = null) }
            }
            is AddEditVehicleEvent.OnModelSelected -> {
                _uiState.update { it.copy(model = event.model.name, modelError = null) }
            }
            AddEditVehicleEvent.OnRetryLoadModels -> {
                val make = _uiState.value.make.trim()
                if (make.isNotEmpty()) loadModelsForMake(make, forceRefresh = true)
            }
            is AddEditVehicleEvent.OnYearChanged -> {
                val digits = event.value.filter(Char::isDigit).take(4)
                _uiState.update { it.copy(yearText = digits, yearError = null) }
            }
            is AddEditVehicleEvent.OnNicknameChanged -> {
                _uiState.update { it.copy(nickname = event.value) }
            }
            is AddEditVehicleEvent.OnLicensePlateChanged -> {
                _uiState.update { it.copy(licensePlate = event.value.uppercase().take(15)) }
            }
            is AddEditVehicleEvent.OnOdometerChanged -> {
                val digits = event.value.filter(Char::isDigit).take(7)
                _uiState.update { it.copy(odometerText = digits, odometerError = null) }
            }
            is AddEditVehicleEvent.OnFuelTypeSelected -> {
                _uiState.update { it.copy(fuelType = event.fuelType) }
            }
            is AddEditVehicleEvent.OnTankCapacityChanged -> {
                val sanitized = event.value.replace(',', '.').filter { it.isDigit() || it == '.' }
                _uiState.update { it.copy(tankCapacityText = sanitized.take(6)) }
            }
            AddEditVehicleEvent.OnSaveClick -> saveVehicle()
        }
    }

    private fun loadExistingVehicle(vehicleId: Long) {
        viewModelScope.launch {
            val vehicle = garageRepository.getVehicleById(vehicleId) ?: return@launch
            existingVehicle = vehicle
            _uiState.update {
                it.copy(
                    vehicleId = vehicle.id,
                    vin = vehicle.vin.orEmpty(),
                    make = vehicle.make,
                    model = vehicle.model,
                    yearText = vehicle.year.toString(),
                    nickname = vehicle.nickname.orEmpty(),
                    licensePlate = vehicle.licensePlate.orEmpty(),
                    odometerText = vehicle.currentOdometerKm.toString(),
                    fuelType = vehicle.fuelType,
                    tankCapacityText = vehicle.tankCapacityLiters?.toString().orEmpty(),
                    bodyClass = vehicle.bodyClass,
                    engineInfo = vehicle.engineInfo,
                    driveType = vehicle.driveType,
                    transmission = vehicle.transmission
                )
            }
            loadModelsForMake(vehicle.make, forceRefresh = false)
        }
    }

    private fun loadMakes(forceRefresh: Boolean) {
        makesJob?.cancel()
        makesJob = viewModelScope.launch {
            catalogRepository.observeMakes(forceRefresh = forceRefresh).collect { result ->
                when (result) {
                    AppResult.Loading -> {
                        _uiState.update { it.copy(isLoadingMakes = true, makesError = null) }
                    }
                    is AppResult.Success -> {
                        _uiState.update {
                            it.copy(
                                makes = result.data,
                                isLoadingMakes = false,
                                isMakesFromCache = result.isFromCache,
                                makesError = null
                            )
                        }
                    }
                    is AppResult.Error -> {
                        _uiState.update {
                            it.copy(isLoadingMakes = false, makesError = result.message)
                        }
                    }
                }
            }
        }
    }

    private fun selectMake(make: VehicleMake) {
        val changed = !_uiState.value.make.equals(make.name, ignoreCase = true)
        _uiState.update {
            it.copy(
                make = make.name,
                model = if (changed) "" else it.model,
                makeError = null
            )
        }
        loadModelsForMake(make.name, forceRefresh = false)
    }

    private fun loadModelsForMake(makeName: String, forceRefresh: Boolean) {
        modelsJob?.cancel()
        modelsJob = viewModelScope.launch {
            catalogRepository.observeModelsForMake(makeName, forceRefresh).collect { result ->
                when (result) {
                    AppResult.Loading -> {
                        _uiState.update { it.copy(isLoadingModels = true, modelsError = null) }
                    }
                    is AppResult.Success -> {
                        _uiState.update {
                            it.copy(
                                models = result.data,
                                isLoadingModels = false,
                                isModelsFromCache = result.isFromCache,
                                modelsError = null
                            )
                        }
                    }
                    is AppResult.Error -> {
                        _uiState.update {
                            it.copy(isLoadingModels = false, modelsError = result.message)
                        }
                    }
                }
            }
        }
    }

    private fun decodeVin() {
        val currentVin = _uiState.value.vin.trim()
        if (currentVin.length < 11) {
            _uiState.update {
                it.copy(vinError = "Введите минимум 11 символов VIN (стандарт — 17).")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isDecodingVin = true, vinError = null, vinStatusMessage = null)
            }
            when (val result = catalogRepository.decodeVin(currentVin)) {
                is AppResult.Success -> {
                    val info = result.data
                    _uiState.update { state ->
                        state.copy(
                            isDecodingVin = false,
                            vin = info.vin,
                            make = info.make.ifBlank { state.make },
                            model = info.model.ifBlank { state.model },
                            yearText = info.year?.toString() ?: state.yearText,
                            fuelType = info.fuelType,
                            bodyClass = info.bodyClass,
                            engineInfo = info.engineInfo,
                            driveType = info.driveType,
                            transmission = info.transmission,
                            makeError = null,
                            modelError = null,
                            yearError = null,
                            vinStatusMessage = "Данные заполнены из NHTSA: ${info.make} ${info.model}"
                        )
                    }
                    if (info.make.isNotBlank()) {
                        loadModelsForMake(info.make, forceRefresh = false)
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(isDecodingVin = false, vinError = result.message)
                    }
                    _effects.emit(AddEditVehicleEffect.ShowSnackbar(result.message))
                }
                AppResult.Loading -> Unit
            }
        }
    }

    private fun saveVehicle() {
        val state = _uiState.value
        val make = state.make.trim()
        val model = state.model.trim()
        val year = state.yearText.toIntOrNull()
        val odometer = state.odometerText.toIntOrNull()
        val tankCapacity = state.tankCapacityText.toDoubleOrNull()

        val makeError = if (make.isEmpty()) "Укажите марку автомобиля" else null
        val modelError = if (model.isEmpty()) "Укажите модель автомобиля" else null
        val yearError = if (year == null || year !in MIN_YEAR..MAX_YEAR) {
            "Укажите год от $MIN_YEAR до $MAX_YEAR"
        } else null
        val odometerError = if (odometer == null || odometer < 0) {
            "Укажите корректный пробег"
        } else null

        if (makeError != null || modelError != null || yearError != null || odometerError != null) {
            _uiState.update {
                it.copy(
                    makeError = makeError,
                    modelError = modelError,
                    yearError = yearError,
                    odometerError = odometerError
                )
            }
            return
        }

        val existing = existingVehicle
        val vehicleToSave = Vehicle(
            id = existing?.id ?: 0L,
            make = make,
            model = model,
            year = year!!,
            nickname = state.nickname.trim().takeIf { it.isNotEmpty() },
            licensePlate = state.licensePlate.trim().takeIf { it.isNotEmpty() },
            vin = state.vin.trim().takeIf { it.isNotEmpty() },
            fuelType = state.fuelType,
            tankCapacityLiters = tankCapacity,
            initialOdometerKm = existing?.initialOdometerKm ?: odometer!!,
            currentOdometerKm = odometer!!,
            bodyClass = state.bodyClass,
            engineInfo = state.engineInfo,
            driveType = state.driveType,
            transmission = state.transmission,
            createdAtEpochMs = existing?.createdAtEpochMs ?: System.currentTimeMillis()
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val savedId = garageRepository.saveVehicle(vehicleToSave)
            _uiState.update { it.copy(isSaving = false) }
            _effects.emit(AddEditVehicleEffect.NavigateBackWithSaved(savedId))
        }
    }

    companion object {
        private const val MIN_YEAR = 1950
        private const val MAX_YEAR = 2027
    }
}
