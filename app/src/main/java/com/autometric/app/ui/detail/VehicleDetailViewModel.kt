package com.autometric.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autometric.app.domain.model.CarNote
import com.autometric.app.domain.model.RecallFeed
import com.autometric.app.domain.model.Refueling
import com.autometric.app.domain.model.Vehicle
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel(assistedFactory = VehicleDetailViewModel.Factory::class)
class VehicleDetailViewModel @AssistedInject constructor(
    @Assisted private val vehicleId: Long,
    private val garageRepository: GarageRepository,
    private val catalogRepository: VehicleCatalogRepository
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(vehicleId: Long): VehicleDetailViewModel
    }

    private val recallsState = MutableStateFlow(RecallsInternalState())
    private var recallsJob: Job? = null

    private val _effects = MutableSharedFlow<VehicleDetailEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<VehicleDetailEffect> = _effects.asSharedFlow()

    private val localMetricsFlow = combine(
        garageRepository.observeMileageRecords(vehicleId),
        garageRepository.observeRefuelings(vehicleId),
        garageRepository.observeNotes(vehicleId)
    ) { mileage, refuelings, notes ->
        Triple(mileage, refuelings, notes)
    }

    private val vehicleWithStatsFlow = combine(
        garageRepository.observeVehicle(vehicleId),
        garageRepository.observeVehicleStatistics(vehicleId)
    ) { vehicle, stats ->
        vehicle to stats
    }

    val uiState: StateFlow<VehicleDetailUiState> = combine(
        vehicleWithStatsFlow,
        localMetricsFlow,
        catalogRepository.observeUserPreferences(),
        recallsState
    ) { (vehicle, stats), (mileage, refuelings, notes), prefs, recalls ->
        VehicleDetailUiState(
            vehicle = vehicle,
            statistics = stats,
            mileageRecords = mileage,
            refuelings = refuelings,
            notes = notes,
            currencySymbol = prefs.currencySymbol,
            recallFeed = recalls.recallFeed,
            isLoadingRecalls = recalls.isLoading,
            recallsError = recalls.errorMessage,
            isLoadingVehicle = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VehicleDetailUiState()
    )

    init {
        viewModelScope.launch {
            val vehicle = garageRepository.observeVehicle(vehicleId)
                .filterNotNull()
                .first()
            loadRecalls(vehicle, forceRefresh = false, showFeedback = false)
        }
    }

    fun onEvent(event: VehicleDetailEvent) {
        when (event) {
            is VehicleDetailEvent.OnAddMileage -> {
                viewModelScope.launch {
                    garageRepository.addMileageRecord(
                        vehicleId = vehicleId,
                        odometerKm = event.odometerKm,
                        comment = event.comment
                    )
                    _effects.emit(VehicleDetailEffect.ShowSnackbar("Пробег обновлён"))
                }
            }
            is VehicleDetailEvent.OnDeleteMileage -> {
                viewModelScope.launch {
                    garageRepository.deleteMileageRecord(vehicleId, event.recordId)
                    _effects.emit(VehicleDetailEffect.ShowSnackbar("Запись пробега удалена"))
                }
            }
            is VehicleDetailEvent.OnAddRefueling -> {
                viewModelScope.launch {
                    val totalCost = event.liters * event.pricePerLiter
                    garageRepository.addRefueling(
                        Refueling(
                            vehicleId = vehicleId,
                            odometerKm = event.odometerKm,
                            liters = event.liters,
                            pricePerLiter = event.pricePerLiter,
                            totalCost = totalCost,
                            isFullTank = event.isFullTank,
                            stationName = event.stationName,
                            fuelGrade = event.fuelGrade,
                            refueledAtEpochMs = System.currentTimeMillis()
                        )
                    )
                    _effects.emit(VehicleDetailEffect.ShowSnackbar("Заправка добавлена"))
                }
            }
            is VehicleDetailEvent.OnDeleteRefueling -> {
                viewModelScope.launch {
                    garageRepository.deleteRefueling(vehicleId, event.refueling.id)
                    _effects.emit(
                        VehicleDetailEffect.ShowSnackbar(
                            message = "Заправка удалена",
                            undoAction = UndoAction.RestoreRefueling(event.refueling)
                        )
                    )
                }
            }
            is VehicleDetailEvent.OnUndoDeleteRefueling -> {
                viewModelScope.launch {
                    garageRepository.restoreRefueling(event.refueling)
                }
            }
            is VehicleDetailEvent.OnSaveNote -> {
                viewModelScope.launch {
                    garageRepository.saveNote(
                        CarNote(
                            id = event.noteId ?: 0L,
                            vehicleId = vehicleId,
                            category = event.category,
                            title = event.title,
                            content = event.content,
                            odometerKm = event.odometerKm,
                            cost = event.cost,
                            isPinned = event.isPinned,
                            createdAtEpochMs = System.currentTimeMillis()
                        )
                    )
                    _effects.emit(
                        VehicleDetailEffect.ShowSnackbar(
                            if (event.noteId == null) "Заметка добавлена" else "Заметка обновлена"
                        )
                    )
                }
            }
            is VehicleDetailEvent.OnTogglePinNote -> {
                viewModelScope.launch {
                    garageRepository.togglePinNote(event.note.id, !event.note.isPinned)
                }
            }
            is VehicleDetailEvent.OnDeleteNote -> {
                viewModelScope.launch {
                    garageRepository.deleteNote(event.note.id)
                    _effects.emit(
                        VehicleDetailEffect.ShowSnackbar(
                            message = "Заметка удалена",
                            undoAction = UndoAction.RestoreNote(event.note)
                        )
                    )
                }
            }
            is VehicleDetailEvent.OnUndoDeleteNote -> {
                viewModelScope.launch {
                    garageRepository.restoreNote(event.note)
                }
            }
            VehicleDetailEvent.OnRefreshRecalls -> {
                val currentVehicle = uiState.value.vehicle ?: return
                loadRecalls(currentVehicle, forceRefresh = true, showFeedback = true)
            }
        }
    }

    private fun loadRecalls(
        vehicle: Vehicle,
        forceRefresh: Boolean,
        showFeedback: Boolean
    ) {
        recallsJob?.cancel()
        recallsJob = viewModelScope.launch {
            catalogRepository.observeRecalls(
                make = vehicle.make,
                model = vehicle.model,
                year = vehicle.year,
                forceRefresh = forceRefresh
            ).collect { result ->
                when (result) {
                    AppResult.Loading -> {
                        recallsState.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is AppResult.Success -> {
                        recallsState.update {
                            it.copy(
                                recallFeed = result.data,
                                isLoading = false,
                                errorMessage = result.data.syncErrorMessage
                            )
                        }
                        if (showFeedback) {
                            val message = result.data.syncErrorMessage
                                ?: "Проверено отзывов: ${result.data.recalls.size}"
                            _effects.emit(VehicleDetailEffect.ShowSnackbar(message))
                        }
                    }
                    is AppResult.Error -> {
                        recallsState.update {
                            it.copy(isLoading = false, errorMessage = result.message)
                        }
                        if (showFeedback) {
                            _effects.emit(VehicleDetailEffect.ShowSnackbar(result.message))
                        }
                    }
                }
            }
        }
    }

    private data class RecallsInternalState(
        val recallFeed: RecallFeed? = null,
        val isLoading: Boolean = false,
        val errorMessage: String? = null
    )
}
