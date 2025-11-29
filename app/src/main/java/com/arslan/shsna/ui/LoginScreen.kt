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
    onLoginSuccess: () -> Unit, // Giriş başarılı olursa
    onNavigateToRegister: () -> Unit // Kayıt linkine basarsa
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val db = AppDatabase.getDatabase(context)

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Giriş Yap",
            fontSize = 32.sp,
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("E-posta") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Şifre") },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation()
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                // E-posta veya şifre boş mu kontrol et
                if (email.isBlank() || password.isBlank()) {
                    Toast.makeText(context, "Lütfen alanları doldurun", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                scope.launch {
                    // Veritabanından kullanıcıyı sorgula
                    val user = db.userDao().login(email, password)

                    if (user != null) {
                        SessionManager.saveUser(context, user.userId, user.fullName)
                        Toast.makeText(context, "Hoşgeldin ${user.fullName}", Toast.LENGTH_LONG).show()
                        onLoginSuccess()
                    } else {
                        Toast.makeText(context, "Hatalı e-posta veya şifre!", Toast.LENGTH_LONG).show()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Giriş Yap")
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = {
            onNavigateToRegister()
        }) {
            Text("Hesabın yok mu? Kayıt Ol")
        }
    }
}