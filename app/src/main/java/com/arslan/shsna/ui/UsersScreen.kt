package com.arslan.shsna.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arslan.shsna.data.AppDatabase
import com.arslan.shsna.data.entity.UserEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val db = AppDatabase.getDatabase(context)

    // Collect users from DB
    val users by db.userDao().getAllUsers().collectAsState(initial = emptyList())

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Kullanıcılar", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text("Kayıtlı Kullanıcılar (${users.size})", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            if (users.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Henüz kayıtlı kullanıcı yok.", color = Color.Gray)
                }
            } else {
                // Header Row
                Row(modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp)) {
                    Text("ID", modifier = Modifier.weight(0.4f), fontWeight = FontWeight.Bold)
                    Text("İsim", modifier = Modifier.weight(1.8f), fontWeight = FontWeight.Bold)
                    Text("Email", modifier = Modifier.weight(2f), fontWeight = FontWeight.Bold)
                    Text("Şifre", modifier = Modifier.weight(1.6f), fontWeight = FontWeight.Bold)
                    Text("Birim", modifier = Modifier.weight(1.6f), fontWeight = FontWeight.Bold)
                    Text("Rol", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                }

                LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(users) { user ->
                        UserRow(user)
                        Divider()
                    }
                }
            }
        }
    }
}

@Composable
private fun UserRow(user: UserEntity) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 10.dp, horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(user.userId.toString(), modifier = Modifier.weight(0.4f))
        Text(user.fullName, modifier = Modifier.weight(1.8f))
        Text(user.email, modifier = Modifier.weight(2f))
        Text(user.password, modifier = Modifier.weight(1.6f))
        Text(user.unitDepartment, modifier = Modifier.weight(1.6f))
        Text(user.role, modifier = Modifier.weight(1f))
    }
}
