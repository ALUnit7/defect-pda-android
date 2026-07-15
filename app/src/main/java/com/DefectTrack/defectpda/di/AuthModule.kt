package com.DefectTrack.defectpda.di

import com.DefectTrack.defectpda.data.repository.AuthRepositoryImpl
import com.DefectTrack.defectpda.domain.repository.AuthRepository
import com.DefectTrack.defectpda.domain.usecase.auth.LoginUseCase
import com.DefectTrack.defectpda.domain.usecase.auth.LogoutUseCase
import com.DefectTrack.defectpda.presentation.login.LoginViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val authModule = module {
    single<AuthRepository> { AuthRepositoryImpl(get(), get(), androidContext()) }
    single { LoginUseCase(get()) }
    single { LogoutUseCase(get()) }
    viewModel { LoginViewModel(get(), get()) }
}
