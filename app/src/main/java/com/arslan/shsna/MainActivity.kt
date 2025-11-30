package com.arslan.shsna

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.currentRecomposeScope
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.arslan.shsna.ui.AddReportScreen
import com.arslan.shsna.ui.HomeScreen
import com.arslan.shsna.ui.LoginScreen
import com.arslan.shsna.ui.MapScreen
import com.arslan.shsna.ui.RegisterScreen
import com.arslan.shsna.ui.ReportDetailScreen
import com.arslan.shsna.ui.theme.SHSNATheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SHSNATheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                   val navController = rememberNavController() // navigasyon kontrolcüsü

                    NavHost(navController = navController, startDestination = "login"){

                        // login ekranı
                        composable("login"){
                            LoginScreen(
                                onLoginSuccess = {
                                    navController.navigate("home") {
                                        // Geri tuşuna basınca tekrar login'e dönmesin diye stack'i temizle
                                        popUpTo("login") { inclusive = true }
                                    }
                                },
                                onNavigateToRegister = {
                                    navController.navigate("register")
                                }
                            )
                        }

                        // register ekranı
                        composable("register"){
                            RegisterScreen(
                                onRegisterSuccess = {
                                    //kayıt bitince login ekranına geri dön
                                    navController.popBackStack()
                                },
                                onNavigateToLogin = {
                                    //giriş yap textine basarsa geri dön
                                    navController.popBackStack()
                                }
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
                                categoryScrollable = true // kategorilerin kaydırılabilir olmasını sağla
                            )
                        }

                        composable(
                            route = "detail/{reportId}", // URL gibi düşün: detail/5
                            arguments = listOf(navArgument("reportId") { type = NavType.IntType }) // reportId bir sayıdır
                        ) { backStackEntry ->
                            // URL'den ID'yi çekip ekrana veriyoruz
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

                        // Harita için rota eklendi
                        composable("map") {
                            MapScreen(
                                onNavigateToDetail = { reportId ->
                                    navController.navigate("detail/$reportId")
                                }
                            )
                        }

                    }
                }
            }
        }
    }
}
