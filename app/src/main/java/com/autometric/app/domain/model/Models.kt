package com.autometric.app.domain.model

import androidx.compose.runtime.Immutable

enum class FuelType(val displayName: String) {
    AI_92("АИ-92"),
    AI_95("АИ-95"),
    AI_98("АИ-98/100"),
    DIESEL("Дизель"),
    GAS("Газ (ГБО)"),
    HYBRID("Гибрид"),
    ELECTRIC("Электро");

    companion object {
        fun fromStored(value: String): FuelType =
            entries.firstOrNull { it.name == value } ?: AI_95

        fun fromNhtsaFuel(nhtsaFuel: String?): FuelType {
            val normalized = nhtsaFuel?.lowercase().orEmpty()
            return when {
                "electric" in normalized -> ELECTRIC
                "hybrid" in normalized -> HYBRID
                "diesel" in normalized -> DIESEL
                "gasoline" in normalized || "petrol" in normalized -> AI_95
                else -> AI_95
            }
        }
    }
}

enum class MileageSource(val displayName: String) {
    INITIAL("Начальный пробег"),
    MANUAL("Замер вручную"),
    REFUELING("При заправке");

    companion object {
        fun fromStored(value: String): MileageSource =
            entries.firstOrNull { it.name == value } ?: MANUAL
    }
}

enum class NoteCategory(val displayName: String) {
    MAINTENANCE("ТО"),
    REPAIR("Ремонт"),
    INSURANCE("Страховка"),
    PURCHASE("Покупка"),
    OTHER("Прочее");

    companion object {
        fun fromStored(value: String): NoteCategory =
            entries.firstOrNull { it.name == value } ?: OTHER
    }
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("Как в системе"),
    LIGHT("Светлая"),
    DARK("Тёмная");

    companion object {
        fun fromStored(value: String): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

@Immutable
data class Vehicle(
    val id: Long = 0L,
    val make: String,
    val model: String,
    val year: Int,
    val nickname: String? = null,
    val licensePlate: String? = null,
    val vin: String? = null,
    val fuelType: FuelType = FuelType.AI_95,
    val tankCapacityLiters: Double? = null,
    val initialOdometerKm: Int,
    val currentOdometerKm: Int,
    val bodyClass: String? = null,
    val engineInfo: String? = null,
    val driveType: String? = null,
    val transmission: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis()
) {
    val displayTitle: String
        get() = nickname?.takeIf { it.isNotBlank() } ?: "$make $model"
}

@Immutable
data class MileageRecord(
    val id: Long = 0L,
    val vehicleId: Long,
    val odometerKm: Int,
    val recordedAtEpochMs: Long,
    val comment: String? = null,
    val source: MileageSource = MileageSource.MANUAL
)

@Immutable
data class Refueling(
    val id: Long = 0L,
    val vehicleId: Long,
    val odometerKm: Int,
    val liters: Double,
    val pricePerLiter: Double,
    val totalCost: Double,
    val isFullTank: Boolean,
    val stationName: String? = null,
    val fuelGrade: String,
    val refueledAtEpochMs: Long
)

@Immutable
data class CarNote(
    val id: Long = 0L,
    val vehicleId: Long,
    val category: NoteCategory,
    val title: String,
    val content: String,
    val odometerKm: Int? = null,
    val cost: Double? = null,
    val isPinned: Boolean = false,
    val createdAtEpochMs: Long
)

@Immutable
data class VehicleStatistics(
    val totalTrackedDistanceKm: Int = 0,
    val averageConsumptionLPer100Km: Double? = null,
    val totalFuelLiters: Double = 0.0,
    val totalFuelCost: Double = 0.0,
    val totalNotesCost: Double = 0.0,
    val costPerKm: Double? = null,
    val refuelingsCount: Int = 0,
    val notesCount: Int = 0
)

@Immutable
data class VehicleSummary(
    val vehicle: Vehicle,
    val statistics: VehicleStatistics
)

@Immutable
data class VehicleMake(
    val id: Int,
    val name: String
)

@Immutable
data class VehicleModel(
    val id: Int,
    val makeName: String,
    val name: String
)

@Immutable
data class VinDecodedInfo(
    val vin: String,
    val make: String,
    val model: String,
    val year: Int?,
    val bodyClass: String?,
    val engineInfo: String?,
    val fuelType: FuelType,
    val driveType: String?,
    val transmission: String?,
    val plantCountry: String?
)

@Immutable
data class VehicleRecall(
    val id: Long = 0L,
    val campaignNumber: String,
    val reportDate: String,
    val component: String,
    val summary: String,
    val consequence: String,
    val remedy: String
)

@Immutable
data class RecallFeed(
    val recalls: List<VehicleRecall>,
    val lastSyncedAtMs: Long?,
    val isFromCache: Boolean,
    val syncErrorMessage: String? = null
)

@Immutable
data class UserPreferences(
    val currencySymbol: String = "₽",
    val cacheTtlHours: Int = 24,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val makesLastSyncedAtMs: Long? = null
)

@Immutable
data class CacheStats(
    val makesCount: Int = 0,
    val modelsCount: Int = 0,
    val recallsCount: Int = 0,
    val makesLastSyncedAtMs: Long? = null
)
