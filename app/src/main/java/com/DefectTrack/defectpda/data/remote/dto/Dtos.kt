package com.DefectTrack.defectpda.data.remote.dto

import com.squareup.moshi.JsonClass

// Auth
@JsonClass(generateAdapter = false)
data class LoginRequest(val employeeId: String, val password: String, val deviceId: String)
@JsonClass(generateAdapter = false)
data class LoginResponse(val token: String, val refreshToken: String, val expiresAt: Long, val user: UserDto, val pdaNo: String? = null)
@JsonClass(generateAdapter = false)
data class RefreshRequest(val refreshToken: String)

@JsonClass(generateAdapter = false)
data class UserDto(
    val id: String, val employeeId: String, val name: String,
    val role: String? = null,
    val teamId: String? = null, val teamName: String? = null,
    val lineId: String? = null, val lineName: String? = null,
    val pdaNo: String? = null
)

// Device
@JsonClass(generateAdapter = false)
data class DeviceDto(
    val id: String, val deviceNo: String, val registeredIp: String,
    val currentIp: String, val stationId: String?, val stationName: String?,
    val operatorId: String?, val operatorName: String?, val status: String, val lastSeenAt: Long?
)
@JsonClass(generateAdapter = false)
data class BindDeviceRequest(val deviceId: String, val stationId: String)
@JsonClass(generateAdapter = false)
data class BindOperatorRequest(val stationId: String, val operatorId: String, val validUntil: Long?)

// Session
@JsonClass(generateAdapter = false)
data class SessionDto(
    val id: String, val lineId: String,
    val shiftId: String? = null, val supplierId: String? = null, val supplierName: String? = null,
    val styleNo: String, val orderId: String, val startTime: Long, val endTime: Long?, val status: String,
    val presetId: String? = null, val presetName: String? = null
)
@JsonClass(generateAdapter = false)
data class CreateSessionRequest(
    val lineId: String, val shiftId: String, val styleNo: String,
    val orderId: String, val supplierId: String, val startTime: Long,
    val presetId: String? = null
)

// 映射预设（PDA 创建时段时选择）
@JsonClass(generateAdapter = false)
data class PresetDto(
    val id: String, val name: String,
    val description: String? = null, val isDefault: Boolean = false
)
// 预设颜色/尺码条目（用于数量录入下拉）
@JsonClass(generateAdapter = false)
data class PresetEntryDto(val code: String, val label: String)
@JsonClass(generateAdapter = false)
data class PresetItemsDto(
    val colors: List<PresetEntryDto> = emptyList(),
    val sizes: List<PresetEntryDto> = emptyList()
)
// 供应商 / 款号（PDA 创建时段下拉选单）
@JsonClass(generateAdapter = false)
data class SupplierDto(val id: String, val code: String, val name: String, val status: String? = null)
@JsonClass(generateAdapter = false)
data class StyleDto(
    val id: String, val styleNo: String, val orderId: String,
    val supplierId: String? = null, val status: String? = null
)

// Carrier
@JsonClass(generateAdapter = false)
data class CarrierMappingDto(
    val id: String, val sessionId: String, val carrierNo: String,
    val color: String? = null, val size: String? = null,
    val styleNo: String? = null, val orderId: String? = null, val status: String
)
@JsonClass(generateAdapter = false)
data class BindCarrierRequest(val carrierNo: String, val color: String, val size: String)
@JsonClass(generateAdapter = false)
data class TemplateDto(val id: String, val name: String, val specs: List<SpecItem>)
@JsonClass(generateAdapter = false)
data class SpecItem(val color: String, val size: String)

// Quantity
@JsonClass(generateAdapter = false)
data class QuantityRequest(
    val sessionId: String, val color: String, val size: String,
    val quantity: Int, val status: String, val modifyReason: String?
)
@JsonClass(generateAdapter = false)
data class QuantityDto(
    val id: String, val sessionId: String, val color: String,
    val size: String, val quantity: Int, val status: String
)

