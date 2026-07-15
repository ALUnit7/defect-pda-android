package com.DefectTrack.defectpda.domain.model

data class User(
    val id: String,
    val employeeId: String,
    val name: String,
    val teamId: String,
    val teamName: String,
    val lineId: String,
    val lineName: String,
    val token: String,
    val refreshToken: String,
    val tokenExpiresAt: Long
)

data class Device(
    val id: String,
    val deviceNo: String,
    val registeredIp: String,
    val currentIp: String,
    val stationId: String?,
    val stationName: String?,
    val operatorId: String?,
    val operatorName: String?,
    val status: DeviceStatus,
    val lastSeenAt: Long?
)

enum class DeviceStatus { ONLINE, OFFLINE, IP_ERROR, UNBOUND }

data class Station(
    val id: String,
    val name: String,
    val lineId: String,
    val deviceId: String?,
    val operatorId: String?,
    val operatorName: String?
)
