package com.DefectTrack.defectpda.domain.model

data class ProductionSession(
    val id: String,
    val lineId: String,
    val shiftId: String,
    val styleNo: String,
    val orderId: String,
    val supplierId: String,
    val supplierName: String,
    val startTime: Long,
    val endTime: Long?,
    val status: SessionStatus,
    val createdBy: String,
    val presetId: String? = null,      // 本时段使用的映射预设（空=全局标准）
    val presetName: String? = null
)

enum class SessionStatus { IN_PROGRESS, ENDED, CANCELLED }

data class CarrierMapping(
    val id: String,
    val sessionId: String,
    val carrierNo: String,
    val color: String,
    val size: String,
    val styleNo: String,
    val orderId: String,
    val status: CarrierStatus,
    val updatedAt: Long
)

enum class CarrierStatus { UNBOUND, BOUND, IN_USE, EXCEPTION }
