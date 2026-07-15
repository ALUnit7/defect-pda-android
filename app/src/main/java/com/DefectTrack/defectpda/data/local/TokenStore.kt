package com.DefectTrack.defectpda.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_prefs")

class TokenStore(private val context: Context) {

    private object Keys {
        val TOKEN         = stringPreferencesKey("token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val EXPIRES_AT    = longPreferencesKey("expires_at")
        val USER_ID       = stringPreferencesKey("user_id")
        val USER_NAME     = stringPreferencesKey("user_name")
        val LINE_ID       = stringPreferencesKey("line_id")
        val LINE_NAME     = stringPreferencesKey("line_name")
        val EMPLOYEE_ID   = stringPreferencesKey("employee_id")
        val PDA_NO        = stringPreferencesKey("pda_no")
        val TEAM_NAME     = stringPreferencesKey("team_name")
    }

    val isLoggedIn: Flow<Boolean> = context.dataStore.data.map {
        val token = it[Keys.TOKEN]
        val expiresAt = it[Keys.EXPIRES_AT] ?: 0L
        token != null && System.currentTimeMillis() < expiresAt
    }

    suspend fun save(token: String, refreshToken: String, expiresAt: Long, userId: String, lineId: String, userName: String = "", employeeId: String = "", lineName: String = "", pdaNo: String = "", teamName: String = "") {
        context.dataStore.edit {
            it[Keys.TOKEN]         = token
            it[Keys.REFRESH_TOKEN] = refreshToken
            it[Keys.EXPIRES_AT]    = expiresAt
            it[Keys.USER_ID]       = userId
            it[Keys.USER_NAME]     = userName
            it[Keys.LINE_ID]       = lineId
            if (employeeId.isNotBlank()) it[Keys.EMPLOYEE_ID] = employeeId
            if (lineName.isNotBlank()) it[Keys.LINE_NAME] = lineName
            if (pdaNo.isNotBlank()) it[Keys.PDA_NO] = pdaNo
            if (teamName.isNotBlank()) it[Keys.TEAM_NAME] = teamName
        }
    }

    suspend fun clear() = context.dataStore.edit { it.clear() }

    suspend fun getToken(): String?        = context.dataStore.data.map { it[Keys.TOKEN] }.first()
    suspend fun getRefreshToken(): String? = context.dataStore.data.map { it[Keys.REFRESH_TOKEN] }.first()
    suspend fun getLineId(): String?       = context.dataStore.data.map { it[Keys.LINE_ID] }.first()
    suspend fun getLineName(): String?     = context.dataStore.data.map { it[Keys.LINE_NAME] }.first()
    suspend fun getUserName(): String?     = context.dataStore.data.map { it[Keys.USER_NAME] }.first()
    suspend fun getEmployeeId(): String?   = context.dataStore.data.map { it[Keys.EMPLOYEE_ID] }.first()
    suspend fun getPdaNo(): String?        = context.dataStore.data.map { it[Keys.PDA_NO] }.first()
    suspend fun getTeamName(): String?     = context.dataStore.data.map { it[Keys.TEAM_NAME] }.first()

    suspend fun isNearExpiry(): Boolean {
        val expiresAt = context.dataStore.data.map { it[Keys.EXPIRES_AT] ?: 0L }.first()
        return System.currentTimeMillis() > expiresAt - 1_800_000L
    }
}
