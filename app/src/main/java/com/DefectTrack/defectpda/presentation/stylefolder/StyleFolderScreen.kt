package com.DefectTrack.defectpda.presentation.stylefolder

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
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.DefectTrack.defectpda.presentation.quantity.QuantityViewModel
import com.DefectTrack.defectpda.data.remote.api.CodeMappingApi
import com.DefectTrack.defectpda.data.remote.dto.CodeMappingDto
import com.DefectTrack.defectpda.data.remote.dto.PresetEntryDto
import com.DefectTrack.defectpda.domain.model.CarrierMapping
import com.DefectTrack.defectpda.domain.model.CarrierStatus
import com.DefectTrack.defectpda.domain.model.ProductionSession
import com.DefectTrack.defectpda.domain.model.SessionStatus
import com.DefectTrack.defectpda.ui.theme.*
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.*

@Composable
fun StyleFolderScreen(onCodeMappings: () -> Unit = {}) {
    val viewModel: StyleFolderViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    // 时段创建后的数量录入引导弹窗状态
    var showQuantityPrompt by remember { mutableStateOf(false) }
    var promptSessionId by remember { mutableStateOf("") }
    var promptPresetId  by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is StyleFolderEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is StyleFolderEvent.SessionCreated -> {
                    promptSessionId = event.sessionId
                    promptPresetId  = event.presetId
                    showQuantityPrompt = true
                }
                else -> {}
            }
        }
    }

    // 数量录入引导弹窗（创建时段后弹出，可关闭后在数量栏板补录）
    if (showQuantityPrompt) {
        QuickQuantityDialog(
            sessionId = promptSessionId,
            presetId  = promptPresetId,
            onDismiss = { showQuantityPrompt = false }
        )
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                listOf("生产时段", "款式夹映射").forEachIndexed { i, title ->
                    Tab(selected = selectedTab == i, onClick = { selectedTab = i },
                        text = { Text(title, style = MaterialTheme.typography.labelLarge) })
                }
                Tab(selected = false, onClick = onCodeMappings,
                    text = { Text("编码规则", style = MaterialTheme.typography.labelLarge) })
            }
            when (selectedTab) {
                0 -> SessionTab(
                    state,
                    onSelect = { s -> viewModel.selectSession(s); selectedTab = 1 },
                    onCreate = { s, o, sup, preset -> viewModel.createSession(s, o, sup, preset) },
                    onEnd = viewModel::endSession,
                    onLoadOptions = viewModel::loadCreateOptions,
                    onLoadStyles = viewModel::loadStyles
                )
                1 -> MappingTab(state)
            }
        }
    }
}

// ─── 改动3：生产时段页面重设计 ─────────────────────────────────────────────────

