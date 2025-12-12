package com.arslan.shsna.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arslan.shsna.data.AppDatabase
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getDatabase(context) }
    val scope = rememberCoroutineScope()

    // Ekran Durumları (0: Bilgileri Gir, 1: Yeni Şifre Gir)
    var step by remember { mutableStateOf(0) }

    // Veriler
    var email by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") } // Doğrulama için Ad Soyad
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var userIdToReset by remember { mutableStateOf<Int?>(null) }

    var isLoading by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Şifre Sıfırlama") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Geri",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (step) {
                // 0. AŞAMA: E-POSTA VE KULLANICI ADI GİRİŞİ (Doğrulama)
                0 -> {
                    Text("Şifrenizi sıfırlamak için kayıtlı e-posta ve Ad Soyad bilgilerinizi girin.", modifier = Modifier.padding(bottom = 16.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("E-posta") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Doğrulama Alanı: Ad Soyad
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Ad Soyad (Kullanıcı Adı)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (email.isNotBlank() && fullName.isNotBlank()) {
                                scope.launch {
                                    isLoading = true

                                    val user = db.userDao().getUserByEmail(email)

                                    if (user != null) {
                                        // E-posta ve Ad Soyad eşleşme kontrolü
                                        if (user.fullName.equals(fullName, ignoreCase = true)) {
                                            userIdToReset = user.userId

                                            Toast.makeText(context, "Bilgiler doğrulandı. Yeni şifrenizi girin.", Toast.LENGTH_LONG).show()
                                            step = 1 // Yeni şifre ekranına geç
                                        } else {
                                            Toast.makeText(context, "Girilen Ad Soyad bilgisi e-posta ile uyuşmuyor.", Toast.LENGTH_LONG).show()
                                        }
                                    } else {
                                        Toast.makeText(context, "Bu e-posta ile kayıtlı kullanıcı bulunamadı.", Toast.LENGTH_SHORT).show()
                                    }
                                    isLoading = false
                                }
                            } else {
                                Toast.makeText(context, "Lütfen tüm alanları doldurun.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading
                    ) {
                        if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                        else Text("Devam Et")
                    }
                }

                // 1. AŞAMA: YENİ ŞİFRE BELİRLEME
                1 -> {
                    Text("Yeni şifrenizi belirleyin.", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("Yeni Şifre") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Şifre Tekrar") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (newPassword.isNotEmpty() && newPassword == confirmPassword) {
                                scope.launch {
                                    userIdToReset?.let { id ->
                                        // Şifreyi güncellemek için UserDao'yu çağır
                                        db.userDao().updateUserPassword(id, newPassword)
                                        Toast.makeText(context, "Şifreniz başarıyla değiştirildi!", Toast.LENGTH_LONG).show()
                                        onNavigateBack() // Giriş ekranına dön
                                    }
                                }
                            } else {
                                Toast.makeText(context, "Şifreler eşleşmiyor veya boş.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Şifreyi Kaydet")
                    }
                }
            }
        }
    }
}