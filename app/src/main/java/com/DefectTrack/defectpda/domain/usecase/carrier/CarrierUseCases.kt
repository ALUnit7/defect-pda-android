package com.DefectTrack.defectpda.domain.usecase.carrier

import com.DefectTrack.defectpda.domain.model.Resource
import com.DefectTrack.defectpda.domain.repository.CarrierRepository

class GetMappingsUseCase(private val repo: CarrierRepository) {
    operator fun invoke(sessionId: String) = repo.getMappings(sessionId)
}

class BindCarrierUseCase(private val repo: CarrierRepository) {
    suspend operator fun invoke(sessionId: String, carrierNo: String, color: String, size: String): Resource<*> {
        if (carrierNo.isBlank()) return Resource.Error<Unit>("请输入款式夹编号")
        if (color.isBlank()) return Resource.Error<Unit>("请选择颜色")
        if (size.isBlank()) return Resource.Error<Unit>("请选择尺码")
        return repo.bindCarrier(sessionId, carrierNo, color, size)
    }
}
