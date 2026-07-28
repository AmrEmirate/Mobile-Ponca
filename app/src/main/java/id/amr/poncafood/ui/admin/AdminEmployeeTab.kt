package id.amr.poncafood.ui.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.amr.poncafood.data.api.EmployeeDto
import id.amr.poncafood.ui.theme.*
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale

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

    val excelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.importExcel(it) }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val inputStream = context.contentResolver.openInputStream(it)
            val bytes = inputStream?.readBytes()
            inputStream?.close()
            if (bytes != null) {
                val base64Image = "data:image/jpeg;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                employeeToUploadFace?.let { emp ->
                    viewModel.uploadFaceReference(emp.id, base64Image)
                }
            }
            employeeToUploadFace = null
        }
    }

    LaunchedEffect(Unit) {
        viewModel.fetchEmployees()
    }

    val filteredEmployees = if (searchQuery.isBlank()) employees
    else employees.filter {
        it.nama.contains(searchQuery, ignoreCase = true) ||
        it.nik.contains(searchQuery, ignoreCase = true) ||
        it.email.contains(searchQuery, ignoreCase = true)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surface_container_lowest,
                    shadowElevation = 1.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        Box(modifier = Modifier.fillMaxHeight().width(4.dp).background(md_theme_light_primaryContainer))
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("👥", fontSize = 16.sp)
                            Text(
                                "${employees.size}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Total Karyawan", style = MaterialTheme.typography.labelSmall, color = industrial_gray)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surface_container_lowest,
                    shadowElevation = 1.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        Box(modifier = Modifier.fillMaxHeight().width(4.dp).background(success_color))
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("✅", fontSize = 16.sp)
                            Text(
                                "${employees.count { it.isActive }}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Aktif", style = MaterialTheme.typography.labelSmall, color = industrial_gray)
                        }
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama, NIK, atau email...", style = MaterialTheme.typography.bodyMedium, color = industrial_gray) },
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

            // Action buttons row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { excelPickerLauncher.launch("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet") },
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

            if (isLoading && employees.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = md_theme_light_primaryContainer)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredEmployees) { employee ->
                        EmployeeItem(
                            employee = employee,
                            onEdit = { employeeToEdit = employee },
                            onDelete = { employeeToDelete = employee },
                            onUploadFace = {
                                employeeToUploadFace = employee
                                imagePickerLauncher.launch("image/*")
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        EmployeeDialog(
            onDismiss = { showAddDialog = false },
            onSave = { nik, nama, email, jabatan, pwd, gaji, hari, jMasuk, jKeluar ->
                val finalPwd = if (pwd.isNullOrBlank()) "PoncaAbsensi001" else pwd!!
                viewModel.createEmployee(nik, nama, email, jabatan, finalPwd, gaji, hari, jMasuk, jKeluar)
                showAddDialog = false
            }
        )
    }

    if (employeeToEdit != null) {
        EmployeeDialog(
            employee = employeeToEdit,
            onDismiss = { employeeToEdit = null },
            onSave = { nik, nama, email, jabatan, pwd, gaji, hari, jMasuk, jKeluar ->
                val finalPwd = if (pwd.isNullOrBlank()) null else pwd
                viewModel.updateEmployee(employeeToEdit!!.id, nik, nama, email, jabatan, employeeToEdit!!.isActive, finalPwd, gaji, hari, jMasuk, jKeluar)
                employeeToEdit = null
            }
        )
    }

    if (errorMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearMessages() },
            title = { Text("Error") },
            text = { Text(errorMessage!!) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearMessages() }) {
                    Text("OK")
                }
            }
        )
    }

    if (employeeToDelete != null) {
        AlertDialog(
            onDismissRequest = { employeeToDelete = null },
            title = { Text("Konfirmasi Hapus") },
            text = { Text("Apakah Anda yakin ingin menghapus ${employeeToDelete?.nama}? Tindakan ini tidak dapat dibatalkan (data akan di-soft delete jika memiliki riwayat).") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteEmployee(employeeToDelete!!.id)
                    employeeToDelete = null
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { employeeToDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }

    if (successMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearMessages() },
            title = { Text("Sukses ✅", fontWeight = FontWeight.Bold) },
            text = { Text(successMessage!!) },
            confirmButton = { TextButton(onClick = { viewModel.clearMessages() }) { Text("OK") } },
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
fun EmployeeItem(
    employee: EmployeeDto,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onUploadFace: () -> Unit
) {
    val initials = employee.nama.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("")

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = surface_container_lowest,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Left color bar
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
                // Top row: avatar + info + status badge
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
                                    model = if (employee.fotoProfil.startsWith("http")) employee.fotoProfil else id.amr.poncafood.data.api.ApiClient.BASE_URL.removeSuffix("/") + employee.fotoProfil,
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
                                "${employee.nik} • ${employee.jabatan}",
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

                    // Status badge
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

                // Work info row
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
                                "Rp ${String.format("%,d", employee.gajiPerhari)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = success_color,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // Action buttons row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onUploadFace,
                        modifier = Modifier.weight(1f).height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_primary.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = "Face", modifier = Modifier.size(14.dp), tint = md_theme_light_primary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Wajah", style = MaterialTheme.typography.labelSmall, color = md_theme_light_primary, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f).height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_secondary.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(14.dp), tint = md_theme_light_secondary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", style = MaterialTheme.typography.labelSmall, color = md_theme_light_secondary, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.weight(1f).height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_error.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(14.dp), tint = md_theme_light_error)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hapus", style = MaterialTheme.typography.labelSmall, color = md_theme_light_error, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun EmployeeDialog(
    employee: EmployeeDto? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String?, Int, String, String, String) -> Unit
) {
    var nik by remember { mutableStateOf(employee?.nik ?: "") }
    var nama by remember { mutableStateOf(employee?.nama ?: "") }
    var email by remember { mutableStateOf(employee?.email ?: "") }
    var jabatan by remember { mutableStateOf(employee?.jabatan ?: "") }
    var password by remember { mutableStateOf("") }
    var gajiPerhari by remember { mutableStateOf(employee?.gajiPerhari?.toString() ?: "0") }
    var hariKerja by remember { mutableStateOf(employee?.hariKerja ?: "Senin sampai Sabtu") }
    var jamMasuk by remember { mutableStateOf(employee?.jamMasukKerja ?: "08:00") }
    var jamKeluar by remember { mutableStateOf(employee?.jamKeluarKerja ?: "17:00") }

    var passwordVisible by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(16.dp)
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (employee == null) "➕" else "✏️", fontSize = 20.sp)
                        Text(
                            text = if (employee == null) "Tambah Karyawan" else "Edit Karyawan",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.Black)
                    }
                }

                val scrollState = androidx.compose.foundation.rememberScrollState()
                Column(
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                        .weight(1f, fill = false)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // NIK
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Nomor Induk Karyawan (NIK)", style = MaterialTheme.typography.labelMedium, color = industrial_gray, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = nik,
                            onValueChange = { nik = it },
                            placeholder = { Text("Contoh: 2023001", color = Color.Gray, fontSize = 14.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = md_theme_light_outlineVariant,
                                focusedBorderColor = md_theme_light_primaryContainer
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
                        )
                    }

                    // Nama Lengkap
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Nama Lengkap", style = MaterialTheme.typography.labelMedium, color = industrial_gray, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = nama,
                            onValueChange = { nama = it },
                            placeholder = { Text("Masukkan nama lengkap", color = Color.Gray, fontSize = 14.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = md_theme_light_outlineVariant,
                                focusedBorderColor = md_theme_light_primaryContainer
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
                        )
                    }

                    // Email
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Email", style = MaterialTheme.typography.labelMedium, color = industrial_gray, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            placeholder = { Text("nama@gmail.com", color = Color.Gray, fontSize = 14.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(10.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = md_theme_light_outlineVariant,
                                focusedBorderColor = md_theme_light_primaryContainer
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
                        )
                    }

                    // Jabatan
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Jabatan", style = MaterialTheme.typography.labelMedium, color = industrial_gray, fontWeight = FontWeight.SemiBold)
                        var expanded by remember { mutableStateOf(false) }
                        val jabatanOptions = listOf("admin", "Karyawan")
                        
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = jabatan,
                                onValueChange = {},
                                readOnly = true,
                                placeholder = { Text("Pilih Jabatan", color = Color.Gray, fontSize = 14.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(10.dp),
                                trailingIcon = {
                                    IconButton(onClick = { expanded = !expanded }) {
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Dropdown", tint = Color.Gray)
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = md_theme_light_outlineVariant,
                                    focusedBorderColor = md_theme_light_primaryContainer
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
                            )
                            Box(modifier = Modifier.matchParentSize().clickable { expanded = true })
                            
                            androidx.compose.material3.DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                modifier = Modifier.fillMaxWidth(0.85f).background(Color.White)
                            ) {
                                jabatanOptions.forEach { option ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            jabatan = option
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Password
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Password (Default)", style = MaterialTheme.typography.labelMedium, color = industrial_gray, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = { Text("••••••••••", color = Color.Gray, fontSize = 14.sp) },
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
                        Text(
                            text = "*Password default dapat diubah oleh karyawan setelah login pertama.",
                            fontSize = 10.sp,
                            color = Color(0xFF888888),
                            lineHeight = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    // Gaji Perhari
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Gaji Perhari (Rp)", style = MaterialTheme.typography.labelMedium, color = industrial_gray, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = gajiPerhari,
                            onValueChange = { gajiPerhari = it },
                            placeholder = { Text("0", color = Color.Gray, fontSize = 14.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = md_theme_light_outlineVariant,
                                focusedBorderColor = md_theme_light_primaryContainer
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
                        )
                    }

                    // Hari Kerja
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Hari Masuk", style = MaterialTheme.typography.labelMedium, color = industrial_gray, fontWeight = FontWeight.SemiBold)
                        var expandedHari by remember { mutableStateOf(false) }
                        val hariOptions = listOf("Senin sampai Sabtu", "Senin sampai Jumat")
                        
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = hariKerja,
                                onValueChange = {},
                                readOnly = true,
                                placeholder = { Text("Pilih Hari Masuk", color = Color.Gray, fontSize = 14.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(10.dp),
                                trailingIcon = {
                                    IconButton(onClick = { expandedHari = !expandedHari }) {
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Dropdown", tint = Color.Gray)
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = md_theme_light_outlineVariant,
                                    focusedBorderColor = md_theme_light_primaryContainer
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
                            )
                            Box(modifier = Modifier.matchParentSize().clickable { expandedHari = true })
                            
                            androidx.compose.material3.DropdownMenu(
                                expanded = expandedHari,
                                onDismissRequest = { expandedHari = false },
                                modifier = Modifier.fillMaxWidth(0.85f).background(Color.White)
                            ) {
                                hariOptions.forEach { option ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            hariKerja = option
                                            expandedHari = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Jam Masuk
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Jam Masuk", style = MaterialTheme.typography.labelMedium, color = industrial_gray, fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(
                                value = jamMasuk,
                                onValueChange = { jamMasuk = it },
                                placeholder = { Text("08:00", color = Color.Gray, fontSize = 14.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = md_theme_light_outlineVariant,
                                    focusedBorderColor = md_theme_light_primaryContainer
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
                            )
                        }

                        // Jam Keluar
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Jam Keluar", style = MaterialTheme.typography.labelMedium, color = industrial_gray, fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(
                                value = jamKeluar,
                                onValueChange = { jamKeluar = it },
                                placeholder = { Text("17:00", color = Color.Gray, fontSize = 14.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = md_theme_light_outlineVariant,
                                    focusedBorderColor = md_theme_light_primaryContainer
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Black)
                        ) {
                            Text("Batal", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val gajiInt = gajiPerhari.toIntOrNull() ?: 0
                                onSave(nik, nama, email, jabatan, password, gajiInt, hariKerja, jamMasuk, jamKeluar)
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = md_theme_light_primaryContainer,
                                contentColor = md_theme_light_onPrimaryContainer
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            Text("💾 Simpan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
