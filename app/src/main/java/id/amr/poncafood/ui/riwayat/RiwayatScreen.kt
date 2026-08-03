package id.amr.poncafood.ui.riwayat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import id.amr.poncafood.R
import id.amr.poncafood.ui.components.PoncaBottomBar
import id.amr.poncafood.ui.theme.*

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import id.amr.poncafood.data.dto.*
import id.amr.poncafood.data.local.SecurityManager
import id.amr.poncafood.ui.dashboard.DashboardViewModel
import java.time.format.DateTimeFormatter
import java.time.ZonedDateTime
import java.time.ZoneId

@Composable
fun RiwayatScreen(
    targetUserId: Int? = null,
    targetUserName: String? = null,
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToProfil: () -> Unit = {},
    onNavigateToCamera: (Boolean) -> Unit = {},
    onNavigateToLocation: () -> Unit = {},
    onNavigateToAdmin: () -> Unit = {},
    viewModel: DashboardViewModel = viewModel()
) {
    val context = LocalContext.current
    val securityManager = remember { SecurityManager(context) }
    val history by viewModel.historyState.collectAsState()
    val profile by viewModel.profileState.collectAsState()

    var selectedMonth by remember { mutableStateOf(java.time.LocalDate.now().monthValue) }
    var selectedYear by remember { mutableStateOf(java.time.LocalDate.now().year) }
    var showMonthPicker by remember { mutableStateOf(false) }

    LaunchedEffect(targetUserId, selectedMonth, selectedYear) {
        val token = securityManager.getToken() ?: ""
        if (token.isNotEmpty()) {
            viewModel.loadProfile(token, force = true)
            viewModel.loadHistory(token, targetUserId, selectedMonth, selectedYear, force = true)
        }
    }
    val now = remember { java.time.LocalDateTime.now() }
    val shiftDate = if (now.hour < 5) now.minusDays(1) else now
    val todayStr = shiftDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    val todayHistory = history.firstOrNull { it.tanggal?.startsWith(todayStr) == true }

    Scaffold(
        topBar = {
            // Top bar
            id.amr.poncafood.ui.components.PoncaTopBar(
                showNotification = true,
                showProfile = true,
                profilePhotoUrl = profile?.fotoProfil,
                onProfileClick = onNavigateToProfil
            )
        },
        bottomBar = {
            id.amr.poncafood.ui.components.PoncaBottomBar(
                currentRoute = "riwayat",
                userRole = securityManager.getRole(),
                onNavigate = { route ->
                    when (route) {
                        "dashboard" -> onNavigateToDashboard()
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(bg_base),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (!targetUserName.isNullOrEmpty()) "Riwayat $targetUserName" else "Riwayat Kehadiran",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    // Month filter button
                    Box {
                        Surface(
                            onClick = { showMonthPicker = true },
                            shape = RoundedCornerShape(20.dp),
                            color = surface_container_lowest,
                            shadowElevation = 1.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("📅", fontSize = 14.sp)
                                val monthStr = java.time.Month.of(selectedMonth).getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.forLanguageTag("id-ID"))
                                Text(
                                    text = "$monthStr $selectedYear",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                                Text("▼", fontSize = 10.sp)
                            }
                        }

                        DropdownMenu(
                            expanded = showMonthPicker,
                            onDismissRequest = { showMonthPicker = false }
                        ) {
                            val currentYear = java.time.LocalDate.now().year
                            for (month in 1..12) {
                                val monthName = java.time.Month.of(month).getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.forLanguageTag("id-ID"))
                                DropdownMenuItem(
                                    text = { Text("$monthName $currentYear") },
                                    onClick = {
                                        selectedMonth = month
                                        selectedYear = currentYear
                                        showMonthPicker = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Summary Bento Cards
                val tepatWaktuCount = history.count { it.status == "TEPAT_WAKTU" }
                val terlambatCount = history.count { it.status == "TERLAMBAT" }
                val izinCount = history.count { it.status == "IZIN" || it.status == "SAKIT" || it.status == "CUTI" || !it.keteranganIzin.isNullOrEmpty() }
                val alphaCount = history.count { (it.status == "ALPA" || it.status == "ABSEN") && it.keteranganIzin.isNullOrEmpty() }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryBentoCard(
                        label = "Tepat Waktu",
                        value = "$tepatWaktuCount",
                        unit = "hr",
                        borderColor = success_color,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryBentoCard(
                        label = "Terlambat",
                        value = "$terlambatCount",
                        unit = "hr",
                        borderColor = warning_color,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryBentoCard(
                        label = "Izin",
                        value = "$izinCount",
                        unit = "hr",
                        borderColor = androidx.compose.ui.graphics.Color(0xFF0288D1),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryBentoCard(
                        label = "Alpha",
                        value = "$alphaCount",
                        unit = "hr",
                        borderColor = md_theme_light_error,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Attendance Records
            if (history.isEmpty()) {
                item {
                    Text(
                        "Belum ada riwayat kehadiran.",
                        modifier = Modifier.padding(16.dp),
                        color = industrial_gray
                    )
                }
            } else {
                items(history) { item ->
                    val dateLabel = try {
                        val zdt = ZonedDateTime.parse(item.tanggal ?: "").withZoneSameInstant(ZoneId.of("Asia/Jakarta"))
                        zdt.format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy", java.util.Locale.forLanguageTag("id-ID")))
                    } catch (e: Exception) {
                        item.tanggal?.substringBefore("T") ?: "-"
                    }

                    val wMasuk = item.waktuMasuk?.let {
                        try {
                            val zdt = ZonedDateTime.parse(it).withZoneSameInstant(ZoneId.of("Asia/Jakarta"))
                            zdt.format(DateTimeFormatter.ofPattern("HH:mm"))
                        } catch (e: Exception) { "--:--" }
                    } ?: "--:--"

                    val wKeluar = item.waktuKeluar?.let {
                        try {
                            val zdt = ZonedDateTime.parse(it).withZoneSameInstant(ZoneId.of("Asia/Jakarta"))
                            zdt.format(DateTimeFormatter.ofPattern("HH:mm"))
                        } catch (e: Exception) { "--:--" }
                    } ?: "--:--"

                    val isLate = item.status == "TERLAMBAT"
                    val isIzin = item.status == "IZIN" || item.status == "SAKIT" || item.status == "CUTI" || !item.keteranganIzin.isNullOrEmpty()
                    val statusLabel = when (item.status) {
                        "TEPAT_WAKTU" -> "TEPAT WAKTU"
                        "TERLAMBAT" -> "TERLAMBAT"
                        "IZIN" -> "IZIN"
                        "SAKIT" -> "SAKIT"
                        "CUTI" -> "CUTI"
                        else -> if (isIzin) "IZIN" else "ABSEN"
                    }

                    val finalDateLabel = if (item.user != null) {
                        "${item.user.nama} • $dateLabel"
                    } else {
                        dateLabel
                    }

                    AttendanceRecordCard(
                        date = finalDateLabel,
                        status = statusLabel,
                        isLate = isLate,
                        isIzin = isIzin,
                        checkIn = wMasuk,
                        checkOut = wKeluar,
                        keteranganIzin = item.keteranganIzin
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryBentoCard(
    label: String,
    value: String,
    unit: String,
    borderColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(88.dp),
        shape = RoundedCornerShape(12.dp),
        color = surface_container_lowest,
        shadowElevation = 1.dp
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .background(borderColor)
            )
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = md_theme_light_onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodyMedium,
                        color = md_theme_light_onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AttendanceRecordCard(
    date: String,
    status: String,
    isLate: Boolean,
    isIzin: Boolean = false,
    checkIn: String,
    checkOut: String,
    keteranganIzin: String? = null
) {
    val borderColor = if (isIzin) warning_color else if (isLate) md_theme_light_error else success_color
    val statusBgColor = if (isIzin) warning_color.copy(alpha = 0.1f) else if (isLate) md_theme_light_error.copy(alpha = 0.1f) else success_color.copy(alpha = 0.1f)
    val statusTextColor = if (isIzin) warning_color else if (isLate) md_theme_light_error else success_color

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = surface_container_lowest,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, md_theme_light_surfaceVariant.copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(5.dp)
                    .background(borderColor)
            )
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = date,
                        style = MaterialTheme.typography.bodyLarge,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = statusBgColor,
                        border = androidx.compose.foundation.BorderStroke(
                            0.5.dp,
                            statusTextColor.copy(alpha = 0.2f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(statusTextColor)
                            )
                            Text(
                                text = status,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusTextColor,
                                letterSpacing = 0.5.sp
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

                // Time slots row
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = md_theme_light_surface,
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, md_theme_light_surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                    ) {
                        // Check In
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "MASUK",
                                style = MaterialTheme.typography.bodyMedium,
                                color = md_theme_light_onSurfaceVariant,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "➡️",
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = checkIn,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLate) md_theme_light_error else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Divider
                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .fillMaxHeight()
                                .background(md_theme_light_surfaceVariant.copy(alpha = 0.6f))
                        )

                        // Check Out
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "KELUAR",
                                style = MaterialTheme.typography.bodyMedium,
                                color = md_theme_light_onSurfaceVariant,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("↗️", fontSize = 14.sp)
                                Text(
                                    text = checkOut,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
