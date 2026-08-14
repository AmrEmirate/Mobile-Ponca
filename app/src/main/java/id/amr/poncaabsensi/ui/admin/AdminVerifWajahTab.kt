package id.amr.poncaabsensi.ui.admin

import androidx.compose.foundation.BorderStroke
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import coil.compose.AsyncImage
import id.amr.poncaabsensi.ui.theme.*
import id.amr.poncaabsensi.data.dto.*

@Composable
fun AdminVerifWajahTab(
    token: String,
    viewModel: AdminVerifWajahViewModel
) {
    val context = LocalContext.current
    val pendingRequests by viewModel.pendingRequests.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val actionStatus by viewModel.actionStatus.collectAsState()
    var activeProcessingId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        viewModel.fetchPendingRequests(token)
    }

    LaunchedEffect(actionStatus) {
        actionStatus?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            activeProcessingId = null
            viewModel.clearStatus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg_base)
            .padding(16.dp)
    ) {
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = md_theme_light_primary)
            }
        } else if (pendingRequests.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("✅", fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Semua beres!",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Tidak ada permintaan verifikasi wajah.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = industrial_gray
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(pendingRequests.size) { index ->
                    val user = pendingRequests[index]
                    val initials = user.nama.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("")
                    val isItemProcessing = activeProcessingId == user.id

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = surface_container_lowest,
                        shadowElevation = 1.dp,
                        border = BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(md_theme_light_primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!user.fotoProfil.isNullOrEmpty()) {
                                            AsyncImage(
                                                model = if (user.fotoProfil.startsWith("http")) user.fotoProfil else id.amr.poncaabsensi.data.api.ApiClient.BASE_URL.removeSuffix("/") + user.fotoProfil,
                                                contentDescription = "Profile",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Text(
                                                text = initials,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = md_theme_light_onPrimaryContainer
                                            )
                                        }
                                    }
                                    Column {
                                        Text(user.nama, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${user.nik} • ${user.jabatan ?: "Karyawan"}", style = MaterialTheme.typography.bodySmall, color = industrial_gray)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (activeProcessingId == null) {
                                            activeProcessingId = user.id
                                            viewModel.rejectRequest(token, user.id)
                                        }
                                    },
                                    enabled = activeProcessingId == null,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    if (isItemProcessing) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onErrorContainer, strokeWidth = 2.dp)
                                    } else {
                                        Text("Tolak", fontWeight = FontWeight.Bold)
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (activeProcessingId == null) {
                                            activeProcessingId = user.id
                                            viewModel.approveRequest(token, user.id)
                                        }
                                    },
                                    enabled = activeProcessingId == null,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = success_color,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    if (isItemProcessing) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                    } else {
                                        Text("Setujui", fontWeight = FontWeight.Bold)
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
