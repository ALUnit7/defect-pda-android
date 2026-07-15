package com.DefectTrack.defectpda.domain.model

data class Statistics(
    val sessionId: String,
    val totalProduced: Int,
    val defectCount: Int,
    val defectPointCount: Int,
    val defectRate: Float?,
    val topDefects: List<TopDefect>,
    val colorSizeStats: List<ColorSizeStatItem>,
    val pendingExceptions: Int,
    val updatedAt: Long,
    val repairStats: String? = null,
    val sessions: List<SessionStat> = emptyList()
)

data class SessionStat(val sessionId: String, val totalProduced: Int, val defectCount: Int, val defectRate: Float?)

data class TopDefect(val type: String, val count: Int, val ratio: Float)

data class ColorSizeStatItem(
    val color: String,
    val size: String,
    val produced: Int,
    val defectCount: Int,
    val defectRate: Float?
)

// 通用结果包装
sealed class Resource<T> {
    class Loading<T> : Resource<T>()
    data class Success<T>(val data: T) : Resource<T>()
    data class Error<T>(val message: String, val code: Int = -1, val cachedData: T? = null) : Resource<T>()
}
