package com.arslan.shsna.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.arslan.shsna.SessionManager
import com.arslan.shsna.data.AppDatabase
import com.arslan.shsna.data.entity.UserEntity
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    onNavigateBack: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = AppDatabase.getDatabase(context)
    val userDao = db.userDao()

    // 1. SessionManager'dan ID'yi çekiyoruz
    val userId = SessionManager.getUserId(context)

    var currentUser by remember { mutableStateOf<UserEntity?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    // Input Alanları
    // veritabanında ad ve soyad birleşik (fullName) olduğu için tek değişken yaptık.
    var fullNameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }

    var departmentInput by remember { mutableStateOf("") }

    // Şifre Değiştirme/Yenileme Alanları
    var currentPasswordInput by remember { mutableStateOf("") }
    var newPasswordInput by remember { mutableStateOf("") }
    var confirmNewPasswordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    // Veriyi Çekme İşlemi
    LaunchedEffect(userId) {
        if (userId != -1) {
            val user = userDao.getUserById(userId)
            if (user != null) {
                currentUser = user


                fullNameInput = user.fullName
                emailInput = user.email

                departmentInput = user.unitDepartment
            }
        }
        isLoading = false
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Profil Ayarları", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { onNavigateBack() }) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Geri",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (currentUser == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Kullanıcı oturumu bulunamadı. Lütfen tekrar giriş yapın.")
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Person, null, Modifier.size(80.dp), MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(16.dp))

                // --- Ad Soyad  ---
                OutlinedTextField(
                    value = fullNameInput,
                    onValueChange = { fullNameInput = it },
                    label = { Text("Ad Soyad") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                // --- Email ---
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("E-posta") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = departmentInput,
                    onValueChange = { departmentInput = it },
                    label = { Text("Birim / Bölüm") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(24.dp))
                HorizontalDivider()
                Spacer(Modifier.height(16.dp))

                // --- Şifre Değiştirme/Yenileme ---
                Text("Şifre Değiştir", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = currentPasswordInput,
                    onValueChange = { currentPasswordInput = it },
                    label = { Text("Mevcut Şifre") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff, null)
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPasswordInput,
                    onValueChange = { newPasswordInput = it },
                    label = { Text("Yeni Şifre") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = currentPasswordInput.isNotEmpty()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmNewPasswordInput,
                    onValueChange = { confirmNewPasswordInput = it },
                    label = { Text("Yeni Şifre (Tekrar)") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = newPasswordInput.isNotEmpty()
                )

                Spacer(Modifier.height(32.dp))

                // --- Kaydet Butonu ---
                Button(
                    onClick = {
                        scope.launch {

                            val userToUpdate = currentUser!!.copy(
                                fullName = fullNameInput,
                                email = emailInput,
                                unitDepartment = if (departmentInput.isBlank()) currentUser!!.unitDepartment else departmentInput
                            )

                            // Şifre değiştirme islemi/kontrol
                            if (currentPasswordInput.isNotEmpty()) {
                                if (currentPasswordInput == currentUser!!.password) {
                                    if (newPasswordInput.isNotEmpty() && newPasswordInput == confirmNewPasswordInput) {
                                        val finalUser = userToUpdate.copy(password = newPasswordInput)
                                        userDao.updateUser(finalUser)

                                        SessionManager.clearSession(context)
                                        Toast.makeText(context, "Şifre değişti, lütfen tekrar giriş yapın.", Toast.LENGTH_LONG).show()
                                        onLogout()
                                    } else {
                                        Toast.makeText(context, "Yeni şifreler eşleşmiyor!", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    Toast.makeText(context, "Mevcut şifre hatalı!", Toast.LENGTH_SHORT).show()
                                }
                            } else {

                                userDao.updateUser(userToUpdate)

                                // Mevcut admin bilgisini koruyarak güncelle
                                val currentIsAdmin = SessionManager.isAdmin(context)
                                SessionManager.saveUser(context, userToUpdate.userId, userToUpdate.fullName, currentIsAdmin)
                                Toast.makeText(context, "Bilgiler güncellendi.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Kaydet")
                }
            }
        }
    }
}