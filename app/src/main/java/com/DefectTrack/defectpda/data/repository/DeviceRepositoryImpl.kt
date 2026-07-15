package com.DefectTrack.defectpda.data.repository

import com.DefectTrack.defectpda.data.local.dao.PendingOperationDao
import com.DefectTrack.defectpda.data.local.entity.PendingOperationEntity
import com.DefectTrack.defectpda.data.remote.api.DeviceApi
import com.DefectTrack.defectpda.data.remote.dto.BindDeviceRequest
import com.DefectTrack.defectpda.data.remote.dto.BindOperatorRequest
import com.DefectTrack.defectpda.domain.model.*
import com.DefectTrack.defectpda.domain.repository.DeviceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.UUID

class DeviceRepositoryImpl(
    private val api: DeviceApi,
    private val pendingDao: PendingOperationDao
) : DeviceRepository {

    override fun getDevices(lineId: String): Flow<Resource<List<Device>>> = flow {
        emit(Resource.Loading())
        try {
            val resp = api.getDevices(lineId.ifBlank { null })
            if (resp.isSuccessful) {
                val devices = resp.body()!!.map { dto ->
                    Device(
                        id = dto.id, deviceNo = dto.deviceNo,
                        registeredIp = dto.registeredIp, currentIp = dto.currentIp,
                        stationId = dto.stationId, stationName = dto.stationName,
                        operatorId = dto.operatorId, operatorName = dto.operatorName,
                        status = DeviceStatus.valueOf(dto.status.uppercase()),
                        lastSeenAt = dto.lastSeenAt
                    )
                }
                emit(Resource.Success(devices))
            } else emit(Resource.Error("获取设备列表失败 (${resp.code()})"))
        } catch (e: java.io.IOException) {
            emit(Resource.Error("网络连接失败"))
        }
    }

    override suspend fun bindDevice(deviceId: String, stationId: String): Resource<Unit> = try {
        val resp = api.bindDevice(BindDeviceRequest(deviceId, stationId))
        if (resp.isSuccessful) Resource.Success(Unit)
        else Resource.Error("绑定失败 (${resp.code()})")
    } catch (e: java.io.IOException) {
        // 离线时加入待同步队列
        pendingDao.insert(PendingOperationEntity(
            id = UUID.randomUUID().toString(),
            operationType = "BIND_DEVICE",
            payload = """{"deviceId":"$deviceId","stationId":"$stationId"}"""
        ))
        Resource.Error("网络断开，绑定操作已暂存，联网后自动同步")
    }

    override suspend fun bindOperator(stationId: String, operatorId: String): Resource<Unit> = try {
        val resp = api.bindOperator(BindOperatorRequest(stationId, operatorId, null))
        if (resp.isSuccessful) Resource.Success(Unit)
        else Resource.Error("员工绑定失败 (${resp.code()})")
    } catch (e: java.io.IOException) {
        Resource.Error("网络连接失败")
    }

    override suspend fun refreshDevices(lineId: String): Resource<Unit> = try {
        val resp = api.getDevices(lineId)
        if (resp.isSuccessful) Resource.Success(Unit)
        else Resource.Error("刷新失败 (${resp.code()})")
    } catch (e: java.io.IOException) {
        Resource.Error("网络连接失败")
    }
}
