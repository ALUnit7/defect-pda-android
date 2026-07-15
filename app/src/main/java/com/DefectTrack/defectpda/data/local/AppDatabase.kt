package com.DefectTrack.defectpda.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.DefectTrack.defectpda.data.local.dao.*
import com.DefectTrack.defectpda.data.local.entity.*

@Database(
    entities = [
        SessionEntity::class,
        CarrierMappingEntity::class,
        QuantityReportEntity::class,
        ExceptionEntity::class,
        PendingOperationEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun carrierMappingDao(): CarrierMappingDao
    abstract fun quantityReportDao(): QuantityReportDao
    abstract fun exceptionDao(): ExceptionDao
    abstract fun pendingOperationDao(): PendingOperationDao

    companion object {
        /** v1→v2：sessions 表加 preset_id 列（预设 UUID，用于数量录入颜色/尺码下拉） */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sessions ADD COLUMN presetId TEXT")
            }
        }
    }
}
