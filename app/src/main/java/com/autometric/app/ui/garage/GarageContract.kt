package com.autometric.app.ui.garage

import androidx.compose.runtime.Immutable
import com.autometric.app.domain.model.VehicleSummary

@Immutable
data class GarageUiState(
    val vehicles: List<VehicleSummary> = emptyList(),
    val currencySymbol: String = "₽",
    val isSyncingCatalog: Boolean = false,
    val isCatalogFromCache: Boolean = true,
    val syncErrorMessage: String? = null,
    val cachedMakesCount: Int = 0,
    val makesLastSyncedAtMs: Long? = null,
    val vehiclePendingDelete: VehicleSummary? = null,
    val isInitialLoading: Boolean = true
) {
    val totalGarageDistanceKm: Int
        get() = vehicles.sumOf { it.statistics.totalTrackedDistanceKm }

    val totalGarageFuelCost: Double
        get() = vehicles.sumOf { it.statistics.totalFuelCost }
}

sealed interface GarageEvent {
    data object OnRefreshCatalog : GarageEvent
    data class OnRequestDeleteVehicle(val summary: VehicleSummary) : GarageEvent
    data object OnConfirmDeleteVehicle : GarageEvent
    data object OnDismissDeleteVehicle : GarageEvent
}

sealed interface GarageEffect {
    data class ShowSnackbar(val message: String) : GarageEffect
}
