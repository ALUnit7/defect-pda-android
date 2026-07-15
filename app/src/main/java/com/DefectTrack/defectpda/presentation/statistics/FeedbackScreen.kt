package com.DefectTrack.defectpda.presentation.statistics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.DefectTrack.defectpda.data.remote.api.FeedbackApi
import com.DefectTrack.defectpda.data.remote.dto.CreateFeedbackRequest
import com.DefectTrack.defectpda.data.remote.dto.FeedbackDto
import com.DefectTrack.defectpda.ui.theme.*
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.*

private val feedbackTypes = listOf(
    "生产数量疑问", "款式归属疑问", "颜色尺码疑问", "瑕疵类型疑问",
    "修补情况说明", "异常处理建议", "改善建议", "其他"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackScreen(sessionId: String?, onBack: () -> Unit) {
    val api: FeedbackApi = koinInject()
    val scope = rememberCoroutineScope()
    var history by remember { mutableStateOf<List<FeedbackDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf(feedbackTypes.last()) }
    var content by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    val snackbarHost = remember { SnackbarHostState() }

    suspend fun loadHistory() {
        try {
            val resp = api.getFeedback(sessionId)
            if (resp.isSuccessful) history = resp.body() ?: emptyList()
        } catch (_: Exception) {}
        loading = false
    }

    LaunchedEffect(Unit) { loadHistory() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("建议反馈") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHost) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Box(Modifier.weight(1f)) {
                if (loading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else if (history.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("暂无历史反馈", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    val fmt = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }
                    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(history) { fb ->
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(fb.type, style = MaterialTheme.typography.labelMedium, color = Secondary)
                                        Text(fmt.format(Date(fb.submittedAt)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(fb.content, style = MaterialTheme.typography.bodyMedium)
                                    Text(fb.status, style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("提交新反馈", style = MaterialTheme.typography.titleSmall)
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = selectedType, onValueChange = {},
                        readOnly = true, label = { Text("反馈类型") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        feedbackTypes.forEach { type ->
                            DropdownMenuItem(text = { Text(type) },
                                onClick = { selectedType = type; expanded = false })
                        }
                    }
                }
                OutlinedTextField(value = content, onValueChange = { content = it },
                    label = { Text("内容（必填）") },
                    modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 5)
                Button(
                    onClick = {
                        scope.launch {
                            submitting = true
                            try {
                                val resp = api.createFeedback(CreateFeedbackRequest(sessionId, selectedType, content))
                                if (resp.isSuccessful) {
                                    content = ""
                                    snackbarHost.showSnackbar("反馈已提交")
                                    loadHistory()
                                } else snackbarHost.showSnackbar("提交失败")
                            } catch (_: Exception) { snackbarHost.showSnackbar("提交失败") }
                            submitting = false
                        }
                    },
                    enabled = content.isNotBlank() && !submitting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (submitting) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("提交")
                }
            }
        }
    }
}
