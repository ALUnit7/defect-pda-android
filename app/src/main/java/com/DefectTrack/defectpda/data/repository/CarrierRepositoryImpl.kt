package com.DefectTrack.defectpda.data.repository

import com.DefectTrack.defectpda.data.local.dao.CarrierMappingDao
import com.DefectTrack.defectpda.data.local.entity.CarrierMappingEntity
import com.DefectTrack.defectpda.data.remote.api.CarrierApi
import com.DefectTrack.defectpda.data.remote.dto.BindCarrierRequest
import com.DefectTrack.defectpda.domain.model.*
import com.DefectTrack.defectpda.domain.repository.CarrierRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class CarrierRepositoryImpl(
    private val api: CarrierApi,
    private val carrierDao: CarrierMappingDao
) : CarrierRepository {

    override fun getMappings(sessionId: String): Flow<Resource<List<CarrierMapping>>> = flow {
        emit(Resource.Loading())
        try {
            val resp = api.getMappings(sessionId)
            if (resp.isSuccessful) {
                val mappings = resp.body()!!.map { it.toDomain() }
                mappings.forEach { carrierDao.upsert(it.toEntity()) }
                emit(Resource.Success(mappings))
            } else emit(Resource.Error("获取映射失败 (${resp.code()})"))
        } catch (e: java.io.IOException) {
            carrierDao.getMappingsBySession(sessionId).collect { list ->
                emit(Resource.Error("离线模式", cachedData = list.map { it.toDomain() }))
            }
        }
    }

    override suspend fun bindCarrier(sessionId: String, carrierNo: String, color: String, size: String): Resource<CarrierMapping> = try {
        val resp = api.bindCarrier(sessionId, BindCarrierRequest(carrierNo, color, size))
        if (resp.isSuccessful) {
            // 绑定成功：本地构造映射对象并缓存，不再二次请求避免解析问题
            val domain = CarrierMapping(
                id        = java.util.UUID.randomUUID().toString(),
                sessionId = sessionId,
                carrierNo = carrierNo,
                color     = color,
                size      = size,
                styleNo   = "",
                orderId   = "",
                status    = CarrierStatus.BOUND,
                updatedAt = System.currentTimeMillis()
            )
            carrierDao.upsert(domain.toEntity())
            Resource.Success(domain)
        } else Resource.Error("绑定失败 (${resp.code()})")
    } catch (e: Exception) {
        Resource.Error(e.message ?: "绑定失败")
    }

    override suspend fun syncMappings(sessionId: String): Resource<Unit> = try {
        val resp = api.getMappings(sessionId)
        if (resp.isSuccessful) { resp.body()!!.forEach { carrierDao.upsert(it.toDomain().toEntity()) }; Resource.Success(Unit) }
        else Resource.Error("同步失败 (${resp.code()})")
    } catch (e: java.io.IOException) { Resource.Error("网络连接失败") }
}

private fun com.DefectTrack.defectpda.data.remote.dto.CarrierMappingDto.toDomain() = CarrierMapping(
    id = id, sessionId = sessionId, carrierNo = carrierNo,
    color = color ?: "", size = size ?: "",
    styleNo = styleNo ?: "", orderId = orderId ?: "",
    status = runCatching { CarrierStatus.valueOf(status.uppercase()) }.getOrDefault(CarrierStatus.UNBOUND),
    updatedAt = System.currentTimeMillis()
)

private fun CarrierMapping.toEntity() = CarrierMappingEntity(
    id = id, sessionId = sessionId, carrierNo = carrierNo, color = color,
    size = size, styleNo = styleNo, orderId = orderId,
    status = status.name, updatedAt = updatedAt
)

private fun CarrierMappingEntity.toDomain() = CarrierMapping(
    id = id, sessionId = sessionId, carrierNo = carrierNo, color = color,
    size = size, styleNo = styleNo, orderId = orderId,
    status = runCatching { CarrierStatus.valueOf(status) }.getOrDefault(CarrierStatus.UNBOUND),
    updatedAt = updatedAt
)
