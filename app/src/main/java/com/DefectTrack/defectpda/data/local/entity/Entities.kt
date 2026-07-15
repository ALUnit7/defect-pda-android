package com.DefectTrack.defectpda.data.local.entity

import androidx.room.*

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
    val lineId: String,
    val shiftId: String,
    val styleNo: String,
    val orderId: String,
    val supplierId: String,
    val supplierName: String,
    val startTime: Long,
    val endTime: Long?,
    val status: String,
    val createdBy: String,
    val presetId: String? = null,   // 映射预设 UUID（用于数量录入颜色/尺码下拉）
    val syncedAt: Long = 0L
)

@Entity(
    tableName = "carrier_mappings",
    foreignKeys = [ForeignKey(
        entity = SessionEntity::class,
        parentColumns = ["id"],
        childColumns = ["sessionId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("sessionId")]
)
data class CarrierMappingEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val carrierNo: String,
    val color: String,
    val size: String,
    val styleNo: String,
    val orderId: String,
    val status: String,
    val updatedAt: Long
)

@Entity(tableName = "quantity_reports", indices = [Index("sessionId")])
data class QuantityReportEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val color: String,
    val size: String,
    val quantity: Int,
    val status: String,
    val submittedAt: Long?,
    val modifyReason: String?,
    val syncedAt: Long = 0L
)

@Entity(tableName = "exceptions")
data class ExceptionEntity(
    @PrimaryKey val id: String,
    val sessionId: String?,
    val sourceType: String,
    val deviceId: String?,
    val stationId: String?,
    val carrierId: String?,
    val styleNo: String?,
    val orderId: String?,
    val color: String?,
    val size: String?,
    val occurredAt: Long,
    val status: String,
    val handleMethod: String?,
    val handleReason: String?,
    val handlerId: String?,
    val resolvedAt: Long?
)

@Entity(tableName = "pending_operations")
data class PendingOperationEntity(
    @PrimaryKey val id: String,
    val operationType: String,
    val payload: String,
    val createdAt: Long = System.currentTimeMillis(),
    val retryCount: Int = 0,
    val status: String = "PENDING"
)
