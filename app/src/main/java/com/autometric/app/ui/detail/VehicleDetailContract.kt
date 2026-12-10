package com.autometric.app.ui.detail

import androidx.compose.runtime.Immutable
import com.autometric.app.domain.model.CarNote
import com.autometric.app.domain.model.MileageRecord
import com.autometric.app.domain.model.NoteCategory
import com.autometric.app.domain.model.RecallFeed
import com.autometric.app.domain.model.Refueling
import com.autometric.app.domain.model.Vehicle
import com.autometric.app.domain.model.VehicleStatistics

@Immutable
data class VehicleDetailUiState(
    val vehicle: Vehicle? = null,
    val statistics: VehicleStatistics = VehicleStatistics(),
    val mileageRecords: List<MileageRecord> = emptyList(),
    val refuelings: List<Refueling> = emptyList(),
    val notes: List<CarNote> = emptyList(),
    val currencySymbol: String = "₽",
    val recallFeed: RecallFeed? = null,
    val isLoadingRecalls: Boolean = false,
    val recallsError: String? = null,
    val isLoadingVehicle: Boolean = true
)

sealed interface VehicleDetailEvent {
    data class OnAddMileage(val odometerKm: Int, val comment: String?) : VehicleDetailEvent
    data class OnDeleteMileage(val recordId: Long) : VehicleDetailEvent

    data class OnAddRefueling(
        val odometerKm: Int,
        val liters: Double,
        val pricePerLiter: Double,
        val isFullTank: Boolean,
        val stationName: String?,
        val fuelGrade: String
    ) : VehicleDetailEvent

    data class OnDeleteRefueling(val refueling: Refueling) : VehicleDetailEvent
    data class OnUndoDeleteRefueling(val refueling: Refueling) : VehicleDetailEvent

    data class OnSaveNote(
        val noteId: Long?,
        val category: NoteCategory,
        val title: String,
        val content: String,
        val odometerKm: Int?,
        val cost: Double?,
        val isPinned: Boolean
    ) : VehicleDetailEvent

    data class OnTogglePinNote(val note: CarNote) : VehicleDetailEvent
    data class OnDeleteNote(val note: CarNote) : VehicleDetailEvent
    data class OnUndoDeleteNote(val note: CarNote) : VehicleDetailEvent

    data object OnRefreshRecalls : VehicleDetailEvent
}

sealed interface UndoAction {
    data class RestoreRefueling(val refueling: Refueling) : UndoAction
    data class RestoreNote(val note: CarNote) : UndoAction
}

sealed interface VehicleDetailEffect {
    data class ShowSnackbar(
        val message: String,
        val undoAction: UndoAction? = null
    ) : VehicleDetailEffect
}
