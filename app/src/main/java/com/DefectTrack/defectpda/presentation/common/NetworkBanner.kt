package com.DefectTrack.defectpda.presentation.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.DefectTrack.defectpda.ui.theme.Secondary
import com.DefectTrack.defectpda.ui.theme.StatusError
import com.DefectTrack.defectpda.ui.theme.StatusOnline
import com.DefectTrack.defectpda.ui.theme.StatusWarning
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

enum class NetworkStatus { Online, Offline, ServiceUnreachable, Syncing, SyncError }

@Composable
fun rememberNetworkStatus(): State<NetworkStatus> {
    val manager: NetworkStatusManager = koinInject()
    val scope = rememberCoroutineScope()
    DisposableEffect(Unit) {
        val job = scope.launch { manager.startPolling() }
        onDispose { job.cancel() }
    }
    return manager.status.collectAsState()
}

@Composable
fun NetworkBanner(status: NetworkStatus, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = status != NetworkStatus.Online, modifier = modifier) {
        val (bg, icon, text) = when (status) {
            NetworkStatus.Offline            -> Triple(StatusError,   Icons.Default.WifiOff,      "网络已断开 · 离线模式")
            NetworkStatus.ServiceUnreachable -> Triple(StatusWarning, Icons.Default.CloudOff,     "服务不可达 · 有WiFi但后台未响应")
            NetworkStatus.Syncing            -> Triple(Secondary,     Icons.Default.Sync,          "同步中...")
            NetworkStatus.SyncError          -> Triple(StatusWarning, Icons.Default.SyncProblem,  "同步异常 · 数据可能不完整")
            else -> return@AnimatedVisibility
        }
        Row(
            Modifier.fillMaxWidth().background(bg).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}
