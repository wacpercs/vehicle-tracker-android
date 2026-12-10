package com.autometric.app.ui.detail.tabs

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.autometric.app.domain.model.MileageRecord
import com.autometric.app.domain.model.MileageSource
import com.autometric.app.domain.model.Vehicle
import com.autometric.app.domain.model.VehicleStatistics
import com.autometric.app.ui.components.EmptyStateView
import com.autometric.app.ui.components.MetricSummaryCard
import com.autometric.app.ui.detail.components.MileageTrendChart
import com.autometric.app.ui.util.Formatters

@Composable
fun MileageTab(
    vehicle: Vehicle,
    statistics: VehicleStatistics,
    records: List<MileageRecord>,
    onAddMileageClick: () -> Unit,
    onDeleteRecord: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "mileage_summary") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricSummaryCard(
                    label = "Текущий одометр",
                    value = Formatters.formatKm(vehicle.currentOdometerKm),
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )
                MetricSummaryCard(
                    label = "Отслежено",
                    value = "+${Formatters.formatKm(statistics.totalTrackedDistanceKm)}",
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Route,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                )
            }
        }

        item(key = "add_mileage_btn") {
            Button(
                onClick = onAddMileageClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Обновить пробег")
            }
        }

        if (records.size >= 2) {
            item(key = "mileage_chart") {
                MileageTrendChart(records = records)
            }
        }

        if (records.isEmpty()) {
            item(key = "mileage_empty") {
                EmptyStateView(
                    icon = Icons.Default.Speed,
                    title = "Записей пробега пока нет",
                    message = "Добавьте замер пробега или заправку, чтобы увидеть динамику на графике."
                )
            }
        } else {
            item(key = "mileage_history_header") {
                Text(
                    text = "История пробега (${records.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(records, key = { it.id }) { record ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Formatters.formatKm(record.odometerKm),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${record.source.displayName} • ${Formatters.formatDateTime(record.recordedAtEpochMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            record.comment?.let { comment ->
                                Text(
                                    text = comment,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                        if (record.source != MileageSource.INITIAL) {
                            IconButton(onClick = { onDeleteRecord(record.id) }) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Удалить запись",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
