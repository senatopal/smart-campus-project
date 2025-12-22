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
import com.arslan.shsna.data.entity.NotificationEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(onNavigateToUsers: () -> Unit = {}, onNavigateBack: () -> Unit = {}) {
    val context = LocalContext.current
    val db = AppDatabase.getDatabase(context)
    val scope = rememberCoroutineScope()

    val notificationDao = db.notificationDao()
    val userDao = db.userDao()


    val allReports by db.reportDao().getAllReports().collectAsState(initial = emptyList())
    var selectedTabIndex by remember { mutableStateOf(0) }
    val tabs = listOf("Onay Bekleyenler", "Onaylananlar")

    val pendingReports = allReports.filter { it.status == "AÇIK" }
    val approvedReports = allReports.filter { it.status == "İNCELENİYOR" || it.status == "ÇÖZÜLDÜ" || it.status == "UYGUNSUZ" }

    var showEmergencyDialog by remember { mutableStateOf(false) }
    var emergencyMessage by remember { mutableStateOf("") }

    var showDeleteConfirmationDialog by remember { mutableStateOf(false) }
    var reportToDelete by remember { mutableStateOf<ReportEntity?>(null) }

    Scaffold(

        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Yönetici Paneli", fontWeight = FontWeight.ExtraBold) }, // Ekstra kalın yaptık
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            // Sticky TabRow
            stickyHeader {
                TabRow(selectedTabIndex = selectedTabIndex) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = {
                                Text(
                                    text = if (index == 0) "$title (${pendingReports.size})" else title,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }
            }
            // --- 1. ÜST SABİT KISIM (Kartlar ve Buton) ---
            item {
                // İstatistik Kartları
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusSummaryCard("Bekleyen", pendingReports.size, Color.Red, Modifier.weight(1f))
                    StatusSummaryCard("İşlemde", allReports.count { it.status == "İNCELENİYOR" }, Color(0xFFFFA500), Modifier.weight(1f))
                    StatusSummaryCard("Çözüldü", allReports.count { it.status == "ÇÖZÜLDÜ" }, Color(0xFF4CAF50), Modifier.weight(1f))
                }

                // Acil Durum Butonu
                ElevatedButton(
                    onClick = { showEmergencyDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Red.copy(alpha = 0.9f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(top = 8.dp),
                    shape = MaterialTheme.shapes.medium,
                    elevation = ButtonDefaults.elevatedButtonElevation(4.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ACİL DURUM YAYINLA", fontWeight = FontWeight.Black, fontSize = 16.sp)
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Başlık
                val currentReportsSize = if (selectedTabIndex == 0) pendingReports.size else approvedReports.size
                Text("Yönetim Listesi ($currentReportsSize)", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
            }

            // --- 2. RAPOR LİSTESİ ---
            val reportsToShow = if (selectedTabIndex == 0) pendingReports else approvedReports

            if (reportsToShow.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillParentMaxSize()
                            .padding(bottom = 100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Şu an yönetilecek bir bildirim yok.", color = Color.Gray)
                    }
                }
            } else {
                items(reportsToShow) { report ->
                    AdminReportCard(
                        report = report,
                        onStatusChange = { newStatus ->
                            scope.launch(Dispatchers.IO) {
                                val updatedReport = report.copy(status = newStatus)
                                db.reportDao().updateReport(updatedReport)
                                val notifRepo = com.arslan.shsna.data.repository.NotificationsRepository(
                                    db.notificationDao(), db.userDao(), db.followingDao(), db.notificationPreferenceDao()
                                )
                                notifRepo.notifyFollowersOfReport(report.reportId, "Bildirim Güncellendi: ${report.title}", "Bildirimin durumu '$newStatus' olarak değiştirildi.")
                            }
                            NotificationHelper.showNotification(context, "Durum Güncellendi: ${report.title}", "Bildirimin durumu '$newStatus' olarak değiştirildi.")
                            Toast.makeText(context, "Durum güncellendi: $newStatus", Toast.LENGTH_SHORT).show()
                        },
                        onDeleteClick = {
                            scope.launch(Dispatchers.IO) { db.reportDao().deleteReport(report) }
                            Toast.makeText(context, "Bildirim silindi.", Toast.LENGTH_SHORT).show()
                        },
                        onUpdateDescription = { newDescription ->
                            scope.launch(Dispatchers.IO) { db.reportDao().updateReport(report.copy(description = newDescription)) }
                            Toast.makeText(context, "Açıklama güncellendi.", Toast.LENGTH_SHORT).show()
                        },
                        onMarkAsInappropriate = {
                            val newStatus = "UYGUNSUZ"
                            scope.launch(Dispatchers.IO) { db.reportDao().updateReport(report.copy(status = newStatus)) }
                            NotificationHelper.showNotification(context, "Bildirim İşaretlendi: ${report.title}", "Bu bildirim uygunsuz içerik nedeniyle '$newStatus' olarak işaretlendi.")
                            reportToDelete = report
                            showDeleteConfirmationDialog = true
                        },
                        onApprove = {
                            val newStatus = "İNCELENİYOR"
                            scope.launch(Dispatchers.IO) {
                                val updatedReport = report.copy(status = newStatus)
                                db.reportDao().updateReport(updatedReport)

                                // Bildirimi tüm kullanıcılara gönder
                                val allUsers = userDao.getAllUsersOnce()
                                val allUserIds = allUsers.map { it.userId }

                                if (allUserIds.isNotEmpty()) {
                                    val newNotificationTime = System.currentTimeMillis()
                                    allUserIds.forEach { userId ->
                                        val notification = NotificationEntity(
                                            userId = userId,
                                            title = "Yeni Bildirim Onaylandı: ${report.title}",
                                            message = "Bir bildirim onaylandı ve artık tüm kullanıcılara görünür: ${report.description}",
                                            type = "BILDIRIM",
                                            isRead = false,
                                            createdAt = newNotificationTime,
                                            reportId = report.reportId
                                        )
                                        notificationDao.insert(notification)
                                    }
                                }
                            }
                            NotificationHelper.showNotification(context, "Bildirim Onaylandı: ${report.title}", "Bu bildirim artık tüm kullanıcılara görünür.")
                            Toast.makeText(context, "Bildirim onaylandı ve tüm kullanıcılara yayınlandı.", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    // --- ACİL DURUM POP-UP PENCERESİ (GÜNCELLENMİŞ VERSİYON) ---
    if (showEmergencyDialog) {
        AlertDialog(
            onDismissRequest = { showEmergencyDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error, // M3 Hata Rengi
                        modifier = Modifier.size(36.dp) // İkonu büyüttük
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = "ACİL DURUM DUYURUSU", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            },
            text = {
                Column {
                    Text(
                        "Bu mesaj tüm kullanıcılara anlık bildirim olarak gönderilecek ve uygulama içi bildirim paneline kaydedilecektir.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, // Daha yumuşak renk
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = emergencyMessage,
                        onValueChange = { emergencyMessage = it },
                        label = { Text("Duyuru Mesajı") },
                        placeholder = { Text("Örn: Kampüs ana giriş kapısı kapatılmıştır...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Red,
                            cursorColor = Color.Red
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (emergencyMessage.isNotEmpty()) {
                            val messageToSend = emergencyMessage

                            NotificationHelper.showNotification(
                                context,
                                "🚨 ACİL DURUM",
                                messageToSend
                            )

                            scope.launch(Dispatchers.IO) {

                                val allUsers = userDao.getAllUsersOnce()
                                val allUserIds = allUsers.map { it.userId }

                                if (allUserIds.isEmpty()) {
                                    launch(Dispatchers.Main) {
                                        Toast.makeText(context, "Veritabanında kayıtlı kullanıcı bulunamadı.", Toast.LENGTH_LONG).show()
                                    }
                                    return@launch
                                }

                                val newNotificationTime = System.currentTimeMillis()

                                allUserIds.forEach { userId ->
                                    val notification = NotificationEntity(
                                        userId = userId,
                                        title = "🚨 ACİL DURUM DUYURUSU",
                                        message = messageToSend,
                                        type = "ACIL", // Hata düzeltildi: 'type' eklendi
                                        isRead = false,
                                        createdAt = newNotificationTime,
                                        reportId = null
                                    )
                                    notificationDao.insert(notification)
                                }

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
                    Text("GÖNDER", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmergencyDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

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
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error) // M3 hata rengi
                ) {
                    Text("Evet, Sil", color = MaterialTheme.colorScheme.onError)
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
fun StatusSummaryCard(label: String, count: Int, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = count.toString(), fontWeight = FontWeight.Black, fontSize = 18.sp, color = color)
            Text(text = label, fontSize = 10.sp, color = Color.DarkGray)
        }
    }
}
@Composable
fun AdminReportCard(
    report: ReportEntity,
    onStatusChange: (String) -> Unit,
    onDeleteClick: () -> Unit,
    onUpdateDescription: (String) -> Unit,
    onMarkAsInappropriate: () -> Unit,
    onApprove: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }
    var editableDescription by remember(report.reportId) { mutableStateOf(report.description) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = when (report.status) {
                "UYGUNSUZ" -> MaterialTheme.colorScheme.errorContainer // M3 Uygunsuz/Hata arka planı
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
                    // Renkleri M3'ün ikincil konteyner renklerine yaklaştırdık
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

                // Onayla Butonu (sadece AÇIK durum için)
                if (report.status == "AÇIK") {
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Onayla", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                // Durum Değiştirme Alanı
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Mevcut Durumu Gösteren Renkli Nokta
                    Surface(
                        modifier = Modifier.size(10.dp),
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = when (report.status) {
                            "AÇIK" -> Color.Red
                            "İNCELENİYOR" -> Color(0xFFFFA500)
                            "ÇÖZÜLDÜ" -> Color(0xFF4CAF50)
                            "UYGUNSUZ" -> Color(0xFF8B0000)
                            else -> Color.Gray
                        }
                    ) {}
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
                                        onMarkAsInappropriate()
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
