package com.DefectTrack.defectpda.presentation.exception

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
import com.DefectTrack.defectpda.domain.model.DefectException
import com.DefectTrack.defectpda.domain.model.ExceptionStatus
import com.DefectTrack.defectpda.ui.theme.*
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ExceptionScreen() {
    val viewModel: ExceptionViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsState()
    val filtered by viewModel.filteredExceptions.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var selected by remember { mutableStateOf<DefectException?>(null) }
    var batchSelected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var batchMode by remember { mutableStateOf(false) }
    var topTab by remember { mutableIntStateOf(0) }

    selected?.let { ex ->
        ExceptionDetailScreen(exception = ex, onBack = { selected = null })
        return
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ExceptionEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is ExceptionEvent.HandleSuccess -> snackbarHostState.showSnackbar("处理成功")
            }
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = topTab) {
                Tab(selected = topTab == 0, onClick = { topTab = 0 },
                    text = { Text("列表", style = MaterialTheme.typography.labelLarge) })
                Tab(selected = topTab == 1, onClick = { topTab = 1 },
                    text = { Text("统计", style = MaterialTheme.typography.labelLarge) })
            }
            when (topTab) {
                0 -> ExceptionListContent(state, filtered, batchMode, batchSelected,
                    onFilterChange = viewModel::setFilter,
                    onSelect = { selected = it },
                    onBatchToggle = { id ->
                        batchSelected = if (batchSelected.contains(id)) batchSelected - id else batchSelected + id
                    })
                1 -> ExceptionStatisticsTab()
            }
        }
    }
}

@Composable
private fun ExceptionListContent(
    state: ExceptionUiState,
    filtered: List<DefectException>,
    batchMode: Boolean,
    batchSelected: Set<String>,
    onFilterChange: (ExceptionStatus?) -> Unit,
    onSelect: (DefectException) -> Unit,
    onBatchToggle: (String) -> Unit
) {
    val statusOptions = listOf(null to "全部", ExceptionStatus.PENDING to "待处理",
        ExceptionStatus.RESOLVED to "已处理", ExceptionStatus.VOIDED to "已作废")
    PrimaryScrollableTabRow(selectedTabIndex = statusOptions.indexOfFirst { it.first == state.filterStatus }.coerceAtLeast(0),
        edgePadding = 16.dp) {
        statusOptions.forEachIndexed { i, (status, label) ->
            Tab(selected = state.filterStatus == status, onClick = { onFilterChange(status) },
                text = { Text(label, style = MaterialTheme.typography.labelLarge) })
        }
    }
    val pending = state.exceptions.count { it.status == ExceptionStatus.PENDING }
    if (pending > 0) {
        Surface(color = StatusWarning.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = StatusWarning, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("$pending 条待处理异常", style = MaterialTheme.typography.bodyMedium, color = StatusWarning)
            }
        }
    }
    if (state.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    } else {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { ex ->
                ExceptionCard(ex = ex, selectable = batchMode, isSelected = batchSelected.contains(ex.id),
                    onClick = { if (batchMode) onBatchToggle(ex.id) else onSelect(ex) })
            }
        }
    }
}

@Composable
private fun ExceptionCard(ex: DefectException, selectable: Boolean = false, isSelected: Boolean = false, onClick: () -> Unit) {
    val fmt = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
    val (statusColor, statusText) = when (ex.status) {
        ExceptionStatus.PENDING  -> StatusWarning to "待处理"
        ExceptionStatus.HANDLING -> Secondary to "处理中"
        ExceptionStatus.RESOLVED -> StatusOnline to "已处理"
        ExceptionStatus.VOIDED   -> StatusGray to "已作废"
    }
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(ex.sourceType.name.replace("_", " "), style = MaterialTheme.typography.titleMedium)
                (ex.carrierNo ?: ex.carrierId)?.let { Text("夹号：$it", style = MaterialTheme.typography.bodyMedium) }
                (ex.stationName ?: ex.stationId)?.let { Text("工位：$it", style = MaterialTheme.typography.bodyMedium) }
                Text(fmt.format(Date(ex.occurredAt)), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = statusColor.copy(alpha = 0.15f), shape = RoundedCornerShape(6.dp)) {
                    Text(statusText, color = statusColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium)
                }
                if (ex.status == ExceptionStatus.PENDING) {
                    Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun HandleExceptionDialog(exception: DefectException, onConfirm: (String, String) -> Unit, onDismiss: () -> Unit) {
    var method by remember { mutableStateOf("CONFIRM") }
    var reason by remember { mutableStateOf("") }
    val methods = listOf("CONFIRM" to "确认有效", "REASSIGN" to "重新归属", "REBIND" to "补绑定", "VOID" to "作废记录")

    AlertDialog(onDismissRequest = onDismiss, title = { Text("处理异常") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("异常类型：${exception.sourceType.name}", style = MaterialTheme.typography.bodyMedium)
                Text("处理方式：", style = MaterialTheme.typography.labelLarge)
                methods.forEach { (value, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = method == value, onClick = { method = value })
                        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 4.dp))
                    }
                }
                OutlinedTextField(value = reason, onValueChange = { reason = it },
                    label = { Text("处理原因（必填）") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (reason.isNotBlank()) onConfirm(method, reason) }) { Text("提交处理") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
