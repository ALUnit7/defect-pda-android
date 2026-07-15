package com.DefectTrack.defectpda.data.repository

import com.DefectTrack.defectpda.data.remote.api.StatisticsApi
import com.DefectTrack.defectpda.data.remote.dto.FeedbackRequest
import com.DefectTrack.defectpda.domain.model.*
import com.DefectTrack.defectpda.domain.repository.StatisticsRepository

class StatisticsRepositoryImpl(private val api: StatisticsApi) : StatisticsRepository {

    override suspend fun getOverview(lineId: String): Resource<Statistics> {
        android.util.Log.e("StatsDebug", "getOverview called lineId=$lineId")
        return try {
        val resp = api.getOverview(lineId.ifBlank { null })
        android.util.Log.e("StatsDebug", "resp code=${resp.code()} success=${resp.isSuccessful}")
        if (resp.isSuccessful) {
            val list = resp.body() ?: emptyList()
            android.util.Log.e("StatsDebug", "list size=${list.size}")
            list.forEach { android.util.Log.e("StatsDebug", "dto: produced=${it.totalProduced} defCnt=${it.defectCount} defItems=${it.defectiveItems} rate=${it.defectRate}") }
            val total    = list.sumOf { it.totalProduced }
            val defPts   = list.sumOf { it.defectCount }
            val defItems = list.sumOf { it.defectiveItems }
            val rate     = list.mapNotNull { it.defectRate }.let { rates ->
                if (rates.isEmpty()) null else rates.average().toFloat()
            }
            android.util.Log.e("StatsDebug", "computed rate=$rate defItems=$defItems defPts=$defPts")
            Resource.Success(Statistics(
                sessionId        = lineId,
                totalProduced    = total,
                defectCount      = defItems,       // 不合格件数
                defectPointCount = defPts,         // 瑕疵点数
                defectRate       = rate,           // 后端算好的不良率
                topDefects       = emptyList(),
                colorSizeStats   = emptyList(),
                pendingExceptions = 0,
                updatedAt        = System.currentTimeMillis(),
                sessions         = list.map { SessionStat(it.sessionId, it.totalProduced, it.defectiveItems, it.defectRate) }
            ))
        } else Resource.Error("获取统计失败 (${resp.code()})")
        } catch (e: Exception) {
            android.util.Log.e("StatsDebug", "exception: ${e::class.simpleName} ${e.message}")
            Resource.Error(e.message ?: "获取统计失败")
        }
    }

    override suspend fun getStyleDetail(sessionId: String): Resource<Statistics> = try {
        val resp = api.getStyleDetail(sessionId)
        if (resp.isSuccessful) {
            val dto = resp.body()!!
            // topDefects: {"跳线":4,"线头":2} → List<TopDefect>
            val topDefects = runCatching {
                val obj = org.json.JSONObject(dto.topDefects ?: "{}")
                val total = obj.keys().asSequence().sumOf { obj.getInt(it) }.toFloat()
                obj.keys().asSequence().map { k ->
                    val c = obj.getInt(k)
                    TopDefect(k, c, if (total > 0) c / total else 0f)
                }.sortedByDescending { it.count }.toList()
            }.getOrDefault(emptyList())
            // colorSizeStats: [{"color":"黑色","size":"S","count":3}]
            val colorStats = runCatching {
                val arr = org.json.JSONArray(dto.colorSizeStats ?: "[]")
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val itemCount = o.optInt("count", 0)   // 件数（distinct carrier）
                    val defects   = o.optInt("defects", itemCount) // 瑕疵点数
                    ColorSizeStatItem(
                        o.optString("color"), o.optString("size"),
                        produced   = itemCount,
                        defectCount= defects,
                        defectRate = if (itemCount > 0) defects.toFloat() / itemCount else null
                    )
                }
            }.getOrDefault(emptyList())
            Resource.Success(Statistics(
                sessionId = sessionId,
                totalProduced = dto.totalProduced,
                defectCount = dto.defectCount,
                defectPointCount = dto.defectCount,
                defectRate = dto.defectRate,
                topDefects = topDefects,
                colorSizeStats = colorStats,
                pendingExceptions = 0,
                updatedAt = dto.computedAt,
                repairStats = dto.repairStats
            ))
        } else Resource.Error("获取详情失败 (${resp.code()})")
    } catch (e: java.io.IOException) { Resource.Error("网络连接失败") }

    override suspend fun submitFeedback(type: String, content: String, sessionId: String?): Resource<Unit> = try {
        val resp = api.submitFeedback(FeedbackRequest(type, content, sessionId))
        if (resp.isSuccessful) Resource.Success(Unit) else Resource.Error("提交失败 (${resp.code()})")
    } catch (e: java.io.IOException) { Resource.Error("网络连接失败") }
}

private fun com.DefectTrack.defectpda.data.remote.dto.StatisticsDto.toDomain() = Statistics(
    sessionId = lineId, totalProduced = totalProduced, defectCount = defectCount,
    defectPointCount = defectPointCount, defectRate = defectRate,
    topDefects = emptyList(), colorSizeStats = emptyList(),
    pendingExceptions = 0, updatedAt = updatedAt
)
