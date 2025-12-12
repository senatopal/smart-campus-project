package com.arslan.shsna

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.arslan.shsna.ui.AddReportScreen
import com.arslan.shsna.ui.AdminPanelScreen
import com.arslan.shsna.ui.HomeScreen
import com.arslan.shsna.ui.LoginScreen
import com.arslan.shsna.ui.MapScreen
import com.arslan.shsna.ui.RegisterScreen
import com.arslan.shsna.ui.ReportDetailScreen
import com.arslan.shsna.ui.theme.SHSNATheme
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.arslan.shsna.ui.NotificationHelper
import com.arslan.shsna.ui.ProfileSettingsScreen
import com.arslan.shsna.ui.UsersScreen
import com.arslan.shsna.ui.ForgotPasswordScreen
import com.arslan.shsna.ui.NotificationsScreen

class MainActivity : ComponentActivity() {
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->

    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.createNotificationChannel(this)

        // 2. Bildirim izni için
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        enableEdgeToEdge()
        setContent {
            SHSNATheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()

                    NavHost(navController = navController, startDestination = "login"){

                        composable("login"){
                            LoginScreen(
                                onLoginSuccess = {
                                    navController.navigate("home") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                },
                                onNavigateToRegister = { isAdmin ->
                                    navController.navigate("register/$isAdmin")
                                },
                                onNavigateToForgotPassword = {
                                    navController.navigate("forgot_password")
                                }

                            )
                        }
                        composable("forgot_password") {
                            ForgotPasswordScreen(
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = "register/{isAdmin}",
                            arguments = listOf(navArgument("isAdmin") { type = NavType.BoolType })
                        ) { backStackEntry ->
                            val isAdmin = backStackEntry.arguments?.getBoolean("isAdmin") ?: false
                            RegisterScreen(
                                onRegisterSuccess = {
                                    navController.popBackStack()
                                },
                                onNavigateToLogin = {
                                    navController.popBackStack()
                                },
                                isAdmin = isAdmin
                            )
                        }

                        composable("home") {
                            HomeScreen(
                                onNavigateToAddReport = {
                                    navController.navigate("add_report")
                                },
                                onReportClick = { reportId ->
                                    navController.navigate("detail/$reportId")
                                },
                                onNavigateToMap = {
                                    navController.navigate("map")
                                },
                                onNavigateToAdmin = {
                                    navController.navigate("admin")
                                },
                                categoryScrollable = true,

                                // Çıkış yapma ve profil ayarlama için eklendi (Navigation Drawer)
                                onNavigateToProfile = {
                                    navController.navigate("profile")
                                },
                                onNavigateToNotifications = {
                                    navController.navigate("notifications")
                                },
                                onSignOut = {
                                    navController.navigate("login") {
                                        popUpTo("home") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("notifications") {
                            NotificationsScreen(
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                        composable("profile") {
                            ProfileSettingsScreen(
                                onNavigateBack = {
                                    navController.popBackStack()
                                },
                                onLogout = {
                                    // Şifre değişimi sonrası çıkış yapılırsa
                                    navController.navigate("login") {
                                        popUpTo("home") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("admin") {
                            AdminPanelScreen(
                                onNavigateToUsers = { navController.navigate("users") },
                                onNavigateBack = {
                                    navController.navigate("home") {
                                        popUpTo("home") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(
                            route = "detail/{reportId}",
                            arguments = listOf(navArgument("reportId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val reportId = backStackEntry.arguments?.getInt("reportId") ?: 0

                            ReportDetailScreen(
                                reportId = reportId,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("add_report") {
                            AddReportScreen(
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("map") {
                            MapScreen(
                                onNavigateToDetail = { reportId ->
                                    navController.navigate("detail/$reportId")
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("users") {
                            UsersScreen(onNavigateBack = { navController.popBackStack() })
                        }

                    }
                }
            }
        }
    }
}