package com.DefectTrack.defectpda.di

import androidx.room.Room
import com.DefectTrack.defectpda.data.local.AppDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    single<AppDatabase> {
        Room.databaseBuilder(androidContext(), AppDatabase::class.java, "defect_pda.db")
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }
    single { get<AppDatabase>().sessionDao() }
    single { get<AppDatabase>().carrierMappingDao() }
    single { get<AppDatabase>().quantityReportDao() }
    single { get<AppDatabase>().exceptionDao() }
    single { get<AppDatabase>().pendingOperationDao() }
}
