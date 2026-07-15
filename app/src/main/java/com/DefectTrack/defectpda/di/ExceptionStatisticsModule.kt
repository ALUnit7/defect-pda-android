package com.DefectTrack.defectpda.di

import com.DefectTrack.defectpda.data.repository.ExceptionRepositoryImpl
import com.DefectTrack.defectpda.data.repository.StatisticsRepositoryImpl
import com.DefectTrack.defectpda.domain.repository.ExceptionRepository
import com.DefectTrack.defectpda.domain.repository.StatisticsRepository
import com.DefectTrack.defectpda.presentation.exception.ExceptionViewModel
import com.DefectTrack.defectpda.presentation.statistics.StatisticsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val exceptionModule = module {
    single<ExceptionRepository> { ExceptionRepositoryImpl(get(), get()) }
    viewModel { ExceptionViewModel(get(), get()) }
}

val statisticsModule = module {
    single<StatisticsRepository> { StatisticsRepositoryImpl(get()) }
    viewModel { StatisticsViewModel(get(), get()) }
}
