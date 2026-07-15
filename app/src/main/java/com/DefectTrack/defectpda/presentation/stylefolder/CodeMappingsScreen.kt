package com.DefectTrack.defectpda.presentation.stylefolder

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
import com.DefectTrack.defectpda.data.remote.api.CodeMappingApi
import com.DefectTrack.defectpda.data.remote.dto.CodeMappingDto
import com.DefectTrack.defectpda.ui.theme.*
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * 颜色/尺码编码映射管理页面（班组长可查看和修改）
 *
 * 编码规则：
 *   款式夹：K{YYYY}{CC}{SS}{L}
 *   瑕疵夹：X{YYYY}{FF}{NNN}
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeMappingsScreen(onBack: () -> Unit) {
    val api: CodeMappingApi = koinInject()
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf("COLOR") }
    var mappings by remember { mutableStateOf<List<CodeMappingDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var editItem by remember { mutableStateOf<CodeMappingDto?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    fun load() {
        scope.launch {
            isLoading = true
            try { mappings = api.getMappings(selectedTab).body() ?: emptyList() }
            catch (e: Exception) { snackbarHostState.showSnackbar("加载失败: ${e.message}") }
            finally { isLoading = false }
        }
    }

    LaunchedEffect(selectedTab) { load() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("编码映射规则") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
                },
                actions = {
                    IconButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, null) }
                    IconButton(onClick = { load() }) { Icon(Icons.Default.Refresh, null) }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Tab 切换
            TabRow(selectedTabIndex = if (selectedTab == "COLOR") 0 else 1) {
                Tab(selected = selectedTab == "COLOR", onClick = { selectedTab = "COLOR" },
                    text = { Text("颜色编码") })
                Tab(selected = selectedTab == "SIZE", onClick = { selectedTab = "SIZE" },
                    text = { Text("尺码编码") })
            }

            // 编码格式说明卡
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val hint = if (selectedTab == "COLOR")
                        "款式夹格式：K{年份}{颜色编码}{尺码编码}{款式字母A-D}\n示例：K20260401A = 2026年, 04(颜色), 01(尺码), A(款式01)"
                    else
                        "尺码编码：00=XXS  01=XS  02=S  03=M  04=L  05=XL  06=2XL  07=3XL  08=4XL"
                    Text(hint, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }

            if (isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(mappings, key = { it.id }) { m ->
                        OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = Primary.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp)) {
                                        Text(m.code, style = MaterialTheme.typography.titleMedium,
                                            color = Primary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                    }
                                    Column {
                                        Text(m.label, style = MaterialTheme.typography.bodyMedium)
                                        Text(if (m.isPreset) "预设" else "自定义",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (m.isPreset) StatusGray else StatusOnline)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (!m.isPreset) {
                                        IconButton(onClick = { editItem = m }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 新增弹窗
    if (showAdd) {
        var code by remember { mutableStateOf("") }
        var label by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("新增${if (selectedTab == "COLOR") "颜色" else "尺码"}编码") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { if (it.length <= 2) code = it },
                        label = { Text("编码 (2位数字)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = label, onValueChange = { label = it },
                        label = { Text("名称") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (code.isBlank() || label.isBlank()) return@TextButton
                    scope.launch {
                        try {
                            api.createMapping(mapOf("mappingType" to selectedTab, "code" to code, "label" to label))
                            showAdd = false; load()
                        } catch (e: Exception) { snackbarHostState.showSnackbar("创建失败") }
                    }
                }) { Text("创建") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("取消") } }
        )
    }

    // 编辑弹窗
    editItem?.let { item ->
        var newLabel by remember { mutableStateOf(item.label) }
        AlertDialog(
            onDismissRequest = { editItem = null },
            title = { Text("编辑编码 ${item.code}") },
            text = {
                OutlinedTextField(value = newLabel, onValueChange = { newLabel = it },
                    label = { Text("名称") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            api.updateMapping(item.id, mapOf("label" to newLabel))
                            editItem = null; load()
                        } catch (e: Exception) { snackbarHostState.showSnackbar("更新失败") }
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { editItem = null }) { Text("取消") } }
        )
    }
}
