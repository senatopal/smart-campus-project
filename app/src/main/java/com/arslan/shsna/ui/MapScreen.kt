package com.arslan.shsna.ui

import android.Manifest
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.Color as AndroidColor
import android.preference.PreferenceManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.arslan.shsna.data.AppDatabase
import com.arslan.shsna.data.entity.ReportEntity
import com.google.android.gms.location.LocationServices
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.text.SimpleDateFormat
import java.util.*
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.content.ContextCompat
import com.arslan.shsna.SessionManager

@Composable
fun MapScreen(
    onNavigateToDetail: (Int) -> Unit,
    onBack: () -> Unit = {}
) {
    // db tanımının hemen altına ekle
    val context = LocalContext.current
    val db = AppDatabase.getDatabase(context)
    val isAdminUser = remember { com.arslan.shsna.SessionManager.isAdmin(context) }

    var hasLocationPermission by remember { mutableStateOf(false) }
    var userLocation by remember { mutableStateOf<GeoPoint?>(null) }
    var showPermissionDenied by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (!hasLocationPermission) {
            showPermissionDenied = true
        }
    }

    LaunchedEffect(Unit) {
        Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context))
        Configuration.getInstance().userAgentValue = context.packageName

        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            try {
                val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    location?.let {
                        userLocation = GeoPoint(it.latitude, it.longitude)
                    }
                }
            } catch (e: SecurityException) {
                e.printStackTrace()
            }
        }
    }

    val reports by db.reportDao().getAllReports().collectAsState(initial = emptyList())
    val visibleReports = reports.filter { report ->
        // KURAL: Admin her şeyi görür, normal kullanıcı sadece "Onaylanmış"ları görür
        val isApproved = report.status != "AÇIK" && report.status != "UYGUNSUZ"
        if (isAdminUser) true else isApproved
    }

    var selectedReport by remember { mutableStateOf<ReportEntity?>(null) }
    var mapView by remember { mutableStateOf<MapView?>(null) }
    val fabBottomPadding = 72.dp 

    Box(modifier = Modifier.fillMaxSize()) {

         AndroidView(
             modifier = Modifier.fillMaxSize(),
             factory = { ctx ->
                 MapView(ctx).apply {
                     setTileSource(TileSourceFactory.MAPNIK)
                     setMultiTouchControls(true)
                     controller.setZoom(15.0)

                     controller.setCenter(userLocation ?: GeoPoint(39.9030394, 41.2658521))
                     mapView = this
                 }
             },
             update = { map ->
                 map.overlays.clear()

                userLocation?.let { location ->
                    val userMarker = Marker(map)
                    userMarker.position = location
                    userMarker.title = "📍 Konumum"
                    userMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)

                    // Replace small default icon with a larger custom bitmap marker for better visibility.
                    val density = context.resources.displayMetrics.density
                    val sizePx = (48 * density).toInt()
                    val paddingPx = (6 * density).toInt()

                    val myDrawable = context.getDrawable(android.R.drawable.ic_menu_mylocation)?.let { DrawableCompat.wrap(it).mutate() }
                    if (myDrawable != null) {
                        // Draw a circular white background with a subtle border and then the icon centered on top.
                        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                        paint.color = AndroidColor.WHITE
                        canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, paint)

                        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                        borderPaint.style = Paint.Style.STROKE
                        borderPaint.color = AndroidColor.parseColor("#22000000")
                        borderPaint.strokeWidth = (2 * density)
                        canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - borderPaint.strokeWidth / 2f, borderPaint)

                        myDrawable.setBounds(paddingPx, paddingPx, sizePx - paddingPx, sizePx - paddingPx)
                        DrawableCompat.setTint(myDrawable, AndroidColor.parseColor("#2196F3"))
                        myDrawable.draw(canvas)

                        userMarker.icon = BitmapDrawable(context.resources, bitmap)
                    } else {
                        userMarker.icon = context.getDrawable(android.R.drawable.ic_menu_mylocation)
                    }
                    map.overlays.add(userMarker)
                }

                // Kaza raporları - TÜR'E GÖRE FARKLI İKONLAR
                reports.filter { it.latitude != 0.0 }.forEach { report ->
                    val marker = Marker(map)
                    marker.position = GeoPoint(report.latitude, report.longitude)
                    marker.title = report.title
                    marker.subDescription = report.type

                    // yardımcı fonksiyonlarla tür bazlı ikon ve renk belirle
                    val resId = markerResForType(report.type)
                    val tintColor = markerTintColorForType(report.type)
                    marker.icon = createCircularMarkerBitmapDrawable(context, resId, tintColor, sizeDp = 64)
                        ?: context.getDrawable(resId)
                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)

                    marker.setOnMarkerClickListener { _, _ ->
                        selectedReport = report
                        true
                    }
                    map.overlays.add(marker)
                }
                 visibleReports.filter { it.latitude != 0.0 }.forEach { report ->
                     val marker = Marker(map)
                     marker.position = GeoPoint(report.latitude, report.longitude)
                     marker.title = report.title

                     // Admin'e raporun durumunu da gösterelim (Opsiyonel)
                     marker.subDescription = if (isAdminUser) "[${report.status}] ${report.type}" else report.type

                     val resId = markerResForType(report.type)
                     val tintColor = markerTintColorForType(report.type)

                     // Eğer rapor AÇIK durumdaysa admin haritasında biraz daha soluk veya farklı görünebilir
                     val alphaTint = if (report.status == "AÇIK") 0.6f else 1.0f

                     marker.icon = createCircularMarkerBitmapDrawable(context, resId, tintColor, sizeDp = 64)
                     marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)

                     marker.setOnMarkerClickListener { _, _ ->
                         selectedReport = report
                         true
                     }
                     map.overlays.add(marker)
                 }

                map.invalidate()
            }
         )

        if (hasLocationPermission && userLocation != null) {
            val zoomColumnBottomPadding = fabBottomPadding + 64.dp 
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = zoomColumnBottomPadding)
            ) {
                FloatingActionButton(
                    onClick = {
                        mapView?.controller?.setZoom((mapView?.zoomLevelDouble ?: 15.0) + 1.0)
                    },
                    modifier = Modifier.size(56.dp),
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = Color.White)
                }

                FloatingActionButton(
                    onClick = {
                        mapView?.controller?.setZoom((mapView?.zoomLevelDouble ?: 15.0) - 1.0)
                    },
                    modifier = Modifier.size(56.dp),
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = Color.White)
                }
                FloatingActionButton(
                    onClick = { onBack() },
                    modifier = Modifier.size(56.dp),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = MaterialTheme.colorScheme.onSurface)
                }
            }

            FloatingActionButton(
                onClick = {
                    userLocation?.let { location ->
                        mapView?.controller?.animateTo(location)
                        mapView?.controller?.setZoom(17.0)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = fabBottomPadding)
                    .size(56.dp),
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Konumuma Git",
                    tint = Color.White
                )
            }
        }

        if (showPermissionDenied) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFF9800)),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⚠️ Konum izni verilmedi. Haritada konumunuz gösterilemiyor.",
                        color = Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showPermissionDenied = false }
                    ) {
                        Text("Kapat", color = Color.White)
                    }
                }
            }
        }

        if (selectedReport != null) {
            val item = selectedReport!!

            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = when(item.status) {
                                "AÇIK" -> Color.Red.copy(alpha = 0.1f)
                                "İNCELENİYOR" -> Color(0xFFFFA500).copy(alpha = 0.1f)
                                "ÇÖZÜLDÜ" -> Color(0xFF4CAF50).copy(alpha = 0.1f)
                                else -> MaterialTheme.colorScheme.primaryContainer
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isAdminUser) "${item.status} | ${item.type}" else item.type,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 12.sp,
                                color = if (item.status == "AÇIK") Color.Red else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        TextButton(onClick = { selectedReport = null }) {
                            Text("Kapat")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr"))
                    Text(
                        text = "Tarih: ${dateFormat.format(Date(item.createdAt))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            onNavigateToDetail(item.reportId)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Detayı Gör")
                    }
                }
            }
        }
    }
}

