package com.arslan.shsna.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arslan.shsna.SessionManager
import com.arslan.shsna.data.AppDatabase
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onLoginSuccess: (isAdmin: Boolean) -> Unit, // Başarılı girişte admin durumu üst katmana iletiliyor
    onNavigateToRegister: (isAdmin: Boolean) -> Unit, // Pass admin toggle to register screen
    onNavigateToForgotPassword: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = AppDatabase.getDatabase(context)

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    // Admin veya Kullanıcı girişi ayrımı için state kontrolü
    var isAdminLogin by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Switch durumuna göre başlık dinamik olarak set ediliyor
        Text(
            text = if (isAdminLogin) "Admin Girişi" else "Kullanıcı Girişi",
            fontSize = 32.sp,
            style = MaterialTheme.typography.headlineMedium,
            color = if (isAdminLogin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("E-posta") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Şifre") },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            // Şimdilik sadece tıklandığında üst katmana (MainActivity'ye) haber veriyor.

            TextButton(onClick = onNavigateToForgotPassword) {
                Text(
                    text = "Şifremi Unuttum?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Kullanıcı rolü seçimi için anahtar (switch) yapısı
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Text(text = "Admin Girişi", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = isAdminLogin,
                onCheckedChange = { isAdminLogin = it }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                // Input alanları için boş değer kontrolü
                if (email.isBlank() || password.isBlank()) {
                    Toast.makeText(context, "Lütfen alanları doldurun", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                scope.launch {
                    // Veritabanı sorgusu ile kullanıcı doğrulaması başlatılıyor
                    val user = db.userDao().login(email, password)

                    if (user != null) {

                        // Eğer giriş Admin olarak seçilmişse ve DB'deki kullanıcı Admin değilse giriş engellenir
                        if (isAdminLogin && !user.role.equals("ADMIN", ignoreCase = true)) {
                            Toast.makeText(context, "Admin girişi için yetkiniz yok.", Toast.LENGTH_LONG).show()
                            return@launch
                        }

                        // Oturumda kaydedilecek admin durumu sadece hem toggle açıksa hem de kullanıcı gerçekten adminse true olur
                        val isAdminSession = isAdminLogin && user.role.equals("ADMIN", ignoreCase = true)
                        val roleText = if (isAdminSession) "Admin" else "Kullanıcı"

                        SessionManager.saveUser(context, user.userId, user.fullName, isAdminSession)
                        Toast.makeText(context, "Hoşgeldin $roleText ${user.fullName}", Toast.LENGTH_LONG).show()

                        // Giriş başarılı, seçilen rol bilgisi ile navigasyon tetikleniyor
                        onLoginSuccess(isAdminSession)
                    } else {
                        Toast.makeText(context, "Hatalı e-posta veya şifre!", Toast.LENGTH_LONG).show()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            // Admin modu aktifse buton rengi değiştirilerek görsel geri bildirim sağlanıyor
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isAdminLogin) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
        ) {
            Text(if (isAdminLogin) "Admin Olarak Gir" else "Giriş Yap")
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = {
            onNavigateToRegister(isAdminLogin)
        }) {
            Text("Hesabın yok mu? Kayıt Ol")
        }

    }
}