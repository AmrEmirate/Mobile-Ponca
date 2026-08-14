package id.amr.poncaabsensi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.amr.poncaabsensi.ui.theme.*

@Composable
fun GeofencingStatusBar(
    isValid: Boolean = true,
    text: String = "Lokasi Valid - Zona Pabrik A"
) {
    val bgColor = if (isValid) success_color else warning_color
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(vertical = 8.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isValid) "📍" else "⚠️",
                fontSize = 14.sp
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = md_theme_light_onPrimary
            )
        }
    }
}
