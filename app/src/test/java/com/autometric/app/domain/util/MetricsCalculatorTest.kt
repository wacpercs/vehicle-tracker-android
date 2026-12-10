package com.autometric.app.domain.util

import com.autometric.app.domain.model.CarNote
import com.autometric.app.domain.model.FuelType
import com.autometric.app.domain.model.MileageRecord
import com.autometric.app.domain.model.MileageSource
import com.autometric.app.domain.model.NoteCategory
import com.autometric.app.domain.model.Refueling
import com.autometric.app.domain.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MetricsCalculatorTest {

    @Test
    fun `consumption returns null when fewer than two full tank refuelings`() {
        val singleFull = listOf(
            refueling(id = 1, odometerKm = 10_000, liters = 42.0, isFullTank = true),
            refueling(id = 2, odometerKm = 10_300, liters = 20.0, isFullTank = false)
        )

        assertNull(MetricsCalculator.calculateFullTankConsumptionLPer100Km(singleFull))
    }

    @Test
    fun `consumption calculates accurately across full and intermediate partial refuelings`() {
        val refuelings = listOf(
            // До первого полного бака — не учитывается в числителе
            refueling(id = 1, odometerKm = 9_800, liters = 15.0, isFullTank = false),
            // Базовая отметка полного бака
            refueling(id = 2, odometerKm = 10_000, liters = 40.0, isFullTank = true),
            // Промежуточная дозаправка
            refueling(id = 3, odometerKm = 10_250, liters = 20.0, isFullTank = false),
            // Финальный полный бак: пройдено 600 км, сожжено 20 + 28 = 48 л -> 8.0 л/100 км
            refueling(id = 4, odometerKm = 10_600, liters = 28.0, isFullTank = true),
            // После последнего полного бака — пока не завершённый интервал
            refueling(id = 5, odometerKm = 10_700, liters = 10.0, isFullTank = false)
        )

        val consumption = MetricsCalculator.calculateFullTankConsumptionLPer100Km(refuelings)
        assertEquals(8.0, consumption!!, 0.001)
    }

    @Test
    fun `consumption returns null when distance between full tanks is zero`() {
        val sameOdometer = listOf(
            refueling(id = 1, odometerKm = 15_000, liters = 35.0, isFullTank = true),
            refueling(id = 2, odometerKm = 15_000, liters = 10.0, isFullTank = true)
        )

        assertNull(MetricsCalculator.calculateFullTankConsumptionLPer100Km(sameOdometer))
    }

    @Test
    fun `calculateStatistics aggregates tracked distance, fuel totals, and cost per km`() {
        val vehicle = Vehicle(
            id = 1L,
            make = "Toyota",
            model = "Camry",
            year = 2020,
            fuelType = FuelType.AI_95,
            initialOdometerKm = 50_000,
            currentOdometerKm = 50_500
        )
        val mileageRecords = listOf(
            MileageRecord(1L, 1L, 50_000, 1_000L, source = MileageSource.INITIAL),
            MileageRecord(2L, 1L, 51_000, 2_000L, source = MileageSource.MANUAL)
        )
        val refuelings = listOf(
            refueling(id = 1, odometerKm = 50_000, liters = 45.0, pricePerLiter = 55.0, isFullTank = true),
            refueling(id = 2, odometerKm = 50_500, liters = 40.0, pricePerLiter = 55.0, isFullTank = true)
        )
        val notes = listOf(
            CarNote(
                id = 1L,
                vehicleId = 1L,
                category = NoteCategory.MAINTENANCE,
                title = "Замена масла",
                content = "5W-30",
                odometerKm = 50_200,
                cost = 5_325.0,
                createdAtEpochMs = 1_500L
            )
        )

        val stats = MetricsCalculator.calculateStatistics(vehicle, mileageRecords, refuelings, notes)

        assertEquals(1_000, stats.totalTrackedDistanceKm)
        assertEquals(85.0, stats.totalFuelLiters, 0.001)
        assertEquals(4_675.0, stats.totalFuelCost, 0.001)
        assertEquals(5_325.0, stats.totalNotesCost, 0.001)
        assertEquals(8.0, stats.averageConsumptionLPer100Km!!, 0.001)
        // (4675 + 5325) / 1000 = 10.0 / km
        assertEquals(10.0, stats.costPerKm!!, 0.001)
        assertEquals(2, stats.refuelingsCount)
        assertEquals(1, stats.notesCount)
    }

    private fun refueling(
        id: Long,
        odometerKm: Int,
        liters: Double,
        pricePerLiter: Double = 55.0,
        isFullTank: Boolean
    ) = Refueling(
        id = id,
        vehicleId = 1L,
        odometerKm = odometerKm,
        liters = liters,
        pricePerLiter = pricePerLiter,
        totalCost = liters * pricePerLiter,
        isFullTank = isFullTank,
        stationName = null,
        fuelGrade = "АИ-95",
        refueledAtEpochMs = id * 1_000L
    )
}
