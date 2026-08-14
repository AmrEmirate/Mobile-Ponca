package id.amr.poncaabsensi.ui.izin

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.amr.poncaabsensi.data.local.SecurityManager
import id.amr.poncaabsensi.ui.components.PoncaBottomBar
import id.amr.poncaabsensi.ui.components.PoncaTopBar
import id.amr.poncaabsensi.ui.dashboard.DashboardViewModel
import id.amr.poncaabsensi.ui.theme.*
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IzinScreen(
    targetUserId: Int? = null,
    targetUserName: String? = null,
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToRiwayat: () -> Unit = {},
    onNavigateToCamera: (Boolean) -> Unit = {},
    onNavigateToProfil: () -> Unit = {},
    onNavigateToAdmin: () -> Unit = {},
    dashboardViewModel: DashboardViewModel = viewModel(),
    izinViewModel: IzinViewModel = viewModel()
) {
    val context = LocalContext.current
    val securityManager = remember { SecurityManager(context) }
    
    val profile by dashboardViewModel.profileState.collectAsState()
    val myIzinList by izinViewModel.myIzinList.collectAsState()
    val submitState by izinViewModel.submitState.collectAsState()
    
    var showAddDialog by remember { mutableStateOf(false) }

    val history by dashboardViewModel.historyState.collectAsState()
    val now = remember { java.time.LocalDateTime.now() }
    val shiftDate = if (now.hour < 5) now.minusDays(1) else now
    val todayStr = shiftDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    val todayHistory = history.firstOrNull { it.tanggal?.startsWith(todayStr) == true }

    LaunchedEffect(targetUserId) {
        val token = securityManager.getToken() ?: ""
        if (token.isNotEmpty()) {
            dashboardViewModel.loadProfile(token, force = false)
            dashboardViewModel.loadHistory(token, force = false)
            izinViewModel.loadMyIzin(token, targetUserId, force = false)
        }
    }

    Scaffold(
        topBar = {
            PoncaTopBar(
                showNotification = true, 
                showProfile = true,
                profilePhotoUrl = profile?.fotoProfil
            )
        },
        bottomBar = {
            PoncaBottomBar(
                currentRoute = "izin",
                userRole = securityManager.getRole(),
                onNavigate = { route ->
                    when (route) {
                        "dashboard" -> onNavigateToDashboard()
                        "riwayat" -> onNavigateToRiwayat()
                        "camera" -> {
                            val isCheckOut = todayHistory?.waktuMasuk != null && todayHistory.waktuKeluar == null
                            onNavigateToCamera(isCheckOut)
                        }
                        "profil" -> onNavigateToProfil()
                        "admin_report" -> onNavigateToAdmin()
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = md_theme_light_primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Buat Pengajuan Izin")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bg_base)
                .padding(paddingValues)
                .imePadding()
                .padding(16.dp)
        ) {
            Text(
                text = if (!targetUserName.isNullOrEmpty()) "Pengajuan Izin $targetUserName" else "Pengajuan Izin",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (myIzinList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada data izin", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(myIzinList) { izin ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(izin.jenisIzin, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    val statusColor = when(izin.status) {
                                        "APPROVED" -> Color(0xFF4CAF50)
                                        "REJECTED" -> Color(0xFFF44336)
                                        else -> Color(0xFFFFC107)
                                    }
                                    Text(
                                        izin.status,
                                        color = statusColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier
                                            .background(statusColor.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(izin.deskripsi, fontSize = 14.sp, color = Color.DarkGray)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(formatDate(izin.tanggal), fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddIzinDialog(
            onDismiss = { showAddDialog = false },
            onSubmit = { jenis, desc, base64, tgl ->
                val token = securityManager.getToken() ?: ""
                izinViewModel.submitIzin(token, jenis, desc, base64, targetUserId, tgl)
                showAddDialog = false
            }
        )
    }

    // Handle submit state
    LaunchedEffect(submitState) {
        when (submitState) {
            is IzinState.Success -> {
                android.widget.Toast.makeText(context, (submitState as IzinState.Success).message, android.widget.Toast.LENGTH_SHORT).show()
                izinViewModel.resetSubmitState()
            }
            is IzinState.Error -> {
                android.widget.Toast.makeText(context, (submitState as IzinState.Error).message, android.widget.Toast.LENGTH_SHORT).show()
                izinViewModel.resetSubmitState()
            }
            else -> {}
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddIzinDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String?, String?) -> Unit
) {
    val context = LocalContext.current
    var jenisIzinDisplay by remember { mutableStateOf("Izin") }
    var deskripsi by remember { mutableStateOf("") }
    var tanggal by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val launcher = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? ->
        selectedImageUri = uri
        uri?.let {
            val inputStream = context.contentResolver.openInputStream(it)
            selectedBitmap = BitmapFactory.decodeStream(inputStream)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Formulir Izin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Dropdown Jenis Izin
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = jenisIzinDisplay,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Jenis Izin") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        listOf("Izin", "Sakit", "Cuti", "Dinas").forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    jenisIzinDisplay = option
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = deskripsi,
                    onValueChange = { deskripsi = it },
                    label = { Text("Deskripsi/Alasan") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )

                OutlinedTextField(
                    value = tanggal,
                    onValueChange = { tanggal = it },
                    label = { Text("Tanggal (Opsional, YYYY-MM-DD)") },
                    placeholder = { Text("Biarkan kosong untuk hari ini") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Button(
                    onClick = { launcher.launch("image/*") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray, contentColor = Color.Black)
                ) {
                    Text(if (selectedBitmap != null) "Foto Terpilih. Ganti?" else "Lampirkan Foto (Opsional)")
                }
                
                selectedBitmap?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "Lampiran",
                        modifier = Modifier.height(100.dp).fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            var isSubmitting by remember { mutableStateOf(false) }

            Button(
                onClick = {
                    if (!isSubmitting && deskripsi.isNotBlank()) {
                        isSubmitting = true
                        var base64: String? = null
                        selectedBitmap?.let {
                            val outputStream = ByteArrayOutputStream()
                            it.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                            val byteArray = outputStream.toByteArray()
                            base64 = Base64.encodeToString(byteArray, Base64.DEFAULT)
                        }
                        val jenisIzinValue = jenisIzinDisplay.uppercase()
                        onSubmit(jenisIzinValue, deskripsi, base64, tanggal.takeIf { it.isNotBlank() })
                    }
                },
                enabled = deskripsi.isNotBlank() && !isSubmitting
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Kirim")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

fun formatDate(dateString: String): String {
    try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val date = parser.parse(dateString) ?: return dateString
        val formatter = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID"))
        return formatter.format(date)
    } catch (e: Exception) {
        return dateString
    }
}
