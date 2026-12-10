package com.autometric.app.ui.detail.tabs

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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.autometric.app.domain.model.RecallFeed
import com.autometric.app.domain.model.Vehicle
import com.autometric.app.ui.components.EmptyStateView
import com.autometric.app.ui.components.ErrorBanner
import com.autometric.app.ui.components.ExpandableSectionCard
import com.autometric.app.ui.components.SyncStatusChip
import com.autometric.app.ui.util.Formatters

@Composable
fun SpecsRecallsTab(
    vehicle: Vehicle,
    recallFeed: RecallFeed?,
    isLoadingRecalls: Boolean,
    recallsError: String?,
    onRefreshRecalls: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "vehicle_specs_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Характеристики автомобиля",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    SpecRow("Марка и модель", "${vehicle.make} ${vehicle.model} (${vehicle.year})")
                    SpecRow("Топливо", vehicle.fuelType.displayName)
                    vehicle.tankCapacityLiters?.let { SpecRow("Объём бака", "${it} л") }
                    vehicle.vin?.let { SpecRow("VIN", it) }
                    vehicle.licensePlate?.let { SpecRow("Госномер", it) }
                    vehicle.engineInfo?.let { SpecRow("Двигатель (VIN)", it) }
                    vehicle.transmission?.let { SpecRow("КПП (VIN)", it) }
                    vehicle.driveType?.let { SpecRow("Привод (VIN)", it) }
                    vehicle.bodyClass?.let { SpecRow("Кузов (VIN)", it) }
                }
            }
        }

        item(key = "recalls_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Отзывные кампании (NHTSA)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedButton(
                        onClick = onRefreshRecalls,
                        enabled = !isLoadingRecalls
                    ) {
                        if (isLoadingRecalls) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Проверить")
                    }
                }

                if (recallFeed != null) {
                    SyncStatusChip(
                        isFromCache = recallFeed.isFromCache,
                        hasSyncError = recallFeed.syncErrorMessage != null,
                        lastSyncedLabel = recallFeed.lastSyncedAtMs?.let {
                            Formatters.formatDateTime(it)
                        }
                    )
                }
            }
        }

        if (recallsError != null) {
            item(key = "recalls_error") {
                ErrorBanner(
                    message = if (recallFeed != null) {
                        "$recallsError Показаны сохранённые в Room данные."
                    } else {
                        recallsError
                    },
                    onRetry = onRefreshRecalls
                )
            }
        }

        if (recallFeed == null && isLoadingRecalls) {
            item(key = "recalls_loading_placeholder") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Загружаем данные из NHTSA Recalls API...")
                    }
                }
            }
        } else if (recallFeed != null && recallFeed.recalls.isEmpty()) {
            item(key = "recalls_empty") {
                EmptyStateView(
                    icon = Icons.Default.VerifiedUser,
                    title = "Активных отзывов не найдено",
                    message = "По данным NHTSA для ${vehicle.make} ${vehicle.model} (${vehicle.year}) отзывные кампании безопасности отсутствуют или модель не продавалась на рынке США."
                )
            }
        } else if (recallFeed != null) {
            items(
                items = recallFeed.recalls,
                key = { "${it.campaignNumber}_${it.id}" }
            ) { recall ->
                ExpandableSectionCard(
                    title = recall.component.ifBlank { "Отзывная кампания" },
                    subtitle = "Кампания ${recall.campaignNumber} • ${recall.reportDate}"
                ) {
                    if (recall.summary.isNotBlank()) {
                        Text(
                            text = "Описание",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(text = recall.summary, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (recall.consequence.isNotBlank()) {
                        Text(
                            text = "Риски",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(text = recall.consequence, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (recall.remedy.isNotBlank()) {
                        Text(
                            text = "Решение производителя",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(text = recall.remedy, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
