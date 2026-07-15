package com.DefectTrack.defectpda.data.repository

import com.DefectTrack.defectpda.data.local.dao.ExceptionDao
import com.DefectTrack.defectpda.data.local.entity.ExceptionEntity
import com.DefectTrack.defectpda.data.remote.api.ExceptionApi
import com.DefectTrack.defectpda.data.remote.dto.HandleExceptionRequest
import com.DefectTrack.defectpda.domain.model.*
import com.DefectTrack.defectpda.domain.repository.ExceptionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class ExceptionRepositoryImpl(
    private val api: ExceptionApi,
    private val dao: ExceptionDao
) : ExceptionRepository {

    override fun getExceptions(lineId: String): Flow<Resource<List<DefectException>>> = flow {
        emit(Resource.Loading())
        try {
            val resp = api.getExceptions(lineId)
            if (resp.isSuccessful) {
                val list = resp.body()!!.data.map { it.toDomain() }
                list.forEach { dao.upsert(it.toEntity()) }
                emit(Resource.Success(list))
            } else emit(Resource.Error("获取异常失败 (${resp.code()})"))
        } catch (e: java.io.IOException) {
            val cached = dao.getAllExceptions().map { list -> list.map { it.toDomain() } }
            cached.collect { emit(Resource.Error("离线模式", cachedData = it)) }
        }
    }

    override fun getPendingExceptions(): Flow<List<DefectException>> =
        dao.getPendingExceptions().map { list -> list.map { it.toDomain() } }

    override suspend fun handleException(
        exceptionId: String, method: String, reason: String,
        sessionId: String?, stationId: String?
    ): Resource<Unit> = try {
        val resp = api.handleException(exceptionId, HandleExceptionRequest(method, reason, sessionId, stationId))
        if (resp.isSuccessful) {
            dao.getAllExceptions().map { it.find { e -> e.id == exceptionId } }.collect { entity ->
                entity?.let { dao.update(it.copy(status = ExceptionStatus.RESOLVED.name, handleMethod = method, handleReason = reason)) }
            }
            Resource.Success(Unit)
        } else Resource.Error("处理失败 (${resp.code()})")
    } catch (e: java.io.IOException) { Resource.Error("网络连接失败") }

    override suspend fun syncExceptions(lineId: String): Resource<Unit> = try {
        val resp = api.getExceptions(lineId)
        if (resp.isSuccessful) { resp.body()!!.data.forEach { dao.upsert(it.toDomain().toEntity()) }; Resource.Success(Unit) }
        else Resource.Error("同步失败")
    } catch (e: java.io.IOException) { Resource.Error("网络连接失败") }
}

private fun com.DefectTrack.defectpda.data.remote.dto.ExceptionDto.toDomain() = DefectException(
    id = id, sessionId = sessionId, sourceType = runCatching { ExceptionSource.valueOf(sourceType.uppercase()) }.getOrDefault(ExceptionSource.SCAN_COLLECT),
    deviceId = deviceId, deviceNo = deviceNo,
    stationId = stationId, stationName = stationName,
    carrierId = carrierId, carrierNo = carrierNo,
    styleNo = styleNo, orderId = orderId, color = color, size = size, occurredAt = occurredAt,
    status = runCatching { ExceptionStatus.valueOf(status.uppercase()) }.getOrDefault(ExceptionStatus.PENDING),
    handleMethod = null, handleReason = null, handlerId = null, resolvedAt = null
)
private fun DefectException.toEntity() = ExceptionEntity(
    id = id, sessionId = sessionId, sourceType = sourceType.name,
    deviceId = deviceId, stationId = stationId, carrierId = carrierId,
    styleNo = styleNo, orderId = orderId, color = color, size = size, occurredAt = occurredAt,
    status = status.name, handleMethod = handleMethod, handleReason = handleReason,
    handlerId = handlerId, resolvedAt = resolvedAt
)
private fun ExceptionEntity.toDomain() = DefectException(
    id = id, sessionId = sessionId,
    sourceType = runCatching { ExceptionSource.valueOf(sourceType) }.getOrDefault(ExceptionSource.SCAN_COLLECT),
    deviceId = deviceId, stationId = stationId, carrierId = carrierId,
    styleNo = styleNo, orderId = orderId, color = color, size = size, occurredAt = occurredAt,
    status = runCatching { ExceptionStatus.valueOf(status) }.getOrDefault(ExceptionStatus.PENDING),
    handleMethod = handleMethod, handleReason = handleReason, handlerId = handlerId, resolvedAt = resolvedAt
)
