package com.DefectTrack.defectpda.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.DefectTrack.defectpda.data.local.TokenStore
import com.DefectTrack.defectpda.domain.repository.AuthRepository
import com.DefectTrack.defectpda.presentation.common.NetworkBanner
import com.DefectTrack.defectpda.presentation.common.rememberNetworkStatus
import com.DefectTrack.defectpda.presentation.device.DeviceScreen
import com.DefectTrack.defectpda.presentation.exception.ExceptionScreen
import com.DefectTrack.defectpda.presentation.quantity.QuantityScreen
import com.DefectTrack.defectpda.presentation.statistics.StatisticsScreen
import com.DefectTrack.defectpda.presentation.stylefolder.CodeMappingsScreen
import com.DefectTrack.defectpda.presentation.stylefolder.StyleFolderScreen
import com.DefectTrack.defectpda.presentation.update.AppUpdateDialog
import com.DefectTrack.defectpda.ui.theme.Primary
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BottomNavItem(val route: String, val icon: ImageVector, val label: String)

val bottomNavItems = listOf(
    BottomNavItem("device",      Icons.Default.Router,    "设备"),
    BottomNavItem("stylefolder", Icons.Default.Style,     "款式夹"),
    BottomNavItem("quantity",    Icons.Default.Create,    "数量"),
    BottomNavItem("exception",   Icons.Default.Warning,   "异常"),
    BottomNavItem("statistics",  Icons.Default.Analytics, "统计"),
)

@Composable
fun MainScreen(onLogout: () -> Unit = {}) {
    val tokenStore: TokenStore = koinInject()
    val authRepository: AuthRepository = koinInject()
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val networkStatus by rememberNetworkStatus()

    LaunchedEffect(Unit) {
        while (true) {
            delay(600_000L)
            try { if (tokenStore.isNearExpiry()) authRepository.refreshToken() } catch (_: Exception) {}
        }
    }

    Scaffold(
        topBar = {
            Column {
                NetworkBanner(networkStatus)
                TopInfoBar(onLogoutClick = onLogout)
            }
        },
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(bottomNavItems.first().route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = bottomNavItems.first().route,
            modifier = Modifier.padding(padding)
        ) {
            composable("device")      { DeviceScreen() }
            composable("stylefolder") { StyleFolderScreen(onCodeMappings = { navController.navigate("codemappings") }) }
            composable("quantity")    { QuantityScreen() }
            composable("exception")   { ExceptionScreen() }
            composable("statistics")  { StatisticsScreen() }
            composable("codemappings") { CodeMappingsScreen(onBack = { navController.popBackStack() }) }        }

        // 应用内自动更新：进入主界面即检查云端版本，有新版本弹窗提示
        AppUpdateDialog()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopInfoBar(onLogoutClick: () -> Unit) {
    val tokenStore: TokenStore = koinInject()
    val userName by produceState(initialValue = "") {
        value = try { tokenStore.getUserName() ?: "" } catch (_: Exception) { "" }
    }
    val lineName by produceState(initialValue = "") {
        value = try { tokenStore.getLineName() ?: "" } catch (_: Exception) { "" }
    }
    val pdaNo by produceState(initialValue = "") {
        value = try { tokenStore.getPdaNo() ?: "" } catch (_: Exception) { "" }
    }
    val teamName by produceState(initialValue = "") {
        value = try { tokenStore.getTeamName() ?: "" } catch (_: Exception) { "" }
    }
    val today = remember { SimpleDateFormat("MM-dd", Locale.getDefault()).format(Date()) }

    TopAppBar(
        title = {
            Column {
                Text("瑕疵检验系统", style = MaterialTheme.typography.titleMedium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (userName.isNotBlank()) InfoChip(Icons.Default.Person, userName)
                    if (lineName.isNotBlank()) InfoChip(Icons.Default.LocationOn, lineName)
                    if (teamName.isNotBlank()) InfoChip(Icons.Default.Label, "班组：$teamName")
                    if (pdaNo.isNotBlank()) InfoChip(Icons.Default.PhoneAndroid, pdaNo)
                    InfoChip(Icons.Default.CalendarToday, today)
                }
            }
        },
        actions = {
            IconButton(onClick = onLogoutClick) {
                Icon(Icons.AutoMirrored.Filled.Logout, "退出登录")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Primary,
            titleContentColor = Color.White,
            actionIconContentColor = Color.White
        )
    )
}

@Composable
private fun InfoChip(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(icon, null, modifier = Modifier.size(12.dp), tint = Color.White.copy(alpha = 0.7f))
        Text(text, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
    }
}
