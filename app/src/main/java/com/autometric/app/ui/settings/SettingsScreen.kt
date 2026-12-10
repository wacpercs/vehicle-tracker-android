package com.autometric.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autometric.app.domain.model.ThemeMode
import com.autometric.app.ui.components.AutoMetricScaffold
import com.autometric.app.ui.util.Formatters

private val CURRENCY_OPTIONS = listOf("₽", "$", "€", "₸", "Br")
private val TTL_OPTIONS_HOURS = listOf(1, 6, 24, 72)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.ShowSnackbar -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    AutoMetricScaffold(
        title = "Настройки и кэш",
        subtitle = "DataStore • Room • NHTSA API",
        isLoading = uiState.isRefreshingCatalog,
        snackbarHostState = snackbarHostState,
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад"
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Валюта расходов",
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CURRENCY_OPTIONS.forEach { symbol ->
                            FilterChip(
                                selected = uiState.preferences.currencySymbol == symbol,
                                onClick = {
                                    viewModel.onEvent(SettingsEvent.OnSelectCurrency(symbol))
                                },
                                label = { Text(symbol) }
                            )
                        }
                    }

                    Text(
                        text = "Тема оформления",
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = uiState.preferences.themeMode == mode,
                                onClick = {
                                    viewModel.onEvent(SettingsEvent.OnSelectThemeMode(mode))
                                },
                                label = { Text(mode.displayName) }
                            )
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Кэширование API (TTL и Room)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Срок жизни кэша отзывов (NHTSA Recalls):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TTL_OPTIONS_HOURS.forEach { hours ->
                            FilterChip(
                                selected = uiState.preferences.cacheTtlHours == hours,
                                onClick = {
                                    viewModel.onEvent(SettingsEvent.OnSelectCacheTtlHours(hours))
                                },
                                label = { Text("$hours ч") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    CacheStatRow("Марок авто в Room", "${uiState.cacheStats.makesCount}")
                    CacheStatRow("Моделей авто в Room", "${uiState.cacheStats.modelsCount}")
                    CacheStatRow("Отзывов NHTSA в Room", "${uiState.cacheStats.recallsCount}")
                    CacheStatRow(
                        "Синхронизация марок",
                        uiState.cacheStats.makesLastSyncedAtMs?.let {
                            Formatters.formatDateTime(it)
                        } ?: "Не выполнялась"
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { viewModel.onEvent(SettingsEvent.OnRefreshMakesNow) },
                        enabled = !uiState.isRefreshingCatalog,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Обновить каталог из NHTSA API")
                    }
                    OutlinedButton(
                        onClick = { viewModel.onEvent(SettingsEvent.OnClearNetworkCache) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Очистить сетевой кэш")
                    }
                }
            }
        }
    }
}

@Composable
private fun CacheStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
