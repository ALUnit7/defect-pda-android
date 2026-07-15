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
import com.DefectTrack.defectpda.ui.theme.*
import org.koin.androidx.compose.koinViewModel

data class TemplateSpec(val color: String, val size: String, var carrierNo: String = "")

@Composable
fun TemplateApplyScreen(sessionId: String, onDone: () -> Unit) {
    val viewModel: StyleFolderViewModel = koinViewModel()
    var selectedTemplate by remember { mutableStateOf("") }
    var startCarrierNo by remember { mutableStateOf("") }
    var specs by remember { mutableStateOf<List<TemplateSpec>>(emptyList()) }
    var isDraft by remember { mutableStateOf(false) }
    val snackbarHost = remember { SnackbarHostState() }

    // 模拟几个常用模板
    val templates = listOf(
        "标准模板" to listOf(TemplateSpec("黑色","S"), TemplateSpec("黑色","M"), TemplateSpec("黑色","L"),
            TemplateSpec("白色","S"), TemplateSpec("白色","M"), TemplateSpec("白色","L")),
        "小码模板" to listOf(TemplateSpec("黑色","XS"), TemplateSpec("黑色","S"), TemplateSpec("白色","XS"), TemplateSpec("白色","S"))
    ).toMap()

    Scaffold(snackbarHost = { SnackbarHost(snackbarHost) },
        bottomBar = {
            if (isDraft) Surface(tonalElevation = 4.dp) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { isDraft = false }, modifier = Modifier.weight(1f)) { Text("返回调整") }
                    Button(onClick = {
                        specs.filter { it.carrierNo.isNotBlank() }.forEach {
                            viewModel.bindCarrier(it.carrierNo, it.color, it.size)
                        }
                        onDone()
                    }, modifier = Modifier.weight(1f)) { Text("确认生效") }
                }
            }
        }
    ) { padding ->
        if (!isDraft) {
            // Step 1: 选模板
            Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("套用模板", style = MaterialTheme.typography.titleLarge)
                Text("选择预设模板，自动生成颜色尺码组合", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)

                templates.keys.forEach { name ->
                    OutlinedCard(onClick = { selectedTemplate = name },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                        border = if (selectedTemplate == name) CardDefaults.outlinedCardBorder().copy(
                            brush = androidx.compose.ui.graphics.SolidColor(Primary))
                        else CardDefaults.outlinedCardBorder()
                    ) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(name, style = MaterialTheme.typography.titleMedium)
                                Text("${templates[name]?.size}个规格", style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selectedTemplate == name) Icon(Icons.Default.CheckCircle, null, tint = Primary)
                        }
                    }
                }

                if (selectedTemplate.isNotBlank()) {
                    OutlinedTextField(value = startCarrierNo, onValueChange = { startCarrierNo = it },
                        label = { Text("起始款式夹编号（自动顺序分配）") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())

                    Button(onClick = {
                        val base = startCarrierNo.trimEnd { !it.isDigit() }
                        val prefix = startCarrierNo.dropLast(base.length - startCarrierNo.trimStart('0').let { startCarrierNo.length - it.length.coerceAtMost(startCarrierNo.length) })
                        var num = startCarrierNo.filter { it.isDigit() }.toIntOrNull() ?: 1
                        specs = templates[selectedTemplate]!!.map { spec ->
                            spec.copy(carrierNo = "$num").also { num++ }
                        }
                        isDraft = true
                    }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("生成草稿") }
                }
            }
        } else {
            // Step 2: 草稿核对
            Column(Modifier.fillMaxSize().padding(padding)) {
                Surface(color = Secondary.copy(alpha = 0.1f)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, null, tint = Secondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("请核对款式夹编号，确认后生效", style = MaterialTheme.typography.bodyMedium, color = Secondary)
                    }
                }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(specs.indices.toList()) { i ->
                        OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${specs[i].color} / ${specs[i].size}", style = MaterialTheme.typography.bodyLarge)
                                }
                                OutlinedTextField(
                                    value = specs[i].carrierNo,
                                    onValueChange = { no -> specs = specs.toMutableList().also { it[i] = specs[i].copy(carrierNo = no) } },
                                    label = { Text("夹号") }, singleLine = true,
                                    modifier = Modifier.width(120.dp)
                                )
                                IconButton(onClick = { specs = specs.toMutableList().also { it.removeAt(i) } },
                                    modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Default.Delete, null, tint = StatusError, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
