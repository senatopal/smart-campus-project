package com.arslan.shsna.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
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
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToAddReport: () -> Unit, // "+" butonuna basınca gideceği yer
    onReportClick: (Int) -> Unit, // Bir rapora tıklayınca gideceği yer, detaylar
    onNavigateToMap: () -> Unit,
    categoryScrollable: Boolean = true // kategorilerin kaydırılıp kaydırılamayacağını kontrol et
) {
    val context = LocalContext.current
    val db = AppDatabase.getDatabase(context)

    // 1. Durumlar (State)
    var searchQuery by remember { mutableStateOf("") } // Arama kutusuna yazılan
    var selectedType by remember { mutableStateOf("Tümü") } // Seçilen filtre

    // 2. veritabanından canlı veri çekme
    val allReports by db.reportDao().getAllReports().collectAsState(initial = emptyList())

    // 3. listeyi filtreleme
    val filteredReports = allReports.filter { report ->
        // Hem arama kelimesi uyuyor mu? Hem de türü uyuyor mu?
        val matchesSearch = report.title.contains(searchQuery, ignoreCase = true) ||
                report.description.contains(searchQuery, ignoreCase = true)
        val matchesType = if (selectedType == "Tümü") true else report.type == selectedType

        matchesSearch && matchesType
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { onNavigateToAddReport() }) {
                Icon(Icons.Default.Add, contentDescription = "Rapor Ekle")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // BAŞLIK
            Text("Kampüs Bildirimleri", fontSize = 24.sp, fontWeight = FontWeight.Bold)

            Spacer(modifier = Modifier.height(16.dp))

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
            val types = listOf("Tümü", "SAĞLIK", "GÜVENLİK", "TEKNİK", "HARİTA", "DİĞER")
            if (categoryScrollable) {
                val scrollState = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    types.forEach { type ->
                        FilterChip(
                            selected = (selectedType == type),
                            onClick = {
                                if (type == "HARİTA") {
                                    onNavigateToMap()  // ← Haritaya git
                                } else {
                                    selectedType = type  // ← Normal filtreleme
                                }
                            },
                            label = { Text(type) }
                        )
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    types.forEach { type ->
                        FilterChip(
                            selected = (selectedType == type),
                            onClick = {
                                if (type == "HARİTA") {
                                    onNavigateToMap()  // ← Haritaya git
                                } else {
                                    selectedType = type  // ← Normal filtreleme
                                }
                            },
                            label = { Text(type) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // RAPOR LİSTESİ
            if (filteredReports.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Henüz bildirim yok.", color = Color.Gray)
                }
            } else {
                LazyColumn {
                    items(filteredReports) { report ->
                        ReportItemCard(report = report, onClick = { onReportClick(report.reportId) })
                    }
                }
            }
        }
    }
}

// LİSTE ELEMANI TASARIMI (Kart Görünümü)
@Composable
fun ReportItemCard(report: ReportEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Türüne göre renkli bir kutucuk (İkon yerine basit bir gösterge)
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            when (report.type) {
                                "SAĞLIK" -> Color.Red
                                "GÜVENLİK" -> Color.Blue
                                "TEKNİK" -> Color.Gray
                                else -> Color.Green
                            }
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = report.type, fontSize = 12.sp, color = Color.Gray)
                Spacer(modifier = Modifier.weight(1f))
                // Durum Göstergesi
                Text(
                    text = report.status,
                    color = if (report.status == "AÇIK") Color.Red else Color.Green,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(text = report.title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(text = report.description, maxLines = 2, fontSize = 14.sp)

            Spacer(modifier = Modifier.height(8.dp))

            // Tarihi Formatlama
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