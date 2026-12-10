package com.autometric.app.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autometric.app.domain.repository.GarageRepository
import com.autometric.app.domain.repository.VehicleCatalogRepository
import com.autometric.app.domain.util.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GarageViewModel @Inject constructor(
    private val garageRepository: GarageRepository,
    private val catalogRepository: VehicleCatalogRepository
) : ViewModel() {

    private val internalState = MutableStateFlow(InternalState())
    private var syncJob: Job? = null

    private val _effects = MutableSharedFlow<GarageEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<GarageEffect> = _effects.asSharedFlow()

    val uiState: StateFlow<GarageUiState> = combine(
        garageRepository.observeVehicleSummaries(),
        catalogRepository.observeUserPreferences(),
        catalogRepository.observeCacheStats(),
        internalState
    ) { vehicles, prefs, cacheStats, internal ->
        GarageUiState(
            vehicles = vehicles,
            currencySymbol = prefs.currencySymbol,
            isSyncingCatalog = internal.isSyncingCatalog,
            isCatalogFromCache = internal.isCatalogFromCache,
            syncErrorMessage = internal.syncErrorMessage,
            cachedMakesCount = cacheStats.makesCount,
            makesLastSyncedAtMs = cacheStats.makesLastSyncedAtMs,
            vehiclePendingDelete = internal.vehiclePendingDelete,
            isInitialLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GarageUiState()
    )

    init {
        syncCatalog(forceRefresh = false, showUserFeedback = false)
    }

    fun onEvent(event: GarageEvent) {
        when (event) {
            GarageEvent.OnRefreshCatalog -> {
                syncCatalog(forceRefresh = true, showUserFeedback = true)
            }
            is GarageEvent.OnRequestDeleteVehicle -> {
                internalState.update { it.copy(vehiclePendingDelete = event.summary) }
            }
            GarageEvent.OnConfirmDeleteVehicle -> {
                val target = internalState.value.vehiclePendingDelete ?: return
                internalState.update { it.copy(vehiclePendingDelete = null) }
                viewModelScope.launch {
                    garageRepository.deleteVehicle(target.vehicle.id)
                    _effects.emit(
                        GarageEffect.ShowSnackbar("«${target.vehicle.displayTitle}» удалён из гаража")
                    )
                }
            }
            GarageEvent.OnDismissDeleteVehicle -> {
                internalState.update { it.copy(vehiclePendingDelete = null) }
            }
        }
    }

    private fun syncCatalog(forceRefresh: Boolean, showUserFeedback: Boolean) {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            catalogRepository.observeMakes(forceRefresh = forceRefresh).collect { result ->
                when (result) {
                    AppResult.Loading -> {
                        internalState.update {
                            it.copy(isSyncingCatalog = true, syncErrorMessage = null)
                        }
                    }
                    is AppResult.Success -> {
                        internalState.update {
                            it.copy(
                                isSyncingCatalog = false,
                                isCatalogFromCache = result.isFromCache,
                                syncErrorMessage = null
                            )
                        }
                        if (showUserFeedback && !result.isFromCache) {
                            _effects.emit(
                                GarageEffect.ShowSnackbar(
                                    "Справочник NHTSA обновлён (${result.data.size} марок)"
                                )
                            )
                        }
                    }
                    is AppResult.Error -> {
                        internalState.update {
                            it.copy(
                                isSyncingCatalog = false,
                                syncErrorMessage = result.message
                            )
                        }
                        if (showUserFeedback) {
                            _effects.emit(GarageEffect.ShowSnackbar(result.message))
                        }
                    }
                }
            }
        }
    }

    private data class InternalState(
        val isSyncingCatalog: Boolean = false,
        val isCatalogFromCache: Boolean = true,
        val syncErrorMessage: String? = null,
        val vehiclePendingDelete: com.autometric.app.domain.model.VehicleSummary? = null
    )
}
