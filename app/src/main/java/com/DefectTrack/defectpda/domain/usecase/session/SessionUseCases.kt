package com.DefectTrack.defectpda.domain.usecase.session

import com.DefectTrack.defectpda.domain.model.*
import com.DefectTrack.defectpda.domain.repository.SessionRepository

class GetSessionsUseCase(private val repo: SessionRepository) {
    operator fun invoke(lineId: String) = repo.getSessions(lineId)
}

class CreateSessionUseCase(private val repo: SessionRepository) {
    suspend operator fun invoke(session: ProductionSession): Resource<ProductionSession> {
        if (session.styleNo.isBlank()) return Resource.Error("请输入款号")
        if (session.orderId.isBlank()) return Resource.Error("请输入订单号")
        return repo.createSession(session)
    }
}

class EndSessionUseCase(private val repo: SessionRepository) {
    suspend operator fun invoke(sessionId: String) = repo.endSession(sessionId)
}
