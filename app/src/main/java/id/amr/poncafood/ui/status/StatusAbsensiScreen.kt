package id.amr.poncafood.ui.status

import androidx.compose.foundation.BorderStroke

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import id.amr.poncafood.R
import id.amr.poncafood.ui.theme.*
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun StatusAbsensiScreen(
    onNavigateBack: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val securityManager = remember { id.amr.poncafood.data.local.SecurityManager(context) }
    val isScanner = securityManager.getRole() == "SCANNER"

    if (isScanner) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(2500L)
            onNavigateBack()
        }
    }

    val currentTime = remember { LocalTime.now() }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm:ss") }
    val formattedTime = currentTime.format(timeFormatter)

    val jamMasukBatas = LocalTime.of(8, 0)
    val isLate = currentTime.isAfter(jamMasukBatas)
    val statusText = if (isLate) "Terlambat" else "Tepat Waktu"
    val statusIcon = if (isLate) "⚠️" else "✅"
    val statusColor = if (isLate) md_theme_light_error else success_color

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        bg_base,
                        success_color.copy(alpha = 0.05f),
                        success_color.copy(alpha = 0.1f),
                        success_color.copy(alpha = 0.05f),
                        bg_base
                    )
                )
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(0.3f))

        // Success Indicator - Concentric circles
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(16.dp)
        ) {
            // Outer circle (lightest)
            Box(
                modifier = Modifier
                    .size(192.dp)
                    .clip(CircleShape)
                    .background(success_color.copy(alpha = 0.08f))
            )
            // Middle circle
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .clip(CircleShape)
                    .background(success_color.copy(alpha = 0.15f))
            )
            // Inner circle with checkmark
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(success_color),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✓",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Success Message
        Text(
            text = "Berhasil",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Absensi Berhasil Dicatat",
            style = MaterialTheme.typography.bodyLarge,
            color = industrial_gray,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Time Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = surface_container_lowest,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, md_theme_light_surfaceVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "WAKTU TERCATAT",
                    style = MaterialTheme.typography.labelMedium,
                    color = industrial_gray,
                    letterSpacing = 2.sp
                )
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 36.sp,
                        lineHeight = 44.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                // Status badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = statusColor.copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(statusIcon, fontSize = 14.sp)
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(0.5f))

        // Back to Dashboard Button
        Button(
            onClick = onNavigateBack,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 24.dp)
                .height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isScanner) success_color else md_theme_light_primaryContainer,
                contentColor = if (isScanner) Color.White else md_theme_light_onPrimaryFixed
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
        ) {
            Text(
                text = if (isScanner) "Siap Scan Selanjutnya (2s)..." else "Kembali ke Beranda",
                style = MaterialTheme.typography.titleLarge
            )
        }
    }
}
