package com.DefectTrack.defectpda.presentation.exception

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.DefectTrack.defectpda.data.remote.api.ExceptionApi
import com.DefectTrack.defectpda.data.local.TokenStore
import com.DefectTrack.defectpda.ui.theme.*
import org.koin.compose.koinInject

private val sourceTypeNames = mapOf(
    "CARRIER_UNMAPPED" to "夹号未映射",
    "DUPLICATE"        to "重复记录",
    "NO_SESSION"       to "无生产任务",
    "SCAN_COLLECT"     to "扫描采集",
    "DEVICE"           to "设备异常",
    "OPERATOR"         to "员工操作",
    "CARRIER_MAPPING"  to "夹号映射",
    "PRODUCTION_SESSION" to "生产任务",
    "QUANTITY"         to "数量异常",
    "MANUAL"           to "手动录入"
)

@Composable
fun ExceptionStatisticsTab() {
    val api: ExceptionApi = koinInject()
    val tokenStore: TokenStore = koinInject()
    var loading by remember { mutableStateOf(true) }
    var total by remember { mutableStateOf(0) }
    var pending by remember { mutableStateOf(0) }
    var resolved by remember { mutableStateOf(0) }
    var voided by remember { mutableStateOf(0) }
    var sourceMap by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    LaunchedEffect(Unit) {
        try {
            val lineId = tokenStore.getLineId() ?: ""
            val resp = api.getExceptions(lineId = lineId, size = 200)
            if (resp.isSuccessful) {
                val items = resp.body()?.data ?: emptyList()
                total = items.size
                pending = items.count { it.status == "PENDING" }
                resolved = items.count { it.status == "RESOLVED" }
                voided = items.count { it.status == "VOIDED" }
                sourceMap = items.groupingBy { it.sourceType }.eachCount()
            }
        } catch (_: Exception) {}
        loading = false
    }

    if (loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("总计", total, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                StatCard("待处理", pending, StatusWarning, Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("已处理", resolved, StatusOnline, Modifier.weight(1f))
                StatCard("已作废", voided, StatusGray, Modifier.weight(1f))
            }
        }
        if (sourceMap.isNotEmpty()) {
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("来源类型分布", style = MaterialTheme.typography.titleMedium)
                        sourceMap.entries.sortedByDescending { it.value }.forEach { (type, count) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(sourceTypeNames[type] ?: type, style = MaterialTheme.typography.bodyMedium)
                                Text("$count", style = MaterialTheme.typography.bodyMedium)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, count: Int, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Card(modifier.height(72.dp), shape = RoundedCornerShape(12.dp)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$count", style = MaterialTheme.typography.headlineMedium.copy(color = color))
                Text(label, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
