package id.amr.poncaabsensi.ui.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import id.amr.poncaabsensi.data.dto.KaryawanDto
import id.amr.poncaabsensi.data.local.SecurityManager
import id.amr.poncaabsensi.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaryawanSelectionScreen(
    action: String,
    isCheckOutParam: Boolean = false,
    onEmployeeSelected: (targetUserId: Int, isCheckOut: Boolean, targetUserName: String, hasFotoReferensi: Boolean) -> Unit,
    onBack: () -> Unit,
    viewModel: ScannerViewModel = viewModel()
) {
    val context = LocalContext.current
    val securityManager = remember { SecurityManager(context) }

    val karyawanList by viewModel.karyawanList.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val token = securityManager.getToken() ?: ""
        if (token.isNotEmpty()) {
            viewModel.loadKaryawanList(token, force = true)
        }
    }

    val filteredList = remember(searchQuery, karyawanList, action, isCheckOutParam) {
        karyawanList.filter { karyawan ->
            val matchesQuery = (karyawan.nama ?: "").contains(searchQuery, ignoreCase = true) ||
                               (karyawan.nik ?: "").contains(searchQuery, ignoreCase = true)

            if (!matchesQuery) return@filter false

            if (action == "camera") {
                if (isCheckOutParam) {
                    // Absen Keluar: Hanya karyawan yang SUDAH Absen Masuk dan BELUM Absen Keluar hari ini
                    karyawan.hasCheckedIn && !karyawan.hasCheckedOut
                } else {
                    // Absen Masuk: Hanya karyawan yang BELUM Absen Masuk hari ini
                    !karyawan.hasCheckedIn
                }
            } else {
                true
            }
        }
    }

    val titleText = when {
        action == "camera" && isCheckOutParam  -> "Pilih Karyawan (Absen Keluar)"
        action == "camera" && !isCheckOutParam -> "Pilih Karyawan (Absen Masuk)"
        action == "izin"    -> "Pilih Karyawan untuk Izin"
        action == "riwayat" -> "Pilih Karyawan untuk Riwayat"
        else      -> "Pilih Karyawan"
    }

    val titleIcon = when {
        action == "camera" && isCheckOutParam  -> "⬅️"
        action == "camera" && !isCheckOutParam -> "➡️"
        action == "izin"    -> "📋"
        action == "riwayat" -> "📊"
        else      -> "👤"
    }

    val subtitleText = when {
        isLoading && filteredList.isEmpty() -> "Memuat..."
        action == "camera" && isCheckOutParam -> "${filteredList.size} karyawan siap absen keluar hari ini"
        action == "camera" && !isCheckOutParam -> "${filteredList.size} karyawan belum absen masuk hari ini"
        else -> "${filteredList.size} karyawan ditemukan"
    }

    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surface_container_lowest,
                shadowElevation = 2.dp
            ) {
                Column {
                    Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = md_theme_light_onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$titleIcon $titleText",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = md_theme_light_onSurface
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = md_theme_light_onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                val token = securityManager.getToken() ?: ""
                                if (token.isNotEmpty()) {
                                    viewModel.loadKaryawanList(token, force = true)
                                }
                            },
                            enabled = !isLoading
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = md_theme_light_primary
                                )
                            } else {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Segarkan",
                                    tint = md_theme_light_primary
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bg_base)
                .padding(paddingValues)
        ) {
            // Search bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surface_container_lowest,
                shadowElevation = 1.dp
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    placeholder = {
                        Text(
                            "Cari NIK atau Nama Karyawan...",
                            color = md_theme_light_outline
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Cari",
                            tint = md_theme_light_primary
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = md_theme_light_outlineVariant,
                        focusedBorderColor = md_theme_light_primary,
                        unfocusedContainerColor = surface_container_low,
                        focusedContainerColor = Color.White
                    ),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Content
            Box(modifier = Modifier.weight(1f)) {
                when {
                    isLoading && filteredList.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                CircularProgressIndicator(color = md_theme_light_primary)
                                Text(
                                    "Memuat daftar karyawan...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = md_theme_light_onSurfaceVariant
                                )
                            }
                        }
                    }
                    filteredList.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (error != null) "❌" else "🎉",
                                    fontSize = 48.sp
                                )
                                Text(
                                    text = if (error != null) error!!
                                           else if (action == "camera" && !isCheckOutParam) "Semua karyawan sudah absen masuk!"
                                           else if (action == "camera" && isCheckOutParam) "Tidak ada karyawan yang menunggu absen keluar"
                                           else "Tidak ada karyawan ditemukan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = md_theme_light_onSurfaceVariant
                                )
                                if (searchQuery.isNotEmpty()) {
                                    Text(
                                        text = "Coba gunakan kata kunci yang berbeda",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = md_theme_light_outline
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredList) { karyawan ->
                                KaryawanCard(
                                    karyawan = karyawan,
                                    action = action,
                                    isLoading = isLoading,
                                    onClick = {
                                        val nameStr = karyawan.nama ?: "Karyawan"
                                        if (action == "camera") {
                                            onEmployeeSelected(karyawan.id, isCheckOutParam, nameStr, karyawan.hasFotoReferensi)
                                        } else {
                                            onEmployeeSelected(karyawan.id, false, nameStr, karyawan.hasFotoReferensi)
                                        }
                                    }
                                )
                            }
                            item {
                                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KaryawanCard(
    karyawan: KaryawanDto,
    action: String,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    val hasFoto = karyawan.hasFotoReferensi
    val faceStatusColor = if (hasFoto) success_color else warning_color
    val faceStatusText = if (hasFoto) "Wajah Terdaftar" else "Belum Daftar Wajah"
    val faceStatusIcon = if (hasFoto) "✅" else "⚠️"
    val nameStr = karyawan.nama ?: "Karyawan"
    val photoUrl = karyawan.fotoProfil

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isLoading, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = surface_container_lowest,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, md_theme_light_outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(md_theme_light_primaryContainer.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                if (!photoUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = if (photoUrl.startsWith("http")) photoUrl
                                else id.amr.poncaabsensi.data.api.ApiClient.BASE_URL.removeSuffix("/") + photoUrl,
                        contentDescription = "Foto $nameStr",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = nameStr.take(1).uppercase(),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = md_theme_light_primary
                    )
                }
            }

            // Info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = nameStr,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = md_theme_light_onSurface
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // NIK badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = md_theme_light_primaryContainer.copy(alpha = 0.3f)
                    ) {
                        Text(
                            text = karyawan.nik ?: "-",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = md_theme_light_primary
                        )
                    }

                    if (karyawan.jabatan != null) {
                        Text(
                            "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = md_theme_light_outline
                        )
                        Text(
                            text = karyawan.jabatan,
                            style = MaterialTheme.typography.bodySmall,
                            color = md_theme_light_onSurfaceVariant
                        )
                    }
                }

                // Face registration status – hanya tampil saat mode camera
                if (action == "camera") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = faceStatusColor.copy(alpha = 0.1f),
                        border = androidx.compose.foundation.BorderStroke(
                            0.5.dp, faceStatusColor.copy(alpha = 0.3f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(faceStatusIcon, fontSize = 10.sp)
                            Text(
                                text = faceStatusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = faceStatusColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Chevron
            Text(
                text = "›",
                fontSize = 26.sp,
                color = md_theme_light_onSurfaceVariant
            )
        }
    }
}
