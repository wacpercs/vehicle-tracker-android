package com.autometric.app.ui.detail.tabs

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.autometric.app.domain.model.Refueling
import com.autometric.app.domain.model.VehicleStatistics
import com.autometric.app.ui.components.EmptyStateView
import com.autometric.app.ui.components.MetricSummaryCard
import com.autometric.app.ui.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefuelingsTab(
    statistics: VehicleStatistics,
    refuelings: List<Refueling>,
    currencySymbol: String,
    onAddRefuelingClick: () -> Unit,
    onDeleteRefueling: (Refueling) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "refuel_metrics_row_1") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricSummaryCard(
                    label = "Средний расход",
                    value = Formatters.formatConsumption(statistics.averageConsumptionLPer100Km),
                    subtitle = if (statistics.averageConsumptionLPer100Km == null) {
                        "Нужно >= 2 «полных бака»"
                    } else {
                        "По полным бакам"
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricSummaryCard(
                    label = "Всего топлива",
                    value = Formatters.formatLiters(statistics.totalFuelLiters),
                    subtitle = "Заправок: ${statistics.refuelingsCount}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "refuel_metrics_row_2") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricSummaryCard(
                    label = "Потрачено на топливо",
                    value = Formatters.formatCurrency(statistics.totalFuelCost, currencySymbol),
                    modifier = Modifier.weight(1f)
                )
                MetricSummaryCard(
                    label = "Стоимость 1 км",
                    value = Formatters.formatCostPerKm(statistics.costPerKm, currencySymbol),
                    subtitle = "Топливо + сервис",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "add_refuel_btn") {
            Button(
                onClick = onAddRefuelingClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Добавить заправку")
            }
        }

        if (refuelings.isEmpty()) {
            item(key = "refuel_empty") {
                EmptyStateView(
                    icon = Icons.Default.LocalGasStation,
                    title = "Заправок пока нет",
                    message = "Фиксируйте объём, цену и одометр на АЗС, чтобы система автоматически считала расход и стоимость километра."
                )
            }
        } else {
            item(key = "refuel_hint") {
                Text(
                    text = "История заправок (свайп влево для удаления)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(refuelings, key = { it.id }) { item ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart) {
                            onDeleteRefueling(item)
                            true
                        } else {
                            false
                        }
                    }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = false,
                    backgroundContent = {
                        val bgColor by animateColorAsState(
                            targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                                MaterialTheme.colorScheme.error
                            } else {
                                Color.Transparent
                            },
                            label = "refuel_swipe_bg"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(bgColor, shape = MaterialTheme.shapes.medium)
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Удалить",
                                    tint = MaterialTheme.colorScheme.onError
                                )
                            }
                        }
                    }
                ) {
                    RefuelingItemCard(
                        refueling = item,
                        currencySymbol = currencySymbol
                    )
                }
            }
        }
    }
}

@Composable
private fun RefuelingItemCard(
    refueling: Refueling,
    currencySymbol: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${Formatters.formatLiters(refueling.liters)} • ${refueling.fuelGrade}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = Formatters.formatCurrency(refueling.totalCost, currencySymbol),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${Formatters.formatKm(refueling.odometerKm)} • ${Formatters.formatDate(refueling.refueledAtEpochMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${Formatters.formatCurrency(refueling.pricePerLiter, currencySymbol)}/л",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (refueling.isFullTank || !refueling.stationName.isNullOrBlank()) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (refueling.isFullTank) {
                        AssistChip(onClick = {}, label = { Text("Полный бак") })
                    }
                    refueling.stationName?.let { station ->
                        AssistChip(onClick = {}, label = { Text(station) })
                    }
                }
            }
        }
    }
}
