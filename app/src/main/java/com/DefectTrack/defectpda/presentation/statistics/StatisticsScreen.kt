package com.DefectTrack.defectpda.presentation.statistics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.DefectTrack.defectpda.domain.model.SessionStat
import com.DefectTrack.defectpda.domain.model.Statistics
import com.DefectTrack.defectpda.ui.theme.*
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun StatisticsScreen() {
    val viewModel: StatisticsViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showFeedbackScreen by remember { mutableStateOf(false) }
    var selectedSessionId by remember { mutableStateOf<String?>(null) }

    selectedSessionId?.let { sid ->
        StyleDetailScreen(sessionId = sid, onBack = { selectedSessionId = null })
        return
    }

    if (showFeedbackScreen) {
        FeedbackScreen(sessionId = null, onBack = { showFeedbackScreen = false })
        return
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is StatisticsEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is StatisticsEvent.FeedbackSent -> snackbarHostState.showSnackbar("建议已提交")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showFeedbackScreen = true }, containerColor = Secondary) {
                Icon(Icons.Default.Feedback, "建议反馈")
            }
        }
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("质量统计", style = MaterialTheme.typography.titleLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // 非最新数据提示
                            if (state.isOfflineData) {
                                Surface(color = StatusWarning.copy(alpha = 0.15f), shape = RoundedCornerShape(6.dp)) {
                                    Text("非最新数据", color = StatusWarning,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(Modifier.width(4.dp))
                            }
                            (state.overview?.updatedAt?.takeIf { it > 0 } ?: state.lastUpdated.takeIf { it > 0 })?.let { ts ->
                                val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                                Text("最后更新：${fmt.format(Date(ts))}", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = viewModel::load, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                state.overview?.let { stats ->
                    item { OverviewCard(stats) }

                    // 时段列表 → 点击进详情
                    if (stats.sessions.isNotEmpty()) {
                        item { Text("各时段明细", style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 4.dp)) }
                        items(stats.sessions.size) { i ->
                            val s = stats.sessions[i]
                            SessionStatCard(s) { selectedSessionId = s.sessionId }
                        }
                    }

                    if (stats.topDefects.isNotEmpty()) {
                        item {
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("TOP 瑕疵", style = MaterialTheme.typography.titleMedium)
                                    stats.topDefects.take(5).forEachIndexed { i, defect ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${i + 1}. ${defect.type}", style = MaterialTheme.typography.bodyMedium)
                                            Text("${defect.count} 次  ${(defect.ratio * 100).toInt()}%",
                                                style = MaterialTheme.typography.bodyMedium, color = StatusError)
                                        }
                                        if (i < stats.topDefects.size - 1) HorizontalDivider()
                                    }
                                }
                            }
                        }
                    }

                    if (stats.colorSizeStats.isNotEmpty()) {
                        item {
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("颜色尺码分析", style = MaterialTheme.typography.titleMedium)
                                    stats.colorSizeStats.forEach { item ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${item.color} ${item.size}", style = MaterialTheme.typography.bodyMedium)
                                            val rate = item.defectRate
                                            Text(if (rate != null) "${(rate * 100).toInt()}%" else "—",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (rate != null && rate > 0.06f) StatusError
                                                        else if (rate != null && rate > 0.03f) StatusWarning
                                                        else StatusOnline)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } ?: item {
                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.BarChart, null, tint = StatusGray, modifier = Modifier.size(48.dp))
                            Text("暂无统计数据", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FilledTonalButton(onClick = viewModel::load) { Text("刷新") }
                        }
                    }
                }
            }
        }
    }

}

@Composable
private fun SessionStatCard(s: SessionStat, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(8.dp)) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("时段 ${s.sessionId.take(8)}…", style = MaterialTheme.typography.bodyMedium)
                Text("产量 ${s.totalProduced} / 瑕疵 ${s.defectCount}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val rate = s.defectRate
                Text(rate?.let { "${(it * 100).toInt()}%" } ?: "—",
                    color = if (rate != null && rate > 0.06f) StatusError
                            else if (rate != null && rate > 0.03f) StatusWarning else StatusOnline,
                    style = MaterialTheme.typography.bodyMedium)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun OverviewCard(stats: Statistics) {
    val defectRateColor = stats.defectRate?.let {
        when { it > 0.06f -> StatusError; it > 0.03f -> StatusWarning; else -> StatusOnline }
    } ?: StatusGray

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatColumn("生产数量", stats.totalProduced.toString())
                StatColumn("不合格", stats.defectCount.toString())
                StatColumn("瑕疵点", stats.defectPointCount.toString())
                StatColumn("不良率", stats.defectRate?.let { "${(it * 100).toInt()}%" } ?: "—", defectRateColor)
            }
            if (stats.pendingExceptions > 0) {
                Surface(color = StatusWarning.copy(alpha = 0.1f), shape = RoundedCornerShape(8.dp)) {
                    Text("${stats.pendingExceptions} 条未处理异常",
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        style = MaterialTheme.typography.bodyMedium, color = StatusWarning)
                }
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color = Primary) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(color = valueColor))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FeedbackDialog(onConfirm: (String, String) -> Unit, onDismiss: () -> Unit) {
    val types = listOf("生产数量疑问", "款式归属疑问", "瑕疵类型疑问", "改善建议", "其他")
    var selectedType by remember { mutableStateOf(types.last()) }
    var content by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("建议反馈") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                types.forEach { type ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selectedType == type, onClick = { selectedType = type })
                        Text(type, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 4.dp))
                    }
                }
                OutlinedTextField(value = content, onValueChange = { content = it },
                    label = { Text("内容（必填）") }, modifier = Modifier.fillMaxWidth(), maxLines = 4)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (content.isNotBlank()) onConfirm(selectedType, content) }) { Text("提交") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
