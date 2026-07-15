package com.DefectTrack.defectpda.di

import com.DefectTrack.defectpda.data.repository.DeviceRepositoryImpl
import com.DefectTrack.defectpda.domain.repository.DeviceRepository
import com.DefectTrack.defectpda.domain.usecase.device.BindDeviceUseCase
import com.DefectTrack.defectpda.domain.usecase.device.BindOperatorUseCase
import com.DefectTrack.defectpda.presentation.device.DeviceViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val deviceModule = module {
    single<DeviceRepository> { DeviceRepositoryImpl(get(), get()) }
    single { BindDeviceUseCase(get()) }
    single { BindOperatorUseCase(get()) }
    viewModel { DeviceViewModel(get(), get(), get(), get()) }
}
