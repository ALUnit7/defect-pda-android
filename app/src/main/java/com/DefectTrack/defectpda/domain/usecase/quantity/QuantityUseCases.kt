package com.DefectTrack.defectpda.domain.usecase.quantity

import com.DefectTrack.defectpda.domain.model.QuantityReport
import com.DefectTrack.defectpda.domain.model.QuantityStatus
import com.DefectTrack.defectpda.domain.model.Resource
import com.DefectTrack.defectpda.domain.repository.QuantityRepository
import java.util.UUID

class SaveDraftUseCase(private val repo: QuantityRepository) {
    suspend operator fun invoke(sessionId: String, color: String, size: String, quantity: Int): Resource<Unit> {
        if (quantity < 0) return Resource.Error("数量不能为负数")
        val report = QuantityReport(UUID.randomUUID().toString(), sessionId, color, size, quantity, QuantityStatus.DRAFT, null, null)
        return repo.saveDraft(report)
    }
}

class SubmitQuantityUseCase(private val repo: QuantityRepository) {
    suspend operator fun invoke(sessionId: String, reports: List<QuantityReport>): Resource<Unit> {
        if (reports.isEmpty()) return Resource.Error("无数量数据可提交")
        return repo.submit(sessionId, reports)
    }
}
