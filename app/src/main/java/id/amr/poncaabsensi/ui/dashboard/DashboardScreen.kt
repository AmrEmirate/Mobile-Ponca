package id.amr.poncaabsensi.ui.dashboard

import kotlin.time.Duration.Companion.seconds

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.amr.poncaabsensi.ui.components.GeofencingStatusBar
import id.amr.poncaabsensi.ui.components.PoncaBottomBar
import id.amr.poncaabsensi.ui.components.PoncaTopBar
import id.amr.poncaabsensi.ui.theme.*

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalContext
import id.amr.poncaabsensi.data.local.SecurityManager
import id.amr.poncaabsensi.data.local.LocationTracker
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.location.Location

import id.amr.poncaabsensi.ui.components.NotificationDialog
import id.amr.poncaabsensi.ui.components.NotificationViewModel

@Composable
fun DashboardScreen(
    onNavigateToAdmin: () -> Unit,
    onNavigateToRiwayat: () -> Unit = {},
    onNavigateToProfil: () -> Unit = {},
    onNavigateToCamera: (Boolean) -> Unit = {},
    onNavigateToLocation: () -> Unit = {},
    onNavigateToFaceRegistration: (String) -> Unit = {},
    onNavigateToPosWeb: (String) -> Unit = {},
    onNavigateToCourierRoute: () -> Unit = {},
    viewModel: DashboardViewModel = viewModel()
) {
    val context = LocalContext.current
    val securityManager = remember { SecurityManager(context) }

    val notificationViewModel: NotificationViewModel = viewModel(
        factory = NotificationViewModel.Factory(securityManager, context)
    )
    val notifications by notificationViewModel.notifications.collectAsState()
    val unreadCount by notificationViewModel.unreadCount.collectAsState()
    val isNotificationLoading by notificationViewModel.isLoading.collectAsState()
    var showNotificationDialog by remember { mutableStateOf(false) }
    
    val profile by viewModel.profileState.collectAsState()
    val history by viewModel.historyState.collectAsState()
    val geofence by viewModel.geofenceState.collectAsState()
    var currentTime by remember { mutableStateOf(viewModel.getServerTime().toLocalDateTime()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = viewModel.getServerTime().toLocalDateTime()
            kotlinx.coroutines.delay(1000L)
        }
    }

    LaunchedEffect(profile) {
        if (profile?.faceReverificationStatus == "APPROVED") {
            val token = securityManager.getToken() ?: ""
            val role = securityManager.getRole()
            onNavigateToFaceRegistration("$token|$role")
        }
    }

    val dateFormatterStr = remember { java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd") }
    val shiftDate = if (currentTime.hour < 5) currentTime.minusDays(1) else currentTime
    val todayStr = shiftDate.format(dateFormatterStr)
    val todayHistory = history.firstOrNull { it.tanggal?.startsWith(todayStr) == true }
    
    val dateFormatter = remember { java.time.format.DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", java.util.Locale.forLanguageTag("id-ID")) }
    val timeFormatter = remember { java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss") }
    
    LaunchedEffect(Unit) {
        val token = securityManager.getToken() ?: ""
        if (token.isNotEmpty()) {
            viewModel.loadProfile(token, force = false)
            viewModel.loadHistory(token, force = true)
            viewModel.loadGeofence(token, force = true)
        }
    }

    val locationTracker = remember { LocationTracker(context) }
    var currentLocation by remember { mutableStateOf<Location?>(null) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: hasLocationPermission
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            while (true) {
                try {
                    currentLocation = locationTracker.getCurrentLocation()
                } catch (e: SecurityException) {
                    if (e.message == "MOCK_LOCATION") {
                        currentLocation = null
                    }
                }
                kotlinx.coroutines.delay(10000L)
            }
        }
    }

    val isSaller = securityManager.getRole() == "SALLER" || profile?.role == "SALLER"

    val isLocationValid = remember(currentLocation, geofence, isSaller) {
        if (isSaller) true
        else if (currentLocation == null || geofence == null) false
        else {
            val results = FloatArray(1)
            Location.distanceBetween(
                currentLocation!!.latitude, currentLocation!!.longitude,
                geofence!!.latitude, geofence!!.longitude,
                results
            )
            results[0] <= geofence!!.radius
        }
    }

    val locationText = if (isSaller) "Mode Sales (Absen Bebas Dimana Saja)"
    else if (currentLocation == null) "Mencari Lokasi..."
    else if (geofence == null) "Memuat Zona..."
    else if (isLocationValid) "Lokasi Valid - Zona Pabrik"
    else "Di Luar Zona Pabrik"

    Scaffold(
        topBar = {
            Column {
                PoncaTopBar(
                    onProfileClick = onNavigateToProfil,
                    onNotificationClick = {
                        notificationViewModel.fetchNotifications()
                        showNotificationDialog = true
                    },
                    profilePhotoUrl = if (profile?.role == "SCANNER") null else profile?.fotoProfil,
                    unreadCount = unreadCount
                )
            }
        },
        bottomBar = {
            PoncaBottomBar(
                currentRoute = "dashboard",
                userRole = securityManager.getRole(),
                onNavigate = { route ->
                    when (route) {
                        "riwayat" -> onNavigateToRiwayat()
                        "profil" -> onNavigateToProfil()
                        "camera" -> {
                            val isCheckOut = todayHistory?.waktuMasuk != null && todayHistory.waktuKeluar == null
                            onNavigateToCamera(isCheckOut)
                        }
                        "izin" -> onNavigateToLocation()
                        "admin_report" -> onNavigateToAdmin()
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .background(md_theme_light_surface)
        ) {
            // Geofencing Status Bar
            GeofencingStatusBar(
                isValid = isLocationValid,
                text = locationText
            )

            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Greeting
                val greeting = when (currentTime.hour) {
                    in 0..10 -> "Selamat Pagi"
                    in 11..14 -> "Selamat Siang"
                    in 15..18 -> "Selamat Sore"
                    else -> "Selamat Malam"
                }
                
                Text(
                    text = if (profile?.role == "SCANNER") "Perangkat Scanner Kiosk" else "$greeting, ${profile?.nama?.split(" ")?.firstOrNull() ?: "Pengguna"}!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Real-time Clock Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surface_container_lowest,
                    shadowElevation = 2.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = currentTime.format(dateFormatter),
                            style = MaterialTheme.typography.bodyMedium,
                            color = md_theme_light_onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = currentTime.format(timeFormatter),
                            style = MaterialTheme.typography.displayLarge,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = (-1).sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val tzAbbr = profile?.timezoneAbbr ?: geofence?.timezoneAbbr ?: "WIB"
                        val locNama = profile?.masterLokasiNama?.ifBlank { null } ?: geofence?.namaPlace?.ifBlank { null } ?: "Pabrik Utama"
                        Text(
                            text = "Waktu Server ($tzAbbr) • $locNama",
                            style = MaterialTheme.typography.labelMedium,
                            color = industrial_gray
                        )
                    }
                }

                // Action Buttons Grid
                // Action Buttons Grid
                if (profile?.role == "SCANNER") {
                    // ─── Scanner Kiosk Layout ───
                    // Info section di bawah jam (konsisten dengan card Info Shift karyawan)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = surface_container_lowest,
                        shadowElevation = 1.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                            // Left colored border (orange - sama seperti status card karyawan)
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(6.dp)
                                    .background(md_theme_light_primary)
                            )
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "📟 Kiosk Absensi Massal",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = md_theme_light_onSurface
                                )
                                Text(
                                    text = "Perangkat pemindai aktif. Pilih jenis absensi untuk memulai scan karyawan.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = md_theme_light_onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Dua tombol utama — sama tinggi & style dengan tombol karyawan
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Absen Masuk
                        Button(
                            onClick = { onNavigateToCamera(false) },
                            modifier = Modifier
                                .weight(1f)
                                .height(140.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = md_theme_light_primaryContainer,
                                contentColor = md_theme_light_onPrimaryFixed
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.3f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("➡️", fontSize = 24.sp)
                                }
                                Text(
                                    text = "Absen Masuk",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }

                        // Absen Keluar
                        Button(
                            onClick = { onNavigateToCamera(true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(140.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = md_theme_light_primaryContainer,
                                contentColor = md_theme_light_onPrimaryFixed
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                2.dp, md_theme_light_secondary
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.3f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("↗️", fontSize = 24.sp)
                                }
                                Text(
                                    text = "Absen Keluar",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }
                    }

                    // Info Shift card — sama persis dengan karyawan (Jadwal / Total / Lembur)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = surface_container_lowest,
                        shadowElevation = 1.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Akses Cepat",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToRiwayat() }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "📋 Riwayat Karyawan",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = md_theme_light_onSurfaceVariant
                                )
                                Text(
                                    text = "›",
                                    fontSize = 20.sp,
                                    color = md_theme_light_onSurfaceVariant
                                )
                            }
                            HorizontalDivider(color = md_theme_light_surfaceVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToLocation() }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "📝 Input Izin Karyawan",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = md_theme_light_onSurfaceVariant
                                )
                                Text(
                                    text = "›",
                                    fontSize = 20.sp,
                                    color = md_theme_light_onSurfaceVariant
                                )
                            }
                        }
                    }

                } else {
                    val hasCheckedIn = todayHistory?.waktuMasuk != null
                    val hasCheckedOut = todayHistory?.waktuKeluar != null
                    
                    val canCheckIn = !hasCheckedIn
                    val canCheckOut = hasCheckedIn && !hasCheckedOut
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Absen Masuk
                        Button(
                            onClick = { onNavigateToCamera(false) },
                            enabled = canCheckIn,
                            modifier = Modifier
                                .weight(1f)
                                .height(140.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (canCheckIn) md_theme_light_primaryContainer else surface_container_lowest,
                                contentColor = if (canCheckIn) md_theme_light_onPrimaryFixed else industrial_gray,
                                disabledContainerColor = surface_container_lowest,
                                disabledContentColor = industrial_gray.copy(alpha = 0.5f)
                            ),
                            border = if (canCheckIn) null else androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_surfaceVariant),
                            elevation = if (canCheckIn) ButtonDefaults.buttonElevation(defaultElevation = 4.dp) else ButtonDefaults.buttonElevation(0.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (canCheckIn) Color.White.copy(alpha = 0.3f) else md_theme_light_surfaceVariant.copy(alpha = 0.3f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("➡️", fontSize = 24.sp, modifier = Modifier.alpha(if (canCheckIn) 1f else 0.5f))
                                }
                                Text(
                                    text = "Absen Masuk",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }

                        // Absen Keluar
                        Button(
                            onClick = { onNavigateToCamera(true) },
                            enabled = canCheckOut,
                            modifier = Modifier
                                .weight(1f)
                                .height(140.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (canCheckOut) md_theme_light_primaryContainer else surface_container_lowest,
                                contentColor = if (canCheckOut) md_theme_light_onPrimaryFixed else md_theme_light_secondary,
                                disabledContainerColor = surface_container_lowest,
                                disabledContentColor = industrial_gray.copy(alpha = 0.5f)
                            ),
                            border = if (canCheckOut) null else androidx.compose.foundation.BorderStroke(
                                2.dp, md_theme_light_secondary.copy(alpha = if (hasCheckedOut || !hasCheckedIn) 0.2f else 1f)
                            ),
                            elevation = if (canCheckOut) ButtonDefaults.buttonElevation(defaultElevation = 4.dp) else ButtonDefaults.buttonElevation(0.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (canCheckOut) Color.White.copy(alpha = 0.3f) else md_theme_light_secondary.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("↗️", fontSize = 24.sp, modifier = Modifier.alpha(if (canCheckOut) 1f else 0.5f))
                                }
                                Text(
                                    text = "Absen Keluar",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (canCheckOut) md_theme_light_onPrimaryFixed else md_theme_light_secondary.copy(alpha = if (hasCheckedOut || !hasCheckedIn) 0.5f else 1f)
                                )
                            }
                        }
                    }

                    val statusBgColor: Color
                    val statusTextColor: Color
                    val statusText: String
                    val statusIcon: String

                    when (todayHistory?.status) {
                        "TEPAT_WAKTU" -> {
                            statusBgColor = success_color.copy(alpha = 0.1f)
                            statusTextColor = success_color
                            statusText = "Tepat Waktu"
                            statusIcon = "✅"
                        }
                        "TERLAMBAT" -> {
                            statusBgColor = MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                            statusTextColor = MaterialTheme.colorScheme.error
                            statusText = "Terlambat"
                            statusIcon = "⚠️"
                        }
                        else -> {
                            statusBgColor = md_theme_light_surfaceVariant.copy(alpha = 0.5f)
                            statusTextColor = md_theme_light_outline
                            statusText = "Belum Absen"
                            statusIcon = "⚪"
                        }
                    }

                    // Status Hari Ini Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = surface_container_lowest,
                        shadowElevation = 1.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                            // Status bar left
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(6.dp)
                                    .background(statusTextColor)
                            )
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Status Hari Ini",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = statusBgColor
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(statusIcon, fontSize = 12.sp)
                                            Text(
                                                text = statusText,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = statusTextColor
                                            )
                                        }
                                    }
                                }

                                // Jam Masuk
                                val jamMasukStr = todayHistory?.waktuMasuk?.let { 
                                    try {
                                        val time = java.time.ZonedDateTime.parse(it).withZoneSameInstant(java.time.ZoneId.of("Asia/Jakarta"))
                                        String.format(java.util.Locale.US, "%02d:%02d", time.hour, time.minute)
                                    } catch(e: Exception) { "--:--" }
                                } ?: "--:--"
                                
                                val jamKeluarStr = todayHistory?.waktuKeluar?.let { 
                                    try {
                                        val time = java.time.ZonedDateTime.parse(it).withZoneSameInstant(java.time.ZoneId.of("Asia/Jakarta"))
                                        String.format(java.util.Locale.US, "%02d:%02d", time.hour, time.minute)
                                    } catch(e: Exception) { "--:--" }
                                } ?: "--:--"

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(surface_container_low),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("➡️", fontSize = 16.sp)
                                    }
                                    Column {
                                        Text(
                                            text = "Jam Masuk",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = md_theme_light_onSurfaceVariant
                                        )
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = jamMasukStr,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontSize = 18.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "WIB",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = industrial_gray
                                            )
                                        }
                                    }
                                }

                                // Jam Keluar
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(surface_container_low),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("↗️", fontSize = 16.sp, modifier = Modifier)
                                    }
                                    Column {
                                        Text(
                                            text = "Jam Keluar",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = md_theme_light_onSurfaceVariant
                                        )
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = jamKeluarStr,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontSize = 18.sp,
                                                color = if (jamKeluarStr == "--:--") MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "WIB",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (jamKeluarStr == "--:--") industrial_gray.copy(alpha = 0.5f) else industrial_gray
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // POS Ponca Saller Launcher Card (Khusus role SALLER dan ADMIN)
                    val currentRoleStr = (securityManager.getRole() ?: profile?.role ?: "").ifEmpty { profile?.role ?: "" }
                    val canAccessSaller = currentRoleStr == "SALLER" || currentRoleStr == "ADMIN" || profile?.role == "SALLER" || profile?.role == "ADMIN"

                    if (canAccessSaller) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = md_theme_light_primaryContainer.copy(alpha = 0.2f),
                            shadowElevation = 1.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_primaryContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val token = securityManager.getToken()
                                    val t = System.currentTimeMillis()
                                    val ssoUrl = if (!token.isNullOrEmpty()) {
                                        "https://pos.poncafood.com/?token=$token&from_app=1&_t=$t"
                                    } else {
                                        "https://pos.poncafood.com/login?from_app=1&_t=$t"
                                    }
                                    onNavigateToPosWeb(ssoUrl)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("🛒", fontSize = 24.sp)
                                    Column {
                                        Text(
                                            text = "Akses POS Ponca Sales",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = md_theme_light_onPrimaryContainer
                                        )
                                        Text(
                                            text = "Buka sistem Kasir & Penjualan POS",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = industrial_gray
                                        )
                                    }
                                }
                                Text("➡️", fontSize = 18.sp)
                            }
                        }
                    }

                    // Courier Route Launcher Card (Untuk KURIR, SALLER, ADMIN, KARYAWAN)
                    val canAccessCourier = currentRoleStr == "KURIR" || currentRoleStr == "SALLER" || currentRoleStr == "ADMIN" || profile?.role == "KURIR" || profile?.role == "SALLER" || profile?.role == "ADMIN"

                    if (canAccessCourier) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = md_theme_light_primary.copy(alpha = 0.08f),
                            shadowElevation = 1.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_primary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToCourierRoute() }
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(md_theme_light_primary.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("🛵", fontSize = 22.sp)
                                    }
                                    Column {
                                        Text(
                                            text = "Rute & Tracking Kurir",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = md_theme_light_onSurface
                                        )
                                        Text(
                                            text = "Jalur toko, navigasi Google Maps & GPS offline",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = md_theme_light_onSurfaceVariant
                                        )
                                    }
                                }
                                Text("➡️", fontSize = 18.sp)
                            }
                        }
                    }

                    // Info Shift Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = surface_container_lowest,
                        shadowElevation = 1.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Info Shift",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            val jamKerjaStr = remember(todayHistory, currentTime) {
                                if (todayHistory?.waktuMasuk != null) {
                                    try {
                                        val zoneId = java.time.ZoneId.of("Asia/Jakarta")
                                        val masuk = java.time.ZonedDateTime.parse(todayHistory.waktuMasuk).withZoneSameInstant(zoneId).toLocalDateTime()
                                        val keluar = if (todayHistory.waktuKeluar != null) {
                                            java.time.ZonedDateTime.parse(todayHistory.waktuKeluar).withZoneSameInstant(zoneId).toLocalDateTime()
                                        } else {
                                            currentTime
                                        }
                                        val duration = java.time.Duration.between(masuk, keluar)
                                        if (duration.isNegative || duration.isZero) {
                                            "0 Jam 0 Menit"
                                        } else {
                                            val hours = duration.toHours()
                                            val minutes = duration.toMinutes() % 60
                                            "$hours Jam $minutes Menit"
                                        }
                                    } catch(e: Exception) { "0 Jam 0 Menit" }
                                } else {
                                    "0 Jam 0 Menit"
                                }
                            }

                            val shiftText = remember(profile) {
                                val masuk = profile?.jamMasukKerja?.take(5) ?: "08:00"
                                val keluar = profile?.jamKeluarKerja?.take(5) ?: "17:00"
                                "Shift Normal ($masuk - $keluar)"
                            }

                            val statusLembur = "Tidak ada lembur"

                            ShiftInfoRow("Jadwal", shiftText)
                            HorizontalDivider(color = md_theme_light_surfaceVariant)
                            ShiftInfoRow("Total Jam Kerja", jamKerjaStr)
                            HorizontalDivider(color = md_theme_light_surfaceVariant)
                            ShiftInfoRow(
                                "Status Lembur",
                                statusLembur,
                                isItalic = true
                            )
                        }
                    }
                }

            }
        }
    }

    if (showNotificationDialog) {
        NotificationDialog(
            notifications = notifications,
            isLoading = isNotificationLoading,
            onDismiss = { showNotificationDialog = false },
            onMarkAllRead = { notificationViewModel.markAllAsRead() },
            onNotificationClick = { item -> notificationViewModel.markAsRead(item) }
        )
    }
}

@Composable
private fun ShiftInfoRow(
    label: String,
    value: String,
    isItalic: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = md_theme_light_onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = if (isItalic) industrial_gray else MaterialTheme.colorScheme.onSurface,
            fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal
        )
    }
}
