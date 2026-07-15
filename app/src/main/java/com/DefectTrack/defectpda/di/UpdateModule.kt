package com.DefectTrack.defectpda.di

import com.DefectTrack.defectpda.data.remote.api.UpdateApi
import com.DefectTrack.defectpda.data.repository.UpdateRepositoryImpl
import com.DefectTrack.defectpda.domain.repository.UpdateRepository
import com.DefectTrack.defectpda.presentation.update.UpdateViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import retrofit2.Retrofit

val updateModule = module {
    single<UpdateApi> { get<Retrofit>().create(UpdateApi::class.java) }
    single<UpdateRepository> { UpdateRepositoryImpl(get(), androidContext()) }
    viewModel { UpdateViewModel(get()) }
}
