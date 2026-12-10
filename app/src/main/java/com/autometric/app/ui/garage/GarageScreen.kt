package com.autometric.app.ui.garage

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autometric.app.domain.model.VehicleSummary
import com.autometric.app.ui.components.AutoMetricScaffold
import com.autometric.app.ui.components.ConfirmDeleteDialog
import com.autometric.app.ui.components.EmptyStateView
import com.autometric.app.ui.components.MetricSummaryCard
import com.autometric.app.ui.components.SyncStatusChip
import com.autometric.app.ui.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageScreen(
    onAddVehicleClick: () -> Unit,
    onEditVehicleClick: (Long) -> Unit,
    onVehicleClick: (Long) -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: GarageViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is GarageEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    val filteredVehicles = remember(uiState.vehicles, searchQuery) {
        val query = searchQuery.trim().lowercase()
        if (query.isEmpty()) {
            uiState.vehicles
        } else {
            uiState.vehicles.filter { summary ->
                val v = summary.vehicle
                v.make.lowercase().contains(query) ||
                    v.model.lowercase().contains(query) ||
                    v.nickname?.lowercase()?.contains(query) == true ||
                    v.licensePlate?.lowercase()?.contains(query) == true
            }
        }
    }

    uiState.vehiclePendingDelete?.let { pending ->
        ConfirmDeleteDialog(
            title = "Удалить автомобиль?",
            message = "Автомобиль «${pending.vehicle.make} ${pending.vehicle.model}» и вся история его пробега, заправок и заметок будут удалены.",
            onConfirm = { viewModel.onEvent(GarageEvent.OnConfirmDeleteVehicle) },
            onDismiss = { viewModel.onEvent(GarageEvent.OnDismissDeleteVehicle) }
        )
    }

    AutoMetricScaffold(
        title = "Виртуальный гараж",
        subtitle = "AutoMetric • учёт метрик авто",
        isLoading = uiState.isInitialLoading || uiState.isSyncingCatalog,
        snackbarHostState = snackbarHostState,
        actions = {
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Настройки и кэш"
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddVehicleClick,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Добавить авто") }
            )
        }
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = uiState.isSyncingCatalog,
            onRefresh = { viewModel.onEvent(GarageEvent.OnRefreshCatalog) },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "sync_status_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SyncStatusChip(
                            isFromCache = uiState.isCatalogFromCache,
                            hasSyncError = uiState.syncErrorMessage != null,
                            lastSyncedLabel = uiState.makesLastSyncedAtMs?.let {
                                Formatters.formatDate(it)
                            }
                        )
                        Text(
                            text = "Марок в кэше: ${uiState.cachedMakesCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (uiState.vehicles.isNotEmpty()) {
                    item(key = "garage_overview") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricSummaryCard(
                                label = "Авто в гараже",
                                value = uiState.vehicles.size.toString(),
                                modifier = Modifier.weight(1f),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.DirectionsCar,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                            MetricSummaryCard(
                                label = "Затраты на топливо",
                                value = Formatters.formatCurrency(
                                    uiState.totalGarageFuelCost,
                                    uiState.currencySymbol
                                ),
                                modifier = Modifier.weight(1.3f),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.LocalGasStation,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            )
                        }
                    }

                    item(key = "search_bar") {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Поиск по марке, модели или номеру") },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Очистить")
                                    }
                                }
                            },
                            singleLine = true
                        )
                    }
                }

                if (uiState.vehicles.isEmpty() && !uiState.isInitialLoading) {
                    item(key = "empty_garage") {
                        EmptyStateView(
                            icon = Icons.Default.DirectionsCar,
                            title = "Гараж пока пуст",
                            message = "Добавьте свой первый автомобиль вручную или расшифруйте по VIN через NHTSA API, чтобы отслеживать пробег, заправки и заметки.",
                            actionLabel = "Добавить автомобиль",
                            onActionClick = onAddVehicleClick
                        )
                    }
                } else if (filteredVehicles.isEmpty() && searchQuery.isNotBlank()) {
                    item(key = "empty_search") {
                        EmptyStateView(
                            icon = Icons.Default.Search,
                            title = "Ничего не найдено",
                            message = "По запросу «$searchQuery» автомобили в гараже не найдены."
                        )
                    }
                } else {
                    items(
                        items = filteredVehicles,
                        key = { it.vehicle.id }
                    ) { summary ->
                        VehicleGarageCard(
                            summary = summary,
                            currencySymbol = uiState.currencySymbol,
                            onClick = { onVehicleClick(summary.vehicle.id) },
                            onEditClick = { onEditVehicleClick(summary.vehicle.id) },
                            onDeleteClick = {
                                viewModel.onEvent(GarageEvent.OnRequestDeleteVehicle(summary))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleGarageCard(
    summary: VehicleSummary,
    currencySymbol: String,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val vehicle = summary.vehicle
    val stats = summary.statistics

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${vehicle.make} ${vehicle.model}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = buildList {
                        add("${vehicle.year} г.")
                        vehicle.nickname?.let { add(it) }
                        vehicle.licensePlate?.let { add(it) }
                    }.joinToString(" • ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Редактировать"
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Удалить",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricSummaryCard(
                    label = "Одометр",
                    value = Formatters.formatKm(vehicle.currentOdometerKm),
                    subtitle = if (stats.totalTrackedDistanceKm > 0) {
                        "+${Formatters.formatKm(stats.totalTrackedDistanceKm)} отслеж."
                    } else null,
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
                MetricSummaryCard(
                    label = "Средний расход",
                    value = Formatters.formatConsumption(stats.averageConsumptionLPer100Km),
                    subtitle = "Заправок: ${stats.refuelingsCount}",
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.LocalGasStation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = onClick,
                    label = { Text(vehicle.fuelType.displayName) }
                )
                AssistChip(
                    onClick = onClick,
                    label = { Text("Заметок: ${stats.notesCount}") }
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = Formatters.formatCurrency(stats.totalFuelCost, currencySymbol),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
