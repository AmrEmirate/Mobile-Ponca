package id.amr.poncafood.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: String
)

@Composable
fun PoncaBottomBar(
    currentRoute: String,
    userRole: String? = "KARYAWAN",
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        BottomNavItem("Beranda", Icons.Filled.Home, "dashboard"),
        BottomNavItem("Riwayat", Icons.Filled.History, "riwayat"),
        BottomNavItem("Absensi", Icons.Filled.CameraAlt, "camera"),
        BottomNavItem("Izin", Icons.AutoMirrored.Filled.Assignment, "izin"),
        BottomNavItem("Admin", Icons.Filled.Settings, "admin_report"),
        BottomNavItem("Profil", Icons.Filled.Person, "profil")
    ).filter { item ->
        if (userRole?.uppercase() == "SCANNER") {
            item.route != "admin_report"
        } else if (userRole?.uppercase() != "ADMIN" && item.route == "admin_report") {
            false
        } else if (userRole?.uppercase() == "ADMIN" && item.route == "izin") {
            false
        } else {
            true
        }
    }

    // Colors matching the design perfectly
    val darkBrownText = Color(0xFF4A3728)
    val yellowSelected = Color(0xFFF7D000)
    val fabColor = Color(0xFF943E08)
    val topBorderColor = Color(0xFFD4C7B8)

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // 1. The White Background Surface with a thin border
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, topBorderColor),
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Placeholder space for the actual items row
                Spacer(modifier = Modifier.height(60.dp)) // Reduced from 72dp
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    
        // 2. Foreground Items (Not clipped by Surface, allows FAB to protrude over the border)
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp) // Reduced from 72dp
                    .padding(horizontal = 4.dp), // Minimal outer padding
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = currentRoute == item.route

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onNavigate(item.route) },
                        contentAlignment = Alignment.Center
                    ) {
                        // Selected Yellow Background
                        if (isSelected && item.route != "camera") {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 6.dp, vertical = 6.dp) // Tighter padding
                                    .background(yellowSelected, RoundedCornerShape(16.dp)) // More rounded
                            )
                        }

                        if (item.route == "camera") {
                            // Protruding FAB for Absensi
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = (-22).dp) // Increased protrude to prevent overlap
                                    .size(56.dp) // Slightly smaller FAB
                                    .shadow(elevation = 2.dp, shape = CircleShape)
                                    .background(Color.White, CircleShape)
                                    .padding(4.dp) // White border thickness
                                    .background(fabColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        } else {
                            // Standard Icon
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = darkBrownText,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(y = (-6).dp) // Shift icon up less
                                    .size(24.dp) // Smaller icon
                            )
                        }

                        // Text (Perfectly aligned baseline for all items)
                        Text(
                            text = item.label,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp, // Slightly smaller text
                            color = darkBrownText,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp) // Closer to the bottom
                        )
                    }
                }
            }
            // Push bottom items above the system navigation bar
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}
