package id.amr.poncafood.ui.admin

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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import id.amr.poncafood.data.api.FaceRequestDto
import id.amr.poncafood.ui.theme.industrial_gray
import id.amr.poncafood.ui.theme.md_theme_light_onSurfaceVariant
import id.amr.poncafood.ui.theme.md_theme_light_outlineVariant
import id.amr.poncafood.ui.theme.success_color
import id.amr.poncafood.ui.theme.surface_container_high

@Composable
fun AdminVerificationTab(viewModel: AdminEmployeeViewModel) {
    val requests by viewModel.faceRequests.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.fetchFaceRequests()
    }

    if (isLoading && requests.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else if (requests.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                "Tidak ada permintaan verifikasi wajah saat ini.",
                style = MaterialTheme.typography.bodyLarge,
                color = industrial_gray
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            items(requests) { request ->
                FaceRequestItem(
                    request = request,
                    onApprove = { viewModel.approveFaceRequest(request.id) }
                )
            }
        }
    }
}

@Composable
fun FaceRequestItem(request: FaceRequestDto, onApprove: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f)),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (request.fotoProfil != null) {
                    AsyncImage(
                        model = request.fotoProfil,
                        contentDescription = "Foto Profil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(surface_container_high)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(surface_container_high),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(request.nama.take(1).uppercase(), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column {
                    Text(
                        text = request.nama,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = request.jabatan ?: "Karyawan",
                        style = MaterialTheme.typography.bodySmall,
                        color = md_theme_light_onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Status: Menunggu",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Button(
                onClick = onApprove,
                colors = ButtonDefaults.buttonColors(containerColor = success_color),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text("Setujui")
            }
        }
    }
}
