package com.DefectTrack.defectpda.presentation.statistics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.DefectTrack.defectpda.domain.model.Statistics
import com.DefectTrack.defectpda.ui.theme.*
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StyleDetailScreen(sessionId: String, onBack: () -> Unit) {
    val viewModel: StatisticsViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsState()
    var stats by remember { mutableStateOf<Statistics?>(null) }

    LaunchedEffect(sessionId) { viewModel.loadStyleDetail(sessionId) }
    LaunchedEffect(state.overview) { stats = state.styleDetail }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("款式统计详情") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                stats?.let { s ->
                    item {
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DefectRateBar(s.defectRate)
                            }
                        }
                    }
                    item { OverviewCard(s) }
                    if (s.topDefects.isNotEmpty()) {
                        item {
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("TOP 瑕疵", style = MaterialTheme.typography.titleMedium)
                                    DefectPieChart(s.topDefects.take(5).associate { it.type to it.count })
                                }
                            }
                        }
                    }
                    if (s.colorSizeStats.isNotEmpty()) {
                        item {
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("颜色尺码分析", style = MaterialTheme.typography.titleMedium)
                                    ColorSizeBarChart(s.colorSizeStats)
                                }
                            }
                        }
                    }
                    item { RepairStatsCard(s.repairStats) }
                } ?: item {
                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Text("暂无详情数据", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private data class RepairEntry(val station: String, val operator: String, val count: Int, val lastTime: String)

@Composable
private fun RepairStatsCard(repairStats: String?) {
    val entries = remember(repairStats) {
        if (repairStats.isNullOrBlank()) emptyList()
        else try {
            val arr = org.json.JSONArray(repairStats)
            (0 until arr.length()).map { i ->
                arr.getJSONObject(i).let { o ->
                    RepairEntry(o.optString("station","—"), o.optString("operator","—"),
                        o.optInt("count",0), o.optString("lastTime","—"))
                }
            }
        } catch (_: Exception) { emptyList() }
    }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("修补情况", style = MaterialTheme.typography.titleMedium)
            if (entries.isEmpty()) {
                Text("暂无修补记录", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Row(Modifier.fillMaxWidth()) {
                    for (h in listOf("工位" to 1f, "操作人" to 1f, "数量" to 0.5f, "最近时间" to 1f))
                        Text(h.first, Modifier.weight(h.second), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider()
                entries.forEach { e ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(e.station,   Modifier.weight(1f),   style = MaterialTheme.typography.bodySmall)
                        Text(e.operator,  Modifier.weight(1f),   style = MaterialTheme.typography.bodySmall)
                        Text("${e.count}", Modifier.weight(0.5f), style = MaterialTheme.typography.bodySmall)
                        Text(e.lastTime,  Modifier.weight(1f),   style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
