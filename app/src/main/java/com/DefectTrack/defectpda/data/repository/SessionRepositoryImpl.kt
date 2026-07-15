package com.DefectTrack.defectpda.data.repository

import com.DefectTrack.defectpda.data.local.dao.SessionDao
import com.DefectTrack.defectpda.data.local.entity.SessionEntity
import com.DefectTrack.defectpda.data.remote.api.SessionApi
import com.DefectTrack.defectpda.data.remote.dto.CreateSessionRequest
import com.DefectTrack.defectpda.domain.model.*
import com.DefectTrack.defectpda.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class SessionRepositoryImpl(
    private val api: SessionApi,
    private val sessionDao: SessionDao
) : SessionRepository {

    override fun getSessions(lineId: String): Flow<Resource<List<ProductionSession>>> = flow {
        emit(Resource.Loading())
        try {
            val resp = api.getSessions(lineId)
            if (resp.isSuccessful) {
                val sessions = resp.body()!!.map { it.toDomain() }
                sessions.forEach { sessionDao.upsert(it.toEntity()) }
                emit(Resource.Success(sessions))
            } else emit(Resource.Error("获取生产时段失败 (${resp.code()})"))
        } catch (e: java.io.IOException) {
            // 离线：从 Room 读取缓存
            val cached = sessionDao.getSessionsByLine(lineId)
            cached.collect { list ->
                emit(Resource.Error("离线模式，显示缓存数据", cachedData = list.map { it.toDomain() }))
            }
        }
    }

    override suspend fun createSession(session: ProductionSession): Resource<ProductionSession> = try {
        val req = CreateSessionRequest(session.lineId, session.shiftId, session.styleNo,
            session.orderId, session.supplierId, session.startTime, session.presetId)
        val resp = api.createSession(req)
        if (resp.isSuccessful) {
            val created = resp.body()!!.toDomain()
            sessionDao.upsert(created.toEntity())
            Resource.Success(created)
        } else Resource.Error("创建时段失败 (${resp.code()})")
    } catch (e: java.io.IOException) {
        Resource.Error("网络连接失败")
    }

    override suspend fun endSession(sessionId: String): Resource<Unit> = try {
        val resp = api.endSession(sessionId)
        if (resp.isSuccessful) Resource.Success(Unit)
        else Resource.Error("结束时段失败 (${resp.code()})")
    } catch (e: java.io.IOException) { Resource.Error("网络连接失败") }

    override suspend fun getActiveSession(lineId: String): ProductionSession? =
        sessionDao.getActiveSession(lineId)?.toDomain()
}

private fun com.DefectTrack.defectpda.data.remote.dto.SessionDto.toDomain() = ProductionSession(
    id = id, lineId = lineId, shiftId = shiftId ?: "", styleNo = styleNo,
    orderId = orderId, supplierId = supplierId ?: "", supplierName = supplierName ?: "",
    startTime = startTime, endTime = endTime,
    status = SessionStatus.valueOf(status.uppercase()),
    createdBy = "",
    presetId = presetId, presetName = presetName
)

private fun ProductionSession.toEntity() = SessionEntity(
    id = id, lineId = lineId, shiftId = shiftId, styleNo = styleNo,
    orderId = orderId, supplierId = supplierId, supplierName = supplierName,
    startTime = startTime, endTime = endTime, status = status.name, createdBy = createdBy,
    presetId = presetId
)

private fun SessionEntity.toDomain() = ProductionSession(
    id = id, lineId = lineId, shiftId = shiftId, styleNo = styleNo,
    orderId = orderId, supplierId = supplierId, supplierName = supplierName,
    startTime = startTime, endTime = endTime,
    status = SessionStatus.valueOf(status), createdBy = createdBy,
    presetId = presetId
)
