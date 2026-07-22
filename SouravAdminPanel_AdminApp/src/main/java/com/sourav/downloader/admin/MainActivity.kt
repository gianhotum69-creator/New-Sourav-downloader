package com.sourav.downloader.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.sourav.downloader.admin.ui.screens.AdminDashboardScreen
import com.sourav.downloader.admin.ui.screens.AdminLoginScreen
import com.sourav.downloader.admin.ui.viewmodel.AdminViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: AdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val navController = rememberNavController()
            val uiState by viewModel.uiState.collectAsState()

            NavHost(
                navController = navController,
                startDestination = if (uiState.isLoggedIn) "dashboard" else "login"
            ) {
                composable("login") {
                    AdminLoginScreen(
                        viewModel = viewModel,
                        onLoginSuccess = {
                            navController.navigate("dashboard") {
                                popUpTo("login") { inclusive = true }
                            }
                        }
                    )
                }
                composable("dashboard") {
                    AdminDashboardScreen(
                        viewModel = viewModel,
                        onLogout = {
                            viewModel.logout()
                            navController.navigate("login") {
                                popUpTo("dashboard") { inclusive = true }
                            }
                        }
                    )
                }
            }

            // Navigate based on login state changes
            LaunchedEffect(uiState.isLoggedIn) {
                if (uiState.isLoggedIn && navController.currentDestination?.route == "login") {
                    navController.navigate("dashboard") {
                        popUpTo("login") { inclusive = true }
                    }
                } else if (!uiState.isLoggedIn && navController.currentDestination?.route == "dashboard") {
                    navController.navigate("login") {
                        popUpTo("dashboard") { inclusive = true }
                    }
                }
            }
        }
    }
}
