package com.DefectTrack.defectpda.data.remote.interceptor

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

// Token 自动注入拦截器
class AuthInterceptor(
    private val tokenProvider: () -> String?
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        val request = if (token != null)
            chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        else chain.request()
        return chain.proceed(request)
    }
}

// 网络离线检测
class OfflineInterceptor(
    private val isOnline: () -> Boolean
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        if (!isOnline()) throw java.io.IOException("No network connection")
        return chain.proceed(chain.request())
    }
}
