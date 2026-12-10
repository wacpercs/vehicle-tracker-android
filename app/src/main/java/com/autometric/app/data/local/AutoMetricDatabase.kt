package com.autometric.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        VehicleEntity::class,
        MileageRecordEntity::class,
        RefuelingEntity::class,
        CarNoteEntity::class,
        CachedMakeEntity::class,
        CachedModelEntity::class,
        CachedRecallEntity::class,
        RecallSyncMetaEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AutoMetricDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun mileageDao(): MileageDao
    abstract fun refuelingDao(): RefuelingDao
    abstract fun noteDao(): NoteDao
    abstract fun catalogCacheDao(): CatalogCacheDao

    companion object {
        const val DATABASE_NAME = "autometric.db"
    }
}
