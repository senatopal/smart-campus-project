package com.arslan.shsna.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.arslan.shsna.data.AppDatabase
import com.arslan.shsna.data.entity.ReportEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailScreen(
    reportId: Int, // Dışarıdan gelen ID
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val db = AppDatabase.getDatabase(context)
    val userId = com.arslan.shsna.SessionManager.getUserId(context)
    val followingDao = db.followingDao()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // osm  için konfigürasyon
    LaunchedEffect(Unit) {
        Configuration.getInstance().load(context, context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE))
        Configuration.getInstance().userAgentValue = context.packageName
    }

    // Rapor verisini tutacak değişken
    var report by remember { mutableStateOf<ReportEntity?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isFollowing by remember { mutableStateOf(false) }
    var showImageDialog by remember { mutableStateOf(false) } 
    var dialogImagePath by remember { mutableStateOf<String?>(null) }

    // Ekran açılınca veriyi çek
    LaunchedEffect(reportId) {
        report = db.reportDao().getReportById(reportId)
        if (userId != -1) {
            isFollowing = followingDao.countFollowing(userId, reportId) > 0
        }
        isLoading = false
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Bildirim Detayı") },
                navigationIcon = {
                    IconButton(onClick = { onNavigateBack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    TextButton(onClick = {
                        if (userId == -1) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Lütfen önce giriş yapın")
                            }
                        } else {
                            val currentlyFollowing = isFollowing
                            coroutineScope.launch {
                                if (currentlyFollowing) {
                                    followingDao.deleteFollowingByUserAndReport(userId, reportId)
                                    isFollowing = false
                                } else {
                                    followingDao.insertFollowing(com.arslan.shsna.data.entity.FollowingEntity(userId = userId, reportId = reportId))
                                    isFollowing = true
                                }
                            }
                        }
                    }) {
                        Text(if (isFollowing) "Takipten çıkar" else "Takip et")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (report == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Hata: Bildirim bulunamadı.")
            }
        } else {
            // Veri Geldiyse Göster
            val item = report!! // Kesin var eminiz

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // varsa foto göster
                item.photoPath?.let { path ->
                    val file = File(path)
                    if (file.exists()) {
                        val bitmap = remember(path) { BitmapFactory.decodeFile(file.absolutePath) }

                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Rapor fotoğrafı",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .padding(bottom = 12.dp)
                                .clickable {
                                    dialogImagePath = path
                                    showImageDialog = true
                                }, // view açmak için tıkla
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                // DURUM ETİKETİ (AÇIK/ÇÖZÜLDÜ)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = when (item.type) {
                            "SAĞLIK" -> Color(0xFFFFEBEE)
                            "GÜVENLİK" -> Color(0xFFE3F2FD)
                            "TEKNİK" -> Color(0xFFFFECB3)
                            else -> Color(0xFFE8F5E9)
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = item.type,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.Black
                        )
                    }

                    Surface(
                        color = if (item.status == "AÇIK") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = item.status,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = if (item.status == "AÇIK") MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // BAŞLIK
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                // TARİH
                val dateFormat = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale.forLanguageTag("tr"))
                DetailRow(icon = Icons.Default.DateRange, text = dateFormat.format(Date(item.createdAt)))

                Spacer(modifier = Modifier.height(24.dp))

                // AÇIKLAMA KUTUSU
                Text("Açıklama", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = item.description,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // KONUM BİLGİSİ
                Text("Konum", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (item.latitude != 0.0) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .height(220.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        // OSM MapView componenti
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                MapView(ctx).apply {
                                    setTileSource(TileSourceFactory.MAPNIK)
                                    setMultiTouchControls(true)
                                    controller.setZoom(15.0)
                                    controller.setCenter(GeoPoint(item.latitude, item.longitude))
                                    val marker = Marker(this)
                                    marker.position = GeoPoint(item.latitude, item.longitude)
                                    marker.title = item.title
                                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    val tintColor = markerTintColorForType(item.type)
                                    val resId = markerResForType(item.type)
                                    marker.icon = createCircularMarkerBitmapDrawable(ctx, resId, tintColor, sizeDp = 64)
                                        ?: ctx.getDrawable(resId)
                                    overlays.add(marker)
                                }
                            },
                            update = { map ->
                                val tintColor = markerTintColorForType(item.type)
                                map.controller.setCenter(GeoPoint(item.latitude, item.longitude))
                                map.overlays.clear()
                                val marker = Marker(map)
                                marker.position = GeoPoint(item.latitude, item.longitude)
                                marker.title = item.title
                                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                val resId = markerResForType(item.type)
                                marker.icon = createCircularMarkerBitmapDrawable(context, resId, tintColor, sizeDp = 64)
                                    ?: context.getDrawable(resId)
                                map.overlays.add(marker)
                                map.invalidate()
                            }
                        )
                    }
                } else {
                    Text("Konum bilgisi eklenmemiş.", color = Color.Gray, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }

        // tam ekran fotoğraf dialogu
        if (showImageDialog && dialogImagePath != null) {
            val file = File(dialogImagePath!!)
            if (file.exists()) {
                val dlgBitmap = remember(dialogImagePath) { BitmapFactory.decodeFile(file.absolutePath) }
                Dialog(onDismissRequest = { showImageDialog = false }) {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize(),
                        color = Color.Black
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                bitmap = dlgBitmap.asImageBitmap(),
                                contentDescription = "Fotoğraf (tam ekran)",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                contentScale = ContentScale.Fit
                            )
                            IconButton(
                                onClick = { showImageDialog = false },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Kapat",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Küçük yardımcı bileşen (İkon + Yazı)
@Composable
fun DetailRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, color = Color.Gray)
    }
}