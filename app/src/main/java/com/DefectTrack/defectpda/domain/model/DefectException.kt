package com.DefectTrack.defectpda.domain.model

data class QuantityReport(
    val id: String,
    val sessionId: String,
    val color: String,
    val size: String,
    val quantity: Int,
    val status: QuantityStatus,
    val submittedAt: Long?,
    val modifyReason: String?
)

enum class QuantityStatus { DRAFT, SUBMITTED, MODIFIED }

data class DefectException(
    val id: String,
    val sessionId: String?,
    val sourceType: ExceptionSource,
    val deviceId: String?,
    val deviceNo: String? = null,
    val stationId: String?,
    val stationName: String? = null,
    val carrierId: String?,
    val carrierNo: String? = null,
    val styleNo: String?,
    val orderId: String?,
    val color: String?,
    val size: String?,
    val occurredAt: Long,
    val status: ExceptionStatus,
    val handleMethod: String?,
    val handleReason: String?,
    val handlerId: String?,
    val resolvedAt: Long?
)

enum class ExceptionSource {
    SCAN_COLLECT, DEVICE, OPERATOR, CARRIER_MAPPING,
    PRODUCTION_SESSION, QUANTITY, DUPLICATE, MANUAL
}

enum class ExceptionStatus { PENDING, HANDLING, RESOLVED, VOIDED }
