package com.DefectTrack.defectpda.presentation.exception

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
fun ExceptionDetailScreen(exception: DefectException, onBack: () -> Unit) {
    val viewModel: ExceptionViewModel = koinViewModel()
    val snackbarHostState = remember { SnackbarHostState() }
    var showHandleDialog by remember { mutableStateOf(false) }
    val fmt = SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.getDefault())

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ExceptionEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is ExceptionEvent.HandleSuccess -> { snackbarHostState.showSnackbar("处理成功"); onBack() }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text("异常详情") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        },
        bottomBar = {
            if (exception.status == ExceptionStatus.PENDING || exception.status == ExceptionStatus.HANDLING) {
                Surface(tonalElevation = 4.dp) {
                    Button(
                        onClick = { showHandleDialog = true },
                        modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("处理此异常", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 状态卡
            val (statusColor, statusText) = when (exception.status) {
                ExceptionStatus.PENDING  -> StatusWarning to "待处理"
                ExceptionStatus.HANDLING -> Secondary to "处理中"
                ExceptionStatus.RESOLVED -> StatusOnline to "已处理"
                ExceptionStatus.VOIDED   -> StatusGray to "已作废"
            }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = statusColor.copy(0.1f))) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.Warning, null, tint = statusColor, modifier = Modifier.size(32.dp))
                    Column {
                        Text(exception.sourceType.name.replace("_", " "), style = MaterialTheme.typography.titleMedium)
                        Text(statusText, color = statusColor, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // 详细信息
            DetailCard("发生时间", fmt.format(Date(exception.occurredAt)))
            exception.deviceId?.let { DetailCard("来源设备", it) }
            exception.stationId?.let { DetailCard("修补工位", it) }
            exception.carrierId?.let { DetailCard("款式夹编号", it) }
            exception.styleNo?.let { DetailCard("款号", it) }
            exception.orderId?.let { DetailCard("订单", it) }
            exception.color?.let { color ->
                exception.size?.let { size -> DetailCard("颜色/尺码", "$color / $size") }
            }
            exception.sessionId?.let { DetailCard("生产时段ID", it) }

            // 处理信息（如已处理）
            if (exception.handleMethod != null) {
                HorizontalDivider()
                Text("处理记录", style = MaterialTheme.typography.titleMedium)
                exception.handleMethod?.let { DetailCard("处理方式", it) }
                exception.handleReason?.let { DetailCard("处理原因", it) }
                exception.handlerId?.let { DetailCard("处理人", it) }
                exception.resolvedAt?.let { DetailCard("处理时间", fmt.format(Date(it))) }
            }
        }
    }

    if (showHandleDialog) {
        HandleExceptionDialog(
            exception = exception,
            onConfirm = { method, reason -> viewModel.handle(exception.id, method, reason); showHandleDialog = false },
            onDismiss = { showHandleDialog = false }
        )
    }
}

@Composable
private fun DetailCard(label: String, value: String) {
    OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
