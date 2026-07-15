package com.DefectTrack.defectpda.presentation

import android.net.Uri
import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.DefectTrack.defectpda.data.local.TokenStore
import com.DefectTrack.defectpda.domain.repository.AuthRepository
import com.DefectTrack.defectpda.presentation.login.LoginErrorScreen
import com.DefectTrack.defectpda.presentation.login.LoginScreen
import com.DefectTrack.defectpda.presentation.logout.LogoutScreen
import com.DefectTrack.defectpda.presentation.logout.LogoutSuccessScreen
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

sealed class Screen(val route: String) {
    object Login         : Screen("login")
    object Main          : Screen("main")
    object LoginError    : Screen("login_error/{message}") {
        fun route(msg: String) = "login_error/${Uri.encode(msg)}"
    }
    object Logout        : Screen("logout")
    object LogoutSuccess : Screen("logout_success")
}

@Composable
fun AppNavigation() {
    val tokenStore: TokenStore = koinInject()
    val authRepository: AuthRepository = koinInject()
    val navController = rememberNavController()
    val isLoggedIn by tokenStore.isLoggedIn.collectAsState(initial = null)
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val scope = rememberCoroutineScope()

    LaunchedEffect(isLoggedIn) {
        when (isLoggedIn) {
            true  -> if (currentRoute != Screen.Main.route)
                navController.navigate(Screen.Main.route) { popUpTo(0) { inclusive = true } }
            false -> if (currentRoute != Screen.Login.route &&
                         currentRoute != Screen.LoginError.route &&
                         currentRoute != Screen.Logout.route &&
                         currentRoute != Screen.LogoutSuccess.route)
                navController.navigate(Screen.Login.route) { popUpTo(0) { inclusive = true } }
            null  -> Unit
        }
    }

    NavHost(navController = navController, startDestination = Screen.Login.route) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onLoginError = { msg ->
                    navController.navigate(Screen.LoginError.route(msg))
                }
            )
        }
        composable(Screen.LoginError.route) { backStack ->
            val msg = Uri.decode(backStack.arguments?.getString("message") ?: "")
            LoginErrorScreen(errorMessage = msg, onRetry = {
                navController.navigate(Screen.Login.route) {
                    popUpTo(0) { inclusive = true }
                }
            })
        }
        composable(Screen.Main.route) {
            MainScreen(onLogout = {
                navController.navigate(Screen.Logout.route)
            })
        }
        composable(Screen.Logout.route) {
            LogoutScreen(
                onConfirm = {
                    scope.launch {
                        try { authRepository.logout() } catch (_: Exception) {}
                        tokenStore.clear()
                    }
                    navController.navigate(Screen.LogoutSuccess.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(Screen.LogoutSuccess.route) {
            LogoutSuccessScreen(onGoLogin = {
                navController.navigate(Screen.Login.route) {
                    popUpTo(0) { inclusive = true }
                }
            })
        }
    }
}
