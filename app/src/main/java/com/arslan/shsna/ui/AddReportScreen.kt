package com.arslan.shsna.ui

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.arslan.shsna.SessionManager
import com.arslan.shsna.data.AppDatabase
import com.arslan.shsna.data.entity.ReportEntity
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReportScreen(
    onNavigateBack: () -> Unit // Geri dönme veya işlem bitince çağrılacak
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = AppDatabase.getDatabase(context)

    val currentUserId = SessionManager.getUserId(context)

    var latitude by remember { mutableStateOf(0.0) }
    var longitude by remember { mutableStateOf(0.0) }
    var locationMessage by remember { mutableStateOf("Konum seçilmedi") }

    // Konum Servisi İstemcisi
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    // İzin İsteme Aracı
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                // İzin verildi, konumu al
                try {
                    fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                        if (location != null) {
                            latitude = location.latitude
                            longitude = location.longitude
                            locationMessage = "Konum Alındı: ${String.format("%.4f", latitude)}, ${String.format("%.4f", longitude)}"
                        } else {
                            locationMessage = "Konum açık değil veya bulunamadı."
                        }
                    }
                } catch (e: SecurityException) {
                    locationMessage = "Konum hatası: ${e.message}"
                }
            } else {
                locationMessage = "Konum izni reddedildi."
            }
        }
    )

    // Form Değişkenleri
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    // Tür Seçimi için Değişkenler
    val reportTypes = listOf("SAĞLIK", "GÜVENLİK", "TEKNİK","DİĞER")
    var selectedType by remember { mutableStateOf(reportTypes[0]) }
    var isDropdownExpanded by remember { mutableStateOf(false) }

    var photoPath by remember { mutableStateOf<String?>(null) }

    // kamera izini isteme
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            // will be triggered then
        } else {
            Toast.makeText(context, "Kamera izni gerekli", Toast.LENGTH_SHORT).show()
        }
    }

    // Fotoğraf çekme önizleme 
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            val correctedBitmap = correctBitmapRotation(context, bitmap)

            // Fotoğraf çekildi dahili depolamaya kaydet
            try {
                val file = File(context.filesDir, "report_photo_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { fos ->
                    correctedBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                    fos.flush()
                }
                if (correctedBitmap !== bitmap) {
                    bitmap.recycle()
                }
                photoPath = file.absolutePath
                Toast.makeText(context, "Fotoğraf kaydedildi", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Fotoğraf kaydedilemedi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Yeni Bildirim Oluştur") },
                navigationIcon = {
                    IconButton(onClick = { onNavigateBack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {

            // 1. TÜR SEÇİMİ (DROPDOWN MENU)
            Text("Bildirim Türü", style = MaterialTheme.typography.labelLarge)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentSize(Alignment.TopStart)
            ) {
                OutlinedTextField(
                    value = selectedType,
                    onValueChange = {},
                    readOnly = true, // Elle yazılmasın, sadece seçilsin
                    trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isDropdownExpanded = true }, // Tıklayınca menü açılsın
                    enabled = false, // Klavye açılmasın diye
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                // Şeffaf bir kutu koyarak tıklamayı yakalıyoruz (OutlinedTextField disabled olduğu için)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { isDropdownExpanded = true }
                )

                DropdownMenu(
                    expanded = isDropdownExpanded,
                    onDismissRequest = { isDropdownExpanded = false }
                ) {
                    reportTypes.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type) },
                            onClick = {
                                selectedType = type
                                isDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. BAŞLIK
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Başlık (Örn: Koridorda su sızıntısı)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3. AÇIKLAMA
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Detaylı Açıklama") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp), // Daha büyük kutu
                singleLine = false
            )

            Spacer(modifier = Modifier.height(24.dp))
            Spacer(modifier = Modifier.height(16.dp))

            // 4. KONUM ALMA BUTONU
            Text("Konum Bilgisi", style = MaterialTheme.typography.labelLarge)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        // İzin kontrolü
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                            // İzin zaten varsa direkt al
                            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                                if (location != null) {
                                    latitude = location.latitude
                                    longitude = location.longitude
                                    locationMessage = "Konum: ${String.format("%.4f", latitude)}, ${String.format("%.4f", longitude)}"
                                } else {
                                    locationMessage = "GPS açık mı? Konum alınamadı."
                                }
                            }
                        } else {
                            // İzin yoksa iste
                            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Konumu Al")
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(text = locationMessage, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // PHOTO UI
            Text("Fotoğraf", style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            takePictureLauncher.launch(null)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                ) {
                    Text("Fotoğraf Çek")
                }

                Spacer(modifier = Modifier.width(16.dp))

                if (photoPath != null) {
                    val file = File(photoPath!!)
                    if (file.exists()) {
                        val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Rapor Fotoğrafı",
                            modifier = Modifier
                                .height(80.dp)
                                .padding(start = 8.dp)
                                .aspectRatio(1f),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 5. KAYDET BUTONU
            Button(
                onClick = {
                    if (title.isBlank() || description.isBlank()) {
                        Toast.makeText(context, "Lütfen başlık ve açıklama girin", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    scope.launch {
                        val uid = if (currentUserId > 0) currentUserId else 1
                        val newReport = ReportEntity(
                            userId = uid,
                            title = title,
                            description = description,
                            type = selectedType,
                            status = "AÇIK",
                            latitude = if (latitude == 0.0) 39.90 else latitude,
                            longitude = if (longitude == 0.0) 41.27 else longitude,
                            photoPath = photoPath 
                        )

                        db.reportDao().insertReport(newReport)

                        val notifRepo = com.arslan.shsna.data.repository.NotificationsRepository(
                            db.notificationDao(), db.userDao(), db.followingDao(), db.notificationPreferenceDao()
                        )
                        scope.launch(Dispatchers.IO) {
                            notifRepo.notifyAllUsersForCategory(
                                category = newReport.type,
                                title = "Yeni bildirim: ${newReport.title}",
                                message = newReport.description
                            )
                        }

                        Toast.makeText(context, "Bildirim başarıyla oluşturuldu", Toast.LENGTH_LONG).show()
                        onNavigateBack() // İşlem bitince ana sayfaya dön
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("BİLDİRİMİ GÖNDER")
            }
        }
    }
}

// fotoğrafın yönünü cihaz yönüne göre düzeltme
private fun correctBitmapRotation(context: android.content.Context, bitmap: Bitmap): Bitmap {
    val deviceOrientation = context.resources.configuration.orientation
    val isBitmapLandscape = bitmap.width > bitmap.height
    val isBitmapPortrait = bitmap.height > bitmap.width

    return when {
        deviceOrientation == Configuration.ORIENTATION_PORTRAIT && isBitmapLandscape -> {
            val matrix = Matrix().apply { postRotate(90f) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }
        deviceOrientation == Configuration.ORIENTATION_LANDSCAPE && isBitmapPortrait -> {
            val matrix = Matrix().apply { postRotate(-90f) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }
        else -> bitmap
    }
}