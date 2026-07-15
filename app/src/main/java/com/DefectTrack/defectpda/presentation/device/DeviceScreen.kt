package com.DefectTrack.defectpda.presentation.device

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.DefectTrack.defectpda.domain.model.Device
import com.DefectTrack.defectpda.domain.model.DeviceStatus
import com.DefectTrack.defectpda.ui.theme.*
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DeviceScreen() {
    val viewModel: DeviceViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("状态", "设备", "工位")

    LaunchedEffect(Unit) { viewModel.loadDevices() }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is DeviceEvent.ShowMessage)
                snackbarHostState.showSnackbar(event.message)
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { i, title ->
                    Tab(selected = selectedTab == i, onClick = { selectedTab = i },
                        text = { Text(title, style = MaterialTheme.typography.labelLarge) })
                }
            }
            when (selectedTab) {
                0 -> PdaStatusScreen()
                1 -> DevicesTab(state, onRefresh = viewModel::loadDevices)
                2 -> StationsTab(state, onBind = viewModel::bindDevice, onBindOp = viewModel::bindOperator)
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// Tab 1 — 设备列表（全新布局）
// ──────────────────────────────────────────────────────────────────────────────

private enum class DeviceFilter { ALL, ONLINE, OFFLINE, IP_ERROR, UNBOUND }

private fun Device.effectiveStatus(): DeviceStatus = when {
    stationId == null                              -> DeviceStatus.UNBOUND
    currentIp != null && currentIp != registeredIp -> DeviceStatus.IP_ERROR
    else                                           -> status
}

@Composable
private fun DevicesTab(state: DeviceUiState, onRefresh: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(DeviceFilter.ALL) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val onlineCount  = state.devices.count { it.effectiveStatus() == DeviceStatus.ONLINE }
    val offlineCount = state.devices.count { it.effectiveStatus() == DeviceStatus.OFFLINE }
    val ipErrCount   = state.devices.count { it.effectiveStatus() == DeviceStatus.IP_ERROR }
    val unboundCount = state.devices.count { it.effectiveStatus() == DeviceStatus.UNBOUND }

    val filtered = remember(state.devices, query, filter) {
        state.devices
            .filter { d ->
                val q = query.trim()
                if (q.isEmpty()) true
                else d.deviceNo.contains(q, ignoreCase = true)
                    || (d.stationName?.contains(q, ignoreCase = true) == true)
                    || (d.operatorName?.contains(q, ignoreCase = true) == true)
            }
            .filter { d ->
                when (filter) {
                    DeviceFilter.ALL      -> true
                    DeviceFilter.ONLINE   -> d.effectiveStatus() == DeviceStatus.ONLINE
                    DeviceFilter.OFFLINE  -> d.effectiveStatus() == DeviceStatus.OFFLINE
                    DeviceFilter.IP_ERROR -> d.effectiveStatus() == DeviceStatus.IP_ERROR
                    DeviceFilter.UNBOUND  -> d.effectiveStatus() == DeviceStatus.UNBOUND
                }
            }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 搜索框
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("搜索设备编号 / 工位 / 员工姓名") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Default.Close, null) } },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        // 统计摘要行
        item {
            if (!state.isLoading) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatDot("在线$onlineCount", StatusOnline)
                    StatDot("离线$offlineCount", StatusGray)
                    if (ipErrCount > 0) StatDot("IP异常$ipErrCount", StatusWarning)
                    if (unboundCount > 0) StatDot("未绑定$unboundCount", StatusError)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Refresh, "刷新", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // 筛选行
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val chips = listOf(
                    DeviceFilter.ALL      to "全部",
                    DeviceFilter.ONLINE   to "在线",
                    DeviceFilter.OFFLINE  to "离线",
                    DeviceFilter.IP_ERROR to "IP异常",
                    DeviceFilter.UNBOUND  to "未绑定"
                )
                items(chips) { (f, label) ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }

        // 图例
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot("在线", StatusOnline)
                LegendDot("离线", StatusGray)
                LegendDot("IP异常", StatusWarning)
                LegendDot("未绑定", StatusError)
            }
        }

        // 加载中
        if (state.isLoading) {
            item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        }

        // 工位卡片列表
        items(filtered, key = { it.id }) { device ->
            StationDeviceCard(
                device = device,
                expanded = expandedId == device.id,
                onToggle = { expandedId = if (expandedId == device.id) null else device.id }
            )
        }

        if (!state.isLoading && filtered.isEmpty()) {
            item {
                Text(
                    if (query.isNotEmpty()) "没有匹配的设备" else "暂无设备",
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StationDeviceCard(device: Device, expanded: Boolean, onToggle: () -> Unit) {
    val effStatus = device.effectiveStatus()
    val (statusColor, statusText) = when (effStatus) {
        DeviceStatus.ONLINE   -> StatusOnline   to "在线"
        DeviceStatus.OFFLINE  -> StatusGray     to "离线"
        DeviceStatus.IP_ERROR -> StatusWarning  to "IP异常"
        DeviceStatus.UNBOUND  -> StatusError    to "未绑定"
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val stationName = device.stationName ?: device.deviceNo
    val displayName = stationName.replace("修补工位", "瑕疵录入工位")
    val deviceTypePrefix = if (device.deviceNo.contains("DI")) "刷卡机" else ""

    Card(
        Modifier.fillMaxWidth().clickable(onClick = onToggle),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            // 第一行：工位名 + 状态badge
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Circle, null, tint = statusColor, modifier = Modifier.size(10.dp))
                    Text(displayName, style = MaterialTheme.typography.titleSmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = statusColor.copy(alpha = 0.12f), shape = RoundedCornerShape(4.dp)) {
                        Text(statusText, color = statusColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall)
                    }
                    Icon(
                        if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 第二行：设备 + 员工
            Spacer(Modifier.height(4.dp))
            Text("设备:${device.deviceNo}  员工:${device.operatorName ?: "—"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)

            // 第三行：IP + 心跳
            Text("IP:${device.currentIp ?: "—"}  心跳:${device.lastSeenAt?.let { timeFmt.format(Date(it)) } ?: "—"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)

            // 展开详情
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HorizontalDivider()
                    Spacer(Modifier.height(6.dp))
                    DetailRow("设备编号", if (deviceTypePrefix.isNotBlank()) "$deviceTypePrefix ${device.deviceNo}" else device.deviceNo)
                    DetailRow("登记 IP", device.registeredIp)
                    DetailRow("当前 IP", device.currentIp ?: "—",
                        valueColor = if (effStatus == DeviceStatus.IP_ERROR) StatusWarning else null)
                    DetailRow("当班员工", device.operatorName ?: "—",
                        valueColor = if (device.operatorName == null) StatusError else null)
                    DetailRow("最近心跳", device.lastSeenAt?.let {
                        SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(Date(it)) } ?: "—")

                    if (effStatus == DeviceStatus.IP_ERROR) {
                        Spacer(Modifier.height(4.dp))
                        Text("IP 与登记不一致", color = StatusWarning,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    if (effStatus == DeviceStatus.UNBOUND) {
                        Spacer(Modifier.height(4.dp))
                        Text("未绑定员工", color = StatusError,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, valueColor: Color? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun StatDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(Icons.Default.Circle, null, tint = color, modifier = Modifier.size(8.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(Icons.Default.Circle, null, tint = color, modifier = Modifier.size(7.dp))
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// Tab 2 — 工位绑定
// ──────────────────────────────────────────────────────────────────────────────

@Composable
private fun StationsTab(state: DeviceUiState, onBind: (String, String) -> Unit, onBindOp: (String, String) -> Unit) {
    var showBindDialog by remember { mutableStateOf(false) }
    var showBindOpDialog by remember { mutableStateOf(false) }
    var selectedDeviceId by remember { mutableStateOf("") }
    var selectedStationId by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("设备与工位绑定", style = MaterialTheme.typography.titleLarge)
        Text("点击设备卡片设置绑定关系", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.devices, key = { it.id }) { device ->
                OutlinedCard(
                    onClick = { selectedDeviceId = device.id; showBindDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(device.deviceNo, style = MaterialTheme.typography.titleMedium)
                            Text(device.stationName ?: "未绑定工位",
                                color = if (device.stationName == null) StatusGray else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium)
                            device.operatorName?.let { Text("员工：$it", style = MaterialTheme.typography.bodyMedium) }
                                ?: Text("未绑定员工", color = StatusWarning, style = MaterialTheme.typography.bodyMedium)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Icon(Icons.Default.ChevronRight, null)
                            if (device.stationId != null) {
                                TextButton(onClick = { selectedStationId = device.stationId!!; showBindOpDialog = true },
                                    contentPadding = PaddingValues(0.dp)) {
                                    Text("绑定员工", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBindOpDialog) {
        BindOperatorDialog(
            stationId = selectedStationId,
            onConfirm = { operatorId -> onBindOp(selectedStationId, operatorId); showBindOpDialog = false },
            onDismiss = { showBindOpDialog = false }
        )
    }
}

@Composable
private fun BindOperatorDialog(stationId: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var operatorId by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("绑定当班员工") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("工位：$stationId", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = operatorId, onValueChange = { operatorId = it },
                    label = { Text("员工工号") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = { if (operatorId.isNotBlank()) onConfirm(operatorId) }) { Text("确认绑定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun BindDeviceDialog(deviceId: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var stationId by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("绑定工位") },
        text = {
            OutlinedTextField(value = stationId, onValueChange = { stationId = it },
                label = { Text("工位编号") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = {
            TextButton(onClick = { if (stationId.isNotBlank()) onConfirm(stationId) }) { Text("确认绑定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
