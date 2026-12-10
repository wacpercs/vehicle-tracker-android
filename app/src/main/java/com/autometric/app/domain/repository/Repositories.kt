package com.autometric.app.domain.repository

import com.autometric.app.domain.model.CacheStats
import com.autometric.app.domain.model.CarNote
import com.autometric.app.domain.model.MileageRecord
import com.autometric.app.domain.model.RecallFeed
import com.autometric.app.domain.model.Refueling
import com.autometric.app.domain.model.ThemeMode
import com.autometric.app.domain.model.UserPreferences
import com.autometric.app.domain.model.Vehicle
import com.autometric.app.domain.model.VehicleMake
import com.autometric.app.domain.model.VehicleModel
import com.autometric.app.domain.model.VehicleStatistics
import com.autometric.app.domain.model.VehicleSummary
import com.autometric.app.domain.model.VinDecodedInfo
import com.autometric.app.domain.util.AppResult
import kotlinx.coroutines.flow.Flow

interface GarageRepository {
    fun observeVehicleSummaries(): Flow<List<VehicleSummary>>
    fun observeVehicle(vehicleId: Long): Flow<Vehicle?>
    fun observeMileageRecords(vehicleId: Long): Flow<List<MileageRecord>>
    fun observeRefuelings(vehicleId: Long): Flow<List<Refueling>>
    fun observeNotes(vehicleId: Long): Flow<List<CarNote>>
    fun observeVehicleStatistics(vehicleId: Long): Flow<VehicleStatistics>

    suspend fun getVehicleById(vehicleId: Long): Vehicle?
    suspend fun saveVehicle(vehicle: Vehicle): Long
    suspend fun deleteVehicle(vehicleId: Long)

    suspend fun addMileageRecord(
        vehicleId: Long,
        odometerKm: Int,
        comment: String?,
        recordedAtEpochMs: Long = System.currentTimeMillis()
    )

    suspend fun deleteMileageRecord(vehicleId: Long, recordId: Long)

    suspend fun addRefueling(refueling: Refueling): Long
    suspend fun restoreRefueling(refueling: Refueling): Long
    suspend fun deleteRefueling(vehicleId: Long, refuelingId: Long)

    suspend fun saveNote(note: CarNote): Long
    suspend fun togglePinNote(noteId: Long, isPinned: Boolean)
    suspend fun deleteNote(noteId: Long)
    suspend fun restoreNote(note: CarNote): Long
}

interface VehicleCatalogRepository {
    fun observeMakes(forceRefresh: Boolean = false): Flow<AppResult<List<VehicleMake>>>
    fun observeModelsForMake(
        makeName: String,
        forceRefresh: Boolean = false
    ): Flow<AppResult<List<VehicleModel>>>

    suspend fun decodeVin(vin: String): AppResult<VinDecodedInfo>

    fun observeRecalls(
        make: String,
        model: String,
        year: Int,
        forceRefresh: Boolean = false
    ): Flow<AppResult<RecallFeed>>

    fun observeUserPreferences(): Flow<UserPreferences>
    fun observeCacheStats(): Flow<CacheStats>

    suspend fun updateCurrency(symbol: String)
    suspend fun updateCacheTtlHours(hours: Int)
    suspend fun updateThemeMode(mode: ThemeMode)
    suspend fun clearNetworkCache()
}
