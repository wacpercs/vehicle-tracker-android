package com.autometric.app.ui.detail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.autometric.app.domain.model.CarNote
import com.autometric.app.domain.model.NoteCategory
import com.autometric.app.ui.util.Formatters

@Composable
fun AddMileageDialog(
    currentOdometerKm: Int,
    onConfirm: (odometerKm: Int, comment: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var odometerText by rememberSaveable { mutableStateOf(currentOdometerKm.toString()) }
    var comment by rememberSaveable { mutableStateOf("") }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Обновить пробег") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Текущий одометр: ${Formatters.formatKm(currentOdometerKm)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = odometerText,
                    onValueChange = {
                        odometerText = it.filter(Char::isDigit).take(7)
                        errorText = null
                    },
                    label = { Text("Новый пробег (км) *") },
                    isError = errorText != null,
                    supportingText = errorText?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Комментарий (опционально)") },
                    placeholder = { Text("Поездка, после трассы, ТО") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = odometerText.toIntOrNull()
                    when {
                        value == null || value < 0 -> errorText = "Введите корректное число"
                        value < currentOdometerKm -> {
                            errorText = "Пробег не может быть меньше текущего ($currentOdometerKm км)"
                        }
                        else -> onConfirm(value, comment.trim().takeIf { it.isNotEmpty() })
                    }
                }
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@Composable
fun AddRefuelingDialog(
    currentOdometerKm: Int,
    defaultFuelGrade: String,
    currencySymbol: String,
    onConfirm: (
        odometerKm: Int,
        liters: Double,
        pricePerLiter: Double,
        isFullTank: Boolean,
        stationName: String?,
        fuelGrade: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var odometerText by rememberSaveable { mutableStateOf(currentOdometerKm.toString()) }
    var litersText by rememberSaveable { mutableStateOf("") }
    var priceText by rememberSaveable { mutableStateOf("") }
    var stationName by rememberSaveable { mutableStateOf("") }
    var fuelGrade by rememberSaveable { mutableStateOf(defaultFuelGrade) }
    var isFullTank by rememberSaveable { mutableStateOf(true) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    val litersVal = litersText.toDoubleOrNull()
    val priceVal = priceText.toDoubleOrNull()
    val estimatedTotal = if (litersVal != null && priceVal != null) litersVal * priceVal else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая заправка") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = odometerText,
                    onValueChange = {
                        odometerText = it.filter(Char::isDigit).take(7)
                        errorText = null
                    },
                    label = { Text("Пробег при заправке (км) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = litersText,
                        onValueChange = {
                            litersText = it.replace(',', '.').filter { ch -> ch.isDigit() || ch == '.' }
                            errorText = null
                        },
                        label = { Text("Литры *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = {
                            priceText = it.replace(',', '.').filter { ch -> ch.isDigit() || ch == '.' }
                            errorText = null
                        },
                        label = { Text("Цена ($currencySymbol/л) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (estimatedTotal != null) {
                    Text(
                        text = "Итого: ${Formatters.formatCurrency(estimatedTotal, currencySymbol)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fuelGrade,
                        onValueChange = { fuelGrade = it },
                        label = { Text("Топливо") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stationName,
                        onValueChange = { stationName = it },
                        label = { Text("АЗС") },
                        placeholder = { Text("Лукойл, ГПН...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = isFullTank,
                        onCheckedChange = { isFullTank = it }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Полный бак (для точного расчёта л/100 км)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                errorText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val odo = odometerText.toIntOrNull()
                    val liters = litersText.toDoubleOrNull()
                    val price = priceText.toDoubleOrNull()
                    when {
                        odo == null || odo < 0 -> errorText = "Укажите корректный пробег"
                        liters == null || liters <= 0.0 -> errorText = "Укажите объём в литрах"
                        price == null || price < 0.0 -> errorText = "Укажите цену за литр"
                        else -> onConfirm(
                            odo,
                            liters,
                            price,
                            isFullTank,
                            stationName.trim().takeIf { it.isNotEmpty() },
                            fuelGrade.trim().ifEmpty { defaultFuelGrade }
                        )
                    }
                }
            ) {
                Text("Добавить")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditNoteDialog(
    initialNote: CarNote?,
    currentOdometerKm: Int,
    currencySymbol: String,
    onConfirm: (
        noteId: Long?,
        category: NoteCategory,
        title: String,
        content: String,
        odometerKm: Int?,
        cost: Double?,
        isPinned: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var categoryName by rememberSaveable(initialNote?.id) {
        mutableStateOf((initialNote?.category ?: NoteCategory.MAINTENANCE).name)
    }
    var title by rememberSaveable(initialNote?.id) {
        mutableStateOf(initialNote?.title.orEmpty())
    }
    var content by rememberSaveable(initialNote?.id) {
        mutableStateOf(initialNote?.content.orEmpty())
    }
    var odometerText by rememberSaveable(initialNote?.id) {
        mutableStateOf(initialNote?.odometerKm?.toString() ?: currentOdometerKm.toString())
    }
    var costText by rememberSaveable(initialNote?.id) {
        mutableStateOf(initialNote?.cost?.toString().orEmpty())
    }
    var isPinned by rememberSaveable(initialNote?.id) {
        mutableStateOf(initialNote?.isPinned ?: false)
    }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedCategory = NoteCategory.fromStored(categoryName)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialNote == null) "Новая заметка" else "Редактировать заметку") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NoteCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = cat == selectedCategory,
                            onClick = { categoryName = cat.name },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorText = null
                    },
                    label = { Text("Заголовок *") },
                    placeholder = { Text("Замена масла, ОСАГО, Колодки...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Подробности") },
                    placeholder = { Text("Артикулы, сервис, рекомендации...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = odometerText,
                        onValueChange = { odometerText = it.filter(Char::isDigit).take(7) },
                        label = { Text("Пробег (км)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = costText,
                        onValueChange = {
                            costText = it.replace(',', '.').filter { ch -> ch.isDigit() || ch == '.' }
                        },
                        label = { Text("Сумма ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isPinned,
                        onCheckedChange = { isPinned = it }
                    )
                    Text(
                        text = "Закрепить наверху списка",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                errorText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isEmpty()) {
                        errorText = "Укажите заголовок заметки"
                    } else {
                        onConfirm(
                            initialNote?.id,
                            selectedCategory,
                            trimmedTitle,
                            content.trim(),
                            odometerText.toIntOrNull(),
                            costText.toDoubleOrNull(),
                            isPinned
                        )
                    }
                }
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
