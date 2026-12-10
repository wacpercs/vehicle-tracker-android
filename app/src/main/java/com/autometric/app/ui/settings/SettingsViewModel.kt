package com.autometric.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val catalogRepository: VehicleCatalogRepository
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private var refreshJob: Job? = null

    private val _effects = MutableSharedFlow<SettingsEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<SettingsEffect> = _effects.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        catalogRepository.observeUserPreferences(),
        catalogRepository.observeCacheStats(),
        isRefreshing
    ) { prefs, stats, refreshing ->
        SettingsUiState(
            preferences = prefs,
            cacheStats = stats,
            isRefreshingCatalog = refreshing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.OnSelectCurrency -> {
                viewModelScope.launch {
                    catalogRepository.updateCurrency(event.symbol)
                }
            }
            is SettingsEvent.OnSelectThemeMode -> {
                viewModelScope.launch {
                    catalogRepository.updateThemeMode(event.mode)
                }
            }
            is SettingsEvent.OnSelectCacheTtlHours -> {
                viewModelScope.launch {
                    catalogRepository.updateCacheTtlHours(event.hours)
                }
            }
            SettingsEvent.OnRefreshMakesNow -> refreshMakes()
            SettingsEvent.OnClearNetworkCache -> {
                viewModelScope.launch {
                    catalogRepository.clearNetworkCache()
                    _effects.emit(SettingsEffect.ShowSnackbar("Сетевой кэш Room очищен"))
                }
            }
        }
    }

    private fun refreshMakes() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            catalogRepository.observeMakes(forceRefresh = true).collect { result ->
                when (result) {
                    AppResult.Loading -> isRefreshing.value = true
                    is AppResult.Success -> {
                        isRefreshing.value = false
                        if (!result.isFromCache) {
                            _effects.emit(
                                SettingsEffect.ShowSnackbar(
                                    "Обновлено марок с сервера: ${result.data.size}"
                                )
                            )
                        }
                    }
                    is AppResult.Error -> {
                        isRefreshing.value = false
                        _effects.emit(SettingsEffect.ShowSnackbar(result.message))
                    }
                }
            }
        }
    }
}
