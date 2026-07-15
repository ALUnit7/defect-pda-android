package com.DefectTrack.defectpda.worker

import android.content.Context
import androidx.work.*
import com.DefectTrack.defectpda.data.local.AppDatabase
import com.DefectTrack.defectpda.data.remote.api.SyncApi
import com.DefectTrack.defectpda.data.remote.dto.SyncOperationItem
import com.DefectTrack.defectpda.data.remote.dto.SyncRequest
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

// 网络恢复后同步离线操作队列
class SyncWorker(ctx: Context, params: WorkerParameters) :
    CoroutineWorker(ctx, params), KoinComponent {

    private val db: AppDatabase by inject()
    private val syncApi: SyncApi by inject()

    override suspend fun doWork(): Result {
        return try {
            val dao = db.pendingOperationDao()
            val pending = dao.findUnsynced()
            if (pending.isEmpty()) return Result.success()
            val request = SyncRequest(pending.map {
                SyncOperationItem(it.id, it.operationType, it.payload, it.createdAt)
            })
            val response = syncApi.syncOperations(request)
            if (response.isSuccessful) {
                val synced = response.body()?.syncedIds ?: pending.map { it.id }
                dao.markSynced(synced)
                Result.success()
            } else {
                if (runAttemptCount < 3) Result.retry() else Result.failure()
            }
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "SyncWorker"
        fun enqueue(workManager: WorkManager) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            workManager.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}

// 定时刷新设备状态（60s 间隔）
class DevicePollingWorker(ctx: Context, params: WorkerParameters) :
    CoroutineWorker(ctx, params), KoinComponent {

    private val deviceRepo: com.DefectTrack.defectpda.domain.repository.DeviceRepository by inject()
    private val tokenStore: com.DefectTrack.defectpda.data.local.TokenStore by inject()

    override suspend fun doWork(): Result {
        return try {
            val lineId = tokenStore.getLineId() ?: return Result.success()
            deviceRepo.refreshDevices(lineId)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "DevicePollingWorker"
        fun enqueue(workManager: WorkManager) {
            val request = PeriodicWorkRequestBuilder<DevicePollingWorker>(60, TimeUnit.SECONDS)
                .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                .build()
            workManager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}