@Composable
private fun SessionTab(
    state: StyleFolderUiState,
    onSelect: (ProductionSession) -> Unit,
    onCreate: (String, String, String, String?) -> Unit,
    onEnd: (String) -> Unit,
    onLoadOptions: () -> Unit,
    onLoadStyles: (String) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var showEndConfirm by remember { mutableStateOf<ProductionSession?>(null) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val today = LocalDate.now()

    // 按日期过滤：startTime epoch ms 落在 selectedDate 当天
    val todaySessions = remember(state.sessions, selectedDate) {
        val zone = ZoneId.systemDefault()
        val startOfDay = selectedDate.atStartOfDay(zone).toEpochSecond() * 1000L
        val endOfDay = selectedDate.plusDays(1).atStartOfDay(zone).toEpochSecond() * 1000L
        state.sessions.filter { it.startTime in startOfDay until endOfDay }
    }

    val currentSession = remember(state.sessions, selectedDate) {
        if (selectedDate == today)
            state.sessions.firstOrNull { it.status == SessionStatus.IN_PROGRESS }
        else null
    }

    Column(Modifier.fillMaxSize()) {
        // 顶部导航栏：产线选择 + 日期选择
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 日期导航
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { selectedDate = selectedDate.minusDays(1) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.ChevronLeft, null, modifier = Modifier.size(20.dp))
                }
                val dateLabel = if (selectedDate == today) "今日 ${selectedDate.monthValue}-${selectedDate.dayOfMonth}"
                                else "${selectedDate.monthValue}-${selectedDate.dayOfMonth}"
                OutlinedButton(onClick = { selectedDate = today }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                    Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(dateLabel, style = MaterialTheme.typography.labelMedium)
                }
                IconButton(onClick = { selectedDate = selectedDate.plusDays(1) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(20.dp))
                }
            }
        }

        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 当前进行中时段卡（仅当日且有进行中时显示）
            currentSession?.let { session ->
                item(key = "current_session") {
                    CurrentSessionCard(
                        session = session,
                        onViewMapping = { onSelect(session) },
                        onEnd = { showEndConfirm = session }
                    )
                }
            }

            // 时段列表标题
            item(key = "list_header") {
                Text(
                    if (selectedDate == today) "今日生产时段" else "${selectedDate.monthValue}月${selectedDate.dayOfMonth}日生产时段",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (todaySessions.isEmpty()) {
                item(key = "empty") {
                    Text("暂无时段记录", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp))
                }
            } else {
                items(todaySessions, key = { it.id }) { session ->
                    SessionListItem(session = session, onClick = { onSelect(session) })
                }
            }
        }

        // 新建按钮
        FilledTonalButton(
            onClick = { onLoadOptions(); showCreate = true },
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        ) {
            Icon(Icons.Default.Add, null, Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("新建生产时段")
        }
    }

    if (showCreate) {
        CreateSessionDialog(
            suppliers = state.suppliers,
            styles = state.styles,
            presets = state.presets,
            onSupplierSelected = onLoadStyles,
            onCreate = { s, o, sup, preset -> onCreate(s, o, sup, preset); showCreate = false },
            onDismiss = { showCreate = false }
        )
    }

    showEndConfirm?.let { session ->
        AlertDialog(
            onDismissRequest = { showEndConfirm = null },
            title = { Text("结束时段") },
            text = { Text("确认结束当前时段「${session.styleNo}」？") },
            confirmButton = {
                TextButton(onClick = { onEnd(session.id); showEndConfirm = null }) {
                    Text("确认", color = StatusError)
                }
            },
            dismissButton = { TextButton(onClick = { showEndConfirm = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun CurrentSessionCard(
    session: ProductionSession,
    onViewMapping: () -> Unit,
    onEnd: () -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Circle, null, tint = StatusOnline, modifier = Modifier.size(10.dp))
                Text("当前生产时段", style = MaterialTheme.typography.labelMedium, color = StatusOnline)
            }
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("款号：${session.styleNo}", style = MaterialTheme.typography.titleMedium)
                    Text("订单：${session.orderId}", style = MaterialTheme.typography.bodySmall)
                    if (!session.supplierName.isNullOrBlank())
                        Text("供应商：${session.supplierName}", style = MaterialTheme.typography.bodySmall)
                    Text("开始：${timeFmt.format(Date(session.startTime))}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onViewMapping, modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 6.dp)) {
                    Text("查看款式夹映射", style = MaterialTheme.typography.labelMedium)
                }
                Button(onClick = onEnd, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                    contentPadding = PaddingValues(vertical = 6.dp)) {
                    Text("结束当前时段", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun SessionListItem(session: ProductionSession, onClick: () -> Unit) {
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val isInProgress = session.status == SessionStatus.IN_PROGRESS
    val statusColor = if (isInProgress) StatusOnline else StatusGray
    val timeRange = buildString {
        append(timeFmt.format(Date(session.startTime)))
        append(" - ")
        append(if (session.endTime != null) timeFmt.format(Date(session.endTime)) else "进行中")
    }

    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(timeRange, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(session.styleNo, style = MaterialTheme.typography.titleSmall)
            }
            Surface(color = statusColor.copy(alpha = 0.15f), shape = RoundedCornerShape(6.dp)) {
                Text(if (isInProgress) "进行中" else "已结束", color = statusColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

// ─── 改动4：映射页面改进 ──────────────────────────────────────────────────────

private enum class MappingFilter { ALL, BOUND, IN_USE, EXCEPTION, UNBOUND }

@Composable
private fun MappingTab(state: StyleFolderUiState) {
    var searchQuery by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf(MappingFilter.ALL) }
    var editMapping by remember { mutableStateOf<CarrierMapping?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val filtered = remember(state.mappings, searchQuery, filterStatus) {
        state.mappings
            .filter { if (searchQuery.isBlank()) true else it.carrierNo.contains(searchQuery, ignoreCase = true) }
            .filter {
                when (filterStatus) {
                    MappingFilter.ALL       -> true
                    MappingFilter.BOUND     -> it.status == CarrierStatus.BOUND
                    MappingFilter.IN_USE    -> it.status == CarrierStatus.IN_USE
                    MappingFilter.EXCEPTION -> it.status == CarrierStatus.EXCEPTION
                    MappingFilter.UNBOUND   -> it.status == CarrierStatus.UNBOUND
                }
            }
    }

    Column(Modifier.fillMaxSize()) {
        state.selectedSession?.let { session ->
            // 信息栏
            val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
            val timeStr = buildString {
                append(timeFmt.format(Date(session.startTime)))
                append("-")
                append(if (session.endTime != null) timeFmt.format(Date(session.endTime)) else "进行中")
            }
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("款号: ${session.styleNo}", style = MaterialTheme.typography.labelMedium)
                        Text("订单: ${session.orderId}", style = MaterialTheme.typography.labelMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (!session.supplierName.isNullOrBlank())
                            Text("供应商: ${session.supplierName}", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(timeStr, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 搜索框
            OutlinedTextField(
                value = searchQuery, onValueChange = { searchQuery = it },
                placeholder = { Text("搜索夹号") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = { if (searchQuery.isNotEmpty()) IconButton({ searchQuery = "" }) { Icon(Icons.Default.Close, null) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp)
            )

            // 状态筛选
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val chips = listOf(
                    MappingFilter.ALL       to "全部",
                    MappingFilter.BOUND     to "已绑",
                    MappingFilter.IN_USE    to "已使用",
                    MappingFilter.EXCEPTION to "异常",
                    MappingFilter.UNBOUND   to "未绑"
                )
                items(chips) { (f, label) ->
                    FilterChip(selected = filterStatus == f, onClick = { filterStatus = f },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) })
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("共 ${filtered.size} 条", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.id }) { mapping ->
                    MappingListItem(
                        mapping = mapping,
                        onEdit = { editMapping = mapping },
                        onUnbind = { /* Toast 占位 */ }
                    )
                }
            }
        } ?: run {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Info, null, tint = StatusGray, modifier = Modifier.size(48.dp))
                    Text("请在「生产时段」Tab 选择一个时段", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    editMapping?.let { mapping ->
        EditMappingDialog(
            mapping = mapping,
            onConfirm = { color, size -> /* 暂无编辑API，界面只更新本地 */ editMapping = null },
            onDismiss = { editMapping = null }
        )
    }
}

@Composable
private fun MappingListItem(
    mapping: CarrierMapping,
    onEdit: () -> Unit,
    onUnbind: () -> Unit
) {
    val statusColor = when (mapping.status) {
        CarrierStatus.BOUND     -> StatusOnline
        CarrierStatus.IN_USE    -> Secondary
        CarrierStatus.EXCEPTION -> StatusError
        else                    -> StatusGray
    }
    OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("夹号：${mapping.carrierNo}", style = MaterialTheme.typography.titleSmall)
                Text("${mapping.color ?: "—"} / ${mapping.size ?: "—"}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(color = statusColor.copy(alpha = 0.15f), shape = RoundedCornerShape(6.dp)) {
                    Text(mapping.status.name, color = statusColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                    Text("编辑", style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = onUnbind, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                    Text("解绑", style = MaterialTheme.typography.labelSmall, color = StatusError)
                }
            }
        }
    }
}

@Composable
private fun EditMappingDialog(mapping: CarrierMapping, onConfirm: (String, String) -> Unit, onDismiss: () -> Unit) {
    val api: CodeMappingApi = koinInject()
    var color by remember { mutableStateOf(mapping.color ?: "") }
    var size by remember { mutableStateOf(mapping.size ?: "") }
    var colors by remember { mutableStateOf<List<CodeMappingDto>>(emptyList()) }
    var sizes by remember { mutableStateOf<List<CodeMappingDto>>(emptyList()) }
    LaunchedEffect(Unit) {
        runCatching { colors = api.getMappings("COLOR").body() ?: emptyList() }
        runCatching { sizes = api.getMappings("SIZE").body() ?: emptyList() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑映射 ${mapping.carrierNo}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CodeDropdown("颜色", color, colors) { color = it }
                CodeDropdown("尺码", size, sizes) { size = it }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(color, size) }) { Text("确认") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

/**
 * 新建生产时段：供应商 / 款号订单 / 映射预设 全部下拉选择。
 * 选供应商 → 触发 onSupplierSelected 加载该供应商款号；选款号后带出 styleNo+orderId。
 * onCreate 回传 (styleNo, orderId, supplierId, presetId?)。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateSessionDialog(
    suppliers: List<com.DefectTrack.defectpda.data.remote.dto.SupplierDto>,
    styles: List<com.DefectTrack.defectpda.data.remote.dto.StyleDto>,
    presets: List<com.DefectTrack.defectpda.data.remote.dto.PresetDto>,
    onSupplierSelected: (String) -> Unit,
    onCreate: (String, String, String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var supplierId by remember { mutableStateOf("") }
    var supplierName by remember { mutableStateOf("") }
    var styleId by remember { mutableStateOf("") }
    var styleLabel by remember { mutableStateOf("") }
    var selectedStyleNo by remember { mutableStateOf("") }
    var selectedOrderId by remember { mutableStateOf("") }
    var presetId by remember { mutableStateOf<String?>(null) }
    var presetName by remember { mutableStateOf("") }

    var supplierExpanded by remember { mutableStateOf(false) }
    var styleExpanded by remember { mutableStateOf(false) }
    var presetExpanded by remember { mutableStateOf(false) }

    AlertDialog(onDismissRequest = onDismiss, title = { Text("新建生产时段") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 供应商下拉
                ExposedDropdownMenuBox(expanded = supplierExpanded, onExpandedChange = { supplierExpanded = it }) {
                    OutlinedTextField(
                        value = supplierName, onValueChange = {}, readOnly = true,
                        label = { Text("供应商") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = supplierExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = supplierExpanded, onDismissRequest = { supplierExpanded = false }) {
                        if (suppliers.isEmpty()) {
                            DropdownMenuItem(text = { Text("无供应商数据") }, onClick = { supplierExpanded = false })
                        }
                        suppliers.forEach { s ->
                            DropdownMenuItem(
                                text = { Text("${s.name}（${s.code}）") },
                                onClick = {
                                    supplierId = s.id; supplierName = s.name
                                    // 切换供应商时清空已选款号并加载新款号列表
                                    styleId = ""; styleLabel = ""; selectedStyleNo = ""; selectedOrderId = ""
                                    onSupplierSelected(s.id)
                                    supplierExpanded = false
                                }
                            )
                        }
                    }
                }

                // 款号/订单下拉（依赖供应商）
                ExposedDropdownMenuBox(expanded = styleExpanded, onExpandedChange = { if (supplierId.isNotBlank()) styleExpanded = it }) {
                    OutlinedTextField(
                        value = styleLabel, onValueChange = {}, readOnly = true,
                        label = { Text("款号/订单") },
                        placeholder = { Text(if (supplierId.isBlank()) "请先选择供应商" else "请选择款号") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = styleExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = styleExpanded, onDismissRequest = { styleExpanded = false }) {
                        if (styles.isEmpty()) {
                            DropdownMenuItem(text = { Text("该供应商暂无款号") }, onClick = { styleExpanded = false })
                        }
                        styles.forEach { st ->
                            DropdownMenuItem(
                                text = { Text("${st.styleNo} / ${st.orderId}") },
                                onClick = {
                                    styleId = st.id; styleLabel = "${st.styleNo} / ${st.orderId}"
                                    selectedStyleNo = st.styleNo; selectedOrderId = st.orderId
                                    styleExpanded = false
                                }
                            )
                        }
                    }
                }

                // 映射预设下拉（必选）
                ExposedDropdownMenuBox(expanded = presetExpanded, onExpandedChange = { presetExpanded = it }) {
                    OutlinedTextField(
                        value = presetName, onValueChange = {}, readOnly = true,
                        label = { Text("映射预设") },
                        placeholder = { Text("请选择颜色/尺码映射预设") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = presetExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = presetExpanded, onDismissRequest = { presetExpanded = false }) {
                        if (presets.isEmpty()) {
                            DropdownMenuItem(text = { Text("无预设，请在Web端创建") }, onClick = { presetExpanded = false })
                        }
                        presets.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(if (p.isDefault) "${p.name}（默认）" else p.name) },
                                onClick = { presetId = p.id; presetName = p.name; presetExpanded = false }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (selectedStyleNo.isNotBlank() && presetId != null)
                    onCreate(selectedStyleNo, selectedOrderId, supplierId, presetId)
            }) { Text("创建") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun BindCarrierDialog(onConfirm: (String, String, String) -> Unit, onDismiss: () -> Unit) {
    val scanner: com.DefectTrack.defectpda.hardware.ScannerManager = org.koin.compose.koinInject()
    val api: CodeMappingApi = koinInject()
    val scope = rememberCoroutineScope()
    var carrierNo by remember { mutableStateOf("") }
    var color by remember { mutableStateOf("") }
    var size by remember { mutableStateOf("") }

    // 加载预设颜色/尺码
    var colors by remember { mutableStateOf<List<CodeMappingDto>>(emptyList()) }
    var sizes by remember { mutableStateOf<List<CodeMappingDto>>(emptyList()) }
    LaunchedEffect(Unit) {
        runCatching { colors = api.getMappings("COLOR").body() ?: emptyList() }
        runCatching { sizes = api.getMappings("SIZE").body() ?: emptyList() }
    }

    // 扫码或输入 K 码时自动解析颜色/尺码
    fun autoParse(code: String) {
        val c = code.uppercase().trim()
        if (c.startsWith("K") && c.length >= 9) {
            val colorCode = c.substring(5, 7)
            val sizeCode = c.substring(7, 9)
            colors.firstOrNull { it.code == colorCode }?.let { color = it.label }
            sizes.firstOrNull { it.code == sizeCode }?.let { size = it.label }
        }
    }
    com.DefectTrack.defectpda.hardware.ScannerEffect(scanner) { barcode ->
        carrierNo = barcode; autoParse(barcode)
    }

    AlertDialog(onDismissRequest = onDismiss, title = { Text("绑定款式夹") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = carrierNo,
                    onValueChange = { carrierNo = it; autoParse(it) },
                    label = { Text("款式夹编号 (K码自动解析)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                CodeDropdown("颜色", color, colors) { color = it }
                CodeDropdown("尺码", size, sizes) { size = it }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (carrierNo.isNotBlank()) onConfirm(carrierNo, color, size) }) { Text("绑定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

/** 从预设映射下拉选择，label 显示「编码 名称」，选中回传 name */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CodeDropdown(
    label: String,
    selected: String,
    options: List<CodeMappingDto>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected, onValueChange = {}, readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (options.isEmpty()) {
                DropdownMenuItem(text = { Text("无预设，请先在编码规则中添加") }, onClick = { expanded = false })
            }
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text("${opt.code}  ${opt.label}") },
                    onClick = { onSelect(opt.label); expanded = false }
                )
            }
        }
    }
}

/**
 * 时段创建成功后的数量录入引导弹窗。
 * 颜色/尺码下拉来自该时段绑定的映射预设；可直接录入或点"稍后录入"关闭在数量栏板补录。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickQuantityDialog(
    sessionId: String,
    presetId: String?,
    onDismiss: () -> Unit
) {
    val qvm: QuantityViewModel = koinViewModel()
    val state by qvm.uiState.collectAsState()

    LaunchedEffect(sessionId) { qvm.loadForSession(sessionId, presetId) }

    var selectedColor      by remember { mutableStateOf("") }
    var selectedColorLabel by remember { mutableStateOf("") }
    var selectedSize       by remember { mutableStateOf("") }
    var selectedSizeLabel  by remember { mutableStateOf("") }
    var quantity           by remember { mutableStateOf("") }
    var colorExpanded by remember { mutableStateOf(false) }
    var sizeExpanded  by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("录入本时段生产数量") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("颜色/尺码来自本时段映射预设，可分多次追加录入",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                ExposedDropdownMenuBox(expanded = colorExpanded, onExpandedChange = { colorExpanded = it }) {
                    OutlinedTextField(
                        value = selectedColorLabel, onValueChange = {}, readOnly = true,
                        label = { Text("颜色") },
                        placeholder = { Text(if (state.presetColors.isEmpty()) "加载中…" else "请选择颜色") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = colorExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = colorExpanded, onDismissRequest = { colorExpanded = false }) {
                        state.presetColors.forEach { c ->
                            DropdownMenuItem(text = { Text("${c.label}（${c.code}）") },
                                onClick = { selectedColor = c.code; selectedColorLabel = c.label; colorExpanded = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = sizeExpanded, onExpandedChange = { sizeExpanded = it }) {
                    OutlinedTextField(
                        value = selectedSizeLabel, onValueChange = {}, readOnly = true,
                        label = { Text("尺码") },
                        placeholder = { Text(if (state.presetSizes.isEmpty()) "加载中…" else "请选择尺码") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sizeExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = sizeExpanded, onDismissRequest = { sizeExpanded = false }) {
                        state.presetSizes.forEach { s ->
                            DropdownMenuItem(text = { Text("${s.label}（${s.code}）") },
                                onClick = { selectedSize = s.code; selectedSizeLabel = s.label; sizeExpanded = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = quantity, onValueChange = { quantity = it },
                    label = { Text("数量（件）") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val qty = quantity.toIntOrNull() ?: 0
                if (selectedColorLabel.isNotBlank() && qty > 0) { qvm.submitOne(selectedColorLabel, selectedSizeLabel, qty); onDismiss() }
            }) { Text("录入") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("稍后录入", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
