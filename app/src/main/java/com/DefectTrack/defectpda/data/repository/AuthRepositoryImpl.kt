package com.DefectTrack.defectpda.data.repository

import android.content.Context
import android.provider.Settings
import com.DefectTrack.defectpda.data.local.TokenStore
import com.DefectTrack.defectpda.data.remote.api.AuthApi
import com.DefectTrack.defectpda.data.remote.dto.LoginRequest
import com.DefectTrack.defectpda.data.remote.dto.RefreshRequest
import com.DefectTrack.defectpda.domain.model.Resource
import com.DefectTrack.defectpda.domain.model.User
import com.DefectTrack.defectpda.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

class AuthRepositoryImpl(
    private val api: AuthApi,
    private val tokenStore: TokenStore,
    private val context: Context
) : AuthRepository {

    /**
     * 设备唯一标识：优先用 ANDROID_ID（每台设备唯一，同型号不冲突），
     * 取不到时回退到 Model-Board。加 MODEL 前缀便于后台辨认机型。
     */
    private fun resolveDeviceId(): String {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()
        val suffix = if (!androidId.isNullOrBlank()) androidId
                     else "${android.os.Build.BOARD}"
        return "${android.os.Build.MODEL}-$suffix".replace(" ", "_")
    }

    override suspend fun login(employeeId: String, password: String): Resource<User> = try {
        val deviceId = resolveDeviceId()
        val resp = api.login(LoginRequest(employeeId, password, deviceId))
        if (resp.isSuccessful) {
            val body = resp.body()!!
            tokenStore.save(body.token, body.refreshToken, body.expiresAt, body.user.id, body.user.lineId ?: "", body.user.name, body.user.employeeId ?: "", body.user.lineName ?: "", body.pdaNo ?: "", body.user.teamName ?: "")
            Resource.Success(User(
                id = body.user.id,
                employeeId = body.user.employeeId,
                name = body.user.name,
                teamId = body.user.teamId ?: "",
                teamName = body.user.teamName ?: "",
                lineId = body.user.lineId ?: "",
                lineName = body.user.lineName ?: "",
                token = body.token,
                refreshToken = body.refreshToken,
                tokenExpiresAt = body.expiresAt
            ))
        } else {
            val code = resp.code()
            // 优先用后端返回的具体提示（如"设备已停用，请联系管理员""工号或密码错误"），
            // 取不到时再按状态码兜底。
            val serverMsg = runCatching {
                resp.errorBody()?.string()?.let { org.json.JSONObject(it).optString("message") }
            }.getOrNull()?.takeIf { it.isNotBlank() }
            val msg = serverMsg ?: when (code) {
                401 -> "工号或密码错误"
                403 -> "设备已停用，请联系管理员"
                404 -> "工号不存在"
                else -> "登录失败 ($code)"
            }
            Resource.Error(msg, code)
        }
    } catch (e: java.io.IOException) {
        Resource.Error("网络连接失败，请检查网络", -1)
    }

    override suspend fun logout() { tokenStore.clear() }

    override suspend fun refreshToken(): Resource<Unit> = try {
        val refreshToken = tokenStore.getRefreshToken() ?: return Resource.Error("未登录")
        val resp = api.refresh(RefreshRequest(refreshToken))
        if (resp.isSuccessful) {
            val body = resp.body()!!
            tokenStore.save(body.token, body.refreshToken, body.expiresAt, body.user.id, body.user.lineId ?: "")
            Resource.Success(Unit)
        } else Resource.Error("Token 刷新失败", resp.code())
    } catch (e: java.io.IOException) {
        Resource.Error("网络连接失败", -1)
    }

    override fun isLoggedIn(): Flow<Boolean> = tokenStore.isLoggedIn
}
