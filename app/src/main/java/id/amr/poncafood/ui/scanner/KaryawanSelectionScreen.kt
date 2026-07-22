package id.amr.poncafood.ui.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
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
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import id.amr.poncafood.data.local.SecurityManager
import id.amr.poncafood.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaryawanSelectionScreen(
    action: String,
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
            viewModel.loadKaryawanList(token)
        }
    }
    
    val filteredList = remember(searchQuery, karyawanList) {
        karyawanList.filter {
            it.nama.contains(searchQuery, ignoreCase = true) || 
            it.nik.contains(searchQuery, ignoreCase = true)
        }
    }
    
    val titleText = when (action) {
        "camera" -> "Pilih Karyawan untuk Absensi"
        "izin" -> "Pilih Karyawan untuk Pengajuan Izin"
        "riwayat" -> "Pilih Karyawan untuk Riwayat"
        else -> "Pilih Karyawan"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titleText, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = md_theme_light_onSurface,
                    navigationIconContentColor = md_theme_light_onSurface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bg_base)
                .padding(paddingValues)
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari NIK atau Nama...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Cari") },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = md_theme_light_outline.copy(alpha = 0.5f),
                    focusedBorderColor = md_theme_light_primary
                ),
                singleLine = true
            )
            
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = md_theme_light_primary)
                }
            } else if (filteredList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (error != null) error!! else "Tidak ada data karyawan", color = md_theme_light_outline)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredList) { karyawan ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val token = securityManager.getToken() ?: ""
                                    if (action == "camera") {
                                        viewModel.checkEmployeeStatus(token, karyawan.id) { isCheckOut ->
                                            onEmployeeSelected(karyawan.id, isCheckOut, karyawan.nama, karyawan.hasFotoReferensi)
                                        }
                                    } else {
                                        onEmployeeSelected(karyawan.id, false, karyawan.nama, karyawan.hasFotoReferensi)
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            shadowElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                if (karyawan.fotoProfil != null) {
                                    AsyncImage(
                                        model = if (karyawan.fotoProfil?.startsWith("http") == true) karyawan.fotoProfil else id.amr.poncafood.data.api.ApiClient.BASE_URL.removeSuffix("/") + karyawan.fotoProfil,
                                        contentDescription = "Foto Profil",
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .background(Color.LightGray)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .background(md_theme_light_primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = karyawan.nama.take(1).uppercase(),
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = md_theme_light_onPrimaryFixed
                                        )
                                    }
                                }
                                
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = karyawan.nama,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = md_theme_light_onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = karyawan.nik,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = md_theme_light_primary
                                        )
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = md_theme_light_onSurfaceVariant
                                        )
                                        Text(
                                            text = karyawan.jabatan ?: "Staff",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = md_theme_light_onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
