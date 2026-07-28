package id.amr.poncafood.ui.admin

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.amr.poncafood.ui.components.PoncaTopBar
import id.amr.poncafood.ui.theme.*

import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Circle as MapCircle
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.MapUiSettings
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import androidx.compose.ui.graphics.toArgb

import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import id.amr.poncafood.data.local.SecurityManager
import kotlinx.coroutines.launch

@Composable
fun AdminGeofencingScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val securityManager = remember { SecurityManager(context) }
    val viewModel: AdminReportViewModel = viewModel(
        factory = AdminReportViewModel.Factory(securityManager, context)
    )
    val locationTracker = remember { id.amr.poncafood.data.local.LocationTracker(context) }
    val coroutineScope = rememberCoroutineScope()
    val dashboardViewModel: id.amr.poncafood.ui.dashboard.DashboardViewModel = viewModel()
    val profile by dashboardViewModel.profileState.collectAsState()

    val geofence by viewModel.geofence.collectAsState()
    val error by viewModel.error.collectAsState()

    var latitude by remember(geofence) { mutableStateOf(geofence.latitude.toString()) }
    var longitude by remember(geofence) { mutableStateOf(geofence.longitude.toString()) }
    var radius by remember(geofence) { mutableFloatStateOf(geofence.radius) }

    LaunchedEffect(Unit) {
        viewModel.fetchGeofence()
        val token = securityManager.getToken() ?: ""
        if (token.isNotEmpty()) {
            dashboardViewModel.loadProfile(token)
        }
    }

    LaunchedEffect(error) {
        error?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show()
        }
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
                        text = "Configure the valid attendance perimeter for PONCA FOOD HQ.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = md_theme_light_onSurfaceVariant
                    )
                }

                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            latitude = geofence.latitude.toString()
                            longitude = geofence.longitude.toString()
                            radius = geofence.radius
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(2.dp, md_theme_light_secondary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = md_theme_light_secondary)
                    ) {
                        Text("🔄", fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset", style = MaterialTheme.typography.titleLarge, color = md_theme_light_secondary)
                    }
                    Button(
                        onClick = {
                            val lat = latitude.trim().replace(',', '.').toDoubleOrNull()
                            val lng = longitude.trim().replace(',', '.').toDoubleOrNull()
                            
                            if (lat == null || lng == null) {
                                android.widget.Toast.makeText(context, "Format koordinat tidak valid", android.widget.Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            
                            viewModel.updateGeofence(lat, lng, radius) {
                                android.widget.Toast.makeText(context, "Pengaturan lokasi dan radius berhasil disimpan", android.widget.Toast.LENGTH_SHORT).show()
                                onBack()
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = md_theme_light_primaryContainer,
                            contentColor = md_theme_light_onPrimaryFixed
                        )
                    ) {
                        Text("💾", fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save", style = MaterialTheme.typography.titleLarge)
                    }
                }

                // Map View
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surface_container_lowest,
                    shadowElevation = 2.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant),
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

                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = true,
                            myLocationButtonEnabled = true
                        )
                    ) {
                        Marker(
                            state = MarkerState(position = centerLatLng),
                            title = "Center Point"
                        )
                        MapCircle(
                            center = centerLatLng,
                            radius = radius.toDouble(),
                            fillColor = success_color.copy(alpha = 0.2f),
                            strokeColor = success_color,
                            strokeWidth = 2f
                        )
                    }
                }

                // Center Point Settings
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surface_container_lowest,
                    shadowElevation = 1.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant),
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
                                Text("📌", fontSize = 18.sp)
                            }
                            Text(
                                text = "Center Point",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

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
                            border = androidx.compose.foundation.BorderStroke(2.dp, md_theme_light_outlineVariant)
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
                    border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant),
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

                        // Large radius display
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${radius.toInt()}",
                                style = MaterialTheme.typography.displayLarge,
                                fontSize = 48.sp,
                                color = MaterialTheme.colorScheme.onSurface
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
                            value = radius,
                            onValueChange = { radius = it },
                            valueRange = 1f..500f,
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
                            Text("500m", style = MaterialTheme.typography.labelSmall, color = md_theme_light_onSurfaceVariant)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Warning info box
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = warning_color.copy(alpha = 0.1f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, warning_color.copy(alpha = 0.3f))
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
