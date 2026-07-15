package com.DefectTrack.defectpda.presentation.login

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.DefectTrack.defectpda.BuildConfig
import com.DefectTrack.defectpda.ui.theme.Primary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.koin.androidx.compose.koinViewModel

// Server status polling
private enum class ServerStatus { UNKNOWN, ONLINE, UNREACHABLE, OFFLINE }

@Composable
private fun rememberServerStatus(healthUrl: String): State<ServerStatus> {
    val status = remember { mutableStateOf(ServerStatus.UNKNOWN) }
    val okHttp: OkHttpClient = org.koin.compose.koinInject()
    LaunchedEffect(healthUrl) {
        while (true) {
            status.value = withContext(Dispatchers.IO) {
                try {
                    val resp = okHttp.newCall(Request.Builder().url(healthUrl).build()).execute()
                    val ok = resp.code in 200..299
                    resp.close()
                    if (ok) ServerStatus.ONLINE else ServerStatus.UNREACHABLE
                } catch (_: Exception) { ServerStatus.OFFLINE }
            }
            delay(15_000L)
        }
    }
    return status
}

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit, onLoginError: (String) -> Unit) {
    val viewModel: LoginViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    // Resolve health URL from shared prefs / config; fall back to a reasonable default
    val context = LocalContext.current
    val baseUrl = remember {
        context.getSharedPreferences("app_config", android.content.Context.MODE_PRIVATE)
            .getString("server_url", "http://192.168.1.100:8080") ?: "http://192.168.1.100:8080"
    }
    val serverStatus by rememberServerStatus("$baseUrl/actuator/health")

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LoginEvent.LoginSuccess -> onLoginSuccess()
                is LoginEvent.ShowError    -> onLoginError(event.message)
            }
        }
    }

    val deviceInfo = remember { "${Build.MODEL}-${Build.BOARD}" }

    Box(
        modifier = Modifier.fillMaxSize().background(Primary)
    ) {
        // Server status indicator — top right
        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val (dotColor, label) = when (serverStatus) {
                ServerStatus.ONLINE      -> Color(0xFF4CAF50) to "在线"
                ServerStatus.UNREACHABLE -> Color(0xFFFF9800) to "不可达"
                ServerStatus.OFFLINE     -> Color(0xFFF44336) to "掉线"
                ServerStatus.UNKNOWN     -> Color.Gray to "检测中"
            }
            Box(Modifier.size(10.dp).background(dotColor, CircleShape))
            Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall)
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Logo area
            Text("瑕疵检验系统",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("生产质量管理平台",
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyLarge)

            Spacer(Modifier.height(32.dp))

            // Form card
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OutlinedTextField(
                        value = state.employeeId,
                        onValueChange = viewModel::onEmployeeIdChange,
                        label = { Text("工号", fontSize = 18.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(fontSize = 22.sp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )

                    OutlinedTextField(
                        value = state.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = { Text("密码", fontSize = 18.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(fontSize = 22.sp),
                        visualTransformation = if (state.passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = viewModel::onTogglePasswordVisible) {
                                Icon(
                                    if (state.passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = null
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { viewModel.login() })
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.rememberEmployeeId,
                            onCheckedChange = viewModel::onToggleRemember
                        )
                        Text("记住工号", style = MaterialTheme.typography.bodyLarge)
                    }

                    Button(
                        onClick = viewModel::login,
                        enabled = !state.isLoading,
                        modifier = Modifier.fillMaxWidth().height(60.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (state.isLoading)
                            CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        else
                            Text("登  录", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }

                    TextButton(
                        onClick = {
                            android.widget.Toast.makeText(
                                context,
                                "扫码登录功能需配合扫码枪使用",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    ) {
                        Text("扫描员工码登录", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Device info + version at bottom
        Text(
            text = "$deviceInfo  v${BuildConfig.VERSION_NAME}",
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelSmall
        )
    }
}