fun markerResForType(type: String): Int {
    return when (type) {
        "SAĞLIK" -> android.R.drawable.ic_dialog_alert          
        "GÜVENLİK" -> android.R.drawable.ic_lock_idle_lock     
        "TEKNİK" -> android.R.drawable.ic_menu_manage          
        "HARİTA" -> android.R.drawable.ic_menu_mylocation      
        else -> android.R.drawable.ic_dialog_info               
    }
}

fun markerTintColorForType(type: String): Int {
    return when (type) {
        "SAĞLIK" -> AndroidColor.parseColor("#F44336")
        "GÜVENLİK" -> AndroidColor.parseColor("#2196F3")
        "TEKNİK" -> AndroidColor.parseColor("#FF9800")
        else -> AndroidColor.parseColor("#4CAF50")
    }
}

fun createCircularMarkerBitmapDrawable(context: android.content.Context, drawableResId: Int, tintColor: Int, sizeDp: Int = 64): BitmapDrawable? {
    val baseDrawable = context.getDrawable(drawableResId)?.let { DrawableCompat.wrap(it).mutate() } ?: return null
    val density = context.resources.displayMetrics.density
    val sizePx = (sizeDp * density).toInt()
    val paddingPx = (10 * density).toInt()

    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    bgPaint.color = AndroidColor.WHITE
    canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, bgPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    borderPaint.style = Paint.Style.STROKE
    borderPaint.color = AndroidColor.parseColor("#22000000")
    borderPaint.strokeWidth = (2 * density)
    canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - borderPaint.strokeWidth / 2f, borderPaint)

    DrawableCompat.setTint(baseDrawable, tintColor)
    baseDrawable.setBounds(paddingPx, paddingPx, sizePx - paddingPx, sizePx - paddingPx)
    baseDrawable.draw(canvas)

    return BitmapDrawable(context.resources, bitmap)
}