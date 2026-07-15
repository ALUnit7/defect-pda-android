package com.DefectTrack.defectpda.presentation.common

import android.content.Context
import android.net.ConnectivityManager
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.DefectTrack.defectpda.BuildConfig
import com.DefectTrack.defectpda.worker.SyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class NetworkStatusManager(private val context: Context, private val okHttp: OkHttpClient) {

    private val _status = MutableStateFlow(NetworkStatus.Online)
    val status: StateFlow<NetworkStatus> = _status.asStateFlow()

    // 连续不可达次数——达到阈值才报警，避免容器重启/瞬时丢包造成的误报
    private var unreachableStreak = 0

    suspend fun startPolling() {
        while (true) {
            val status = resolve()
            _status.value = status
            // 正常时 10 秒轮询；异常期间加快到 3 秒，让恢复被更快感知
            delay(if (status == NetworkStatus.Online) 10_000 else 3_000)
        }
    }

    private fun isSyncing(): Boolean =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork(SyncWorker.WORK_NAME)
            .get().any { it.state == WorkInfo.State.RUNNING }

    private fun isLastSyncFailed(): Boolean =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork(SyncWorker.WORK_NAME)
            .get().any { it.state == WorkInfo.State.FAILED }

    private fun hasNetwork(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.activeNetwork != null
    }

    private suspend fun isBackendReachable(): Boolean = try {
        val url = "${BuildConfig.BASE_URL.trimEnd('/')}/actuator/health"
        val resp = withContext(Dispatchers.IO) {
            okHttp.newCall(Request.Builder().url(url).build()).execute()
        }
        val ok = resp.code == 200
        resp.close()
        ok
    } catch (_: Exception) { false }

    private suspend fun resolve(): NetworkStatus {
        if (isSyncing()) { unreachableStreak = 0; return NetworkStatus.Syncing }
        if (!hasNetwork()) { unreachableStreak = 0; return NetworkStatus.Offline }
        if (!isBackendReachable()) {
            unreachableStreak++
            // 连续 3 次(约 10 秒)才判定为异常；未达阈值继续视为在线，避免误报
            if (unreachableStreak < UNREACHABLE_THRESHOLD) return NetworkStatus.Online
            return if (isLastSyncFailed()) NetworkStatus.SyncError else NetworkStatus.ServiceUnreachable
        }
        unreachableStreak = 0
        return NetworkStatus.Online
    }

    companion object { private const val UNREACHABLE_THRESHOLD = 3 }
}
