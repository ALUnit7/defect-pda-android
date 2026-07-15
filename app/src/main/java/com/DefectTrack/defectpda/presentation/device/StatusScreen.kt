package com.DefectTrack.defectpda.presentation.device

import android.content.Context
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.DefectTrack.defectpda.BuildConfig
import com.DefectTrack.defectpda.data.local.TokenStore
import com.DefectTrack.defectpda.data.remote.api.DeviceApi
import com.DefectTrack.defectpda.data.remote.dto.DeviceDto
import com.DefectTrack.defectpda.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.*

private data class PdaNetStatus(
    val online: Boolean?, val serviceReachable: Boolean?,
    val latencyMs: Long?, val ssid: String?, val ip: String?,
    val lastComm: Long?
)

@Composable
fun PdaStatusScreen() {
    val context = LocalContext.current
    val tokenStore: TokenStore = koinInject()
    val deviceApi: DeviceApi = koinInject()
    val okHttp: OkHttpClient = koinInject()
    var status by remember { mutableStateOf(PdaNetStatus(null, null, null, null, null, null)) }
    var devices by remember { mutableStateOf<List<DeviceDto>>(emptyList()) }

    // Fix B: load userName independently on IO to avoid missing it when refresh runs too fast
    var userName by remember { mutableStateOf("加载中…") }
    LaunchedEffect(Unit) {
        userName = withContext(Dispatchers.IO) {
            try { tokenStore.getUserName() ?: "—" } catch (_: Exception) { "—" }
        }
    }

    suspend fun refresh() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val hasNet = cm.activeNetwork != null

        // Fix A: prefer NetworkCapabilities.transportInfo on API 29+, fallback to deprecated WifiManager
        val ssid = try {
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                val nc = cm.getNetworkCapabilities(cm.activeNetwork)
                val wifiInfo = nc?.transportInfo as? android.net.wifi.WifiInfo
                wifiInfo?.ssid?.removeSurrounding("\"")?.takeIf { it.isNotEmpty() && it != "<unknown ssid>" }
            } else null
        } catch (_: Exception) { null } ?: try {
            @Suppress("DEPRECATION")
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            wm.connectionInfo.ssid?.removeSurrounding("\"")?.takeIf { it.isNotEmpty() && it != "<unknown ssid>" }
        } catch (_: Exception) { null }

        val ip = try {
            @Suppress("DEPRECATION")
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            val ipInt = wm.connectionInfo.ipAddress
            if (ipInt != 0) "%d.%d.%d.%d".format(
                ipInt and 0xff, (ipInt shr 8) and 0xff, (ipInt shr 16) and 0xff, (ipInt shr 24) and 0xff
            ) else null
        } catch (_: Exception) { null }

        if (!hasNet) {
            status = PdaNetStatus(false, null, null, ssid, ip, status.lastComm); return
        }

        var latency: Long? = null; var reachable = false
        try {
            val baseUrl = BuildConfig.BASE_URL.trimEnd('/')
            val start = System.currentTimeMillis()
            val resp = withContext(Dispatchers.IO) {
                okHttp.newCall(Request.Builder().url("$baseUrl/actuator/health").build()).execute()
            }
            reachable = resp.code == 200
            latency = System.currentTimeMillis() - start
            resp.close()
        } catch (_: Exception) {}

        status = PdaNetStatus(true, reachable, latency, ssid, ip,
            if (reachable) System.currentTimeMillis() else status.lastComm)

        if (reachable) {
            try { devices = deviceApi.getDevices(null).body() ?: emptyList() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(Unit) { while (true) { refresh(); delay(15_000) } }

    val (dotColor, headline, subline) = when {
        status.online == null            -> Triple(StatusGray, "检测中...", "")
        status.online == false           -> Triple(StatusError, "掉线", "无网络连接")
        status.serviceReachable == true  -> Triple(StatusOnline, "在线", "服务端通讯正常")
        else                             -> Triple(StatusWarning, "服务不可达", "有网络但后台未响应")
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val onlineCount  = devices.count { it.status == "ONLINE" }
    val offlineCount = devices.count { it.status == "OFFLINE" }
    val ipErrCount   = devices.count { it.currentIp != null && it.currentIp != it.registeredIp }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.Circle, null, tint = dotColor, modifier = Modifier.size(18.dp))
                        Text(headline, style = MaterialTheme.typography.titleMedium.copy(color = dotColor))
                    }
                    Text(subline, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    StatusRow("Wi-Fi 名称", status.ssid ?: "—")
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    StatusRow("PDA IP 地址", status.ip ?: "—")
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    StatusRow("接口延迟", status.latencyMs?.let { "${it}ms" } ?: "—")
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    StatusRow("上次通讯", status.lastComm?.let { timeFmt.format(Date(it)) } ?: "—")
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    StatusRow("当前用户", userName)
                }
            }
        }
        item {
            Text("读卡器设备（${devices.size}台）",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp))
            if (devices.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip({}, { Text("在线 $onlineCount") }, leadingIcon = {
                        Icon(Icons.Default.Circle, null, tint = StatusOnline, modifier = Modifier.size(10.dp)) })
                    if (offlineCount > 0) AssistChip({}, { Text("离线 $offlineCount") }, leadingIcon = {
                        Icon(Icons.Default.Circle, null, tint = StatusError, modifier = Modifier.size(10.dp)) })
                    if (ipErrCount > 0) AssistChip({}, { Text("IP异常 $ipErrCount") }, leadingIcon = {
                        Icon(Icons.Default.Circle, null, tint = StatusWarning, modifier = Modifier.size(10.dp)) })
                }
            } else {
                Text(if (status.serviceReachable == true) "暂无读卡器设备" else "连接后台后显示",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(devices) { d ->
            val dColor = when {
                d.currentIp != null && d.currentIp != d.registeredIp -> StatusWarning
                d.status == "ONLINE"  -> StatusOnline
                d.status == "OFFLINE" -> StatusError
                else                  -> StatusGray
            }
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Circle, null, tint = dColor, modifier = Modifier.size(10.dp))
                        Column {
                            Text(d.deviceNo, style = MaterialTheme.typography.bodyMedium)
                            Text(d.stationName ?: "未绑工位",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(d.currentIp ?: "—", style = MaterialTheme.typography.bodySmall)
                        if (d.currentIp != null && d.currentIp != d.registeredIp)
                            Text("IP异常", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
