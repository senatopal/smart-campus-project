package com.arslan.shsna.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arslan.shsna.data.AppDatabase
import com.arslan.shsna.data.entity.UserEntity
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit, // Kayıt bitince
    onNavigateToLogin: () -> Unit, // Giriş linkine basarsa
    isAdmin: Boolean = false // If true, set registered user role to ADMIN
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = AppDatabase.getDatabase(context)

    // Form Değişkenleri
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var unitDepartment by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()), // Ekran küçük gelirse kaydırabilsin diye
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Kayıt Ol",
            fontSize = 32.sp,
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(32.dp))

        // AD SOYAD
        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Ad Soyad") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // E-POSTA
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("E-posta") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // ŞİFRE
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Şifre") },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // BİRİM / FAKÜLTE
        OutlinedTextField(
            value = unitDepartment,
            onValueChange = { unitDepartment = it },
            label = { Text("Birim / Fakülte") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        // KAYIT OL BUTONU
        Button(
            onClick = {
                // Boş alan kontrolü
                if (fullName.isBlank() || email.isBlank() || password.isBlank() || unitDepartment.isBlank()) {
                    Toast.makeText(context, "Lütfen tüm alanları doldurun", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                // Veritabanı İşlemi
                scope.launch {
                    // Bu mail adresi daha önce alınmış mı?
                    val existingUser = db.userDao().getUserByEmail(email)

                    if (existingUser != null) {
                        Toast.makeText(context, "Bu e-posta zaten kayıtlı!", Toast.LENGTH_SHORT).show()
                    } else {
                        // Yeni kullanıcı oluştur
                        val newUser = UserEntity(
                            fullName = fullName,
                            email = email,
                            password = password,
                            unitDepartment = unitDepartment,
                            role = if (isAdmin) "ADMIN" else "USER"
                        )

                        // Kaydet
                        db.userDao().insertUser(newUser)
                        Toast.makeText(context, "Kayıt Başarılı! Şimdi giriş yapabilirsin.", Toast.LENGTH_LONG).show()

                        onRegisterSuccess()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Hesap Oluştur")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // GİRİŞE DÖN LİNKİ
        TextButton(onClick = { onNavigateToLogin() }) {
            Text("Zaten hesabın var mı? Giriş Yap")
        }
    }
}