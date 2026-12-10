package com.autometric.app.domain.util

import com.autometric.app.domain.model.CarNote
import com.autometric.app.domain.model.MileageRecord
import com.autometric.app.domain.model.Refueling
import com.autometric.app.domain.model.Vehicle
import com.autometric.app.domain.model.VehicleStatistics

/**
 * Чистые функции расчёта автомобильных метрик без привязки к Android/БД.
 */
object MetricsCalculator {

    fun calculateStatistics(
        vehicle: Vehicle,
        mileageRecords: List<MileageRecord>,
        refuelings: List<Refueling>,
        notes: List<CarNote>
    ): VehicleStatistics {
        val maxRecordedOdometer = maxOf(
            vehicle.currentOdometerKm,
            mileageRecords.maxOfOrNull { it.odometerKm } ?: 0,
            refuelings.maxOfOrNull { it.odometerKm } ?: 0
        )
        val trackedDistanceKm = (maxRecordedOdometer - vehicle.initialOdometerKm).coerceAtLeast(0)
        val totalFuelLiters = refuelings.sumOf { it.liters }
        val totalFuelCost = refuelings.sumOf { it.totalCost }
        val totalNotesCost = notes.sumOf { it.cost ?: 0.0 }
        val avgConsumption = calculateFullTankConsumptionLPer100Km(refuelings)

        val totalSpend = totalFuelCost + totalNotesCost
        val costPerKm = if (trackedDistanceKm > 0 && totalSpend > 0.0) {
            totalSpend / trackedDistanceKm
        } else {
            null
        }

        return VehicleStatistics(
            totalTrackedDistanceKm = trackedDistanceKm,
            averageConsumptionLPer100Km = avgConsumption,
            totalFuelLiters = totalFuelLiters,
            totalFuelCost = totalFuelCost,
            totalNotesCost = totalNotesCost,
            costPerKm = costPerKm,
            refuelingsCount = refuelings.size,
            notesCount = notes.size
        )
    }

    /**
     * Расчёт среднего расхода топлива (л/100 км) методом «от полного бака до полного бака».
     * Учитываются все заправки между первой и последней отметкой «Полный бак».
     */
    fun calculateFullTankConsumptionLPer100Km(refuelings: List<Refueling>): Double? {
        if (refuelings.size < 2) return null

        val sorted = refuelings.sortedWith(
            compareBy<Refueling> { it.odometerKm }.thenBy { it.refueledAtEpochMs }
        )

        val firstFullIndex = sorted.indexOfFirst { it.isFullTank }
        val lastFullIndex = sorted.indexOfLast { it.isFullTank }
        if (firstFullIndex < 0 || lastFullIndex <= firstFullIndex) return null

        val distanceKm = sorted[lastFullIndex].odometerKm - sorted[firstFullIndex].odometerKm
        if (distanceKm <= 0) return null

        val litersConsumed = sorted
            .subList(firstFullIndex + 1, lastFullIndex + 1)
            .sumOf { it.liters }

        if (litersConsumed <= 0.0) return null
        return (litersConsumed / distanceKm) * 100.0
    }
}
