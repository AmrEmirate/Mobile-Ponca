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
import id.amr.poncafood.R
import id.amr.poncafood.ui.components.PoncaBottomBar
import id.amr.poncafood.ui.theme.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalContext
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

    LaunchedEffect(Unit) {
        val token = securityManager.getToken() ?: ""
        if (token.isNotEmpty()) {
            viewModel.loadProfile(token)
        }
    }
    Scaffold(
        topBar = {
            // Top bar with logo + notification
            id.amr.poncafood.ui.components.PoncaTopBar(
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
                            viewModel.handleCameraNavigation(context) { isCheckOut ->
                                onNavigateToCamera(isCheckOut)
                            }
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
                            if (profile?.fotoProfil != null) {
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

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = profile?.nama ?: "Pengguna",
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
                            text = profile?.jabatan ?: "Karyawan",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = surface_container_lowest
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Employee Details
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileInfoCard(icon = "🪪", label = "NIK", value = profile?.nik ?: "-")
                ProfileInfoCard(icon = "✉️", label = "Email", value = profile?.email ?: "-")
                ProfileInfoCard(icon = "🏭", label = "Departemen", value = profile?.jabatan ?: "-")
                
                val joinDate = remember(profile?.createdAt) {
                    if (profile?.createdAt != null) {
                        try {
                            val time = java.time.ZonedDateTime.parse(profile!!.createdAt)
                            val formatter = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy", java.util.Locale.forLanguageTag("id-ID"))
                            time.format(formatter)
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

                        HorizontalDivider(color = md_theme_light_outlineVariant)

                        // Verifikasi Wajah Ulang
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    val status = profile?.faceReverificationStatus ?: "NONE"
                                    if (status == "APPROVED") {
                                        val token = securityManager.getToken() ?: ""
                                        val role = securityManager.getRole()
                                        val authData = "$token|$role"
                                        onNavigateToFaceRegistration(authData)
                                    } else if (status == "PENDING") {
                                        android.widget.Toast.makeText(context, "Permintaan sedang menunggu persetujuan admin.", android.widget.Toast.LENGTH_SHORT).show()
                                    } else {
                                        val token = securityManager.getToken() ?: ""
                                        viewModel.requestFaceReverification(token) { success, msg ->
                                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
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
                                        .background(surface_container_high),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("😊", fontSize = 16.sp)
                                }
                                Column {
                                    Text(
                                        text = "Verifikasi Wajah Ulang",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val status = profile?.faceReverificationStatus ?: "NONE"
                                    val descText = when(status) {
                                        "PENDING" -> "Menunggu Persetujuan Admin"
                                        "APPROVED" -> "Disetujui. Ketuk untuk Verifikasi"
                                        else -> "Ajukan permintaan verifikasi wajah"
                                    }
                                    Text(
                                        text = descText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (status == "APPROVED") success_color else md_theme_light_onSurfaceVariant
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
