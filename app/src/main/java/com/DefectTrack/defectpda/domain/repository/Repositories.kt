package com.DefectTrack.defectpda.domain.repository

import com.DefectTrack.defectpda.domain.model.*
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun login(employeeId: String, password: String): Resource<User>
    suspend fun logout()
    suspend fun refreshToken(): Resource<Unit>
    fun isLoggedIn(): Flow<Boolean>
}

interface DeviceRepository {
    fun getDevices(lineId: String): Flow<Resource<List<Device>>>
    suspend fun bindDevice(deviceId: String, stationId: String): Resource<Unit>
    suspend fun bindOperator(stationId: String, operatorId: String): Resource<Unit>
    suspend fun refreshDevices(lineId: String): Resource<Unit>
}

interface SessionRepository {
    fun getSessions(lineId: String): Flow<Resource<List<ProductionSession>>>
    suspend fun createSession(session: ProductionSession): Resource<ProductionSession>
    suspend fun endSession(sessionId: String): Resource<Unit>
    suspend fun getActiveSession(lineId: String): ProductionSession?
}

interface CarrierRepository {
    fun getMappings(sessionId: String): Flow<Resource<List<CarrierMapping>>>
    suspend fun bindCarrier(sessionId: String, carrierNo: String, color: String, size: String): Resource<CarrierMapping>
    suspend fun syncMappings(sessionId: String): Resource<Unit>
}

interface QuantityRepository {
    fun getQuantities(sessionId: String): Flow<Resource<List<QuantityReport>>>
    suspend fun saveDraft(report: QuantityReport): Resource<Unit>
    suspend fun submit(sessionId: String, reports: List<QuantityReport>): Resource<Unit>
    suspend fun modify(reportId: String, quantity: Int, reason: String): Resource<Unit>
}

interface ExceptionRepository {
    fun getExceptions(lineId: String): Flow<Resource<List<DefectException>>>
    fun getPendingExceptions(): Flow<List<DefectException>>
    suspend fun handleException(
        exceptionId: String, method: String, reason: String,
        sessionId: String? = null, stationId: String? = null
    ): Resource<Unit>
    suspend fun syncExceptions(lineId: String): Resource<Unit>
}

interface StatisticsRepository {
    suspend fun getOverview(lineId: String): Resource<Statistics>
    suspend fun getStyleDetail(sessionId: String): Resource<Statistics>
    suspend fun submitFeedback(type: String, content: String, sessionId: String?): Resource<Unit>
}

interface UpdateRepository {
    /** 返回云端最新版本；若不比当前 versionCode 新则返回 null（Success(null)）。 */
    suspend fun checkForUpdate(): Resource<AppUpdateInfo?>
    /** 下载 APK 到本地，progress 回调 0..100。返回下载好的文件。 */
    suspend fun downloadApk(onProgress: (Int) -> Unit): Resource<java.io.File>
}
