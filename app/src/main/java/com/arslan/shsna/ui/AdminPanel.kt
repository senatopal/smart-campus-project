package com.arslan.shsna.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arslan.shsna.data.AppDatabase
import com.arslan.shsna.data.entity.ReportEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import com.arslan.shsna.ui.NotificationHelper
import androidx.compose.ui.unit.sp
import androidx.compose.material3.LocalContentColor
import com.arslan.shsna.data.entity.NotificationEntity // Gerekli entity importu

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(onNavigateToUsers: () -> Unit = {}, onNavigateBack: () -> Unit = {}) {
    val context = LocalContext.current
    val db = AppDatabase.getDatabase(context)
    val scope = rememberCoroutineScope()

    // Veri erişimi için DAO'lar
    val notificationDao = db.notificationDao()
    val userDao = db.userDao()

    // Tüm raporların veritabanından çekilmesi
    val allReports by db.reportDao().getAllReports().collectAsState(initial = emptyList())

    // Acil durum dialog kontrolü
    var showEmergencyDialog by remember { mutableStateOf(false) }
    var emergencyMessage by remember { mutableStateOf("") }

    var showDeleteConfirmationDialog by remember { mutableStateOf(false) }
    var reportToDelete by remember { mutableStateOf<ReportEntity?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Yönetici Paneli", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { onNavigateBack() }) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Geri",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { onNavigateToUsers() }) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "Kullanıcılar",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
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
            // --- 1. ACİL DURUM BUTONU ---

            Button(
                onClick = { showEmergencyDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(top = 16.dp),
                shape = MaterialTheme.shapes.medium,
                elevation = ButtonDefaults.buttonElevation(8.dp)
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ACİL DURUM YAYINLA", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text("Yönetim Listesi (${allReports.size})", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            // --- 2. BİLDİRİM LİSTESİ ---
            if (allReports.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Şu an yönetilecek bir bildirim yok.", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(allReports) { report ->
                        AdminReportCard(
                            report = report,
                            onStatusChange = { newStatus ->
                                // Durum güncelleme mantığı
                                scope.launch(Dispatchers.IO) {
                                    val updatedReport = report.copy(status = newStatus)
                                    db.reportDao().updateReport(updatedReport)
                                    val notifRepo = com.arslan.shsna.data.repository.NotificationsRepository(
                                        db.notificationDao(), db.userDao(), db.followingDao(), db.notificationPreferenceDao()
                                    )
                                    notifRepo.notifyFollowersOfReport(report.reportId, "Bildirim Güncellendi: ${report.title}", "Bildirimin durumu '$newStatus' olarak değiştirildi.")
                                }
                                NotificationHelper.showNotification(
                                    context,
                                    "Durum Güncellendi: ${report.title}",
                                    "Bildirimin durumu '$newStatus' olarak değiştirildi."
                                )
                                Toast.makeText(context, "Durum güncellendi: $newStatus", Toast.LENGTH_SHORT).show()
                            },
                            onDeleteClick = {
                                // Silme mantığı
                                scope.launch(Dispatchers.IO) {
                                    db.reportDao().deleteReport(report)
                                }
                                Toast.makeText(context, "Bildirim silindi.", Toast.LENGTH_SHORT).show()
                            },
                            onUpdateDescription = { newDescription ->
                                // Açıklama güncelleme mantığı
                                scope.launch(Dispatchers.IO) {
                                    val updatedReport = report.copy(description = newDescription)
                                    db.reportDao().updateReport(updatedReport)
                                }
                                Toast.makeText(context, "Açıklama güncellendi.", Toast.LENGTH_SHORT).show()
                            },
                            // UYGUNSUZ İŞARETLEME VE SİLME DİYALOGUNU BAŞLATMA MANTIĞI
                            onMarkAsInappropriate = {
                                // 1. Durumu "UYGUNSUZ" olarak güncelle
                                val newStatus = "UYGUNSUZ"
                                scope.launch(Dispatchers.IO) {
                                    val updatedReport = report.copy(status = newStatus)
                                    db.reportDao().updateReport(updatedReport)
                                }
                                NotificationHelper.showNotification(
                                    context,
                                    "Bildirim İşaretlendi: ${report.title}",
                                    "Bu bildirim uygunsuz içerik nedeniyle '$newStatus' olarak işaretlendi."
                                )
                                Toast.makeText(context, "Bildirim '$newStatus' olarak işaretlendi. Silme onayı bekleniyor.", Toast.LENGTH_SHORT).show()

                                // 2. Silme onayı dialogunu tetikle
                                reportToDelete = report
                                showDeleteConfirmationDialog = true
                            }
                        )
                    }
                }
            }
        }
    }

    // --- ACİL DURUM POP-UP PENCERESİ ---
    if (showEmergencyDialog) {
        AlertDialog(
            onDismissRequest = { showEmergencyDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "ACİL DUYURU")
                }
            },
            text = {
                Column {
                    Text("Bu mesaj tüm kullanıcılara anlık bildirim olarak gönderilecek ve uygulama içi bildirim paneline kaydedilecektir.")
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = emergencyMessage,
                        onValueChange = { emergencyMessage = it },
                        label = { Text("Duyuru Mesajı") },
                        placeholder = { Text("Örn: Kampüs ana giriş kapısı kapatılmıştır...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (emergencyMessage.isNotEmpty()) {
                            val messageToSend = emergencyMessage

                            // 1. ANLIK PUSH BİLDİRİMİNİ GÖNDER (NotificationHelper)
                            NotificationHelper.showNotification(
                                context,
                                "🚨 ACİL DURUM",
                                messageToSend
                            )

                            // 2. VERİTABANINA TÜM KULLANICILAR İÇİN KAYIT EKLEME
                            scope.launch(Dispatchers.IO) {

                                val allUsers = userDao.getAllUsersOnce()
                                val allUserIds = allUsers.map { it.userId }

                                if (allUserIds.isEmpty()) {
                                    // Hiç kullanıcı yoksa Toast mesajını UI thread'de göster
                                    launch(Dispatchers.Main) {
                                        Toast.makeText(context, "Veritabanında kayıtlı kullanıcı bulunamadı.", Toast.LENGTH_LONG).show()
                                    }
                                    return@launch
                                }

                                val newNotificationTime = System.currentTimeMillis()

                                allUserIds.forEach { userId ->
                                    val notification = NotificationEntity(
                                        userId = userId, // Kullanıcının ID'si atanıyor
                                        title = "🚨 ACİL DURUM DUYURUSU",
                                        message = messageToSend,
                                        type = "ACIL",
                                        isRead = false,
                                        createdAt = newNotificationTime,
                                        reportId = null
                                    )
                                    notificationDao.insert(notification)
                                }

                                // Başarı Toast mesajını UI thread'de göster
                                launch(Dispatchers.Main) {
                                    Toast.makeText(context, "🚨 ACİL DUYURU GÖNDERİLDİ ve ${allUserIds.size} kullanıcıya kaydedildi.", Toast.LENGTH_LONG).show()
                                }
                            }

                            showEmergencyDialog = false
                            emergencyMessage = ""
                        } else {
                            Toast.makeText(context, "Lütfen bir mesaj yazın.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("GÖNDER")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmergencyDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    // --- SİLME ONAY PENCERESİ ---
    if (showDeleteConfirmationDialog && reportToDelete != null) {
        val report = reportToDelete!!
        AlertDialog(
            onDismissRequest = {
                showDeleteConfirmationDialog = false
                reportToDelete = null
            },
            title = { Text("Bildirimi Silme Onayı") },
            text = { Text("${report.title} başlıklı, uygunsuz olarak işaretlenen bildirimi kalıcı olarak silmek istediğinizden emin misiniz?") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            db.reportDao().deleteReport(report)
                        }
                        Toast.makeText(context, "Bildirim silindi: ${report.title}", Toast.LENGTH_SHORT).show()
                        showDeleteConfirmationDialog = false
                        reportToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Evet, Sil", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteConfirmationDialog = false
                    reportToDelete = null
                    Toast.makeText(context, "Silme işlemi iptal edildi. Bildirim durumu 'UYGUNSUZ' olarak kaldı.", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Hayır, İptal Et")
                }
            }
        )
    }
}

// --- KART TASARIMI ---
@Composable
fun AdminReportCard(
    report: ReportEntity,
    onStatusChange: (String) -> Unit,
    onDeleteClick: () -> Unit,
    onUpdateDescription: (String) -> Unit,
    onMarkAsInappropriate: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) } // Dropdown menü kontrolü
    var isEditing by remember { mutableStateOf(false) } // Düzenleme modu kontrolü
    var editableDescription by remember(report.reportId) { mutableStateOf(report.description) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = when (report.status) {
                "UYGUNSUZ" -> Color(0xFFFBE4E7) // Uygunsuz için açık kırmızı arka plan
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // ÜST SATIR: TÜR ve EK İŞLEMLER
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tür Etiketi
                Surface(
                    color = when (report.type) {
                        "SAĞLIK" -> Color(0xFFFFEBEE)
                        "GÜVENLİK" -> Color(0xFFE3F2FD)
                        "TEKNİK" -> Color(0xFFFFECB3)
                        else -> Color.White
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = report.type,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Silme İkonu
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Sil",
                        tint = Color.Gray
                    )
                }
            }

            Text(text = report.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)

            Spacer(modifier = Modifier.height(4.dp))

            // Açıklama Metni (Düzenlenebilir Alan)
            if (isEditing) {
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = editableDescription,
                        onValueChange = { editableDescription = it },
                        label = { Text("Açıklama") },
                        modifier = Modifier.weight(1f),
                        maxLines = 5,
                        minLines = 3
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    // KAYDET butonu
                    IconButton(
                        onClick = {
                            onUpdateDescription(editableDescription)
                            isEditing = false
                        },
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Kaydet", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = report.description,
                        fontSize = 14.sp,
                        maxLines = 3,
                        lineHeight = 20.sp,
                        modifier = Modifier.weight(1f)
                    )
                    // DÜZENLE butonu
                    IconButton(onClick = { isEditing = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Düzenle", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = Color.Gray.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(8.dp))

            // ALT SATIR: DURUM YÖNETİMİ
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Tarih
                val dateFormat = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                Text(
                    text = dateFormat.format(Date(report.createdAt)),
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                // Durum Değiştirme Alanı
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Mevcut Durumu Gösteren Renkli Nokta
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                color = when (report.status) {
                                    "AÇIK" -> Color.Red
                                    "İNCELENİYOR" -> Color(0xFFFFA500) // Turuncu
                                    "ÇÖZÜLDÜ" -> Color(0xFF4CAF50) // Yeşil
                                    "UYGUNSUZ" -> Color(0xFF8B0000) // Koyu Kırmızı
                                    else -> Color.Gray
                                },
                                shape = androidx.compose.foundation.shape.CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))

                    // Açılır Menü Butonu
                    Box {
                        TextButton(onClick = { expanded = true }) {
                            Text(text = report.status, fontWeight = FontWeight.Bold)
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        }

                        // Durum Seçenekleri
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("🔴  AÇIK") },
                                onClick = {
                                    onStatusChange("AÇIK")
                                    expanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("🟠  İNCELENİYOR") },
                                onClick = {
                                    onStatusChange("İNCELENİYOR")
                                    expanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("🟢  ÇÖZÜLDÜ") },
                                onClick = {
                                    onStatusChange("ÇÖZÜLDÜ")
                                    expanded = false
                                }
                            )
                            Divider()
                            // CompositionLocalProvider kullanarak metin ve ikon rengini doğrudan kırmızı yapıyoruz
                            CompositionLocalProvider(LocalContentColor provides Color.Red) {
                                DropdownMenuItem(
                                    text = { Text("❌  UYGUNSUZ OLARAK İŞARETLE", fontWeight = FontWeight.SemiBold) },
                                    onClick = {
                                        onMarkAsInappropriate() // Bu çağrı, üstteki AlertDialog'u tetikleyecek.
                                        expanded = false
                                    },
                                    leadingIcon = { Icon(Icons.Default.ReportProblem, contentDescription = null) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}