package com.DefectTrack.defectpda.di

import com.DefectTrack.defectpda.data.repository.CarrierRepositoryImpl
import com.DefectTrack.defectpda.data.repository.SessionRepositoryImpl
import com.DefectTrack.defectpda.domain.repository.CarrierRepository
import com.DefectTrack.defectpda.domain.repository.SessionRepository
import com.DefectTrack.defectpda.domain.usecase.carrier.BindCarrierUseCase
import com.DefectTrack.defectpda.domain.usecase.carrier.GetMappingsUseCase
import com.DefectTrack.defectpda.domain.usecase.session.CreateSessionUseCase
import com.DefectTrack.defectpda.domain.usecase.session.EndSessionUseCase
import com.DefectTrack.defectpda.domain.usecase.session.GetSessionsUseCase
import com.DefectTrack.defectpda.presentation.stylefolder.StyleFolderViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val styleFolderModule = module {
    single<SessionRepository> { SessionRepositoryImpl(get(), get()) }
    single<CarrierRepository> { CarrierRepositoryImpl(get(), get()) }
    single { GetSessionsUseCase(get()) }
    single { CreateSessionUseCase(get()) }
    single { EndSessionUseCase(get()) }
    single { GetMappingsUseCase(get()) }
    single { BindCarrierUseCase(get()) }
    viewModel { StyleFolderViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
}
