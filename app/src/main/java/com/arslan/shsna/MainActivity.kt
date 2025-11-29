package com.arslan.shsna

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.currentRecomposeScope
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.arslan.shsna.ui.AddReportScreen
import com.arslan.shsna.ui.HomeScreen
import com.arslan.shsna.ui.LoginScreen
import com.arslan.shsna.ui.RegisterScreen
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
                                    // Buraya "detail" ekranını yapınca yönlendireceğiz
                                    println("Detay sayfasına gidilecek: $reportId")
                                }
                            )
                        }

                        composable("add_report") {
                            AddReportScreen(
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                    }
                }
            }
        }
    }
}
