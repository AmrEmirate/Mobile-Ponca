package id.amr.poncafood.ui.profil

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import id.amr.poncafood.R
import id.amr.poncafood.ui.components.PoncaBottomBar
import id.amr.poncafood.ui.components.PoncaTopBar
import id.amr.poncafood.ui.theme.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalContext
import id.amr.poncafood.data.dto.*
import id.amr.poncafood.data.local.SecurityManager
import id.amr.poncafood.ui.dashboard.DashboardViewModel

@Composable
fun ProfilScreen(
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToRiwayat: () -> Unit = {},
    onNavigateToCamera: (Boolean) -> Unit = {},
    onNavigateToLocation: () -> Unit = {},
    onNavigateToAdmin: () -> Unit = {},
    onNavigateToSetPin: () -> Unit = {},
    onNavigateToFaceRegistration: (String) -> Unit = {},
    onLogout: () -> Unit = {},
    viewModel: DashboardViewModel = viewModel()
) {
    val context = LocalContext.current
    val securityManager = remember { SecurityManager(context) }
    val profile by viewModel.profileState.collectAsState()
    val reverifStatus by viewModel.reverifStatus.collectAsState()

    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var isChangingPassword by remember { mutableStateOf(false) }

    LaunchedEffect(reverifStatus) {
        reverifStatus?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show()
            viewModel.clearReverifStatus()
        }
    }

    val history by viewModel.historyState.collectAsState()
    val now = remember { java.time.LocalDateTime.now() }
    val shiftDate = if (now.hour < 5) now.minusDays(1) else now
    val todayStr = shiftDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    val todayHistory = history.firstOrNull { it.tanggal?.startsWith(todayStr) == true }

    LaunchedEffect(Unit) {
        val token = securityManager.getToken() ?: ""
        if (token.isNotEmpty()) {
            viewModel.loadProfile(token, force = false)
            viewModel.loadHistory(token, force = true)
        }
    }
    Scaffold(
        topBar = {
            // Top bar with logo + notification
            PoncaTopBar(
                showNotification = true,
                showProfile = true,
                profilePhotoUrl = profile?.fotoProfil
            )
        },
        bottomBar = {
            PoncaBottomBar(
                currentRoute = "profil",
                userRole = securityManager.getRole(),
                onNavigate = { route ->
                    when (route) {
                        "dashboard" -> onNavigateToDashboard()
                        "riwayat" -> onNavigateToRiwayat()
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
                .background(bg_base)
        ) {
            // Profile Header with banner
            Box(modifier = Modifier.fillMaxWidth()) {
                // Yellow banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(md_theme_light_primaryContainer)
                )

                // Avatar + Info overlapping banner
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 72.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Avatar
                    Box(modifier = Modifier.size(96.dp)) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(surface_container_high),
                            contentAlignment = Alignment.Center
                        ) {
                            if (profile?.role == "SCANNER") {
                                Text("📟", fontSize = 42.sp)
                            } else if (profile?.fotoProfil != null) {
                                coil.compose.AsyncImage(
                                    model = if (profile?.fotoProfil?.startsWith("http") == true) profile?.fotoProfil else id.amr.poncafood.data.api.ApiClient.BASE_URL.removeSuffix("/") + profile?.fotoProfil,
                                    contentDescription = "Profile Photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            } else {
                                Text("👤", fontSize = 40.sp)
                            }
                        }
                        if (profile?.role != "SCANNER") {
                            // Edit button
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(md_theme_light_primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✏️", fontSize = 14.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (profile?.role == "SCANNER") "Perangkat Scanner Kiosk" else (profile?.nama ?: "Pengguna"),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Role badge
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.onSurface
                    ) {
                        Text(
                            text = when (profile?.role) {
                                "ADMIN" -> "Admin"
                                "SCANNER" -> "Kiosk Scanner"
                                else -> "Karyawan"
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = surface_container_lowest
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (profile?.role == "SCANNER") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // NIK info (mirip ProfileInfoCard karyawan)
                    ProfileInfoCard(icon = "🪪", label = "ID Perangkat", value = profile?.nik ?: "-")
                    ProfileInfoCard(icon = "✉️", label = "Akun", value = profile?.email ?: "-")

                    // Status Kiosk card (mirip card security karyawan)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = surface_container_lowest,
                        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant)
                    ) {
                        Row(modifier = Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(5.dp)
                                    .background(success_color)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("📟", fontSize = 18.sp)
                                    Text(
                                        text = "Status Kiosk",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = md_theme_light_onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = success_color.copy(alpha = 0.1f)
                                    ) {
                                        Text(
                                            text = "Aktif",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = success_color,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = "Perangkat ini terhubung ke jaringan kantor dan siap digunakan untuk memindai kehadiran karyawan secara massal.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = md_theme_light_onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                // Employee Details
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProfileInfoCard(icon = "🪪", label = "NIK", value = profile?.nik ?: "-")
                    ProfileInfoCard(icon = "✉️", label = "Email", value = profile?.email ?: "-")
                    ProfileInfoCard(icon = "🏭", label = "Jabatan", value = profile?.jabatan ?: (if (profile?.role == "ADMIN") "Administrator" else "Karyawan"))
                    
                    val joinDate = remember(profile?.createdAt) {
                        val raw = profile?.createdAt
                        if (!raw.isNullOrBlank()) {
                            try {
                                val dateStr = if (raw.contains("T")) raw.substringBefore("T") else raw.substringBefore(" ")
                                val parts = dateStr.split("-")
                                if (parts.size == 3) {
                                    val localDate = java.time.LocalDate.of(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
                                    val formatter = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy", java.util.Locale.forLanguageTag("id-ID"))
                                    localDate.format(formatter)
                                } else raw
                            } catch(e: Exception) { "-" }
                        } else "-"
                    }
                    ProfileInfoCard(icon = "📅", label = "Bergabung", value = joinDate)
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Security Section
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🛡️", fontSize = 18.sp)
                        Text(
                            text = "Keamanan Akun",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = surface_container_lowest,
                        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant)
                    ) {
                        Column {
                            // PIN Management
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToSetPin() }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(surface_container_high),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("🔑", fontSize = 16.sp)
                                    }
                                    Column {
                                        Text(
                                            text = "Ubah PIN Kehadiran",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Perbarui PIN 6 digit Anda",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = md_theme_light_onSurfaceVariant
                                        )
                                    }
                                }
                                Text("›", fontSize = 24.sp, color = md_theme_light_onSurfaceVariant)
                            }

                            HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.5f))

                            // Change Password Login
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showChangePasswordDialog = true }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(md_theme_light_primaryContainer.copy(alpha = 0.5f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("🔒", fontSize = 16.sp)
                                    }
                                    Column {
                                        Text(
                                            text = "Ganti Password Login",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Perbarui kata sandi akun Anda",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = md_theme_light_onSurfaceVariant
                                        )
                                    }
                                }
                                Text("›", fontSize = 24.sp, color = md_theme_light_onSurfaceVariant)
                            }

                            HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.5f))

                            // Face Reverification
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = profile?.faceReverificationStatus != "PENDING") {
                                        val t = securityManager.getToken() ?: ""
                                        if (t.isNotEmpty()) {
                                            if (profile?.faceReverificationStatus == "APPROVED") {
                                                onNavigateToFaceRegistration(t)
                                            } else {
                                                viewModel.requestFaceReverification(t)
                                            }
                                        }
                                    }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (profile?.faceReverificationStatus == "PENDING") surface_container_highest else md_theme_light_primaryContainer.copy(alpha = 0.5f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("📷", fontSize = 16.sp)
                                    }
                                    Column {
                                        Text(
                                            text = "Verifikasi Wajah Ulang",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = if (profile?.faceReverificationStatus == "PENDING") industrial_gray else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (profile?.faceReverificationStatus == "PENDING") "Menunggu Persetujuan Admin" else "Ajukan pembaruan data wajah",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (profile?.faceReverificationStatus == "PENDING") warning_color else md_theme_light_onSurfaceVariant
                                        )
                                    }
                                }
                                if (profile?.faceReverificationStatus != "PENDING") {
                                    Text("›", fontSize = 24.sp, color = md_theme_light_onSurfaceVariant)
                                } else {
                                    Text("⏳", fontSize = 16.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Admin Izin Menu (Tombol Izin khusus Admin yang dipindahkan ke Halaman Profile)
            if (profile?.role == "ADMIN") {
                Spacer(modifier = Modifier.height(24.dp))
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📋", fontSize = 18.sp)
                        Text(
                            text = "Layanan & Perizinan",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = surface_container_lowest,
                        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToLocation() }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(md_theme_light_primaryContainer.copy(alpha = 0.5f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("📝", fontSize = 16.sp)
                                }
                                Column {
                                    Text(
                                        text = "Pengajuan & Data Izin",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Lihat dan kelola pengajuan izin",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = md_theme_light_onSurfaceVariant
                                    )
                                }
                            }
                            Text("›", fontSize = 24.sp, color = md_theme_light_onSurfaceVariant)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Logout Button
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(48.dp),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, md_theme_light_outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = md_theme_light_error
                )
            ) {
                Text("↗️", fontSize = 16.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Keluar Akun",
                    style = MaterialTheme.typography.titleLarge,
                    color = md_theme_light_error
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        if (showChangePasswordDialog) {
            ChangePasswordDialog(
                onDismiss = { showChangePasswordDialog = false },
                onSubmit = { oldPass, newPass ->
                    val token = securityManager.getToken() ?: ""
                    if (token.isNotEmpty()) {
                        isChangingPassword = true
                        viewModel.changePassword(token, oldPass, newPass) { success, message ->
                            isChangingPassword = false
                            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
                            if (success) {
                                showChangePasswordDialog = false
                            }
                        }
                    }
                },
                isLoading = isChangingPassword
            )
        }
    }
}

@Composable
private fun ProfileInfoCard(
    icon: String,
    label: String,
    value: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = surface_container_lowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(md_theme_light_primaryContainer.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(icon, fontSize = 18.sp)
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = md_theme_light_onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ChangePasswordDialog(
    onDismiss: () -> Unit,
    onSubmit: (oldPass: String, newPass: String) -> Unit,
    isLoading: Boolean
) {
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var oldPasswordVisible by remember { mutableStateOf(false) }
    var newPasswordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    var localError by remember { mutableStateOf<String?>(null) }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🔒", fontSize = 20.sp)
                        Text(
                            text = "Ganti Password Login",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Text("✕", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    }
                }

                HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.5f))

                if (localError != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFEE2E2),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = localError!!,
                            color = Color(0xFFDC2626),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Password saat ini", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = oldPassword,
                        onValueChange = { oldPassword = it; localError = null },
                        singleLine = true,
                        placeholder = { Text("Masukkan password lama", fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(10.dp),
                        visualTransformation = if (oldPasswordVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { oldPasswordVisible = !oldPasswordVisible }) {
                                Text(if (oldPasswordVisible) "👁️" else "🙈", fontSize = 14.sp)
                            }
                        }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Password baru", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it; localError = null },
                        singleLine = true,
                        placeholder = { Text("Minimal 6 karakter", fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(10.dp),
                        visualTransformation = if (newPasswordVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { newPasswordVisible = !newPasswordVisible }) {
                                Text(if (newPasswordVisible) "👁️" else "🙈", fontSize = 14.sp)
                            }
                        }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Konfirmasi password baru", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; localError = null },
                        singleLine = true,
                        placeholder = { Text("Ketik ulang password baru", fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(10.dp),
                        visualTransformation = if (confirmPasswordVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                Text(if (confirmPasswordVisible) "👁️" else "🙈", fontSize = 14.sp)
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Batal", color = Color.Black, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            if (oldPassword.isBlank()) {
                                localError = "Password saat ini wajib diisi"
                                return@Button
                            }
                            if (newPassword.length < 6) {
                                localError = "Password baru minimal 6 karakter"
                                return@Button
                            }
                            if (newPassword != confirmPassword) {
                                localError = "Konfirmasi password baru tidak cocok"
                                return@Button
                            }
                            onSubmit(oldPassword, newPassword)
                        },
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = md_theme_light_primaryContainer, contentColor = md_theme_light_onPrimaryContainer)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Simpan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
