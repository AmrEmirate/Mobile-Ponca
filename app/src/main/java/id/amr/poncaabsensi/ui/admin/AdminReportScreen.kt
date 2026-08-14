package id.amr.poncaabsensi.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import id.amr.poncaabsensi.data.api.ApiClient
import id.amr.poncaabsensi.data.dto.*
import id.amr.poncaabsensi.data.local.SecurityManager
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import id.amr.poncaabsensi.ui.components.PoncaTopBar
import id.amr.poncaabsensi.ui.components.PoncaBottomBar
import id.amr.poncaabsensi.ui.dashboard.DashboardViewModel
import id.amr.poncaabsensi.ui.theme.*

@Composable
fun AdminReportScreen(
    onNavigateToGeofencing: () -> Unit = {},
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToRiwayat: () -> Unit = {},
    onNavigateToProfil: () -> Unit = {},
    onNavigateToLocation: () -> Unit = {},
    onNavigateToCamera: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val securityManager = remember { SecurityManager(context) }
    
    val employeeViewModel: AdminEmployeeViewModel = viewModel(
        factory = AdminEmployeeViewModel.Factory(securityManager, context)
    )
    val izinViewModel: AdminIzinViewModel = viewModel()
    val reportViewModel: AdminReportViewModel = viewModel(
        factory = AdminReportViewModel.Factory(securityManager, context)
    )
    val verifWajahViewModel: AdminVerifWajahViewModel = viewModel()
    val dashboardViewModel: DashboardViewModel = viewModel()
    val profile by dashboardViewModel.profileState.collectAsState()

    val history by dashboardViewModel.historyState.collectAsState()
    val now = remember { java.time.LocalDateTime.now() }
    val shiftDate = if (now.hour < 5) now.minusDays(1) else now
    val todayStr = shiftDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    val todayHistory = history.firstOrNull { it.tanggal?.startsWith(todayStr) == true }

    LaunchedEffect(Unit) {
        val token = securityManager.getToken() ?: ""
        if (token.isNotEmpty()) {
            dashboardViewModel.loadProfile(token, force = true)
            dashboardViewModel.loadHistory(token, force = true)
            reportViewModel.fetchReport(force = true)
            verifWajahViewModel.fetchPendingRequests(token, force = true)
        }
    }

    var selectedTabIndex by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val tabIcons = listOf("📊", "👥", "📝", "💰", "📷")
    val tabLabels = listOf("Rekap", "Karyawan", "Perizinan", "Gaji", "Verif Wajah")

    Scaffold(
        topBar = {
            PoncaTopBar(
                showNotification = true,
                showProfile = true,
                profilePhotoUrl = profile?.fotoProfil,
                onProfileClick = onNavigateToProfil
            )
        },
        bottomBar = {
            PoncaBottomBar(
                currentRoute = "admin_report",
                userRole = "ADMIN",
                onNavigate = { route ->
                    when (route) {
                        "dashboard" -> onNavigateToDashboard()
                        "riwayat" -> onNavigateToRiwayat()
                        "profil" -> onNavigateToProfil()
                        "izin" -> onNavigateToLocation()
                        "camera" -> {
                            val isCheckOut = todayHistory?.waktuMasuk != null && todayHistory.waktuKeluar == null
                            onNavigateToCamera(isCheckOut)
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .background(bg_base)
        ) {
            // Admin header with top-level Geofencing button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Panel Admin",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Kelola absensi, karyawan, dan perizinan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = industrial_gray
                    )
                }

                Button(
                    onClick = onNavigateToGeofencing,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = md_theme_light_primaryContainer,
                        contentColor = md_theme_light_onPrimaryContainer
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Text("📍", fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Geofence", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }

            // Scrollable Tab Row with icons
            SecondaryScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = Color.Transparent,
                contentColor = md_theme_light_onPrimaryContainer,
                edgePadding = 16.dp,
                indicator = {
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(selectedTabIndex),
                        height = 3.dp,
                        color = md_theme_light_primaryContainer
                    )
                },
                divider = {}
            ) {
                tabLabels.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tabIcons[index], fontSize = 16.sp)
                                Text(
                                    title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        },
                        selectedContentColor = md_theme_light_onPrimaryContainer,
                        unselectedContentColor = industrial_gray
                    )
                }
            }

            HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.5f))
            
            when (selectedTabIndex) {
                0 -> AdminReportTab(reportViewModel)
                1 -> AdminEmployeeTab(employeeViewModel)
                2 -> AdminIzinTab(securityManager.getToken() ?: "", izinViewModel)
                3 -> AdminSalaryReportTab(reportViewModel)
                4 -> AdminVerifWajahTab(securityManager.getToken() ?: "", verifWajahViewModel)
            }
        }
    }
}

