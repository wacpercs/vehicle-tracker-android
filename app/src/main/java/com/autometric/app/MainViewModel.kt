package com.autometric.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autometric.app.domain.model.ThemeMode
import com.autometric.app.domain.repository.VehicleCatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    catalogRepository: VehicleCatalogRepository
) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> = catalogRepository.observeUserPreferences()
        .map { it.themeMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeMode.SYSTEM
        )
}
