package com.arslan.shsna.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val db = com.arslan.shsna.data.AppDatabase.getDatabase(context)
    val currentUserId = com.arslan.shsna.SessionManager.getUserId(context)
    val subscribedCategories by db.notificationPreferenceDao().getCategoriesForUser(currentUserId).collectAsState(initial = emptyList())
    val allCategories = listOf("SAĞLIK", "GÜVENLİK", "TEKNİK", "DİĞER")
    val scope = rememberCoroutineScope()

    var showDialog by remember { mutableStateOf(false) }
    val tempSelected = remember { mutableStateListOf<String>() }

    LaunchedEffect(subscribedCategories) {
        tempSelected.clear()
        tempSelected.addAll(subscribedCategories)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Bildirimler") },
                navigationIcon = {
                    IconButton(onClick = { onNavigateBack() }) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Geri",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )                   
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues).padding(16.dp)) {
            // Category multi-select trigger
            OutlinedButton(onClick = { showDialog = true }) {
                if (subscribedCategories.isEmpty()) Text("Kategori Seç") else Text("Seçilen: ${subscribedCategories.size}")
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Dialog with multi-select checkboxes
            if (showDialog) {
                AlertDialog(
                    onDismissRequest = { showDialog = false },
                    title = { Text("Bildirim Kategorileri") },
                    text = {
                        Column {
                            allCategories.forEach { category ->
                                Row(modifier = Modifier
                                    .width(240.dp)
                                    .toggleable(value = tempSelected.contains(category), onValueChange = { checked ->
                                        if (checked) tempSelected.add(category) else tempSelected.remove(category)
                                    }), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Start) {
                                    Checkbox(checked = tempSelected.contains(category), onCheckedChange = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(category)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            // persist selections
                            scope.launch(Dispatchers.IO) {
                                if (currentUserId <= 0) return@launch
                                db.notificationPreferenceDao().deleteAllForUser(currentUserId)
                                tempSelected.forEach { cat ->
                                    db.notificationPreferenceDao().insert(com.arslan.shsna.data.entity.NotificationPreferenceEntity(currentUserId, cat))
                                }
                            }
                            showDialog = false
                        }) { Text("Kaydet") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDialog = false }) { Text("İptal") }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            val notifications by db.notificationDao().getNotificationsForUser(currentUserId).collectAsState(initial = emptyList())

            if (notifications.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Henüz bildirim yok.")
                }
            } else {
                androidx.compose.foundation.lazy.LazyColumn {
                    items(notifications) { notif ->
                        Card(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 6.dp)
                                .clickable {
                                    // mark as read
                                    scope.launch(Dispatchers.IO) {
                                        db.notificationDao().markAsRead(notif.id)
                                    }
                                },
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                                    Text(notif.title, fontWeight = FontWeight.Bold)
                                    if (!notif.isRead) Text("Yeni", color = Color.Red)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(notif.message)
                                Spacer(modifier = Modifier.height(6.dp))
                                val dateFormat = java.text.SimpleDateFormat("dd MMM HH:mm", java.util.Locale.getDefault())
                                Text(dateFormat.format(java.util.Date(notif.createdAt)), fontSize = 12.sp, color = Color.LightGray, modifier = Modifier.align(Alignment.End))
                            }
                        }
                    }
                }
            }
        }
    }
}