// Exception
@JsonClass(generateAdapter = false)
data class ExceptionDto(
    val id: String, val sessionId: String?, val sourceType: String,
    val deviceId: String?, val deviceNo: String? = null,
    val stationId: String?, val stationName: String? = null,
    val carrierId: String?, val carrierNo: String? = null,
    val styleNo: String?, val orderId: String?, val color: String?, val size: String?,
    val occurredAt: Long, val status: String
)
@JsonClass(generateAdapter = false)
data class HandleExceptionRequest(
    val method: String, val reason: String,
    val sessionId: String? = null, val stationId: String? = null,
    val operatorId: String? = null
)

// Statistics
@JsonClass(generateAdapter = false)
data class StatsCacheDto(
    val sessionId: String,
    val totalProduced: Int = 0,
    val defectCount: Int = 0,        // 瑕疵点数（总事件次数）
    val defectiveItems: Int = 0,     // 不合格件数（distinct carrier）
    val defectRate: Float? = null,
    val topDefects: String? = null,
    val colorSizeStats: String? = null,
    val computedAt: Long = 0
)
@JsonClass(generateAdapter = false)
data class StatisticsDto(
    val lineId: String, val totalProduced: Int, val defectCount: Int,
    val defectPointCount: Int, val defectRate: Float?, val pendingExceptions: Int,
    val updatedAt: Long, val sessions: List<SessionSummaryDto>
)
@JsonClass(generateAdapter = false)
data class SessionSummaryDto(
    val sessionId: String, val styleNo: String, val orderId: String,
    val produced: Int, val defectCount: Int, val defectRate: Float?
)
@JsonClass(generateAdapter = false)
data class StyleDetailDto(
    val sessionId: String,
    val totalProduced: Int = 0,
    val defectCount: Int = 0,
    val defectRate: Float? = null,
    val topDefects: String? = null,     // JSON string from backend
    val colorSizeStats: String? = null, // JSON string from backend
    val repairStats: String? = null,
    val computedAt: Long = 0
)
@JsonClass(generateAdapter = false)
data class TopDefectDto(val type: String, val count: Int, val ratio: Float)
@JsonClass(generateAdapter = false)
data class ColorSizeStatDto(
    val color: String, val size: String, val produced: Int,
    val defectCount: Int, val defectRate: Float?
)
@JsonClass(generateAdapter = false)
data class FeedbackRequest(val type: String, val content: String, val sessionId: String?)

// Feedback (history)
@JsonClass(generateAdapter = false)
data class FeedbackDto(val id: String, val type: String, val content: String, val status: String, val submittedAt: Long)
@JsonClass(generateAdapter = false)
data class CreateFeedbackRequest(val sessionId: String?, val type: String, val content: String)

// 颜色/尺码编码映射
@JsonClass(generateAdapter = false)
data class CodeMappingDto(
    val id: String,
    val mappingType: String,  // "COLOR" or "SIZE"
    val code: String,
    val label: String,
    val isActive: Boolean = true,
    val isPreset: Boolean = false,
    val sortOrder: Int = 0
)

// App 自动更新
@JsonClass(generateAdapter = false)
data class VersionInfoDto(
    val versionCode: Int = 0,
    val versionName: String = "",
    val releaseNotes: String = "",
    val forced: Boolean = false
)

// Paging
@JsonClass(generateAdapter = false)
data class PagedResponse<T>(val data: List<T>, val total: Int, val page: Int)

// Sync
@JsonClass(generateAdapter = false)
data class SyncOperationItem(val id: String, val operationType: String, val payload: String, val createdAt: Long)
@JsonClass(generateAdapter = false)
data class SyncRequest(val operations: List<SyncOperationItem>)
@JsonClass(generateAdapter = false)
data class SyncResult(val syncedIds: List<String>)
