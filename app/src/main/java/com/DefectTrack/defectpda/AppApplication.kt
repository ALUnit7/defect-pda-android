package com.DefectTrack.defectpda

import android.app.Application
import com.DefectTrack.defectpda.di.authModule
import com.DefectTrack.defectpda.di.databaseModule
import com.DefectTrack.defectpda.di.deviceModule
import com.DefectTrack.defectpda.di.networkModule
import com.DefectTrack.defectpda.di.styleFolderModule
import com.DefectTrack.defectpda.di.quantityModule
import com.DefectTrack.defectpda.di.exceptionModule
import com.DefectTrack.defectpda.di.statisticsModule
import com.DefectTrack.defectpda.di.updateModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import timber.log.Timber

class AppApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        startKoin {
            androidContext(this@AppApplication)
            modules(networkModule, databaseModule, authModule, deviceModule, styleFolderModule, quantityModule, exceptionModule, statisticsModule, updateModule)
        }
    }
}
