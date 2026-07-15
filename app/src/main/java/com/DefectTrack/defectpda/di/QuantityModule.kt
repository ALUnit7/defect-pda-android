package com.DefectTrack.defectpda.di

import com.DefectTrack.defectpda.data.repository.QuantityRepositoryImpl
import com.DefectTrack.defectpda.domain.repository.QuantityRepository
import com.DefectTrack.defectpda.presentation.quantity.QuantityViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val quantityModule = module {
    single<QuantityRepository> { QuantityRepositoryImpl(get(), get()) }
    // repo + sessionRepo + presetApi + tokenStore
    viewModel { QuantityViewModel(get(), get(), get(), get()) }
}
