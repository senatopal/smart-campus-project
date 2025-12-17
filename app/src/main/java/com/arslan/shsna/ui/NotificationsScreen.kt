package com.arslan.shsna.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val db = com.arslan.shsna.data.AppDatabase.getDatabase(context)
    val currentUserId = com.arslan.shsna.SessionManager.getUserId(context)
    val scope = rememberCoroutineScope()

    // Kategoriler ve tercihler
    val subscribedCategories by db.notificationPreferenceDao().getCategoriesForUser(currentUserId).collectAsState(initial = emptyList())
    val allCategories = listOf("SAĞLIK", "GÜVENLİK", "TEKNİK", "DİĞER")

    // Bildirim listesi
    val notifications by db.notificationDao().getNotificationsForUser(currentUserId).collectAsState(initial = emptyList())

    var showDialog by remember { mutableStateOf(false) }
    val tempSelected = remember { mutableStateListOf<String>() }

    LaunchedEffect(subscribedCategories) {
        tempSelected.clear()
        tempSelected.addAll(subscribedCategories)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Bildirimler", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { onNavigateBack() }) {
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
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Kategori Seçim Butonu
            Button(
                onClick = { showDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.NotificationsNone, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (subscribedCategories.isEmpty()) "Bildirim Tercihlerini Ayarla" else "Tercihler: ${subscribedCategories.size} Kategori")
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Son Bildirimler",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (notifications.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Henüz bir bildiriminiz yok.", color = Color.Gray)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(notifications) { notif ->
                        NotificationItem(
                            notif = notif,
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    db.notificationDao().markAsRead(notif.id)
                                }

                            }
                        )
                    }
                }
            }
        }
    }

    // Kategori Seçim Dialogu
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Bildirim Kategorileri") },
            text = {
                Column {
                    allCategories.forEach { category ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = tempSelected.contains(category),
                                    onValueChange = { checked ->
                                        if (checked) tempSelected.add(category) else tempSelected.remove(category)
                                    }
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = tempSelected.contains(category), onCheckedChange = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(category)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch(Dispatchers.IO) {
                        if (currentUserId > 0) {
                            db.notificationPreferenceDao().deleteAllForUser(currentUserId)
                            tempSelected.forEach { cat ->
                                db.notificationPreferenceDao().insert(
                                    com.arslan.shsna.data.entity.NotificationPreferenceEntity(currentUserId, cat)
                                )
                            }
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
}

@Composable
fun NotificationItem(
    notif: com.arslan.shsna.data.entity.NotificationEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (notif.isRead) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
        ),
        elevation = CardDefaults.cardElevation(if (notif.isRead) 0.dp else 2.dp),
        border = if (notif.isRead) null else Box(Modifier.background(MaterialTheme.colorScheme.primary.copy(0.3f))).let { null }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    // Takip bildirimleri için özel ikon
                    if (notif.type == "TAKİP") {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = notif.title,
                        fontWeight = if (notif.isRead) FontWeight.Medium else FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (!notif.isRead) {
                    Surface(
                        color = MaterialTheme.colorScheme.error,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            "YENİ",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = notif.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            val dateFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
            Text(
                text = dateFormat.format(Date(notif.createdAt)),
                fontSize = 11.sp,
                color = Color.LightGray,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}