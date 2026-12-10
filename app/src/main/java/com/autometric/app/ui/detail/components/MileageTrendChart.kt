package com.autometric.app.ui.detail.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.autometric.app.domain.model.MileageRecord
import com.autometric.app.ui.util.Formatters

@Composable
fun MileageTrendChart(
    records: List<MileageRecord>,
    modifier: Modifier = Modifier
) {
    val chronological = remember(records) {
        records.sortedWith(
            compareBy<MileageRecord> { it.odometerKm }.thenBy { it.recordedAtEpochMs }
        )
    }

    if (chronological.size < 2) return

    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val pointCenterColor = MaterialTheme.colorScheme.surface

    val minKm = chronological.first().odometerKm
    val maxKm = chronological.last().odometerKm

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Динамика пробега",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Старт: ${Formatters.formatKm(minKm)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Текущий: ${Formatters.formatKm(maxKm)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val horizontalPadding = 12.dp.toPx()
                val verticalPadding = 12.dp.toPx()
                val chartWidth = (size.width - horizontalPadding * 2).coerceAtLeast(1f)
                val chartHeight = (size.height - verticalPadding * 2).coerceAtLeast(1f)
                val range = (maxKm - minKm).coerceAtLeast(1).toFloat()

                // Горизонтальные направляющие
                for (step in 0..2) {
                    val y = verticalPadding + chartHeight * (step / 2f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.5f),
                        start = Offset(horizontalPadding, y),
                        end = Offset(size.width - horizontalPadding, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val points = chronological.mapIndexed { index, record ->
                    val xFraction = index.toFloat() / (chronological.size - 1).coerceAtLeast(1)
                    val yFraction = (record.odometerKm - minKm) / range
                    Offset(
                        x = horizontalPadding + xFraction * chartWidth,
                        y = verticalPadding + chartHeight * (1f - yFraction)
                    )
                }

                val linePath = Path().apply {
                    points.forEachIndexed { idx, pt ->
                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(points.last().x, size.height - verticalPadding)
                    lineTo(points.first().x, size.height - verticalPadding)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.25f),
                            lineColor.copy(alpha = 0.0f)
                        )
                    )
                )

                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                points.forEach { pt ->
                    drawCircle(
                        color = lineColor,
                        radius = 5.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = pointCenterColor,
                        radius = 2.5.dp.toPx(),
                        center = pt
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = Formatters.formatDate(chronological.first().recordedAtEpochMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Formatters.formatDate(chronological.last().recordedAtEpochMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
