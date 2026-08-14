package id.amr.poncaabsensi.ui.admin

import androidx.compose.foundation.BorderStroke

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import id.amr.poncaabsensi.ui.izin.formatDate
import id.amr.poncaabsensi.ui.theme.*
import id.amr.poncaabsensi.data.api.ApiClient
import id.amr.poncaabsensi.data.dto.*

@Composable
fun AdminIzinTab(
    token: String,
    viewModel: AdminIzinViewModel
) {
    val allIzinList by viewModel.allIzinList.collectAsState()
    var selectedFilter by remember { mutableStateOf("Semua") }
    val filterOptions = listOf("Semua", "Pending", "Approved", "Rejected")
    var processingIzinId by remember { mutableStateOf<Int?>(null) }

    var selectedLocationId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(allIzinList) {
        processingIzinId = null
    }

    LaunchedEffect(selectedLocationId) {
        viewModel.loadAllIzin(token, force = true, locationId = selectedLocationId)
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    var dbLokasiList by remember { mutableStateOf<List<MasterLokasiDto>>(emptyList()) }

    LaunchedEffect(Unit) {
        try {
            val res = ApiClient.getClient(context).getLokasis("Bearer $token")
            if (res.isSuccessful) {
                dbLokasiList = res.body()?.data ?: emptyList()
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    val locationChips = remember(dbLokasiList) {
        listOf(null to "Semua Lokasi") + dbLokasiList.map { it.id to (it.namaPlace.ifEmpty { "Lokasi ${it.id}" }) }
    }

    val filteredList = when (selectedFilter) {
        "Pending" -> allIzinList.filter { it.status == "PENDING" }
        "Approved" -> allIzinList.filter { it.status == "APPROVED" }
        "Rejected" -> allIzinList.filter { it.status == "REJECTED" }
        else -> allIzinList
    }

    val pendingCount = allIzinList.count { it.status == "PENDING" }
    val approvedCount = allIzinList.count { it.status == "APPROVED" }
    val rejectedCount = allIzinList.count { it.status == "REJECTED" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bg_base),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Location Filter Chips Row
        item {
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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

        // Summary cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IzinStatCard(
                    icon = "⏳",
                    value = "$pendingCount",
                    label = "Pending",
                    color = warning_color,
                    modifier = Modifier.weight(1f)
                )
                IzinStatCard(
                    icon = "✅",
                    value = "$approvedCount",
                    label = "Disetujui",
                    color = success_color,
                    modifier = Modifier.weight(1f)
                )
                IzinStatCard(
                    icon = "❌",
                    value = "$rejectedCount",
                    label = "Ditolak",
                    color = md_theme_light_error,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Filter chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterOptions.forEach { filter ->
                    val isSelected = selectedFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                filter,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = md_theme_light_primaryContainer,
                            selectedLabelColor = md_theme_light_onPrimaryContainer,
                            containerColor = surface_container_lowest,
                            labelColor = industrial_gray
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = md_theme_light_outlineVariant,
                            selectedBorderColor = md_theme_light_primaryContainer,
                            enabled = true,
                            selected = isSelected
                        )
                    )
                }
            }
        }

        if (filteredList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📝", fontSize = 36.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Belum ada pengajuan izin",
                            style = MaterialTheme.typography.bodyMedium,
                            color = industrial_gray
                        )
                    }
                }
            }
        } else {
            items(filteredList) { izin ->
                    val statusColor = when(izin.status) {
                        "APPROVED" -> success_color
                        "REJECTED" -> md_theme_light_error
                        else -> warning_color
                    }
                    val statusLabel = when(izin.status) {
                        "APPROVED" -> "Disetujui"
                        "REJECTED" -> "Ditolak"
                        else -> "Menunggu"
                    }
                    val statusIcon = when(izin.status) {
                        "APPROVED" -> "✅"
                        "REJECTED" -> "❌"
                        else -> "⏳"
                    }
                    val borderColor = statusColor

                    val userName = izin.user?.nama ?: "Unknown"
                    val initials = userName.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("").ifEmpty { "?" }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = surface_container_lowest,
                        shadowElevation = 1.dp,
                        border = BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                            // Left color bar
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(4.dp)
                                    .background(borderColor)
                            )
                            Column(
                                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Header: avatar + name + status badge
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
                                            Text(
                                                initials,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = md_theme_light_onPrimaryContainer,
                                                fontSize = 13.sp
                                            )
                                        }
                                        Column {
                                            Text(
                                                userName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                "NIK: ${izin.user?.nik ?: "-"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = industrial_gray
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = statusColor.copy(alpha = 0.1f),
                                        border = BorderStroke(0.5.dp, statusColor.copy(alpha = 0.2f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(statusIcon, fontSize = 10.sp)
                                            Text(
                                                statusLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor
                                            )
                                        }
                                    }
                                }

                                // Content: izin details
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = bg_base,
                                    border = BorderStroke(0.5.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("📋", fontSize = 14.sp)
                                            Text(
                                                izin.jenisIzin,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            izin.deskripsi,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("📅", fontSize = 12.sp)
                                            Text(
                                                formatDate(izin.tanggal),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = industrial_gray
                                            )
                                        }
                                    }
                                }

                                // Photo attachment if present
                                if (!izin.fotoUrl.isNullOrEmpty()) {
                                    AsyncImage(
                                        model = if (izin.fotoUrl.startsWith("http")) izin.fotoUrl else ApiClient.BASE_URL.removeSuffix("/") + izin.fotoUrl,
                                        contentDescription = "Foto Pendukung",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }

                                // Action buttons for pending
                                if (izin.status == "PENDING") {
                                    val isProcessingThis = processingIzinId == izin.id
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                if (processingIzinId == null) {
                                                    processingIzinId = izin.id
                                                    viewModel.updateStatus(token, izin.id, "REJECTED")
                                                }
                                            },
                                            enabled = processingIzinId == null,
                                            modifier = Modifier.weight(1f).height(40.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, md_theme_light_error.copy(alpha = 0.5f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = md_theme_light_error)
                                        ) {
                                            if (isProcessingThis) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = md_theme_light_error, strokeWidth = 2.dp)
                                            } else {
                                                Text("❌", fontSize = 14.sp)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Tolak", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                if (processingIzinId == null) {
                                                    processingIzinId = izin.id
                                                    viewModel.updateStatus(token, izin.id, "APPROVED")
                                                }
                                            },
                                            enabled = processingIzinId == null,
                                            modifier = Modifier.weight(1f).height(40.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = success_color,
                                                contentColor = Color.White
                                            ),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                                        ) {
                                            if (isProcessingThis) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                            } else {
                                                Text("✅", fontSize = 14.sp)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Setujui", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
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
    }

@Composable
private fun IzinStatCard(
    icon: String,
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = surface_container_lowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .background(color)
            )
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(icon, fontSize = 16.sp)
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = industrial_gray
                )
            }
        }
    }
}
