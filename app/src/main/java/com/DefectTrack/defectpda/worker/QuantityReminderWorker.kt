package com.DefectTrack.defectpda.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.*
import org.koin.core.component.KoinComponent
import java.util.concurrent.TimeUnit

class QuantityReminderWorker(ctx: Context, params: WorkerParameters) :
    CoroutineWorker(ctx, params), KoinComponent {

    override suspend fun doWork(): Result {
        val minutesBefore = inputData.getLong(KEY_MINUTES_BEFORE, 30)
        showNotification(
            title = "生产数量上报提醒",
            body = "距下班还有 $minutesBefore 分钟，请及时完成数量上报"
        )
        return Result.success()
    }

    private fun showNotification(title: String, body: String) {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "quantity_reminder"
        nm.createNotificationChannel(
            NotificationChannel(channelId, "数量上报提醒", NotificationManager.IMPORTANCE_HIGH)
        )
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val KEY_MINUTES_BEFORE = "minutes_before"
        private const val NOTIFICATION_ID = 1001

        fun schedule(workManager: WorkManager, shiftEndMs: Long) {
            val now = System.currentTimeMillis()
            listOf(30L, 10L).forEach { minutesBefore ->
                val delay = shiftEndMs - now - minutesBefore * 60 * 1000
                if (delay > 0) {
                    val req = OneTimeWorkRequestBuilder<QuantityReminderWorker>()
                        .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                        .setInputData(workDataOf(KEY_MINUTES_BEFORE to minutesBefore))
                        .addTag("quantity_reminder_${minutesBefore}min")
                        .build()
                    workManager.enqueueUniqueWork(
                        "reminder_${minutesBefore}min",
                        ExistingWorkPolicy.REPLACE,
                        req
                    )
                }
            }
        }
    }
}
