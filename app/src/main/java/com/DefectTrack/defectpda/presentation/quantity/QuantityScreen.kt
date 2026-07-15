package com.DefectTrack.defectpda.presentation.quantity

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.DefectTrack.defectpda.domain.model.QuantityStatus
import com.DefectTrack.defectpda.ui.theme.*
import org.koin.androidx.compose.koinViewModel

@Composable
fun QuantityScreen() {
    val viewModel: QuantityViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }

    var showAddDialog by remember { mutableStateOf(false) }

    // 每次进入数量页都从服务器刷新活跃时段（拿最新 presetId），避免 VM 缓存导致下拉为空
    LaunchedEffect(Unit) { viewModel.refresh() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is QuantityEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is QuantityEvent.SubmitSuccess -> snackbarHostState.showSnackbar("已录入")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }, containerColor = Secondary) {
                Icon(Icons.Default.Add, "录入数量")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("数量录入") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("上报记录") })
            }
            if (selectedTab == 1) {
                QuantityRecordScreen()
                return@Scaffold
            }
            // 汇总行
            if (state.reports.isNotEmpty()) {
                val total = state.reports.sumOf { it.quantity }
                val submitted = state.reports.count { it.status == QuantityStatus.SUBMITTED }
                Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(12.dp)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatItem("总件数", total.toString())
                        StatItem("规格数", state.reports.size.toString())
                        StatItem("已提交", submitted.toString())
                    }
                }
            }

            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (state.reports.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.EditNote, null, tint = StatusGray, modifier = Modifier.size(48.dp))
                        Text("点击 + 按钮录入生产数量", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.reports, key = { it.id }) { report ->
                        QuantityCard(report)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddQuantityDialog(
            colors = state.presetColors,
            sizes  = state.presetSizes,
            onConfirm = { color, size, qty -> viewModel.submitOne(color, size, qty); showAddDialog = false },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(color = Primary))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuantityCard(report: com.DefectTrack.defectpda.domain.model.QuantityReport) {
    val statusColor = when (report.status) {
        QuantityStatus.SUBMITTED -> StatusOnline
        QuantityStatus.MODIFIED  -> Secondary
        QuantityStatus.DRAFT     -> StatusWarning
    }
    OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${report.color} / ${report.size}", style = MaterialTheme.typography.titleMedium)
                Text("生产数量：${report.quantity} 件", style = MaterialTheme.typography.bodyLarge)
            }
            Surface(color = statusColor.copy(alpha = 0.15f), shape = RoundedCornerShape(6.dp)) {
                Text(when (report.status) { QuantityStatus.SUBMITTED -> "已提交"; QuantityStatus.MODIFIED -> "已修改"; else -> "草稿" },
                    color = statusColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddQuantityDialog(
    colors: List<com.DefectTrack.defectpda.data.remote.dto.PresetEntryDto>,
    sizes: List<com.DefectTrack.defectpda.data.remote.dto.PresetEntryDto>,
    onConfirm: (String, String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedColor by remember { mutableStateOf("") }
    var selectedColorLabel by remember { mutableStateOf("") }
    var selectedSize  by remember { mutableStateOf("") }
    var selectedSizeLabel  by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var colorExpanded by remember { mutableStateOf(false) }
    var sizeExpanded  by remember { mutableStateOf(false) }

    AlertDialog(onDismissRequest = onDismiss, title = { Text("录入生产数量") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 颜色下拉（来自本时段预设）
                ExposedDropdownMenuBox(expanded = colorExpanded, onExpandedChange = { colorExpanded = it }) {
                    OutlinedTextField(
                        value = selectedColorLabel, onValueChange = {}, readOnly = true,
                        label = { Text("颜色") },
                        placeholder = { Text(if (colors.isEmpty()) "无颜色数据" else "请选择颜色") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = colorExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = colorExpanded, onDismissRequest = { colorExpanded = false }) {
                        if (colors.isEmpty()) {
                            DropdownMenuItem(text = { Text("预设无颜色条目") }, onClick = { colorExpanded = false })
                        }
                        colors.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("${c.label}（${c.code}）") },
                                onClick = { selectedColor = c.code; selectedColorLabel = c.label; colorExpanded = false }
                            )
                        }
                    }
                }
                // 尺码下拉（来自本时段预设）
                ExposedDropdownMenuBox(expanded = sizeExpanded, onExpandedChange = { sizeExpanded = it }) {
                    OutlinedTextField(
                        value = selectedSizeLabel, onValueChange = {}, readOnly = true,
                        label = { Text("尺码") },
                        placeholder = { Text(if (sizes.isEmpty()) "无尺码数据" else "请选择尺码") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sizeExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = sizeExpanded, onDismissRequest = { sizeExpanded = false }) {
                        if (sizes.isEmpty()) {
                            DropdownMenuItem(text = { Text("预设无尺码条目") }, onClick = { sizeExpanded = false })
                        }
                        sizes.forEach { s ->
                            DropdownMenuItem(
                                text = { Text("${s.label}（${s.code}）") },
                                onClick = { selectedSize = s.code; selectedSizeLabel = s.label; sizeExpanded = false }
                            )
                        }
                    }
                }
                // 数量
                OutlinedTextField(value = quantity, onValueChange = { quantity = it }, label = { Text("数量（件）") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val qty = quantity.toIntOrNull() ?: 0
                if (selectedColorLabel.isNotBlank() && qty > 0) onConfirm(selectedColorLabel, selectedSizeLabel, qty)
            }) { Text("确认") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
