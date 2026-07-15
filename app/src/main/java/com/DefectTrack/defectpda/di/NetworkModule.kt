package com.DefectTrack.defectpda.di

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.DefectTrack.defectpda.BuildConfig
import com.DefectTrack.defectpda.data.local.TokenStore
import com.DefectTrack.defectpda.data.remote.api.*
import com.DefectTrack.defectpda.data.remote.interceptor.AuthInterceptor
import com.DefectTrack.defectpda.data.remote.interceptor.OfflineInterceptor
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import com.DefectTrack.defectpda.hardware.ScannerManager
import com.DefectTrack.defectpda.presentation.common.NetworkStatusManager
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

val networkModule = module {

    single<TokenStore> { TokenStore(androidContext()) }

    single<OkHttpClient> {
        val tokenStore: TokenStore = get()
        val context: Context = androidContext()

        fun isOnline(): Boolean {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            return cm.activeNetwork != null
        }

        OkHttpClient.Builder()
            .addInterceptor(OfflineInterceptor { isOnline() })
            .addInterceptor(AuthInterceptor { kotlinx.coroutines.runBlocking { tokenStore.getToken() } })
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
                        else HttpLoggingInterceptor.Level.NONE
            })
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    single<Moshi> { Moshi.Builder().add(KotlinJsonAdapterFactory()).build() }

    single<Retrofit> {
        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(get())
            .addConverterFactory(MoshiConverterFactory.create(get()))
            .build()
    }

    single<AuthApi>       { get<Retrofit>().create(AuthApi::class.java) }
    single<DeviceApi>     { get<Retrofit>().create(DeviceApi::class.java) }
    single<SessionApi>    { get<Retrofit>().create(SessionApi::class.java) }
    single<CarrierApi>    { get<Retrofit>().create(CarrierApi::class.java) }
    single<QuantityApi>   { get<Retrofit>().create(QuantityApi::class.java) }
    single<ExceptionApi>  { get<Retrofit>().create(ExceptionApi::class.java) }
    single<StatisticsApi> { get<Retrofit>().create(StatisticsApi::class.java) }
    single<SyncApi>       { get<Retrofit>().create(SyncApi::class.java) }
    single<FeedbackApi>   { get<Retrofit>().create(FeedbackApi::class.java) }
    single<CodeMappingApi> { get<Retrofit>().create(CodeMappingApi::class.java) }
    single<PresetApi>      { get<Retrofit>().create(PresetApi::class.java) }
    single<ReferenceApi>   { get<Retrofit>().create(ReferenceApi::class.java) }
    single { ScannerManager(androidContext()) }
    single { NetworkStatusManager(androidContext(), get()) }
}
