package id.amr.poncaabsensi.ui.admin

import androidx.compose.foundation.BorderStroke

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import id.amr.poncaabsensi.ui.components.PoncaTopBar
import id.amr.poncaabsensi.ui.theme.*

import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Circle as MapCircle
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.MapUiSettings
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng

import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import id.amr.poncaabsensi.data.local.SecurityManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminGeofencingScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val securityManager = remember { SecurityManager(context) }
    val viewModel: AdminReportViewModel = viewModel(
        factory = AdminReportViewModel.Factory(securityManager, context)
    )
    val locationTracker = remember { id.amr.poncaabsensi.data.local.LocationTracker(context) }
    val coroutineScope = rememberCoroutineScope()
    val dashboardViewModel: id.amr.poncaabsensi.ui.dashboard.DashboardViewModel = viewModel()
    val profile by dashboardViewModel.profileState.collectAsState()

    val geofence by viewModel.geofence.collectAsState()
    val error by viewModel.error.collectAsState()

    var latitude by remember(geofence) { mutableStateOf(geofence.latitude.toString()) }
    var longitude by remember(geofence) { mutableStateOf(geofence.longitude.toString()) }
    var radius by remember(geofence) { mutableFloatStateOf(geofence.radius) }
    var radiusText by remember(geofence) { mutableStateOf(geofence.radius.toInt().toString()) }
    var namaPlaceState by remember(geofence) { mutableStateOf(geofence.namaPlace ?: "") }
    var timezoneState by remember(geofence) { mutableStateOf(geofence.timezone ?: "Asia/Jakarta") }

    val lokasiList by viewModel.lokasiList.collectAsState()
    var selectedLokasiId by remember { mutableStateOf<Int?>(null) }
    var showAddLokasiDialog by remember { mutableStateOf(false) }

    var newNamaPlace by remember { mutableStateOf("") }
    var newTipe by remember { mutableStateOf("OUTLET") }
    var newAlamat by remember { mutableStateOf("") }
    var newTimezone by remember { mutableStateOf("Asia/Jakarta") }

    LaunchedEffect(Unit) {
        viewModel.fetchLokasis()
        viewModel.fetchGeofence()
        val token = securityManager.getToken() ?: ""
        if (token.isNotEmpty()) {
            dashboardViewModel.loadProfile(token)
        }
    }

    LaunchedEffect(lokasiList) {
        if (lokasiList.isNotEmpty() && selectedLokasiId == null) {
            selectedLokasiId = lokasiList.first().id
            val first = lokasiList.first()
            namaPlaceState = first.namaPlace
            latitude = first.latitude.toString()
            longitude = first.longitude.toString()
            radius = first.radius
            radiusText = first.radius.toInt().toString()
            timezoneState = first.timezone
        }
    }

    LaunchedEffect(error) {
        error?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    if (showAddLokasiDialog) {
        AlertDialog(
            onDismissRequest = { showAddLokasiDialog = false },
            title = { Text("Tambah Pabrik / Outlet Baru", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newNamaPlace,
                        onValueChange = { newNamaPlace = it },
                        label = { Text("Nama Lokasi (e.g. Outlet Depok)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Text("Tipe Lokasi:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = newTipe == "OUTLET",
                            onClick = { newTipe = "OUTLET" },
                            label = { Text("OUTLET") }
                        )
                        FilterChip(
                            selected = newTipe == "PABRIK",
                            onClick = { newTipe = "PABRIK" },
                            label = { Text("PABRIK") }
                        )
                        FilterChip(
                            selected = newTipe == "AREA_PEMASARAN",
                            onClick = { newTipe = "AREA_PEMASARAN" },
                            label = { Text("PEMASARAN") }
                        )
                    }
                    Text("Zona Waktu (Timezone):", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = newTimezone == "Asia/Jakarta",
                            onClick = { newTimezone = "Asia/Jakarta" },
                            label = { Text("WIB") }
                        )
                        FilterChip(
                            selected = newTimezone == "Asia/Makassar",
                            onClick = { newTimezone = "Asia/Makassar" },
                            label = { Text("WITA") }
                        )
                        FilterChip(
                            selected = newTimezone == "Asia/Jayapura",
                            onClick = { newTimezone = "Asia/Jayapura" },
                            label = { Text("WIT") }
                        )
                    }
                    OutlinedTextField(
                        value = newAlamat,
                        onValueChange = { newAlamat = it },
                        label = { Text("Alamat (Opsional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                var isSubmittingLocation by remember { mutableStateOf(false) }

                Button(
                    onClick = {
                        if (!isSubmittingLocation) {
                            if (newNamaPlace.isBlank()) {
                                android.widget.Toast.makeText(context, "Nama lokasi wajib diisi", android.widget.Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            isSubmittingLocation = true
                            val currentLat = latitude.toDoubleOrNull() ?: -6.200000
                            val currentLng = longitude.toDoubleOrNull() ?: 106.816667
                            viewModel.createLokasi(newNamaPlace, newTipe, newAlamat, currentLat, currentLng, radius, newTimezone) {
                                isSubmittingLocation = false
                                android.widget.Toast.makeText(context, "Lokasi baru berhasil dibuat!", android.widget.Toast.LENGTH_SHORT).show()
                                showAddLokasiDialog = false
                                newNamaPlace = ""
                                newAlamat = ""
                            }
                        }
                    },
                    enabled = !isSubmittingLocation
                ) {
                    if (isSubmittingLocation) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Simpan")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddLokasiDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            PoncaTopBar(
                showNotification = true,
                showProfile = true,
                profilePhotoUrl = profile?.fotoProfil
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .background(bg_base)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Column {
                    Text(
                        text = "Office Location & Geofencing",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Configure valid attendance perimeter for factories & outlets.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = md_theme_light_onSurfaceVariant
                    )
                }

                // Dropdown Selector Pilih / Tambah Lokasi
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surface_container_lowest,
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, md_theme_light_outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Pilih Outlet / Pabrik:",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = { showAddLokasiDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = md_theme_light_secondary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("+ Tambah Lokasi", fontSize = 13.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        var dropdownExpanded by remember { mutableStateOf(false) }
                        val selectedLokasi = lokasiList.find { it.id == selectedLokasiId }

                        ExposedDropdownMenuBox(
                            expanded = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedLokasi?.let { "[${it.tipe}] ${it.namaPlace}" } ?: "Pilih Lokasi...",
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                lokasiList.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text("[${item.tipe}] ${item.namaPlace}") },
                                        onClick = {
                                            selectedLokasiId = item.id
                                            namaPlaceState = item.namaPlace
                                            latitude = item.latitude.toString()
                                            longitude = item.longitude.toString()
                                            radius = item.radius
                                            radiusText = item.radius.toInt().toString()
                                            viewModel.fetchGeofence(item.id)
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            geofence.let {
                                namaPlaceState = it.namaPlace ?: ""
                                latitude = it.latitude.toString()
                                longitude = it.longitude.toString()
                                radius = it.radius
                                radiusText = it.radius.toInt().toString()
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(2.dp, md_theme_light_secondary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = md_theme_light_secondary)
                    ) {
                        Text("🔄", fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset", style = MaterialTheme.typography.titleLarge, color = md_theme_light_secondary)
                    }
                    var isSavingGeofence by remember { mutableStateOf(false) }

                    Button(
                        onClick = {
                            if (!isSavingGeofence) {
                                val lat = latitude.trim().replace(',', '.').toDoubleOrNull()
                                val lng = longitude.trim().replace(',', '.').toDoubleOrNull()

                                if (lat == null || lng == null) {
                                    android.widget.Toast.makeText(context, "Koordinat Latitude dan Longitude tidak valid", android.widget.Toast.LENGTH_SHORT).show()
                                    return@Button
                                }

                                isSavingGeofence = true
                                viewModel.updateGeofence(
                                    id = selectedLokasiId,
                                    namaPlace = namaPlaceState.ifBlank { null },
                                    latitude = lat,
                                    longitude = lng,
                                    radius = radius,
                                    timezone = timezoneState
                                ) {
                                    isSavingGeofence = false
                                    android.widget.Toast.makeText(context, "Pengaturan lokasi & geofence berhasil disimpan!", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = !isSavingGeofence,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = md_theme_light_primaryContainer,
                            contentColor = md_theme_light_onPrimaryFixed
                        )
                    ) {
                        if (isSavingGeofence) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = md_theme_light_onPrimaryFixed, strokeWidth = 2.dp)
                        } else {
                            Text("💾", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }

                // Map View
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surface_container_lowest,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, md_theme_light_outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    val lat = latitude.toDoubleOrNull() ?: -6.3351622
                    val lng = longitude.toDoubleOrNull() ?: 106.7692376
                    val centerLatLng = LatLng(lat, lng)

                    val cameraPositionState = rememberCameraPositionState {
                        position = CameraPosition.fromLatLngZoom(centerLatLng, 16f)
                    }

                    // Update camera when coordinates change
                    LaunchedEffect(centerLatLng) {
                        cameraPositionState.position = CameraPosition.fromLatLngZoom(centerLatLng, 16f)
                    }

                    val markerState = remember(centerLatLng) { MarkerState(position = centerLatLng) }
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        uiSettings = MapUiSettings(zoomControlsEnabled = true)
                    ) {
                        Marker(
                            state = markerState,
                            title = namaPlaceState.ifBlank { geofence.namaPlace ?: "Office" }
                        )
                        MapCircle(
                            center = centerLatLng,
                            radius = radius.toDouble(),
                            fillColor = Color(0x334CAF50),
                            strokeColor = Color(0xFF4CAF50),
                            strokeWidth = 2f
                        )
                    }
                }

                // Center Point Settings
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surface_container_lowest,
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, md_theme_light_outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(md_theme_light_primaryContainer.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("📍", fontSize = 18.sp)
                            }
                            Text(
                                text = "Center Point & Nama Lokasi",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Nama Lokasi
                        Text(
                            text = "Nama Lokasi / Pabrik / Outlet",
                            style = MaterialTheme.typography.labelMedium,
                            color = md_theme_light_onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = namaPlaceState,
                            onValueChange = { namaPlaceState = it },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = md_theme_light_primaryContainer,
                                unfocusedBorderColor = md_theme_light_outlineVariant
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Timezone Selector
                        Text(
                            text = "Zona Waktu Pabrik (Timezone)",
                            style = MaterialTheme.typography.labelMedium,
                            color = md_theme_light_onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = timezoneState == "Asia/Jakarta",
                                onClick = { timezoneState = "Asia/Jakarta" },
                                label = { Text("WIB") }
                            )
                            FilterChip(
                                selected = timezoneState == "Asia/Makassar",
                                onClick = { timezoneState = "Asia/Makassar" },
                                label = { Text("WITA") }
                            )
                            FilterChip(
                                selected = timezoneState == "Asia/Jayapura",
                                onClick = { timezoneState = "Asia/Jayapura" },
                                label = { Text("WIT") }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Latitude
                        Text(
                            text = "Latitude",
                            style = MaterialTheme.typography.labelMedium,
                            color = md_theme_light_onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = latitude,
                            onValueChange = { latitude = it },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = md_theme_light_primaryContainer,
                                unfocusedBorderColor = md_theme_light_outlineVariant
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Longitude
                        Text(
                            text = "Longitude",
                            style = MaterialTheme.typography.labelMedium,
                            color = md_theme_light_onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = longitude,
                            onValueChange = { longitude = it },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = md_theme_light_primaryContainer,
                                unfocusedBorderColor = md_theme_light_outlineVariant
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    val loc = locationTracker.getCurrentLocation()
                                    if (loc != null) {
                                        latitude = loc.latitude.toString()
                                        longitude = loc.longitude.toString()
                                    } else {
                                        android.widget.Toast.makeText(context, "Gagal mendapatkan lokasi", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(2.dp, md_theme_light_outlineVariant)
                        ) {
                            Text("📍", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Use Current Location",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Allowed Radius Settings
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surface_container_lowest,
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, md_theme_light_outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(md_theme_light_secondary.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("📡", fontSize = 18.sp)
                            }
                            Text(
                                text = "Allowed Radius",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Radius editable text field & meter label
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = radiusText,
                                onValueChange = { input ->
                                    val filtered = input.filter { char -> char.isDigit() }
                                    radiusText = filtered
                                    val parsed = filtered.toFloatOrNull()
                                    if (parsed != null) {
                                        radius = parsed.coerceIn(1f, 10000f)
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.width(160.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = md_theme_light_primaryContainer,
                                    unfocusedBorderColor = md_theme_light_outlineVariant
                                )
                            )
                            Text(
                                text = "Meters",
                                style = MaterialTheme.typography.headlineSmall,
                                color = md_theme_light_onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Slider
                        Slider(
                            value = radius.coerceIn(1f, 5000f),
                            onValueChange = {
                                radius = it
                                radiusText = it.toInt().toString()
                            },
                            valueRange = 1f..5000f,
                            modifier = Modifier.fillMaxWidth(),
                            colors = SliderDefaults.colors(
                                thumbColor = md_theme_light_primaryContainer,
                                activeTrackColor = md_theme_light_primaryContainer,
                                inactiveTrackColor = md_theme_light_surfaceVariant
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("1m", style = MaterialTheme.typography.labelSmall, color = md_theme_light_onSurfaceVariant)
                            Text("5000m (5km)", style = MaterialTheme.typography.labelSmall, color = md_theme_light_onSurfaceVariant)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Warning info box
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = warning_color.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, warning_color.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("⚠️", fontSize = 16.sp)
                                Text(
                                    text = "Radius di atas 50m mungkin dapat disalahgunakan karyawan untuk absen dari luar gerbang pabrik.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 13.sp,
                                    color = md_theme_light_onSurfaceVariant,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                // Back button
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                ) {
                    Text(
                        text = "← Kembali",
                        style = MaterialTheme.typography.titleLarge,
                        color = md_theme_light_secondary
                    )
                }
            }
        }
    }
}
