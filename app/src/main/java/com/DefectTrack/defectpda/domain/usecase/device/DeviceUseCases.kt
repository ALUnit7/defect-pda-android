package com.DefectTrack.defectpda.domain.usecase.device

import com.DefectTrack.defectpda.domain.model.Resource
import com.DefectTrack.defectpda.domain.repository.DeviceRepository

class BindDeviceUseCase(private val repo: DeviceRepository) {
    suspend operator fun invoke(deviceId: String, stationId: String): Resource<Unit> {
        if (deviceId.isBlank()) return Resource.Error("请选择设备")
        if (stationId.isBlank()) return Resource.Error("请选择工位")
        return repo.bindDevice(deviceId, stationId)
    }
}

class BindOperatorUseCase(private val repo: DeviceRepository) {
    suspend operator fun invoke(stationId: String, operatorId: String): Resource<Unit> {
        if (stationId.isBlank()) return Resource.Error("请选择工位")
        if (operatorId.isBlank()) return Resource.Error("请选择员工")
        return repo.bindOperator(stationId, operatorId)
    }
}
