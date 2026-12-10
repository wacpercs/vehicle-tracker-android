package com.autometric.app.ui.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autometric.app.domain.model.CarNote
import com.autometric.app.ui.components.AutoMetricScaffold
import com.autometric.app.ui.components.EmptyStateView
import com.autometric.app.ui.detail.components.AddEditNoteDialog
import com.autometric.app.ui.detail.components.AddMileageDialog
import com.autometric.app.ui.detail.components.AddRefuelingDialog
import com.autometric.app.ui.detail.tabs.MileageTab
import com.autometric.app.ui.detail.tabs.NotesTab
import com.autometric.app.ui.detail.tabs.RefuelingsTab
import com.autometric.app.ui.detail.tabs.SpecsRecallsTab
import androidx.compose.material.icons.filled.DirectionsCar

private val DETAIL_TABS = listOf("Пробег", "Заправки", "Заметки", "Сервис и API")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDetailScreen(
    vehicleId: Long,
    onNavigateBack: () -> Unit,
    onEditVehicleClick: (Long) -> Unit,
    viewModel: VehicleDetailViewModel = hiltViewModel(
        creationCallback = { factory: VehicleDetailViewModel.Factory ->
            factory.create(vehicleId)
        }
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showMileageDialog by rememberSaveable { mutableStateOf(false) }
    var showRefuelingDialog by rememberSaveable { mutableStateOf(false) }
    var showNoteDialog by rememberSaveable { mutableStateOf(false) }
    var editingNoteId by rememberSaveable { mutableStateOf<Long?>(null) }

    val editingNote: CarNote? = remember(editingNoteId, uiState.notes) {
        editingNoteId?.let { id -> uiState.notes.firstOrNull { it.id == id } }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is VehicleDetailEffect.ShowSnackbar -> {
                    val undo = effect.undoAction
                    val result = snackbarHostState.showSnackbar(
                        message = effect.message,
                        actionLabel = if (undo != null) "Отменить" else null,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && undo != null) {
                        when (undo) {
                            is UndoAction.RestoreRefueling -> {
                                viewModel.onEvent(
                                    VehicleDetailEvent.OnUndoDeleteRefueling(undo.refueling)
                                )
                            }
                            is UndoAction.RestoreNote -> {
                                viewModel.onEvent(VehicleDetailEvent.OnUndoDeleteNote(undo.note))
                            }
                        }
                    }
                }
            }
        }
    }

    val vehicle = uiState.vehicle

    if (vehicle != null && showMileageDialog) {
        AddMileageDialog(
            currentOdometerKm = vehicle.currentOdometerKm,
            onConfirm = { odometerKm, comment ->
                viewModel.onEvent(VehicleDetailEvent.OnAddMileage(odometerKm, comment))
                showMileageDialog = false
            },
            onDismiss = { showMileageDialog = false }
        )
    }

    if (vehicle != null && showRefuelingDialog) {
        AddRefuelingDialog(
            currentOdometerKm = vehicle.currentOdometerKm,
            defaultFuelGrade = vehicle.fuelType.displayName,
            currencySymbol = uiState.currencySymbol,
            onConfirm = { odometerKm, liters, pricePerLiter, isFullTank, stationName, fuelGrade ->
                viewModel.onEvent(
                    VehicleDetailEvent.OnAddRefueling(
                        odometerKm = odometerKm,
                        liters = liters,
                        pricePerLiter = pricePerLiter,
                        isFullTank = isFullTank,
                        stationName = stationName,
                        fuelGrade = fuelGrade
                    )
                )
                showRefuelingDialog = false
            },
            onDismiss = { showRefuelingDialog = false }
        )
    }

    if (vehicle != null && showNoteDialog) {
        AddEditNoteDialog(
            initialNote = editingNote,
            currentOdometerKm = vehicle.currentOdometerKm,
            currencySymbol = uiState.currencySymbol,
            onConfirm = { noteId, category, title, content, odometerKm, cost, isPinned ->
                viewModel.onEvent(
                    VehicleDetailEvent.OnSaveNote(
                        noteId = noteId,
                        category = category,
                        title = title,
                        content = content,
                        odometerKm = odometerKm,
                        cost = cost,
                        isPinned = isPinned
                    )
                )
                showNoteDialog = false
                editingNoteId = null
            },
            onDismiss = {
                showNoteDialog = false
                editingNoteId = null
            }
        )
    }

    AutoMetricScaffold(
        title = vehicle?.let { "${it.make} ${it.model}" } ?: "Автомобиль",
        subtitle = vehicle?.let {
            listOfNotNull("${it.year} г.", it.licensePlate, it.nickname).joinToString(" • ")
        },
        isLoading = uiState.isLoadingVehicle || uiState.isLoadingRecalls,
        snackbarHostState = snackbarHostState,
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад"
                )
            }
        },
        actions = {
            vehicle?.let { current ->
                IconButton(onClick = { onEditVehicleClick(current.id) }) {
                    Icon(Icons.Default.Edit, contentDescription = "Редактировать авто")
                }
            }
        }
    ) { paddingValues ->
        if (vehicle == null) {
            if (!uiState.isLoadingVehicle) {
                EmptyStateView(
                    icon = Icons.Default.DirectionsCar,
                    title = "Автомобиль не найден",
                    message = "Возможно, он был удалён из гаража.",
                    modifier = Modifier.padding(paddingValues)
                )
            }
            return@AutoMetricScaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                edgePadding = 12.dp
            ) {
                DETAIL_TABS.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedTabIndex) {
                0 -> MileageTab(
                    vehicle = vehicle,
                    statistics = uiState.statistics,
                    records = uiState.mileageRecords,
                    onAddMileageClick = { showMileageDialog = true },
                    onDeleteRecord = { recordId ->
                        viewModel.onEvent(VehicleDetailEvent.OnDeleteMileage(recordId))
                    }
                )
                1 -> RefuelingsTab(
                    statistics = uiState.statistics,
                    refuelings = uiState.refuelings,
                    currencySymbol = uiState.currencySymbol,
                    onAddRefuelingClick = { showRefuelingDialog = true },
                    onDeleteRefueling = { refueling ->
                        viewModel.onEvent(VehicleDetailEvent.OnDeleteRefueling(refueling))
                    }
                )
                2 -> NotesTab(
                    notes = uiState.notes,
                    currencySymbol = uiState.currencySymbol,
                    onAddNoteClick = {
                        editingNoteId = null
                        showNoteDialog = true
                    },
                    onEditNoteClick = { note ->
                        editingNoteId = note.id
                        showNoteDialog = true
                    },
                    onTogglePinClick = { note ->
                        viewModel.onEvent(VehicleDetailEvent.OnTogglePinNote(note))
                    },
                    onDeleteNoteClick = { note ->
                        viewModel.onEvent(VehicleDetailEvent.OnDeleteNote(note))
                    }
                )
                3 -> SpecsRecallsTab(
                    vehicle = vehicle,
                    recallFeed = uiState.recallFeed,
                    isLoadingRecalls = uiState.isLoadingRecalls,
                    recallsError = uiState.recallsError,
                    onRefreshRecalls = {
                        viewModel.onEvent(VehicleDetailEvent.OnRefreshRecalls)
                    }
                )
            }
        }
    }
}
