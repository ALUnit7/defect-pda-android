package com.DefectTrack.defectpda.presentation.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.DefectTrack.defectpda.BuildConfig
import org.koin.androidx.compose.koinViewModel
import java.io.File

/**
 * 应用内自动更新对话框。放在 MainScreen 内即可：
 *   - 进入后检查一次云端版本
 *   - 有新版本 → 弹窗「发现新版本」
 *   - 点「立即更新」→ 流式下载并显示进度 → 完成后拉起系统安装器
 *   - 非强制更新可「稍后」；强制更新无取消按钮
 */
@Composable
fun AppUpdateDialog() {
    val vm: UpdateViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) { vm.checkForUpdate() }

    // 下载完成 → 拉起安装
    LaunchedEffect(state.downloadedFile) {
        state.downloadedFile?.let { file ->
            installApk(context, file)
            vm.onInstallLaunched()
        }
    }

    val info = state.info ?: return

    AlertDialog(
        onDismissRequest = { if (!info.forced && !state.downloading) vm.dismiss() },
        title = { Text("发现新版本 ${info.versionName}") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (info.releaseNotes.isNotBlank()) Text(info.releaseNotes)
                if (state.downloading) {
                    val p = state.progress
                    Text(
                        if (p >= 0) "正在下载… $p%" else "正在下载…",
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    if (p >= 0) {
                        LinearProgressIndicator(
                            progress = { p / 100f },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                    }
                }
                state.error?.let { Text("更新失败：$it", modifier = Modifier.padding(top = 8.dp)) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { vm.download() },
                enabled = !state.downloading
            ) { Text(if (state.error != null) "重试" else "立即更新") }
        },
        dismissButton = {
            if (!info.forced && !state.downloading) {
                TextButton(onClick = { vm.dismiss() }) { Text("稍后") }
            }
        }
    )
}

/**
 * 拉起系统安装器。API 26+ 需先确认"安装未知应用"权限，未授权则跳到系统设置页。
 */
private fun installApk(context: Context, file: File) {
    // 检查未知来源安装权限
    if (!context.packageManager.canRequestPackageInstalls()) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
        return
    }
    val uri: Uri = FileProvider.getUriForFile(
        context,
        "${BuildConfig.APPLICATION_ID}.fileprovider",
        file
    )
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
