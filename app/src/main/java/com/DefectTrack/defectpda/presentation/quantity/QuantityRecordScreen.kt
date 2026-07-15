package com.DefectTrack.defectpda.presentation.quantity

import androidx.compose.foundation.layout.*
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
import com.DefectTrack.defectpda.domain.model.QuantityReport
import com.DefectTrack.defectpda.domain.model.QuantityStatus
import com.DefectTrack.defectpda.ui.theme.*
import org.koin.androidx.compose.koinViewModel

// 上报记录页（只读：每条为一次追加录入，合计即本时段生产总量）
@Composable
fun QuantityRecordScreen() {
    val viewModel: QuantityViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsState()

    Column(Modifier.fillMaxSize()) {
        val total = state.reports.sumOf { it.quantity }

        // 汇总
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            RecordStat("生产总量", total.toString(), Primary)
            RecordStat("录入笔数", state.reports.size.toString(), StatusOnline)
        }
        HorizontalDivider()

        if (state.reports.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("暂无上报记录", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.reports, key = { it.id }) { report ->
                    RecordCard(report)
                }
            }
        }
    }
}

@Composable
private fun RecordStat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(color = color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RecordCard(report: QuantityReport) {
    OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${report.color} / ${report.size}", style = MaterialTheme.typography.titleMedium)
                Text("${report.quantity} 件", style = MaterialTheme.typography.bodyLarge)
            }
            Surface(color = StatusOnline.copy(0.15f), shape = RoundedCornerShape(6.dp)) {
                Text("已录入", color = StatusOnline,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
