package com.DefectTrack.defectpda.presentation.exception

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.DefectTrack.defectpda.domain.model.DefectException
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ExceptionHistoryScreen(exception: DefectException, onBack: () -> Unit) {
    val fmt = SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.getDefault())

    // Build history entries from the single handle record (future: list from API)
    val entries = remember(exception) {
        buildList {
            add(HistoryEntry(
                label = "异常发生",
                detail = exception.sourceType.name.replace("_", " "),
                time = exception.occurredAt,
                operator = exception.deviceId ?: "-"
            ))
            if (exception.handleMethod != null) {
                add(HistoryEntry(
                    label = "处理方式：${exception.handleMethod}",
                    detail = exception.handleReason ?: "",
                    time = exception.resolvedAt ?: exception.occurredAt,
                    operator = exception.handlerId ?: "-"
                ))
            }
        }
    }

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text("处理历史") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                }
            )
        }
    ) { padding ->
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("暂无处理记录", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                items(entries.size) { index ->
                    TimelineItem(entry = entries[index], fmt = fmt, isLast = index == entries.lastIndex)
                }
            }
        }
    }
}

@Composable
private fun TimelineItem(entry: HistoryEntry, fmt: SimpleDateFormat, isLast: Boolean) {
    Row(Modifier.fillMaxWidth()) {
        // Timeline indicator column
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(32.dp)) {
            Icon(
                Icons.Default.CheckCircle, null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp).padding(top = 4.dp)
            )
            if (!isLast) {
                Divider(
                    modifier = Modifier.width(2.dp).height(60.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.padding(bottom = 20.dp)) {
            Text(entry.label, style = MaterialTheme.typography.titleSmall)
            if (entry.detail.isNotBlank()) {
                Text(entry.detail, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(fmt.format(Date(entry.time)), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("操作人：${entry.operator}", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private data class HistoryEntry(val label: String, val detail: String, val time: Long, val operator: String)
