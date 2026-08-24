package id.amr.poncaabsensi.ui.courier

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import id.amr.poncaabsensi.data.dto.RouteStopDto
import id.amr.poncaabsensi.ui.theme.*
import id.amr.poncaabsensi.utils.MapIntentHelper
import id.amr.poncaabsensi.utils.SpatialMath

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourierRouteScreen(
    onNavigateBack: () -> Unit,
    viewModel: CourierViewModel = viewModel()
) {
    val context = LocalContext.current
    val assignment by viewModel.assignment.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()
    val currentLocation by viewModel.currentLocation.collectAsState()

    var selectedStopForCheckin by remember { mutableStateOf<RouteStopDto?>(null) }
    var checkinNotes by remember { mutableStateOf("") }
    var showStartConfirmDialog by remember { mutableStateOf(false) }
    var showCompleteConfirmDialog by remember { mutableStateOf(false) }

    // Check & Request Location & Notification Permissions
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: hasLocationPermission
        if (hasLocationPermission) {
            viewModel.refreshLocation()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            val perms = mutableListOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            permissionLauncher.launch(perms.toTypedArray())
        }
        viewModel.loadTodayAssignment()
        viewModel.refreshLocation()
    }

    // Refresh location periodically
    LaunchedEffect(Unit) {
        while (true) {
            viewModel.refreshLocation()
            kotlinx.coroutines.delay(10000L) // 10s
        }
    }

    // Toasts
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(successMessage) {
        successMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Rute & Tracking Kurir",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = md_theme_light_onSurface
                        )
                        Text(
                            text = if (assignment != null) "${assignment?.route?.routeName ?: "Rute Standar"}" else "Memuat data...",
                            style = MaterialTheme.typography.bodySmall,
                            color = md_theme_light_onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    // Sync button with badge
                    IconButton(onClick = { viewModel.syncBufferNow() }) {
                        BadgedBox(
                            badge = {
                                if (pendingSyncCount > 0) {
                                    Badge(
                                        containerColor = md_theme_light_primary,
                                        contentColor = Color.White
                                    ) {
                                        Text("$pendingSyncCount")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = "Sync Data",
                                tint = if (pendingSyncCount > 0) md_theme_light_primary else md_theme_light_onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = surface_container_lowest
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(md_theme_light_background)
        ) {
            if (assignment == null && !isLoading) {
                // Empty State
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("🛵", fontSize = 64.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Tidak Ada Rute Hari Ini",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = md_theme_light_onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Belum ada penugasan rute pengantaran toko untuk Anda hari ini. Hubungi admin untuk penugasan rute.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = md_theme_light_onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { viewModel.loadTodayAssignment(forceRefresh = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = md_theme_light_primary)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Muat Ulang Rute")
                    }
                }
            } else {
                val currentAssignment = assignment
                val stops = currentAssignment?.route?.stops?.sortedBy { it.sequenceOrder } ?: emptyList()
                val visitedCount = stops.count { viewModel.isStopCompleted(it.id) }
                val totalStops = stops.size
                val status = currentAssignment?.status ?: "assigned"

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Pending sync notification banner
                    if (pendingSyncCount > 0) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = md_theme_light_secondaryContainer,
                                border = BorderStroke(1.dp, md_theme_light_secondary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("📡", fontSize = 18.sp)
                                        Text(
                                            text = "$pendingSyncCount data tersimpan di HP (offline buffer). Akan otomatis disinkronkan saat online.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = md_theme_light_onSecondaryContainer
                                        )
                                    }
                                    TextButton(onClick = { viewModel.syncBufferNow() }) {
                                        Text("Sync", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // 2. Summary & Progress Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = surface_container_lowest,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, md_theme_light_surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = currentAssignment?.route?.routeName ?: "Rute Pengantaran",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = md_theme_light_onSurface
                                        )
                                        Text(
                                            text = "Area: ${currentAssignment?.route?.areaName ?: "Umum"} • ${currentAssignment?.route?.routeCode ?: ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = md_theme_light_onSurfaceVariant
                                        )
                                    }

                                    // Status Chip
                                    val (statusLabel, statusColor, statusBg) = when (status) {
                                        "in_progress" -> Triple("Sedang Berjalan", md_theme_light_primary, md_theme_light_primaryContainer.copy(alpha = 0.3f))
                                        "completed" -> Triple("Selesai", Color(0xFF2E7D32), Color(0xFFE8F5E9))
                                        else -> Triple("Ditugaskan", md_theme_light_onSurfaceVariant, surface_container_high)
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = statusBg
                                    ) {
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                HorizontalDivider(color = md_theme_light_surfaceVariant)

                                // Progress
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Progress Toko Dikunjungi",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = md_theme_light_onSurfaceVariant
                                        )
                                        val progressPct = if (totalStops > 0) (visitedCount * 100 / totalStops) else 0
                                        Text(
                                            text = "$visitedCount dari $totalStops Toko ($progressPct%)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = md_theme_light_onSurface
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { if (totalStops > 0) visitedCount.toFloat() / totalStops.toFloat() else 0f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape),
                                        color = md_theme_light_primary,
                                        trackColor = md_theme_light_surfaceVariant
                                    )
                                }

                                // Action Buttons
                                when (status) {
                                    "assigned" -> {
                                        Button(
                                            onClick = { showStartConfirmDialog = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = md_theme_light_primary)
                                        ) {
                                            Text("🚀 Mulai Rute Pengantaran", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        }
                                    }
                                    "in_progress" -> {
                                        if (visitedCount >= totalStops && totalStops > 0) {
                                            Button(
                                                onClick = { showCompleteConfirmDialog = true },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                                            ) {
                                                Text("🏁 Selesaikan Seluruh Rute", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = md_theme_light_primaryContainer.copy(alpha = 0.2f),
                                                border = BorderStroke(1.dp, md_theme_light_primaryContainer)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text("📍", fontSize = 18.sp)
                                                    val nextStop = viewModel.getNextTargetStop(currentAssignment)
                                                    Text(
                                                        text = "Target Berikutnya: ${nextStop?.storeName ?: "Selesai"}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = md_theme_light_onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    "completed" -> {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFE8F5E9),
                                            border = BorderStroke(1.dp, Color(0xFFA5D6A7)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Text("✅", fontSize = 20.sp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Seluruh rute telah selesai dikerjakan!",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF2E7D32)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Section Title
                    item {
                        Text(
                            text = "Urutan Kunjungan Toko (Sequenced Stops)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = md_theme_light_onSurface
                        )
                    }

                    // 3. Sequenced Stops List
                    itemsIndexed(stops) { index, stop ->
                        val isCompleted = viewModel.isStopCompleted(stop.id)
                        val isActiveTarget = viewModel.isStopActiveTarget(stop)
                        val canCheckIn = viewModel.canCheckIn(stop)

                        // Distance calculation to stop if GPS available
                        val distanceToStopMeters = currentLocation?.let {
                            SpatialMath.calculateHaversineDistanceMeters(
                                it.latitude,
                                it.longitude,
                                stop.latitude,
                                stop.longitude
                            )
                        }

                        StopItemCard(
                            sequenceNumber = index + 1,
                            stop = stop,
                            isCompleted = isCompleted,
                            isActiveTarget = isActiveTarget,
                            canCheckIn = canCheckIn,
                            distanceMeters = distanceToStopMeters,
                            onNavigateToMap = {
                                MapIntentHelper.openGoogleMapsNavigation(
                                    context = context,
                                    destinationLat = stop.latitude,
                                    destinationLng = stop.longitude,
                                    storeName = stop.storeName
                                )
                            },
                            onCheckInClick = {
                                selectedStopForCheckin = stop
                            }
                        )
                    }
                }
            }

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = md_theme_light_primary
                )
            }
        }
    }

    // Check-in Dialog Modal
    if (selectedStopForCheckin != null) {
        val stop = selectedStopForCheckin!!
        AlertDialog(
            onDismissRequest = {
                selectedStopForCheckin = null
                checkinNotes = ""
            },
            title = {
                Text("Konfirmasi Check-in Toko", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Konfirmasi kedatangan di: ${stop.storeName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Alamat: ${stop.address ?: "Tanpa alamat detail"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = md_theme_light_onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = checkinNotes,
                        onValueChange = { checkinNotes = it },
                        label = { Text("Catatan kunjungan (opsional)") },
                        placeholder = { Text("Contoh: Barang diterima Pak Budi") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.checkInStop(stop, checkinNotes.ifBlank { null })
                        selectedStopForCheckin = null
                        checkinNotes = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = md_theme_light_primary)
                ) {
                    Text("Check-in Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    selectedStopForCheckin = null
                    checkinNotes = ""
                }) {
                    Text("Batal")
                }
            }
        )
    }

    // Start Route Confirmation Dialog
    if (showStartConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showStartConfirmDialog = false },
            title = { Text("Mulai Rute Pengantaran?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Layanan background tracking GPS akan aktif di status bar untuk mencatat pergerakan dan deviasi rute secara otomatis.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStartConfirmDialog = false
                        viewModel.startRoute()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = md_theme_light_primary)
                ) {
                    Text("Ya, Mulai")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Complete Route Confirmation Dialog
    if (showCompleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showCompleteConfirmDialog = false },
            title = { Text("Selesaikan Rute Harian?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Pastikan semua toko telah dikunjungi. Layanan tracking GPS akan dinonaktifkan dan seluruh data offline akan disinkronkan ke server.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCompleteConfirmDialog = false
                        viewModel.completeRoute()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Text("Selesaikan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompleteConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun StopItemCard(
    sequenceNumber: Int,
    stop: RouteStopDto,
    isCompleted: Boolean,
    isActiveTarget: Boolean,
    canCheckIn: Boolean,
    distanceMeters: Double?,
    onNavigateToMap: () -> Unit,
    onCheckInClick: () -> Unit
) {
    val borderColor = when {
        isCompleted -> Color(0xFFA5D6A7)
        isActiveTarget -> md_theme_light_primary
        else -> md_theme_light_surfaceVariant
    }

    val cardBg = when {
        isCompleted -> Color(0xFFF1F8E9)
        isActiveTarget -> surface_container_lowest
        else -> surface_container_low.copy(alpha = 0.6f)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cardBg,
        shadowElevation = if (isActiveTarget) 3.dp else 1.dp,
        border = BorderStroke(if (isActiveTarget) 2.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Sequence Badge
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCompleted -> Color(0xFF2E7D32)
                                    isActiveTarget -> md_theme_light_primary
                                    else -> md_theme_light_outline
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isCompleted) "✓" else "$sequenceNumber",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    Column {
                        Text(
                            text = stop.storeName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isCompleted) Color(0xFF1B5E20) else md_theme_light_onSurface
                        )
                        Text(
                            text = stop.address ?: "Alamat tidak tersedia",
                            style = MaterialTheme.typography.bodySmall,
                            color = md_theme_light_onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }

                // Status Pill
                val statusText = when {
                    isCompleted -> "SELESAI"
                    isActiveTarget -> "TUJUAN AKTIF"
                    else -> "MENUNGGU"
                }
                val statusColor = when {
                    isCompleted -> Color(0xFF2E7D32)
                    isActiveTarget -> md_theme_light_primary
                    else -> md_theme_light_outline
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Distance info
            if (distanceMeters != null && !isCompleted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("📏", fontSize = 12.sp)
                    val distStr = if (distanceMeters >= 1000) {
                        String.format(java.util.Locale.US, "%.1f km", distanceMeters / 1000)
                    } else {
                        "${distanceMeters.toInt()} m"
                    }
                    Text(
                        text = "Jarak saat ini: $distStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = md_theme_light_onSurfaceVariant
                    )
                }
            }

            // Action Buttons
            if (!isCompleted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Google Maps Navigation Button
                    OutlinedButton(
                        onClick = onNavigateToMap,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = md_theme_light_primary),
                        border = BorderStroke(1.dp, md_theme_light_primary)
                    ) {
                        Text("🗺️ Buka Peta", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }

                    // Check-in Button
                    Button(
                        onClick = onCheckInClick,
                        enabled = canCheckIn,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canCheckIn) md_theme_light_primary else surface_container_highest,
                            contentColor = if (canCheckIn) Color.White else md_theme_light_outline
                        )
                    ) {
                        Text("📍 Check-in", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
