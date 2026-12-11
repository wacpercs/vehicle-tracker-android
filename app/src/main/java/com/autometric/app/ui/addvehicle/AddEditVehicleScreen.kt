package com.autometric.app.ui.addvehicle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autometric.app.domain.model.FuelType
import com.autometric.app.ui.components.AutoMetricScaffold
import com.autometric.app.ui.components.ErrorBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditVehicleScreen(
    vehicleId: Long?,
    onNavigateBack: () -> Unit,
    viewModel: AddEditVehicleViewModel = hiltViewModel(
        creationCallback = { factory: AddEditVehicleViewModel.Factory ->
            factory.create(vehicleId)
        }
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var makeDropdownExpanded by rememberSaveable { mutableStateOf(false) }
    var modelDropdownExpanded by rememberSaveable { mutableStateOf(false) }
    var fuelDropdownExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AddEditVehicleEffect.NavigateBackWithSaved -> onNavigateBack()
                is AddEditVehicleEffect.ShowSnackbar -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    val filteredMakes = remember(uiState.makes, uiState.make) {
        val query = uiState.make.trim()
        if (query.isEmpty()) {
            uiState.makes.take(40)
        } else {
            uiState.makes.filter { it.name.contains(query, ignoreCase = true) }.take(40)
        }
    }

    val filteredModels = remember(uiState.models, uiState.model) {
        val query = uiState.model.trim()
        if (query.isEmpty()) {
            uiState.models.take(50)
        } else {
            uiState.models.filter { it.name.contains(query, ignoreCase = true) }.take(50)
        }
    }

    AutoMetricScaffold(
        title = if (uiState.isEditMode) "Редактирование авто" else "Новый автомобиль",
        subtitle = "Каталог и VIN через NHTSA API",
        isLoading = uiState.isLoadingMakes || uiState.isLoadingModels || uiState.isDecodingVin || uiState.isSaving,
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
            // Блок VIN-декодера (NHTSA vPIC)
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Автозаполнение по VIN (опционально)",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Введите VIN (например, 1HGCM82633A004352), чтобы загрузить марку, модель, год и характеристики двигателя.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.vin,
                            onValueChange = { viewModel.onEvent(AddEditVehicleEvent.OnVinChanged(it)) },
                            label = { Text("VIN (17 символов)") },
                            singleLine = true,
                            isError = uiState.vinError != null,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { viewModel.onEvent(AddEditVehicleEvent.OnDecodeVinClick) },
                            enabled = !uiState.isDecodingVin
                        ) {
                            if (uiState.isDecodingVin) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Найти")
                            }
                        }
                    }
                    uiState.vinError?.let { error ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = error,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    uiState.vinStatusMessage?.let { status ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = status,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            uiState.makesError?.let { error ->
                ErrorBanner(
                    message = if (uiState.makes.isNotEmpty()) {
                        "$error Показаны марки из кэша."
                    } else {
                        "$error Вы можете ввести марку и модель вручную."
                    },
                    onRetry = { viewModel.onEvent(AddEditVehicleEvent.OnRetryLoadMakes) }
                )
            }

            // Марка с автодополнением из API/кэша и поддержкой ручного ввода
            ExposedDropdownMenuBox(
                expanded = makeDropdownExpanded && filteredMakes.isNotEmpty(),
                onExpandedChange = { makeDropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = uiState.make,
                    onValueChange = {
                        viewModel.onEvent(AddEditVehicleEvent.OnMakeChanged(it))
                        makeDropdownExpanded = true
                    },
                    label = { Text("Марка *") },
                    placeholder = { Text("Например, Toyota или LADA") },
                    isError = uiState.makeError != null,
                    supportingText = {
                        Text(
                            uiState.makeError ?: if (uiState.makes.isNotEmpty()) {
                                "Доступно ${uiState.makes.size} марок (${if (uiState.isMakesFromCache) "из кэша" else "из API"}) — можно ввести свою"
                            } else {
                                "Можно ввести марку вручную"
                            }
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (uiState.isLoadingMakes) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                IconButton(
                                    onClick = { viewModel.onEvent(AddEditVehicleEvent.OnRetryLoadMakes) }
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Обновить марки")
                                }
                            }
                            ExposedDropdownMenuDefaults.TrailingIcon(
                                expanded = makeDropdownExpanded && filteredMakes.isNotEmpty()
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                )
                ExposedDropdownMenu(
                    expanded = makeDropdownExpanded && filteredMakes.isNotEmpty(),
                    onDismissRequest = { makeDropdownExpanded = false }
                ) {
                    filteredMakes.forEach { make ->
                        DropdownMenuItem(
                            text = { Text(make.name) },
                            onClick = {
                                viewModel.onEvent(AddEditVehicleEvent.OnMakeSelected(make))
                                makeDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            // Модель с автодополнением из API/кэша для выбранной марки
            ExposedDropdownMenuBox(
                expanded = modelDropdownExpanded && filteredModels.isNotEmpty(),
                onExpandedChange = { modelDropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = uiState.model,
                    onValueChange = {
                        viewModel.onEvent(AddEditVehicleEvent.OnModelChanged(it))
                        modelDropdownExpanded = true
                    },
                    label = { Text("Модель *") },
                    placeholder = { Text("Например, Camry или Vesta") },
                    isError = uiState.modelError != null,
                    supportingText = {
                        Text(
                            uiState.modelError ?: when {
                                uiState.modelsError != null && uiState.models.isEmpty() ->
                                    "Не удалось загрузить модели — введите вручную"
                                uiState.models.isNotEmpty() ->
                                    "Моделей загружено: ${uiState.models.size} (${if (uiState.isModelsFromCache) "кэш" else "API"})"
                                else -> "Выберите из списка или введите вручную"
                            }
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (uiState.isLoadingModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                            ExposedDropdownMenuDefaults.TrailingIcon(
                                expanded = modelDropdownExpanded && filteredModels.isNotEmpty()
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                )
                ExposedDropdownMenu(
                    expanded = modelDropdownExpanded && filteredModels.isNotEmpty(),
                    onDismissRequest = { modelDropdownExpanded = false }
                ) {
                    filteredModels.forEach { model ->
                        DropdownMenuItem(
                            text = { Text(model.name) },
                            onClick = {
                                viewModel.onEvent(AddEditVehicleEvent.OnModelSelected(model))
                                modelDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = uiState.yearText,
                    onValueChange = { viewModel.onEvent(AddEditVehicleEvent.OnYearChanged(it)) },
                    label = { Text("Год выпуска *") },
                    isError = uiState.yearError != null,
                    supportingText = uiState.yearError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = uiState.odometerText,
                    onValueChange = { viewModel.onEvent(AddEditVehicleEvent.OnOdometerChanged(it)) },
                    label = { Text("Пробег (км) *") },
                    isError = uiState.odometerError != null,
                    supportingText = uiState.odometerError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = fuelDropdownExpanded,
                    onExpandedChange = { fuelDropdownExpanded = it },
                    modifier = Modifier.weight(1.2f)
                ) {
                    OutlinedTextField(
                        value = uiState.fuelType.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Топливо") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = fuelDropdownExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = fuelDropdownExpanded,
                        onDismissRequest = { fuelDropdownExpanded = false }
                    ) {
                        FuelType.entries.forEach { fuel ->
                            DropdownMenuItem(
                                text = { Text(fuel.displayName) },
                                onClick = {
                                    viewModel.onEvent(AddEditVehicleEvent.OnFuelTypeSelected(fuel))
                                    fuelDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.tankCapacityText,
                    onValueChange = { viewModel.onEvent(AddEditVehicleEvent.OnTankCapacityChanged(it)) },
                    label = { Text("Бак (л)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = uiState.nickname,
                    onValueChange = { viewModel.onEvent(AddEditVehicleEvent.OnNicknameChanged(it)) },
                    label = { Text("Имя / заметка") },
                    placeholder = { Text("Семейная, Рабочая") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = uiState.licensePlate,
                    onValueChange = { viewModel.onEvent(AddEditVehicleEvent.OnLicensePlateChanged(it)) },
                    label = { Text("Госномер") },
                    placeholder = { Text("А123ВС77") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            val hasVinSpecs = listOfNotNull(
                uiState.engineInfo,
                uiState.driveType,
                uiState.transmission,
                uiState.bodyClass
            ).isNotEmpty()
            if (hasVinSpecs) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Технические данные (NHTSA VIN)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        uiState.engineInfo?.let { Text("Двигатель: $it", style = MaterialTheme.typography.bodyMedium) }
                        uiState.driveType?.let { Text("Привод: $it", style = MaterialTheme.typography.bodyMedium) }
                        uiState.transmission?.let { Text("КПП: $it", style = MaterialTheme.typography.bodyMedium) }
                        uiState.bodyClass?.let { Text("Кузов: $it", style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = { viewModel.onEvent(AddEditVehicleEvent.OnSaveClick) },
                enabled = !uiState.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (uiState.isEditMode) "Сохранить изменения" else "Добавить в гараж")
            }
        }
    }
}
