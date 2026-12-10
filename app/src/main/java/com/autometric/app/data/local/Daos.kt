package com.autometric.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Transaction
    @Query("SELECT * FROM vehicles ORDER BY createdAtEpochMs DESC")
    fun observeAllVehiclesWithDetails(): Flow<List<VehicleWithDetailsRelation>>

    @Transaction
    @Query("SELECT * FROM vehicles WHERE id = :vehicleId")
    fun observeVehicleWithDetails(vehicleId: Long): Flow<VehicleWithDetailsRelation?>

    @Query("SELECT * FROM vehicles WHERE id = :vehicleId")
    suspend fun getById(vehicleId: Long): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(vehicle: VehicleEntity): Long

    @Update
    suspend fun update(vehicle: VehicleEntity)

    @Query("UPDATE vehicles SET currentOdometerKm = :odometerKm WHERE id = :vehicleId")
    suspend fun updateOdometer(vehicleId: Long, odometerKm: Int)

    @Query("DELETE FROM vehicles WHERE id = :vehicleId")
    suspend fun deleteById(vehicleId: Long)
}

@Dao
interface MileageDao {
    @Query("SELECT * FROM mileage_records WHERE vehicleId = :vehicleId ORDER BY odometerKm DESC, recordedAtEpochMs DESC")
    fun observeForVehicle(vehicleId: Long): Flow<List<MileageRecordEntity>>

    @Query("SELECT MAX(odometerKm) FROM mileage_records WHERE vehicleId = :vehicleId")
    suspend fun getMaxOdometer(vehicleId: Long): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: MileageRecordEntity): Long

    @Query("DELETE FROM mileage_records WHERE id = :recordId")
    suspend fun deleteById(recordId: Long)
}

@Dao
interface RefuelingDao {
    @Query("SELECT * FROM refuelings WHERE vehicleId = :vehicleId ORDER BY refueledAtEpochMs DESC, odometerKm DESC")
    fun observeForVehicle(vehicleId: Long): Flow<List<RefuelingEntity>>

    @Query("SELECT MAX(odometerKm) FROM refuelings WHERE vehicleId = :vehicleId")
    suspend fun getMaxOdometer(vehicleId: Long): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(refueling: RefuelingEntity): Long

    @Query("DELETE FROM refuelings WHERE id = :refuelingId")
    suspend fun deleteById(refuelingId: Long)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM car_notes WHERE vehicleId = :vehicleId ORDER BY isPinned DESC, createdAtEpochMs DESC")
    fun observeForVehicle(vehicleId: Long): Flow<List<CarNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: CarNoteEntity): Long

    @Query("UPDATE car_notes SET isPinned = :isPinned WHERE id = :noteId")
    suspend fun setPinned(noteId: Long, isPinned: Boolean)

    @Query("DELETE FROM car_notes WHERE id = :noteId")
    suspend fun deleteById(noteId: Long)
}

@Dao
interface CatalogCacheDao {
    @Query("SELECT * FROM cached_makes ORDER BY makeName ASC")
    fun observeMakes(): Flow<List<CachedMakeEntity>>

    @Query("SELECT * FROM cached_makes ORDER BY makeName ASC")
    suspend fun getMakesOnce(): List<CachedMakeEntity>

    @Query("SELECT COUNT(*) FROM cached_makes")
    fun observeMakesCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMakes(makes: List<CachedMakeEntity>)

    @Query("DELETE FROM cached_makes")
    suspend fun clearMakes()

    @Query("SELECT * FROM cached_models WHERE makeNameKey = :makeKey ORDER BY modelName ASC")
    fun observeModels(makeKey: String): Flow<List<CachedModelEntity>>

    @Query("SELECT * FROM cached_models WHERE makeNameKey = :makeKey ORDER BY modelName ASC")
    suspend fun getModelsOnce(makeKey: String): List<CachedModelEntity>

    @Query("SELECT MAX(cachedAtEpochMs) FROM cached_models WHERE makeNameKey = :makeKey")
    suspend fun getModelsLastSyncedAt(makeKey: String): Long?

    @Query("SELECT COUNT(*) FROM cached_models")
    fun observeModelsCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModels(models: List<CachedModelEntity>)

    @Query("DELETE FROM cached_models WHERE makeNameKey = :makeKey")
    suspend fun deleteModelsForMake(makeKey: String)

    @Query("DELETE FROM cached_models")
    suspend fun clearAllModels()

    @Query("SELECT * FROM cached_recalls WHERE vehicleKey = :vehicleKey ORDER BY reportDate DESC")
    fun observeRecalls(vehicleKey: String): Flow<List<CachedRecallEntity>>

    @Query("SELECT * FROM cached_recalls WHERE vehicleKey = :vehicleKey ORDER BY reportDate DESC")
    suspend fun getRecallsOnce(vehicleKey: String): List<CachedRecallEntity>

    @Query("SELECT * FROM recall_sync_meta WHERE vehicleKey = :vehicleKey")
    fun observeRecallSyncMeta(vehicleKey: String): Flow<RecallSyncMetaEntity?>

    @Query("SELECT * FROM recall_sync_meta WHERE vehicleKey = :vehicleKey")
    suspend fun getRecallSyncMeta(vehicleKey: String): RecallSyncMetaEntity?

    @Query("SELECT COUNT(*) FROM cached_recalls")
    fun observeRecallsCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecalls(recalls: List<CachedRecallEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecallSyncMeta(meta: RecallSyncMetaEntity)

    @Query("DELETE FROM cached_recalls WHERE vehicleKey = :vehicleKey")
    suspend fun deleteRecallsForVehicle(vehicleKey: String)

    @Query("DELETE FROM cached_recalls")
    suspend fun clearAllRecalls()

    @Query("DELETE FROM recall_sync_meta")
    suspend fun clearAllRecallMeta()

    @Transaction
    suspend fun replaceMakes(makes: List<CachedMakeEntity>) {
        clearMakes()
        insertMakes(makes)
    }

    @Transaction
    suspend fun replaceModelsForMake(makeKey: String, models: List<CachedModelEntity>) {
        deleteModelsForMake(makeKey)
        insertModels(models)
    }

    @Transaction
    suspend fun replaceRecallsForVehicle(
        vehicleKey: String,
        recalls: List<CachedRecallEntity>,
        syncedAtMs: Long
    ) {
        deleteRecallsForVehicle(vehicleKey)
        if (recalls.isNotEmpty()) {
            insertRecalls(recalls)
        }
        upsertRecallSyncMeta(
            RecallSyncMetaEntity(
                vehicleKey = vehicleKey,
                lastSyncedAtMs = syncedAtMs,
                recallCount = recalls.size
            )
        )
    }

    @Transaction
    suspend fun clearNetworkCache() {
        clearMakes()
        clearAllModels()
        clearAllRecalls()
        clearAllRecallMeta()
    }
}
