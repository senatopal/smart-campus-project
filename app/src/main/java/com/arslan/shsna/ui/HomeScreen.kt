package com.arslan.shsna.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.arslan.shsna.data.entity.ReportEntity
import com.arslan.shsna.SessionManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToAddReport: () -> Unit,
    onReportClick: (Int) -> Unit,
    onNavigateToMap: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onSignOut: () -> Unit,
    categoryScrollable: Boolean = true
) {
    val context = LocalContext.current
    val db = AppDatabase.getDatabase(context)

    // read admin flag from SessionManager
    val isAdminUser = remember { SessionManager.isAdmin(context) }
    val scope = rememberCoroutineScope() // Drawer'ı açıp kapatmak için
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed) // Drawer durumu

    // ekranlar arası geçişlerde Drawer'ın kapalı olmasını sağlamak için yardımcı fonksiyon
    val navigateWithDrawerClosed = { action: () -> Unit ->
        scope.launch {
            if (drawerState.isOpen) {
                drawerState.close()
            }
            action()
        }
    }

    // 1. Durumlar (State)
    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Tümü") }

    // durum filtresi
    var selectedStatus by remember { mutableStateOf("Tümü") }

    // sıralama 
    val SORT_AZ = "A-Z"
    val SORT_DATE_NEW_OLD = "Yeni-Eski"
    var selectedSort by remember { mutableStateOf(SORT_DATE_NEW_OLD) } // default: newest first

    val allReports by db.reportDao().getAllReports().collectAsState(initial = emptyList())

    val currentUserId = com.arslan.shsna.SessionManager.getUserId(context)
    val followedReports by if (currentUserId != -1) db.followingDao().getFollowedReports(currentUserId).collectAsState(initial = emptyList()) else remember { mutableStateOf(emptyList()) }

    // 3. Listeyi filtreleme
    val filteredReports = if (selectedType == "TAKİP") {
        followedReports.filter { report ->
            // KURAL: Eğer kullanıcı admin değilse, sadece onaylanmış (AÇIK olmayan) raporları görsün
            val isApproved = report.status != "AÇIK" && report.status != "UYGUNSUZ"
            val canSee = if (isAdminUser) true else isApproved

            val matchesSearch = report.title.contains(searchQuery, ignoreCase = true) ||
                    report.description.contains(searchQuery, ignoreCase = true)
            val matchesStatus = if (selectedStatus == "Tümü") true else report.status == selectedStatus

            canSee && matchesSearch && matchesStatus
        }
    } else {
        allReports.filter { report ->
            val isApproved = report.status != "AÇIK" && report.status != "UYGUNSUZ"
            val canSee = if (isAdminUser) true else isApproved

            val matchesSearch = report.title.contains(searchQuery, ignoreCase = true) ||
                    report.description.contains(searchQuery, ignoreCase = true)
            val matchesType = if (selectedType == "Tümü") true else report.type == selectedType
            val matchesStatus = if (selectedStatus == "Tümü") true else report.status == selectedStatus

            canSee && matchesSearch && matchesType && matchesStatus
        }
    }

    val sortedReports = when (selectedSort) {
        SORT_AZ -> filteredReports.sortedBy { it.title.lowercase(Locale.getDefault()) }
        SORT_DATE_NEW_OLD -> filteredReports.sortedByDescending { it.createdAt }
        else -> filteredReports
    }

    // ANA YAPI: ModalNavigationDrawer (Yan Menü)
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Menü",
                    modifier = Modifier.padding(16.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                HorizontalDivider()

                // Bildirimler Butonu
                NavigationDrawerItem(
                    label = { Text("Bildirimler") },
                    icon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                    selected = false,
                    onClick = {
                        navigateWithDrawerClosed {
                            onNavigateToNotifications()
                        }
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                // Profil Ayarları Butonu
                NavigationDrawerItem(
                    label = { Text("Profil Ayarları Düzenle") },
                    icon = { Icon(Icons.Default.Person, contentDescription = null) },
                    selected = false,
                    onClick = {
                            // ENSURE the drawer closes fully, then navigate
                        navigateWithDrawerClosed {
                            onNavigateToProfile()
                        }
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                // Çıkış Yap Butonu
                NavigationDrawerItem(
                    label = { Text("Çıkış Yap") },
                    icon = { Icon(Icons.Default.ExitToApp, contentDescription = null) },
                    selected = false,
                    onClick = {
                        // drawer'ı kapatıp sonra çıkış yap
                        navigateWithDrawerClosed {
                            onSignOut()
                        }
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    colors = NavigationDrawerItemDefaults.colors(
                        unselectedIconColor = Color.Red,
                        unselectedTextColor = Color.Red
                    )
                )
            }
        }
    ) {
        // MEVCUT SCAFFOLD YAPISI BURANIN İÇİNE GİRİYOR
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Kampüs Bildirimleri", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                    navigationIcon = {
                        // Menüyü açan buton
                        IconButton(onClick = {
                            scope.launch {
                                drawerState.open()
                            }
                        }) {
                            Icon(
                                Icons.Default.Menu,
                                contentDescription = "Menüyü Aç",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    },
                    actions = {
                        if (isAdminUser) {
                            IconButton(onClick = { navigateWithDrawerClosed { onNavigateToAdmin() } }) {
                                Icon(
                                    Icons.Default.Settings,
                                    contentDescription = "Admin Paneli",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            },
            floatingActionButton = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    FloatingActionButton(
                        onClick = { navigateWithDrawerClosed { onNavigateToMap() } },
                    ) {
                        Icon(Icons.Default.Place, contentDescription = "Haritaya Git")
                    }

                    FloatingActionButton(onClick = { navigateWithDrawerClosed { onNavigateToAddReport() } }) {
                        Icon(Icons.Default.Add, contentDescription = "Rapor Ekle")
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                // ARAMA ÇUBUĞU
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Bildirim ara...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // FİLTRE BUTONLARI
                val types = listOf("Tümü", "TAKİP", "SAĞLIK", "GÜVENLİK", "TEKNİK", "DİĞER")

                // durum listesi
                val statuses = listOf("Tümü", "AÇIK", "İNCELENİYOR", "ÇÖZÜLDÜ")

                if (categoryScrollable) {
                    val scrollState = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(scrollState)
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Kategori:", fontWeight = FontWeight.Bold)
                        types.forEach { type ->
                            FilterChip(
                                selected = (selectedType == type),
                                onClick = { selectedType = type },
                                label = { Text(type) }
                            )
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Kategori:", fontWeight = FontWeight.Bold)
                        types.forEach { type ->
                            FilterChip(
                                selected = (selectedType == type),
                                onClick = { selectedType = type },
                                label = { Text(type) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Durum filtresi
                if (categoryScrollable) {
                    val statusScrollState = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(statusScrollState)
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Durum:", fontWeight = FontWeight.Bold)
                        statuses.forEach { status ->
                            FilterChip(
                                selected = (selectedStatus == status),
                                onClick = { selectedStatus = status },
                                label = { Text(status) }
                            )
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Durum:", fontWeight = FontWeight.Bold)
                        statuses.forEach { status ->
                            FilterChip(
                                selected = (selectedStatus == status),
                                onClick = { selectedStatus = status },
                                label = { Text(status) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Sırala:", fontWeight = FontWeight.Bold)
                    FilterChip(
                        selected = (selectedSort == SORT_AZ),
                        onClick = { selectedSort = SORT_AZ },
                        label = { Text(SORT_AZ) }
                    )
                    FilterChip(
                        selected = (selectedSort == SORT_DATE_NEW_OLD),
                        onClick = { selectedSort = SORT_DATE_NEW_OLD },
                        label = { Text(SORT_DATE_NEW_OLD) }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // RAPOR LİSTESİ
                if (sortedReports.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Henüz bildirim yok.", color = Color.Gray)
                    }
                } else {
                    LazyColumn {
                        items(sortedReports) { report ->
                            ReportItemCard(report = report, onClick = { onReportClick(report.reportId) })
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun ReportItemCard(report: ReportEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = iconForType(report.type),
                    contentDescription = report.type,
                    tint = markerTintComposeColorForType(report.type),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = report.type, fontSize = 12.sp, color = Color.Gray)
                Spacer(modifier = Modifier.weight(1f))


                val statusColor = when(report.status) {
                    "AÇIK" -> Color.Red
                    "İNCELENİYOR" -> Color(0xFFFFA500) // Turuncu
                    "ÇÖZÜLDÜ" -> Color(0xFF4CAF50) // Yeşil
                    else -> Color.Black
                }

                Text(
                    text = report.status,
                    color = statusColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(text = report.title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                text = report.description,
                maxLines = 2,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            val dateFormat = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault())
            Text(
                text = dateFormat.format(Date(report.createdAt)),
                fontSize = 12.sp,
                color = Color.LightGray,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

fun iconForType(type: String) = when (type) {
    "SAĞLIK" -> Icons.Default.LocalHospital
    "GÜVENLİK" -> Icons.Default.Security
    "TEKNİK" -> Icons.Default.Build
    "HARİTA" -> Icons.Default.Place
    else -> Icons.Default.Info
}

// android rengini compose color'a çevirme
fun markerTintComposeColorForType(type: String): Color = Color(markerTintColorForType(type))