package com.DefectTrack.defectpda.domain.model

/** 云端最新版本信息（已判定为“有更新”时才构造）。 */
data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val releaseNotes: String,
    val forced: Boolean
)
