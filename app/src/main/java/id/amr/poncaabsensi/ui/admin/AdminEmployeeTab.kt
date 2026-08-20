package id.amr.poncaabsensi.ui.admin

import androidx.compose.foundation.BorderStroke

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.amr.poncaabsensi.data.dto.*
import id.amr.poncaabsensi.ui.theme.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun AdminEmployeeTab(
    viewModel: AdminEmployeeViewModel
) {
    val employees by viewModel.employees.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var employeeToEdit by remember { mutableStateOf<EmployeeDto?>(null) }
    var employeeToUploadFace by remember { mutableStateOf<EmployeeDto?>(null) }
    var employeeToDelete by remember { mutableStateOf<EmployeeDto?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val context = androidx.compose.ui.platform.LocalContext.current

    // Import Excel state
    var showImportDialog by remember { mutableStateOf(false) }
    var importSelectedUri by remember { mutableStateOf<Uri?>(null) }
    var importSelectedFileName by remember { mutableStateOf<String?>(null) }
    var importStep by remember { mutableIntStateOf(1) }

    val excelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            importSelectedUri = it
            val cursor = context.contentResolver.query(it, null, null, null, null)
            cursor?.use { c ->
                if (c.moveToFirst()) {
                    val nameIndex = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        importSelectedFileName = c.getString(nameIndex)
                    }
                }
            }
            if (importSelectedFileName == null) {
                importSelectedFileName = it.lastPathSegment ?: "file.xlsx"
            }
            importStep = 3
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val inputStream = context.contentResolver.openInputStream(it)
            val bytes = inputStream?.readBytes()
            inputStream?.close()
            if (bytes != null) {
                if (bytes.size < 5 * 1024) {
                    android.widget.Toast.makeText(context, "Ukuran foto terlalu kecil (minimal 5 KB)", android.widget.Toast.LENGTH_SHORT).show()
                } else if (bytes.size > 5 * 1024 * 1024) {
                    android.widget.Toast.makeText(context, "Ukuran foto maksimal 5 MB", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    val base64Image = "data:image/jpeg;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    employeeToUploadFace?.let { emp ->
                        viewModel.uploadFaceReference(emp.id, base64Image)
                    }
                }
            }
            employeeToUploadFace = null
        }
    }

    val securityManager = remember { id.amr.poncaabsensi.data.local.SecurityManager(context) }
    var dbLokasiList by remember { mutableStateOf<List<MasterLokasiDto>>(emptyList()) }

    LaunchedEffect(Unit) {
        viewModel.fetchEmployees()
        try {
            val token = securityManager.getToken() ?: ""
            val res = id.amr.poncaabsensi.data.api.ApiClient.getClient(context).getLokasis("Bearer $token")
            if (res.isSuccessful) {
                dbLokasiList = res.body()?.data ?: emptyList()
            }
        } catch (_: Exception) {
            // Ignore
        }
    }

    var selectedStatusFilter by remember { mutableStateOf("ALL") }

    val filteredEmployees = employees.filter { emp ->
        val matchesSearch = searchQuery.isBlank() ||
            emp.nama.contains(searchQuery, ignoreCase = true) ||
            emp.nik.contains(searchQuery, ignoreCase = true) ||
            emp.email.contains(searchQuery, ignoreCase = true)
        
        val matchesStatus = when (selectedStatusFilter) {
            "ACTIVE" -> emp.isActive
            "INACTIVE" -> !emp.isActive
            else -> true
        }

        matchesSearch && matchesStatus
    }

    var selectedLocationId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(selectedLocationId) {
        viewModel.fetchEmployees(force = false, locationId = selectedLocationId)
    }

    val locationChips = remember(dbLokasiList) {
        listOf(null to "Semua Lokasi") + dbLokasiList.map { it.id to (it.namaPlace.ifEmpty { "Lokasi ${it.id}" }) }
    }

    val statusChips = listOf("ALL" to "Semua Status", "ACTIVE" to "Aktif", "INACTIVE" to "Non-aktif")

    Box(modifier = Modifier.fillMaxSize()) {
        if (isLoading && employees.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = md_theme_light_primaryContainer)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bg_base),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = surface_container_lowest,
                            shadowElevation = 1.dp,
                            border = BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                Box(modifier = Modifier.fillMaxHeight().width(4.dp).background(md_theme_light_primaryContainer))
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("👥", fontSize = 14.sp)
                                    Text(
                                        "${employees.size}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("Total", style = MaterialTheme.typography.labelSmall, color = industrial_gray)
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = surface_container_lowest,
                            shadowElevation = 1.dp,
                            border = BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                Box(modifier = Modifier.fillMaxHeight().width(4.dp).background(success_color))
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("✅", fontSize = 14.sp)
                                    Text(
                                        "${employees.count { it.isActive }}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("Aktif", style = MaterialTheme.typography.labelSmall, color = industrial_gray)
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = surface_container_lowest,
                            shadowElevation = 1.dp,
                            border = BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                Box(modifier = Modifier.fillMaxHeight().width(4.dp).background(md_theme_light_error))
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("🚫", fontSize = 14.sp)
                                    Text(
                                        "${employees.count { !it.isActive }}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("Non-aktif", style = MaterialTheme.typography.labelSmall, color = industrial_gray)
                                }
                            }
                        }
                    }
                }

                // Filter Chips Row (Status & Location)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Status Filter Chips
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(statusChips.size) { idx ->
                                val (statusKey, statusLabel) = statusChips[idx]
                                val isSelected = selectedStatusFilter == statusKey
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedStatusFilter = statusKey },
                                    label = {
                                        Text(
                                            statusLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = md_theme_light_secondaryContainer,
                                        selectedLabelColor = md_theme_light_onSecondaryContainer
                                    )
                                )
                            }
                        }

                        // Location Filter Chips Row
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
                }

                // Search bar
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari nama, NIK, atau email/username...", style = MaterialTheme.typography.bodyMedium, color = industrial_gray) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = industrial_gray) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = md_theme_light_outlineVariant,
                            focusedBorderColor = md_theme_light_primaryContainer,
                            unfocusedContainerColor = surface_container_lowest,
                            focusedContainerColor = surface_container_lowest
                        )
                    )
                }

                // Action buttons row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                importSelectedUri = null
                                importSelectedFileName = null
                                importStep = 1
                                showImportDialog = true
                            },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = md_theme_light_primaryContainer,
                                contentColor = md_theme_light_onPrimaryContainer
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            Text("📥", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import Excel", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = success_color,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            Text("➕", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                items(filteredEmployees) { employee ->
                    EmployeeItem(
                        employee = employee,
                        onEdit = { employeeToEdit = employee },
                        onDelete = { employeeToDelete = employee },
                        onRestore = {
                            viewModel.updateEmployee(
                                id = employee.id,
                                nik = employee.nik,
                                nama = employee.nama,
                                email = employee.email,
                                jabatan = employee.jabatan ?: "Karyawan",
                                isActive = true,
                                password = null,
                                gajiPerhari = employee.gajiPerhari,
                                hariKerja = employee.hariKerja ?: "Senin sampai Sabtu",
                                jamMasuk = employee.jamMasukKerja ?: "08:00",
                                jamKeluar = employee.jamKeluarKerja ?: "17:00",
                                masterLokasiId = employee.masterLokasiId
                            )
                        },
                        onUploadFace = {
                            employeeToUploadFace = employee
                            imagePickerLauncher.launch("image/*")
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        EmployeeDialog(
            viewModel = viewModel,
            onDismiss = { showAddDialog = false },
            onSave = { nik, nama, email, jabatan, pwd, isActive, gaji, hari, jMasuk, jKeluar, masterLokasiId ->
                val nikSuffix = if (nik.length >= 3) nik.takeLast(3) else "001"
                val finalPwd = if (pwd.isNullOrBlank()) "PoncaAbsensi$nikSuffix" else pwd
                viewModel.createEmployee(nik, nama, email, jabatan, finalPwd, gaji, hari, jMasuk, jKeluar, masterLokasiId)
                showAddDialog = false
            }
        )
    }

    if (employeeToEdit != null) {
        EmployeeDialog(
            employee = employeeToEdit,
            viewModel = viewModel,
            onDismiss = { employeeToEdit = null },
            onSave = { nik, nama, email, jabatan, pwd, isActive, gaji, hari, jMasuk, jKeluar, masterLokasiId ->
                val finalPwd = if (pwd.isNullOrBlank()) null else pwd
                viewModel.updateEmployee(employeeToEdit!!.id, nik, nama, email, jabatan, isActive, finalPwd, gaji, hari, jMasuk, jKeluar, masterLokasiId)
                employeeToEdit = null
            }
        )
    }

    if (errorMessage != null) {
        PoncaNotificationDialog(
            type = NotifDialogType.ERROR,
            title = "Terjadi Kesalahan",
            message = errorMessage!!,
            confirmText = "Mengerti",
            onConfirm = { viewModel.clearMessages() },
            onDismiss = { viewModel.clearMessages() }
        )
    }

    if (employeeToDelete != null) {
        PoncaNotificationDialog(
            type = NotifDialogType.WARNING,
            title = "Konfirmasi Nonaktifkan Karyawan",
            message = "Apakah Anda yakin ingin menonaktifkan ${employeeToDelete?.nama}?\n\nStatus akun karyawan akan diubah menjadi Nonaktif. Data & NIK tetap tersimpan dan dapat diaktifkan kembali jika karyawan bekerja kembali.",
            confirmText = "Nonaktifkan",
            dismissText = "Batal",
            onConfirm = {
                viewModel.deleteEmployee(employeeToDelete!!.id)
                employeeToDelete = null
            },
            onDismiss = { employeeToDelete = null }
        )
    }

    if (successMessage != null) {
        PoncaNotificationDialog(
            type = NotifDialogType.SUCCESS,
            title = "Berhasil",
            message = successMessage!!,
            confirmText = "OK",
            onConfirm = { viewModel.clearMessages() },
            onDismiss = { viewModel.clearMessages() }
        )
    }

    if (showImportDialog) {
        ImportExcelDialog(
            step = importStep,
            selectedFileName = importSelectedFileName,
            onPickFile = {
                excelPickerLauncher.launch("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
            },
            onNextStep = { importStep = it },
            onImport = {
                importSelectedUri?.let { viewModel.importExcel(it) }
                showImportDialog = false
                importSelectedUri = null
                importSelectedFileName = null
                importStep = 1
            },
            onDismiss = {
                showImportDialog = false
                importSelectedUri = null
                importSelectedFileName = null
                importStep = 1
            }
        )
    }
}

enum class NotifDialogType { SUCCESS, ERROR, WARNING }

@Composable
fun PoncaNotificationDialog(
    type: NotifDialogType,
    title: String,
    message: String,
    confirmText: String,
    dismissText: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val accentColor = when (type) {
        NotifDialogType.SUCCESS -> success_color
        NotifDialogType.ERROR -> md_theme_light_error
        NotifDialogType.WARNING -> warning_color
    }
    val icon = when (type) {
        NotifDialogType.SUCCESS -> "✅"
        NotifDialogType.ERROR -> "❌"
        NotifDialogType.WARNING -> "⚠️"
    }
    val iconBgColor = when (type) {
        NotifDialogType.SUCCESS -> success_color.copy(alpha = 0.1f)
        NotifDialogType.ERROR -> md_theme_light_error.copy(alpha = 0.1f)
        NotifDialogType.WARNING -> warning_color.copy(alpha = 0.1f)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 32.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(5.dp)
                        .background(accentColor)
                )
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(iconBgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(icon, fontSize = 28.sp)
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = industrial_gray,
                        lineHeight = 20.sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    if (dismissText != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, md_theme_light_outlineVariant),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = industrial_gray)
                            ) {
                                Text(dismissText, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onConfirm,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (type == NotifDialogType.WARNING) md_theme_light_error else md_theme_light_primaryContainer,
                                    contentColor = if (type == NotifDialogType.WARNING) Color.White else md_theme_light_onPrimaryContainer
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                            ) {
                                Text(confirmText, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Button(
                            onClick = onConfirm,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = md_theme_light_primaryContainer,
                                contentColor = md_theme_light_onPrimaryContainer
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            Text(confirmText, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImportExcelDialog(
    step: Int,
    selectedFileName: String?,
    onPickFile: () -> Unit,
    onNextStep: (Int) -> Unit,
    onImport: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f)
                .padding(vertical = 8.dp)
                .imePadding(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(md_theme_light_primaryContainer.copy(alpha = 0.2f))
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📥", fontSize = 22.sp)
                        Column {
                            Text(
                                text = "Import Data Excel",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                            Text(
                                text = "Langkah $step dari 3",
                                style = MaterialTheme.typography.labelSmall,
                                color = industrial_gray
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.Black)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (i in 1..3) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (i <= step) md_theme_light_primaryContainer
                                    else md_theme_light_outlineVariant.copy(alpha = 0.5f)
                                )
                        )
                    }
                }

                HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.5f))

                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .weight(1f, fill = false)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (step) {
                        1 -> ImportStep1Content()
                        2 -> ImportStep2Content(onPickFile = onPickFile)
                        3 -> ImportStep3Content(fileName = selectedFileName ?: "file.xlsx")
                    }
                }

                HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 24.dp)
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step > 1) {
                        OutlinedButton(
                            onClick = { onNextStep(step - 1) },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, md_theme_light_outlineVariant),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Black)
                        ) {
                            Text("← Kembali", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, md_theme_light_outlineVariant),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Black)
                        ) {
                            Text("Batal", fontWeight = FontWeight.Bold)
                        }
                    }

                    when (step) {
                        1 -> {
                            Button(
                                onClick = { onNextStep(2) },
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = md_theme_light_primaryContainer,
                                    contentColor = md_theme_light_onPrimaryContainer
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                            ) {
                                Text("Lanjut →", fontWeight = FontWeight.Bold)
                            }
                        }
                        2 -> {
                            Button(
                                onClick = onPickFile,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = md_theme_light_primaryContainer,
                                    contentColor = md_theme_light_onPrimaryContainer
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                            ) {
                                Text("📂 Pilih File", fontWeight = FontWeight.Bold)
                            }
                        }
                        3 -> {
                            Button(
                                onClick = onImport,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = success_color,
                                    contentColor = Color.White
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                            ) {
                                Text("📥 Import Sekarang", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportStep1Content() {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = warning_color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, warning_color.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text("⚠️", fontSize = 18.sp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Perhatikan Format Excel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF7A5900)
                )
                Text(
                    text = "Pastikan file Excel (.xlsx) Anda memiliki 3 kolom wajib berikut agar import berhasil.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF7A5900),
                    lineHeight = 16.sp
                )
            }
        }
    }

    Text(
        text = "Kolom Wajib Diisi:",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
    )

    val columns = listOf(
        Triple("A", "NIK", "2023001"),
        Triple("B", "Nama Lengkap", "John Doe"),
        Triple("C", "Email / Username", "john@mail.com / john123"),
    )

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = surface_container_lowest,
        border = BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.6f))
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(md_theme_light_primaryContainer.copy(alpha = 0.15f))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text("Kolom", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(46.dp), color = industrial_gray)
                Text("Isi", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), color = industrial_gray)
                Text("Contoh", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), color = industrial_gray)
            }
            HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.5f))

            columns.forEachIndexed { index, (col, label, example) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (index % 2 == 0) Color.Transparent else bg_base)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = md_theme_light_primaryContainer.copy(alpha = 0.3f),
                        modifier = Modifier.width(30.dp)
                    ) {
                        Text(
                            text = col,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = md_theme_light_onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        fontSize = 12.sp
                    )
                    Text(
                        text = example,
                        style = MaterialTheme.typography.bodySmall,
                        color = md_theme_light_onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                if (index < columns.lastIndex) {
                    HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.3f))
                }
            }
        }
    }

    // Kolom opsional
    Text(
        text = "Kolom Opsional (D - J):",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
    )

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg_base,
        border = BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val optionalCols = listOf(
                "D — Jabatan (default: Karyawan)",
                "E — Password (default: 123456)",
                "F — Gaji/Hari (default: 0)",
                "G — Hari Kerja (default: Senin sampai Jumat)",
                "H — Jam Masuk (default: 08:00)",
                "I — Jam Keluar (default: 17:00)",
                "J — Role (default: KARYAWAN)"
            )
            optionalCols.forEach { item ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text("◦", fontSize = 12.sp, color = industrial_gray)
                    Text(
                        text = item,
                        style = MaterialTheme.typography.bodySmall,
                        color = industrial_gray,
                        lineHeight = 16.sp,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    // Catatan
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = md_theme_light_primaryContainer.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, md_theme_light_primaryContainer.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "📝 Catatan Penting:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = md_theme_light_onPrimaryContainer
            )
            val notes = listOf(
                "Baris pertama (header) akan dilewati saat import",
                "3 kolom pertama (NIK, Nama, Email) wajib diisi",
                "Kolom D-J boleh dikosongkan, akan diisi nilai default",
                "Jika email sudah ada, data akan diperbarui (update)",
                "Format file harus .xlsx (Excel)"
            )
            notes.forEach { note ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text("•", fontSize = 12.sp, color = md_theme_light_onPrimaryContainer)
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = industrial_gray,
                        lineHeight = 16.sp,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportStep2Content(onPickFile: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(md_theme_light_primaryContainer.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text("📄", fontSize = 40.sp)
        }

        Text(
            text = "Pilih File Excel",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = "Pilih file .xlsx yang sudah sesuai format pada langkah sebelumnya.",
            style = MaterialTheme.typography.bodyMedium,
            color = industrial_gray,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 16.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            onClick = onPickFile,
            shape = RoundedCornerShape(12.dp),
            color = bg_base,
            border = BorderStroke(
                2.dp,
                md_theme_light_outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("📂", fontSize = 32.sp)
                Text(
                    text = "Tap untuk memilih file",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = md_theme_light_onPrimaryContainer
                )
                Text(
                    text = "Format: .xlsx",
                    style = MaterialTheme.typography.labelSmall,
                    color = industrial_gray
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ImportStep3Content(fileName: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(success_color.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Text("✅", fontSize = 40.sp)
        }

        Text(
            text = "File Siap Diimport",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = surface_container_lowest,
            border = BorderStroke(1.dp, success_color.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(success_color.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("📊", fontSize = 22.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fileName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "File Excel (.xlsx)",
                        style = MaterialTheme.typography.labelSmall,
                        color = industrial_gray
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = success_color.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = "Siap",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = success_color,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Text(
            text = "Tekan \"Import Sekarang\" untuk memproses data karyawan dari file ini.",
            style = MaterialTheme.typography.bodyMedium,
            color = industrial_gray,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 16.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun EmployeeItem(
    employee: EmployeeDto,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit,
    onUploadFace: () -> Unit
) {
    val initials = employee.nama.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("")

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = surface_container_lowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .background(if (employee.isActive) success_color else md_theme_light_error)
            )
            Column(
                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(md_theme_light_primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!employee.fotoProfil.isNullOrEmpty()) {
                                coil.compose.AsyncImage(
                                    model = if (employee.fotoProfil.startsWith("http")) employee.fotoProfil else id.amr.poncaabsensi.data.api.ApiClient.BASE_URL.removeSuffix("/") + employee.fotoProfil,
                                    contentDescription = "Profile",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = md_theme_light_onPrimaryContainer,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        Column {
                            Text(
                                employee.nama,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                "${employee.nik} • ${employee.jabatan}" + if (employee.masterLokasi != null) " • [${employee.masterLokasi.tipe}] ${employee.masterLokasi.namaPlace}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = industrial_gray
                            )
                            Text(
                                employee.email,
                                style = MaterialTheme.typography.labelSmall,
                                color = md_theme_light_primary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (employee.isActive) success_color.copy(alpha = 0.1f) else md_theme_light_error.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = if (employee.isActive) "Aktif" else "Nonaktif",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (employee.isActive) success_color else md_theme_light_error,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = bg_base,
                    border = BorderStroke(0.5.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Jam Kerja", style = MaterialTheme.typography.labelSmall, color = industrial_gray)
                            Text(
                                "${employee.jamMasukKerja} - ${employee.jamKeluarKerja}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                        Box(modifier = Modifier.width(0.5.dp).fillMaxHeight().background(md_theme_light_outlineVariant.copy(alpha = 0.5f)))
                        Column(
                            modifier = Modifier.weight(1f).padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Gaji/Hari", style = MaterialTheme.typography.labelSmall, color = industrial_gray)
                            Text(
                                "Rp ${String.format(java.util.Locale.forLanguageTag("id-ID"), "%,d", employee.gajiPerhari)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = success_color,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isScannerItem = employee.role == "SCANNER" || employee.jabatan?.equals("Scanner", ignoreCase = true) == true
                    if (!isScannerItem) {
                        OutlinedButton(
                            onClick = onUploadFace,
                            modifier = Modifier.weight(1f).height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, md_theme_light_primary.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Person, contentDescription = "Face", modifier = Modifier.size(14.dp), tint = md_theme_light_primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Wajah", style = MaterialTheme.typography.labelSmall, color = md_theme_light_primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f).height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, md_theme_light_secondary.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(14.dp), tint = md_theme_light_secondary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", style = MaterialTheme.typography.labelSmall, color = md_theme_light_secondary, fontWeight = FontWeight.Bold)
                    }
                    if (employee.isActive) {
                        OutlinedButton(
                            onClick = onDelete,
                            modifier = Modifier.weight(1f).height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, md_theme_light_error.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Nonaktifkan", modifier = Modifier.size(14.dp), tint = md_theme_light_error)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Nonaktifkan", style = MaterialTheme.typography.labelSmall, color = md_theme_light_error, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    } else {
                        Button(
                            onClick = onRestore,
                            modifier = Modifier.weight(1f).height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = success_color),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Aktifkan", modifier = Modifier.size(14.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Aktifkan Kembali", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmployeeDialog(
    employee: EmployeeDto? = null,
    viewModel: AdminEmployeeViewModel,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String?, Boolean, Int, String, String, String, Int?) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val securityManager = remember { id.amr.poncaabsensi.data.local.SecurityManager(context) }
    var lokasiList by remember { mutableStateOf<List<MasterLokasiDto>>(emptyList()) }
    var selectedLokasiId by remember { mutableStateOf(employee?.masterLokasiId) }

    val nextNik by viewModel.nextNik.collectAsState()
    var nik by remember { mutableStateOf(employee?.nik ?: "") }

    LaunchedEffect(Unit) {
        if (employee == null) {
            viewModel.fetchNextNik()
        }
        try {
            val token = securityManager.getToken() ?: ""
            val res = id.amr.poncaabsensi.data.api.ApiClient.getClient(context).getLokasis("Bearer $token")
            if (res.isSuccessful) {
                lokasiList = res.body()?.data ?: emptyList()
            }
        } catch (_: Exception) {
            // Ignore
        }
    }

    LaunchedEffect(nextNik) {
        if (employee == null && nextNik != null) {
            nik = nextNik!!
        }
    }
    var nama by remember { mutableStateOf(employee?.nama ?: "") }
    var email by remember { mutableStateOf(employee?.email ?: "") }
    var jabatan by remember { mutableStateOf(employee?.jabatan ?: "") }
    var password by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(employee?.isActive ?: true) }
    var gajiPerhari by remember { mutableStateOf(employee?.gajiPerhari?.toString() ?: "0") }
    var hariKerja by remember { mutableStateOf(employee?.hariKerja ?: "Senin sampai Sabtu") }
    var jamMasuk by remember { mutableStateOf(employee?.jamMasukKerja ?: "08:00") }
    var jamKeluar by remember { mutableStateOf(employee?.jamKeluarKerja ?: "17:00") }

    var passwordVisible by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f)
                .padding(vertical = 8.dp)
                .imePadding(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(md_theme_light_primaryContainer.copy(alpha = 0.2f))
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(md_theme_light_primaryContainer.copy(alpha = 0.4f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (employee == null) "➕" else "✏️", fontSize = 20.sp)
                        }
                        Column {
                            Text(
                                text = if (employee == null) "Tambah Karyawan" else "Edit Karyawan",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                            Text(
                                text = if (employee == null) "Isi data karyawan baru" else "Perbarui data karyawan",
                                style = MaterialTheme.typography.labelSmall,
                                color = industrial_gray
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.Black)
                    }
                }

                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                        .weight(1f, fill = false)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val isScannerForm = jabatan.equals("Scanner", ignoreCase = true)

                    // Section: Informasi Dasar
                    SectionHeader(icon = if (isScannerForm) "📷" else "👤", title = if (isScannerForm) "Informasi Akun Scanner" else "Informasi Dasar")

                    if (isScannerForm) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = md_theme_light_primaryContainer.copy(alpha = 0.15f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("💡", fontSize = 16.sp)
                                Text(
                                    text = "Akun Role Scanner khusus untuk alat pemindai absensi lokasi pabrik/outlet. Cukup isi Email/Username, Password, dan Lokasi Penugasan.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = industrial_gray
                                )
                            }
                        }
                    }

                    FormField(label = "Nomor Induk Karyawan (NIK)", value = nik, onValueChange = { nik = it }, placeholder = "NIK Otomatis", enabled = false)
                    FormField(label = "Nama Lengkap", value = nama, onValueChange = { nama = it }, placeholder = if (isScannerForm) "Nama Scanner (Opsional - default nama lokasi)" else "Masukkan nama lengkap")
                    FormField(label = "Email / Username", value = email, onValueChange = { email = it }, placeholder = "Email atau username (misal: scanner_pabrik1)", keyboardType = KeyboardType.Text)

                    // Jabatan dropdown
                    PoncaSelectBox(
                        label = "Jabatan / Role",
                        value = jabatan,
                        placeholder = "Pilih Jabatan",
                        options = listOf("Karyawan", "Saller", "admin", "Scanner"),
                        onOptionSelected = { jabatan = it }
                    )

                    // Lokasi Penugasan dropdown
                    val selectedLokasiObj = lokasiList.find { it.id == selectedLokasiId }
                    PoncaSelectBox(
                        label = "Lokasi Penugasan (Pabrik / Outlet)",
                        value = selectedLokasiObj?.let { "[${it.tipe}] ${it.namaPlace}" } ?: "",
                        placeholder = "Pilih Lokasi Penugasan",
                        options = lokasiList.map { "[${it.tipe}] ${it.namaPlace}" },
                        onOptionSelected = { selected ->
                            selectedLokasiId = lokasiList.find { "[${it.tipe}] ${it.namaPlace}" == selected }?.id
                        }
                    )

                    HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.4f))

                    // Section: Status Akun
                    SectionHeader(icon = "🛡️", title = "Status Akun")

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isActive) success_color.copy(alpha = 0.08f) else md_theme_light_error.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, if (isActive) success_color.copy(alpha = 0.3f) else md_theme_light_error.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isActive) "Status: AKUN AKTIF" else "Status: AKUN NONAKTIF",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActive) success_color else md_theme_light_error
                                )
                                Text(
                                    text = if (isActive) "Akun dapat digunakan untuk memindai absensi" else "Akun tidak dapat digunakan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = industrial_gray
                                )
                            }
                            Switch(
                                checked = isActive,
                                onCheckedChange = { isActive = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = success_color,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = md_theme_light_error
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.4f))

                    // Section: Keamanan
                    SectionHeader(icon = "🔒", title = "Keamanan")

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (employee == null) "Password Login" else "Reset Password (Kosongkan jika tidak diubah)",
                            style = MaterialTheme.typography.labelMedium,
                            color = industrial_gray,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = { Text(if (employee == null) "••••••••••" else "Masukkan password baru jika lupa", color = Color.Gray, fontSize = 14.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(10.dp),
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                val image = if (passwordVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(imageVector = image, contentDescription = "Toggle password visibility", tint = Color.Gray)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = md_theme_light_outlineVariant,
                                focusedBorderColor = md_theme_light_primaryContainer
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
                        )
                    }

                    if (!isScannerForm) {
                        HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.4f))

                        // Section: Pengaturan Kerja
                        SectionHeader(icon = "⏰", title = "Pengaturan Kerja")

                        FormField(label = "Gaji Perhari (Rp)", value = gajiPerhari, onValueChange = { gajiPerhari = it }, placeholder = "0", keyboardType = KeyboardType.Number)

                        // Hari Kerja dropdown
                        PoncaSelectBox(
                            label = "Hari Masuk",
                            value = hariKerja,
                            placeholder = "Pilih Hari Masuk",
                            options = listOf("Senin sampai Sabtu", "Senin sampai Jumat"),
                            onOptionSelected = { hariKerja = it }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                PoncaTimePicker(
                                    label = "Jam Masuk",
                                    value = jamMasuk,
                                    onValueChange = { jamMasuk = it }
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                PoncaTimePicker(
                                    label = "Jam Keluar",
                                    value = jamKeluar,
                                    onValueChange = { jamKeluar = it }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    var isSubmitting by remember { mutableStateOf(false) }

                    // Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .navigationBarsPadding(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isSubmitting,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, md_theme_light_outlineVariant),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Black)
                        ) {
                            Text("Batal", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                if (!isSubmitting) {
                                    isSubmitting = true
                                    val finalNama = if (nama.isBlank() && isScannerForm) {
                                        val locName = selectedLokasiObj?.namaPlace ?: "Pabrik"
                                        "Scanner $locName"
                                    } else nama

                                    val gajiInt = if (isScannerForm) 0 else (gajiPerhari.toIntOrNull() ?: 0)
                                    onSave(nik, finalNama, email, jabatan, password, isActive, gajiInt, hariKerja, jamMasuk, jamKeluar, selectedLokasiId)
                                }
                            },
                            enabled = !isSubmitting,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = md_theme_light_primaryContainer,
                                contentColor = md_theme_light_onPrimaryContainer
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = md_theme_light_onPrimaryContainer,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("💾 Simpan", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: String, title: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(md_theme_light_primaryContainer.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(icon, fontSize = 14.sp)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = industrial_gray, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            placeholder = { Text(placeholder, color = Color.Gray, fontSize = 14.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = md_theme_light_outlineVariant,
                focusedBorderColor = md_theme_light_primaryContainer,
                disabledBorderColor = md_theme_light_outlineVariant.copy(alpha = 0.5f),
                disabledTextColor = Color.Gray,
                disabledContainerColor = Color(0xFFF1F1F1)
            ),
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
        )
    }
}

// ============================================================
// PoncaSelectBox — Styled dropdown sesuai design system Ponca
// ============================================================
@Composable
private fun PoncaSelectBox(
    label: String,
    value: String,
    placeholder: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val arrowAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "arrow_rotation"
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = industrial_gray,
            fontWeight = FontWeight.SemiBold
        )

        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = { expanded = !expanded },
                shape = RoundedCornerShape(10.dp),
                color = surface_container_lowest,
                border = BorderStroke(
                    width = if (expanded) 1.5.dp else 1.dp,
                    color = if (expanded) md_theme_light_primaryContainer else md_theme_light_outlineVariant
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = value.ifBlank { placeholder },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (value.isBlank()) Color.Gray else MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Dropdown arrow",
                        tint = if (expanded) md_theme_light_primaryContainer else industrial_gray,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(arrowAngle)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .background(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                options.forEach { option ->
                    val isSelected = option == value
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) md_theme_light_primary else MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = md_theme_light_primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.size(18.dp))
                            }
                        },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        },
                        colors = MenuDefaults.itemColors(
                            textColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.background(
                            if (isSelected) md_theme_light_primaryContainer.copy(alpha = 0.08f)
                            else Color.Transparent
                        )
                    )
                }
            }
        }
    }
}

// ============================================================
// PoncaTimePicker — Time picker sesuai design system Ponca
// ============================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PoncaTimePicker(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    // Parse HH:mm
    val parts = value.split(":")
    val initHour = parts.getOrNull(0)?.toIntOrNull() ?: 8
    val initMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0

    val timePickerState = rememberTimePickerState(
        initialHour = initHour,
        initialMinute = initMinute,
        is24Hour = true
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = industrial_gray,
            fontWeight = FontWeight.SemiBold
        )

        Surface(
            onClick = { showDialog = true },
            shape = RoundedCornerShape(10.dp),
            color = surface_container_lowest,
            border = BorderStroke(
                width = 1.dp,
                color = md_theme_light_outlineVariant
            ),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value.ifBlank { "--:--" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (value.isBlank()) Color.Gray else MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = "Pilih waktu",
                    tint = md_theme_light_primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showDialog) {
        Dialog(
            onDismissRequest = { showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .wrapContentHeight(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(md_theme_light_primaryContainer.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = md_theme_light_primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Format 24 jam",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = industrial_gray
                                )
                            }
                        }
                        IconButton(
                            onClick = { showDialog = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = industrial_gray
                            )
                        }
                    }

                    HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.5f))

                    // Time Picker
                    TimePicker(
                        state = timePickerState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = surface_container_low,
                            selectorColor = md_theme_light_primary,
                            containerColor = Color.White,
                            periodSelectorSelectedContainerColor = md_theme_light_primaryContainer,
                            periodSelectorSelectedContentColor = md_theme_light_onPrimaryContainer,
                            timeSelectorSelectedContainerColor = md_theme_light_primaryContainer,
                            timeSelectorSelectedContentColor = md_theme_light_onPrimaryContainer
                        )
                    )

                    HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.5f))

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDialog = false },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp, md_theme_light_outlineVariant
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = industrial_gray
                            )
                        ) {
                            Text("Batal", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val h = timePickerState.hour.toString().padStart(2, '0')
                                val m = timePickerState.minute.toString().padStart(2, '0')
                                onValueChange("$h:$m")
                                showDialog = false
                            },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = md_theme_light_primaryContainer,
                                contentColor = md_theme_light_onPrimaryContainer
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            Text("Pilih", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
