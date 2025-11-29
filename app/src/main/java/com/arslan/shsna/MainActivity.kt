package com.arslan.shsna

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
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
                                    //giriş başarılı olursa main screene git
                                    println("giriş başarılı ana sayfaya yönlendiriliyor")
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

                    }
                }
            }
        }
    }
}
