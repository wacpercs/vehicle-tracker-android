package com.autometric.app.data.repository

import androidx.room.withTransaction
import com.autometric.app.data.local.AutoMetricDatabase
import com.autometric.app.data.local.MileageRecordEntity
import com.autometric.app.data.local.VehicleWithDetailsRelation
import com.autometric.app.data.mapper.toDomain
import com.autometric.app.data.mapper.toEntity
import com.autometric.app.domain.model.CarNote
import com.autometric.app.domain.model.MileageRecord
import com.autometric.app.domain.model.MileageSource
import com.autometric.app.domain.model.Refueling
import com.autometric.app.domain.model.Vehicle
import com.autometric.app.domain.model.VehicleStatistics
import com.autometric.app.domain.model.VehicleSummary
import com.autometric.app.domain.repository.GarageRepository
import com.autometric.app.domain.util.MetricsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GarageRepositoryImpl @Inject constructor(
    private val database: AutoMetricDatabase
) : GarageRepository {

    private val vehicleDao = database.vehicleDao()
    private val mileageDao = database.mileageDao()
    private val refuelingDao = database.refuelingDao()
    private val noteDao = database.noteDao()

    override fun observeVehicleSummaries(): Flow<List<VehicleSummary>> =
        vehicleDao.observeAllVehiclesWithDetails()
            .map { list -> list.map { it.toSummary() } }
            .flowOn(Dispatchers.IO)

    override fun observeVehicle(vehicleId: Long): Flow<Vehicle?> =
        vehicleDao.observeVehicleWithDetails(vehicleId)
            .map { it?.vehicle?.toDomain() }
            .flowOn(Dispatchers.IO)

    override fun observeMileageRecords(vehicleId: Long): Flow<List<MileageRecord>> =
        mileageDao.observeForVehicle(vehicleId)
            .map { records -> records.map { it.toDomain() } }
            .flowOn(Dispatchers.IO)

    override fun observeRefuelings(vehicleId: Long): Flow<List<Refueling>> =
        refuelingDao.observeForVehicle(vehicleId)
            .map { items -> items.map { it.toDomain() } }
            .flowOn(Dispatchers.IO)

    override fun observeNotes(vehicleId: Long): Flow<List<CarNote>> =
        noteDao.observeForVehicle(vehicleId)
            .map { items -> items.map { it.toDomain() } }
            .flowOn(Dispatchers.IO)

    override fun observeVehicleStatistics(vehicleId: Long): Flow<VehicleStatistics> =
        vehicleDao.observeVehicleWithDetails(vehicleId)
            .map { relation -> relation?.toSummary()?.statistics ?: VehicleStatistics() }
            .flowOn(Dispatchers.IO)

    override suspend fun getVehicleById(vehicleId: Long): Vehicle? = withContext(Dispatchers.IO) {
        vehicleDao.getById(vehicleId)?.toDomain()
    }

    override suspend fun saveVehicle(vehicle: Vehicle): Long = withContext(Dispatchers.IO) {
        database.withTransaction {
            if (vehicle.id == 0L) {
                val newId = vehicleDao.insert(vehicle.toEntity())
                mileageDao.insert(
                    MileageRecordEntity(
                        vehicleId = newId,
                        odometerKm = vehicle.currentOdometerKm,
                        recordedAtEpochMs = vehicle.createdAtEpochMs,
                        comment = "Добавление автомобиля в гараж",
                        source = MileageSource.INITIAL.name
                    )
                )
                newId
            } else {
                val existing = vehicleDao.getById(vehicle.id)
                val syncedOdometer = maxOf(
                    vehicle.currentOdometerKm,
                    existing?.currentOdometerKm ?: 0
                )
                vehicleDao.update(
                    vehicle.copy(currentOdometerKm = syncedOdometer).toEntity()
                )
                vehicle.id
            }
        }
    }

    override suspend fun deleteVehicle(vehicleId: Long) = withContext(Dispatchers.IO) {
        vehicleDao.deleteById(vehicleId)
    }

    override suspend fun addMileageRecord(
        vehicleId: Long,
        odometerKm: Int,
        comment: String?,
        recordedAtEpochMs: Long
    ) {
        withContext(Dispatchers.IO) {
            database.withTransaction {
                mileageDao.insert(
                    MileageRecordEntity(
                        vehicleId = vehicleId,
                        odometerKm = odometerKm,
                        recordedAtEpochMs = recordedAtEpochMs,
                        comment = comment?.trim()?.takeIf { it.isNotEmpty() },
                        source = MileageSource.MANUAL.name
                    )
                )
                recalculateCurrentOdometer(vehicleId)
            }
        }
    }

    override suspend fun deleteMileageRecord(vehicleId: Long, recordId: Long) {
        withContext(Dispatchers.IO) {
            database.withTransaction {
                mileageDao.deleteById(recordId)
                recalculateCurrentOdometer(vehicleId)
            }
        }
    }

    override suspend fun addRefueling(refueling: Refueling): Long = withContext(Dispatchers.IO) {
        database.withTransaction {
            val id = refuelingDao.insert(refueling.toEntity())
            mileageDao.insert(
                MileageRecordEntity(
                    vehicleId = refueling.vehicleId,
                    odometerKm = refueling.odometerKm,
                    recordedAtEpochMs = refueling.refueledAtEpochMs,
                    comment = buildString {
                        append("Заправка ${String.format(Locale.getDefault(), "%.1f", refueling.liters)} л")
                        refueling.stationName?.takeIf { it.isNotBlank() }?.let {
                            append(" ($it)")
                        }
                    },
                    source = MileageSource.REFUELING.name
                )
            )
            recalculateCurrentOdometer(refueling.vehicleId)
            id
        }
    }

    override suspend fun restoreRefueling(refueling: Refueling): Long = withContext(Dispatchers.IO) {
        database.withTransaction {
            val id = refuelingDao.insert(refueling.toEntity())
            recalculateCurrentOdometer(refueling.vehicleId)
            id
        }
    }

    override suspend fun deleteRefueling(vehicleId: Long, refuelingId: Long) {
        withContext(Dispatchers.IO) {
            database.withTransaction {
                refuelingDao.deleteById(refuelingId)
                recalculateCurrentOdometer(vehicleId)
            }
        }
    }

    override suspend fun saveNote(note: CarNote): Long = withContext(Dispatchers.IO) {
        noteDao.insert(note.toEntity())
    }

    override suspend fun togglePinNote(noteId: Long, isPinned: Boolean) {
        withContext(Dispatchers.IO) {
            noteDao.setPinned(noteId, isPinned)
        }
    }

    override suspend fun deleteNote(noteId: Long) {
        withContext(Dispatchers.IO) {
            noteDao.deleteById(noteId)
        }
    }

    override suspend fun restoreNote(note: CarNote): Long = withContext(Dispatchers.IO) {
        noteDao.insert(note.toEntity())
    }

    private suspend fun recalculateCurrentOdometer(vehicleId: Long) {
        val vehicle = vehicleDao.getById(vehicleId) ?: return
        val maxMileage = mileageDao.getMaxOdometer(vehicleId) ?: 0
        val maxRefuel = refuelingDao.getMaxOdometer(vehicleId) ?: 0
        val resolved = maxOf(vehicle.initialOdometerKm, maxMileage, maxRefuel)
        vehicleDao.updateOdometer(vehicleId, resolved)
    }

    private fun VehicleWithDetailsRelation.toSummary(): VehicleSummary {
        val domainVehicle = vehicle.toDomain()
        val domainMileage = mileageRecords.map { it.toDomain() }
        val domainRefuelings = refuelings.map { it.toDomain() }
        val domainNotes = notes.map { it.toDomain() }
        return VehicleSummary(
            vehicle = domainVehicle,
            statistics = MetricsCalculator.calculateStatistics(
                vehicle = domainVehicle,
                mileageRecords = domainMileage,
                refuelings = domainRefuelings,
                notes = domainNotes
            )
        )
    }
}
