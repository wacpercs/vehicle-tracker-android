package com.autometric.app.ui.settings

import androidx.compose.runtime.Immutable
import com.autometric.app.domain.model.CacheStats
import com.autometric.app.domain.model.ThemeMode
import com.autometric.app.domain.model.UserPreferences

@Immutable
data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val cacheStats: CacheStats = CacheStats(),
    val isRefreshingCatalog: Boolean = false
)

sealed interface SettingsEvent {
    data class OnSelectCurrency(val symbol: String) : SettingsEvent
    data class OnSelectThemeMode(val mode: ThemeMode) : SettingsEvent
    data class OnSelectCacheTtlHours(val hours: Int) : SettingsEvent
    data object OnRefreshMakesNow : SettingsEvent
    data object OnClearNetworkCache : SettingsEvent
}

sealed interface SettingsEffect {
    data class ShowSnackbar(val message: String) : SettingsEffect
}
