package com.autometric.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val make: String,
    val model: String,
    val year: Int,
    val nickname: String?,
    val licensePlate: String?,
    val vin: String?,
    val fuelType: String,
    val tankCapacityLiters: Double?,
    val initialOdometerKm: Int,
    val currentOdometerKm: Int,
    val bodyClass: String?,
    val engineInfo: String?,
    val driveType: String?,
    val transmission: String?,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "mileage_records",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("vehicleId")]
)
data class MileageRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val vehicleId: Long,
    val odometerKm: Int,
    val recordedAtEpochMs: Long,
    val comment: String?,
    val source: String
)

@Entity(
    tableName = "refuelings",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("vehicleId")]
)
data class RefuelingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val vehicleId: Long,
    val odometerKm: Int,
    val liters: Double,
    val pricePerLiter: Double,
    val totalCost: Double,
    val isFullTank: Boolean,
    val stationName: String?,
    val fuelGrade: String,
    val refueledAtEpochMs: Long
)

@Entity(
    tableName = "car_notes",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("vehicleId")]
)
data class CarNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val vehicleId: Long,
    val category: String,
    val title: String,
    val content: String,
    val odometerKm: Int?,
    val cost: Double?,
    val isPinned: Boolean,
    val createdAtEpochMs: Long
)

@Entity(tableName = "cached_makes")
data class CachedMakeEntity(
    @PrimaryKey val makeId: Int,
    val makeName: String,
    val cachedAtEpochMs: Long
)

@Entity(
    tableName = "cached_models",
    primaryKeys = ["makeNameKey", "modelId"]
)
data class CachedModelEntity(
    val makeNameKey: String,
    val modelId: Int,
    val modelName: String,
    val cachedAtEpochMs: Long
)

@Entity(
    tableName = "cached_recalls",
    indices = [Index("vehicleKey")]
)
data class CachedRecallEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val vehicleKey: String,
    val campaignNumber: String,
    val reportDate: String,
    val component: String,
    val summary: String,
    val consequence: String,
    val remedy: String,
    val cachedAtEpochMs: Long
)

@Entity(tableName = "recall_sync_meta")
data class RecallSyncMetaEntity(
    @PrimaryKey val vehicleKey: String,
    val lastSyncedAtMs: Long,
    val recallCount: Int
)

data class VehicleWithDetailsRelation(
    @Embedded val vehicle: VehicleEntity,
    @Relation(parentColumn = "id", entityColumn = "vehicleId")
    val mileageRecords: List<MileageRecordEntity>,
    @Relation(parentColumn = "id", entityColumn = "vehicleId")
    val refuelings: List<RefuelingEntity>,
    @Relation(parentColumn = "id", entityColumn = "vehicleId")
    val notes: List<CarNoteEntity>
)
