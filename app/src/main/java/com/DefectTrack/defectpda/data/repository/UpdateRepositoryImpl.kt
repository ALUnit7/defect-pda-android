package com.DefectTrack.defectpda.data.repository

import android.content.Context
import com.DefectTrack.defectpda.BuildConfig
import com.DefectTrack.defectpda.data.remote.api.UpdateApi
import com.DefectTrack.defectpda.domain.model.AppUpdateInfo
import com.DefectTrack.defectpda.domain.model.Resource
import com.DefectTrack.defectpda.domain.repository.UpdateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class UpdateRepositoryImpl(
    private val api: UpdateApi,
    private val context: Context
) : UpdateRepository {

    /**
     * 查询云端最新版本；仅当 versionCode 大于本地时返回 AppUpdateInfo，否则 null（已是最新）。
     */
    override suspend fun checkForUpdate(): Resource<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        try {
            val resp = api.getLatestVersion()
            if (!resp.isSuccessful) return@withContext Resource.Error("检查更新失败 (${resp.code()})")
            val dto = resp.body() ?: return@withContext Resource.Success(null)
            if (dto.versionCode > BuildConfig.VERSION_CODE) {
                Resource.Success(
                    AppUpdateInfo(
                        versionCode = dto.versionCode,
                        versionName = dto.versionName,
                        releaseNotes = dto.releaseNotes,
                        forced = dto.forced
                    )
                )
            } else {
                Resource.Success(null)  // 已是最新
            }
        } catch (e: Exception) {
            Resource.Error(e.message ?: "检查更新失败")
        }
    }

    /**
     * 流式下载 APK 到应用私有外部目录，返回文件。onProgress 回传 0..100（-1 表示总长未知）。
     */
    override suspend fun downloadApk(onProgress: (Int) -> Unit): Resource<File> = withContext(Dispatchers.IO) {
        try {
            val resp = api.downloadApk()
            if (!resp.isSuccessful) return@withContext Resource.Error("下载失败 (${resp.code()})")
            val body = resp.body() ?: return@withContext Resource.Error("下载内容为空")

            val outDir = context.getExternalFilesDir(null) ?: context.cacheDir
            val outFile = File(outDir, "app-latest.apk")
            if (outFile.exists()) outFile.delete()

            val total = body.contentLength()
            body.byteStream().use { input ->
                outFile.outputStream().use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var readBytes: Long = 0
                    var count = input.read(buffer)
                    var lastPct = -1
                    while (count >= 0) {
                        output.write(buffer, 0, count)
                        readBytes += count
                        if (total > 0) {
                            val pct = (readBytes * 100 / total).toInt()
                            if (pct != lastPct) { lastPct = pct; onProgress(pct) }
                        } else {
                            onProgress(-1)
                        }
                        count = input.read(buffer)
                    }
                    output.flush()
                }
            }
            Resource.Success(outFile)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "下载失败")
        }
    }
}