@Composable
fun AdminReportTab(
    viewModel: AdminReportViewModel
) {
    val context = LocalContext.current
    val securityManager = remember { SecurityManager(context) }
    
    val reportList by viewModel.reportList.collectAsState()
    
    var selectedFilter by remember { mutableStateOf("Semua") }
    val filterOptions = listOf("Semua", "Tepat Waktu", "Terlambat", "Izin", "Absen", "Belum Absen")
    
    var selectedLocationId by remember { mutableStateOf<Int?>(null) }
    
    LaunchedEffect(selectedLocationId) {
        viewModel.fetchReport(force = false, locationId = selectedLocationId)
    }

    var dbLokasiList by remember { mutableStateOf<List<MasterLokasiDto>>(emptyList()) }

    LaunchedEffect(Unit) {
        try {
            val token = securityManager.getToken() ?: ""
            val res = ApiClient.getClient(context).getLokasis("Bearer $token")
            if (res.isSuccessful) {
                dbLokasiList = res.body()?.data ?: emptyList()
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    val locationChips = remember(dbLokasiList) {
        listOf(null to "Semua Lokasi") + dbLokasiList.map { it.id to (it.namaPlace.ifEmpty { "Lokasi ${it.id}" }) }
    }

    val filteredList = when (selectedFilter) {
        "Tepat Waktu" -> reportList.filter { it.status == "TEPAT_WAKTU" }
        "Terlambat" -> reportList.filter { it.status == "TERLAMBAT" }
        "Izin" -> reportList.filter { it.status == "IZIN" || it.status == "SAKIT" || it.status == "CUTI" || !it.keteranganIzin.isNullOrEmpty() }
        "Absen" -> reportList.filter { (it.status == "ALPA" || it.status == "ABSEN") && it.keteranganIzin.isNullOrEmpty() }
        "Belum Absen" -> reportList.filter { it.status == "BELUM_ABSEN" }
        else -> reportList
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bg_base),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Location Filter Chips
            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(locationChips.size) { idx ->
                    val (locId, locLabel) = locationChips[idx]
                    val isSelected = selectedLocationId == locId
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedLocationId = locId },
                        label = {
                            Text(
                                locLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = md_theme_light_primaryContainer,
                            selectedLabelColor = md_theme_light_onPrimaryContainer
                        )
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(4.dp))

            // Summary statistics (Hadir, Terlambat, Izin, Absen)
            val totalHadir = reportList.count { it.status == "TEPAT_WAKTU" || it.status == "TERLAMBAT" }
            val totalTerlambat = reportList.count { it.status == "TERLAMBAT" }
            val totalIzin = reportList.count { it.status == "IZIN" || it.status == "SAKIT" || it.status == "CUTI" || !it.keteranganIzin.isNullOrEmpty() }
            val totalAlpa = reportList.count { (it.status == "ALPA" || it.status == "ABSEN") && it.keteranganIzin.isNullOrEmpty() }
            
            // Stats row - 4 mini cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniStatCard(
                    icon = "✅",
                    value = "$totalHadir",
                    label = "Hadir",
                    color = success_color,
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    icon = "⏰",
                    value = "$totalTerlambat",
                    label = "Terlambat",
                    color = warning_color,
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    icon = "📝",
                    value = "$totalIzin",
                    label = "Izin",
                    color = Color(0xFF0288D1),
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    icon = "🚫",
                    value = "$totalAlpa",
                    label = "Absen",
                    color = md_theme_light_error,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Attendance Filter chips (Scrollable)
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filterOptions.size) { idx ->
                    val filter = filterOptions[idx]
                    val isSelected = selectedFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                filter,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = md_theme_light_primaryContainer,
                            selectedLabelColor = md_theme_light_onPrimaryContainer,
                            containerColor = surface_container_lowest,
                            labelColor = industrial_gray
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = md_theme_light_outlineVariant,
                            selectedBorderColor = md_theme_light_primaryContainer,
                            enabled = true,
                            selected = isSelected
                        )
                    )
                }
            }

            // Export button
            Button(
                onClick = { 
                    val locParam = if (selectedLocationId != null) "?locationId=$selectedLocationId" else ""
                    val url = "${ApiClient.BASE_URL}api/admin/export$locParam"
                    val token = securityManager.getToken()
                    val request = DownloadManager.Request(Uri.parse(url))
                        .setTitle("Laporan Absensi")
                        .setDescription("Mengunduh laporan absensi Excel...")
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "laporan_absensi.xlsx")
                        .setAllowedOverMetered(true)
                        .setAllowedOverRoaming(true)
                        .addRequestHeader("Authorization", "Bearer $token")
                    
                    val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    downloadManager.enqueue(request)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = md_theme_light_primaryContainer,
                    contentColor = md_theme_light_onPrimaryContainer
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
            ) {
                Text("📥", fontSize = 16.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export ke Excel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            // Attendance Log Header
            Surface(
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                color = surface_container_lowest,
                shadowElevation = 1.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f))
            ) {
                Column {
                    // Card Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("📋", fontSize = 18.sp)
                            Text(
                                text = "Log Kehadiran",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = md_theme_light_primaryContainer.copy(alpha = 0.3f)
                        ) {
                            Text(
                                text = "${filteredList.size} data",
                                style = MaterialTheme.typography.labelMedium,
                                color = md_theme_light_onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.5f))

                    // Log items
                    if (filteredList.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("📭", fontSize = 32.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Belum ada data kehadiran.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = industrial_gray
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filteredList.isNotEmpty()) {
            itemsIndexed(filteredList) { index, log ->
                val statusColor = when (log.status) {
                    "TEPAT_WAKTU" -> success_color
                    "TERLAMBAT" -> warning_color
                    "IZIN", "SAKIT", "CUTI" -> Color(0xFF0288D1)
                    "BELUM_ABSEN" -> industrial_gray
                    else -> if (!log.keteranganIzin.isNullOrEmpty()) Color(0xFF0288D1) else md_theme_light_error
                }
                val displayStatus = when (log.status) {
                    "TEPAT_WAKTU" -> "Tepat Waktu"
                    "TERLAMBAT" -> "Terlambat"
                    "IZIN" -> "Izin"
                    "SAKIT" -> "Sakit"
                    "CUTI" -> "Cuti"
                    "BELUM_ABSEN" -> "Belum Absen"
                    else -> if (!log.keteranganIzin.isNullOrEmpty()) "Izin" else "Absen"
                }
                val userName = log.user?.nama ?: "Karyawan"
                val initials = userName.split(" ").mapNotNull { it.firstOrNull()?.uppercase(java.util.Locale.ROOT) }.take(2).joinToString("").ifEmpty { "KY" }
                fun parseIsoTimeToLocalTime(isoString: String?): String {
                    if (isoString.isNullOrBlank() || isoString == "-") return "-"
                    try {
                        val zdt = java.time.ZonedDateTime.parse(isoString)
                        val wibTime = zdt.withZoneSameInstant(java.time.ZoneId.of("Asia/Jakarta"))
                        return wibTime.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                    } catch (e: Exception) {
                        return if (isoString.contains("T")) {
                            isoString.substringAfter("T").take(5)
                        } else {
                            isoString.take(5)
                        }
                    }
                }
                
                val wMasuk = parseIsoTimeToLocalTime(log.waktuMasuk)
                val wKeluar = parseIsoTimeToLocalTime(log.waktuKeluar)
                val tanggal = log.tanggal?.substringBefore("T") ?: "-"

                val shape = if (index == filteredList.lastIndex) RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp) else RoundedCornerShape(0.dp)
                
                Surface(
                    shape = shape,
                    color = surface_container_lowest,
                    shadowElevation = if (index == filteredList.lastIndex) 1.dp else 0.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        LogItem(
                            initials = initials,
                            name = userName,
                            date = tanggal,
                            checkIn = wMasuk,
                            checkOut = wKeluar,
                            status = displayStatus,
                            statusColor = statusColor,
                            fotoProfil = log.user?.fotoProfil,
                            keteranganIzin = log.keteranganIzin,
                            role = log.user?.role,
                            latMasuk = log.latMasuk,
                            lngMasuk = log.lngMasuk,
                            alamatMasuk = log.alamatMasuk,
                            alamatKeluar = log.alamatKeluar,
                            fotoMasuk = log.fotoMasuk,
                            fotoKeluar = log.fotoKeluar
                        )
                        if (index < filteredList.lastIndex) {
                            HorizontalDivider(
                                color = md_theme_light_outlineVariant.copy(alpha = 0.3f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatCard(
    icon: String,
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = surface_container_lowest,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .background(color)
            )
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(icon, fontSize = 16.sp)
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = industrial_gray
                )
            }
        }
    }
}

@Composable
private fun LogItem(
    initials: String,
    name: String,
    date: String,
    checkIn: String,
    checkOut: String,
    status: String,
    statusColor: Color,
    fotoProfil: String? = null,
    keteranganIzin: String? = null,
    role: String? = null,
    latMasuk: Double? = null,
    lngMasuk: Double? = null,
    alamatMasuk: String? = null,
    alamatKeluar: String? = null,
    fotoMasuk: String? = null,
    fotoKeluar: String? = null
) {
    val context = LocalContext.current
    var selectedPhotoUrl by remember { mutableStateOf<String?>(null) }

    if (selectedPhotoUrl != null) {
        AlertDialog(
            onDismissRequest = { selectedPhotoUrl = null },
            title = { Text("Foto Absensi Live") },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    coil.compose.AsyncImage(
                        model = selectedPhotoUrl,
                        contentDescription = "Foto Absensi",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPhotoUrl = null }) {
                    Text("Tutup")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top row: avatar + name + role badge + status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(md_theme_light_primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (!fotoProfil.isNullOrEmpty()) {
                        coil.compose.AsyncImage(
                            model = if (fotoProfil.startsWith("http")) fotoProfil else id.amr.poncaabsensi.data.api.ApiClient.BASE_URL.removeSuffix("/") + fotoProfil,
                            contentDescription = "Profile",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = md_theme_light_onPrimaryContainer,
                            fontSize = 12.sp
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        if (role == "SALLER") {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFF9800).copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "SALLER",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE65100),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = date,
                        style = MaterialTheme.typography.labelSmall,
                        color = industrial_gray
                    )
                }
            }
            
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = statusColor.copy(alpha = 0.1f),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, statusColor.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }
        }

        if (!keteranganIzin.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = warning_color.copy(alpha = 0.12f),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, warning_color.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("📝", fontSize = 13.sp)
                    Text(
                        text = keteranganIzin,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // GPS Location tracking card for Sales / Sellers or custom locations
        if (!alamatMasuk.isNullOrBlank() || latMasuk != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = md_theme_light_primaryContainer.copy(alpha = 0.15f),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, md_theme_light_primaryContainer.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("📍", fontSize = 14.sp)
                            Text(
                                text = "Lacak Posisi GPS Karyawan",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = md_theme_light_onPrimaryContainer
                            )
                        }

                        if (latMasuk != null && lngMasuk != null) {
                            TextButton(
                                onClick = {
                                    val uri = android.net.Uri.parse("https://maps.google.com/?q=$latMasuk,$lngMasuk")
                                    val mapIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                                    context.startActivity(mapIntent)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("🗺️ Buka Peta", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (!alamatMasuk.isNullOrBlank()) {
                        Text(
                            text = "Masuk: $alamatMasuk",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (!alamatKeluar.isNullOrBlank()) {
                        Text(
                            text = "Keluar: $alamatKeluar",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Attendance photos row (Foto Live Masuk & Keluar)
        if (!fotoMasuk.isNullOrBlank() || !fotoKeluar.isNullOrBlank()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("📷 Foto:", style = MaterialTheme.typography.labelSmall, color = industrial_gray)

                if (!fotoMasuk.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = md_theme_light_primaryContainer.copy(alpha = 0.3f),
                        modifier = Modifier.clickable { selectedPhotoUrl = fotoMasuk }
                    ) {
                        Text(
                            text = "🖼️ Foto Masuk",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = md_theme_light_onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (!fotoKeluar.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = md_theme_light_secondaryContainer.copy(alpha = 0.3f),
                        modifier = Modifier.clickable { selectedPhotoUrl = fotoKeluar }
                    ) {
                        Text(
                            text = "🖼️ Foto Keluar",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = md_theme_light_onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Bottom row: check in / check out times
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = bg_base,
            border = androidx.compose.foundation.BorderStroke(0.5.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("MASUK", style = MaterialTheme.typography.labelSmall, color = industrial_gray, letterSpacing = 0.5.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("➡️", fontSize = 12.sp)
                        Text(
                            text = checkIn,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (checkIn == "-") industrial_gray else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .fillMaxHeight()
                        .background(md_theme_light_outlineVariant.copy(alpha = 0.5f))
                )
                Column(
                    modifier = Modifier.weight(1f).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("KELUAR", style = MaterialTheme.typography.labelSmall, color = industrial_gray, letterSpacing = 0.5.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("↗️", fontSize = 12.sp)
                        Text(
                            text = checkOut,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (checkOut == "-") industrial_gray else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSalaryReportTab(viewModel: AdminReportViewModel) {
    val context = LocalContext.current
    val securityManager = remember { SecurityManager(context) }
    val salaryList by viewModel.salaryReportList.collectAsState()
    
    val calendar = java.util.Calendar.getInstance()
    val endYear = calendar.get(java.util.Calendar.YEAR)
    val endMonth = calendar.get(java.util.Calendar.MONTH) + 1
    val endDay = calendar.get(java.util.Calendar.DAY_OF_MONTH)
    
    calendar.set(java.util.Calendar.DAY_OF_MONTH, 1)
    val startYear = calendar.get(java.util.Calendar.YEAR)
    val startMonth = calendar.get(java.util.Calendar.MONTH) + 1
    val startDay = calendar.get(java.util.Calendar.DAY_OF_MONTH)
    
    fun formatD(y: Int, m: Int, d: Int) = String.format(java.util.Locale.US, "%04d-%02d-%02d", y, m, d)

    var startDateStr by remember { mutableStateOf(formatD(startYear, startMonth, startDay)) }
    var endDateStr by remember { mutableStateOf(formatD(endYear, endMonth, endDay)) }
    var selectedLocationId by remember { mutableStateOf<Int?>(null) }
    var periodMode by remember { mutableStateOf("WEEKLY") } // "WEEKLY", "MONTHLY", "CUSTOM"
    var selectedSlipItem by remember { mutableStateOf<SalaryReportItemDto?>(null) }

    fun setWeeklyPeriod() {
        val now = java.time.LocalDate.now()
        val monday = now.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        val sunday = monday.plusDays(6)
        startDateStr = monday.toString()
        endDateStr = sunday.toString()
    }

    fun setMonthlyPeriod() {
        val now = java.time.LocalDate.now()
        val firstDay = now.withDayOfMonth(1)
        val lastDay = now.withDayOfMonth(now.lengthOfMonth())
        startDateStr = firstDay.toString()
        endDateStr = lastDay.toString()
    }

    LaunchedEffect(Unit) {
        setWeeklyPeriod()
    }

    var dbLokasiList by remember { mutableStateOf<List<MasterLokasiDto>>(emptyList()) }

    LaunchedEffect(Unit) {
        try {
            val token = securityManager.getToken() ?: ""
            val res = ApiClient.getClient(context).getLokasis("Bearer $token")
            if (res.isSuccessful) {
                dbLokasiList = res.body()?.data ?: emptyList()
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    val locationChips = remember(dbLokasiList) {
        listOf(null to "Semua Lokasi") + dbLokasiList.map { it.id to (it.namaPlace.ifEmpty { "Lokasi ${it.id}" }) }
    }

    LaunchedEffect(startDateStr, endDateStr, selectedLocationId) {
        viewModel.fetchSalaryReport(startDateStr, endDateStr, force = false, locationId = selectedLocationId)
    }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    if (selectedSlipItem != null) {
        SalarySlipDialog(
            item = selectedSlipItem!!,
            onDismiss = { selectedSlipItem = null }
        )
    }

    if (showStartDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                        cal.timeInMillis = millis
                        startDateStr = formatD(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH))
                        periodMode = "CUSTOM"
                    }
                    showStartDatePicker = false
                }) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showEndDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                        cal.timeInMillis = millis
                        endDateStr = formatD(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH))
                        periodMode = "CUSTOM"
                    }
                    showEndDatePicker = false
                }) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bg_base),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Location Filter Chips Row
        item {
            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(locationChips.size) { idx ->
                    val (locId, locLabel) = locationChips[idx]
                    val isSelected = selectedLocationId == locId
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedLocationId = locId },
                        label = {
                            Text(
                                locLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = md_theme_light_primaryContainer,
                            selectedLabelColor = md_theme_light_onPrimaryContainer
                        )
                    )
                }
            }
        }

        // Date range card
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = surface_container_lowest,
                shadowElevation = 1.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📅", fontSize = 18.sp)
                        Text(
                            text = "Periode Gaji",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Quick Period Filter Buttons (Mingguan / Bulanan / Kustom)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = periodMode == "WEEKLY",
                            onClick = {
                                periodMode = "WEEKLY"
                                setWeeklyPeriod()
                            },
                            label = { Text("Mingguan (Senin)", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = md_theme_light_primaryContainer,
                                selectedLabelColor = md_theme_light_onPrimaryContainer
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = periodMode == "MONTHLY",
                            onClick = {
                                periodMode = "MONTHLY"
                                setMonthlyPeriod()
                            },
                            label = { Text("Bulanan", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = md_theme_light_primaryContainer,
                                selectedLabelColor = md_theme_light_onPrimaryContainer
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f).clickable { showStartDatePicker = true }) {
                            OutlinedTextField(
                                value = startDateStr,
                                onValueChange = {},
                                label = { Text("Dari", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = false,
                                trailingIcon = {
                                    Text("📅", fontSize = 16.sp)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                    disabledBorderColor = md_theme_light_outlineVariant,
                                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                            )
                        }
                        Box(modifier = Modifier.weight(1f).clickable { showEndDatePicker = true }) {
                            OutlinedTextField(
                                value = endDateStr,
                                onValueChange = {},
                                label = { Text("Sampai", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = false,
                                trailingIcon = {
                                    Text("📅", fontSize = 16.sp)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                    disabledBorderColor = md_theme_light_outlineVariant,
                                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.fetchSalaryReport(startDateStr, endDateStr) },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = md_theme_light_primaryContainer,
                                contentColor = md_theme_light_onPrimaryContainer
                            )
                        ) {
                            Text("🔍", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Terapkan", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { 
                                val locParam = if (selectedLocationId != null) "&locationId=$selectedLocationId" else ""
                                val url = "${ApiClient.BASE_URL}api/admin/export-salary?startDate=$startDateStr&endDate=$endDateStr$locParam"
                                val token = securityManager.getToken()
                                val request = DownloadManager.Request(Uri.parse(url))
                                    .setTitle("Laporan Gaji")
                                    .setDescription("Mengunduh laporan gaji Excel...")
                                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "laporan_gaji_${startDateStr}_${endDateStr}.xlsx")
                                    .setAllowedOverMetered(true)
                                    .setAllowedOverRoaming(true)
                                    .addRequestHeader("Authorization", "Bearer $token")
                                
                                val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                downloadManager.enqueue(request)
                            },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = success_color,
                                contentColor = Color.White
                            )
                        ) {
                            Text("📥", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        if (salaryList.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surface_container_lowest,
                    shadowElevation = 1.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().height(180.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("💰", fontSize = 32.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Belum ada data gaji.", style = MaterialTheme.typography.bodyMedium, color = industrial_gray)
                        }
                    }
                }
            }
        } else {
            items(salaryList.size) { index ->
                        val item = salaryList[index]
                        val nameStr = item.nama ?: "Karyawan"
                        val initials = nameStr.split(" ").mapNotNull { it.firstOrNull()?.uppercase(java.util.Locale.ROOT) }.take(2).joinToString("").ifEmpty { "KY" }

                        Row(
                            modifier = Modifier.height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(4.dp)
                                    .background(success_color)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(md_theme_light_primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!item.fotoProfil.isNullOrEmpty()) {
                                                val photoUrl = item.fotoProfil
                                                coil.compose.AsyncImage(
                                                    model = if (photoUrl.startsWith("http")) photoUrl else id.amr.poncaabsensi.data.api.ApiClient.BASE_URL.removeSuffix("/") + photoUrl,
                                                    contentDescription = "Profile",
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                )
                                            } else {
                                                Text(
                                                    initials,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = md_theme_light_onPrimaryContainer,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                        Column {
                                            Text(nameStr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                            Text("${item.nik ?: "-"} • ${item.jabatan ?: "Karyawan"}", style = MaterialTheme.typography.labelSmall, color = industrial_gray)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = success_color.copy(alpha = 0.1f)
                                    ) {
                                        Text(
                                            text = "Rp ${String.format(java.util.Locale.US, "%,d", item.totalGaji)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = success_color,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                // Detail row
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = bg_base,
                                    border = androidx.compose.foundation.BorderStroke(0.5.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f).padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text("Hadir", style = MaterialTheme.typography.labelSmall, color = industrial_gray)
                                            Text("${item.totalHadir}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = success_color)
                                        }
                                        Box(modifier = Modifier.width(0.5.dp).fillMaxHeight().background(md_theme_light_outlineVariant.copy(alpha = 0.5f)))
                                        Column(
                                            modifier = Modifier.weight(1f).padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text("Terlambat", style = MaterialTheme.typography.labelSmall, color = industrial_gray)
                                            Text("${item.totalTelat}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = warning_color)
                                        }
                                        Box(modifier = Modifier.width(0.5.dp).fillMaxHeight().background(md_theme_light_outlineVariant.copy(alpha = 0.5f)))
                                        Column(
                                            modifier = Modifier.weight(1f).padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text("Izin", style = MaterialTheme.typography.labelSmall, color = industrial_gray)
                                            Text("${item.totalIzin}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = md_theme_light_primary)
                                        }
                                        Box(modifier = Modifier.width(0.5.dp).fillMaxHeight().background(md_theme_light_outlineVariant.copy(alpha = 0.5f)))
                                        Column(
                                            modifier = Modifier.weight(1f).padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text("Gaji/Hari", style = MaterialTheme.typography.labelSmall, color = industrial_gray)
                                            Text("Rp ${String.format(java.util.Locale.US, "%,d", item.gajiPerhari)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // Cetak Slip Gaji Button
                                OutlinedButton(
                                    onClick = { selectedSlipItem = item },
                                    modifier = Modifier.fillMaxWidth().height(40.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = md_theme_light_primaryContainer),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_primaryContainer)
                                ) {
                                    Text("🖨️ Cetak Slip Gaji", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (index < salaryList.size - 1) {
                            HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.3f))
                        }
                    }
            }
        }
    }
