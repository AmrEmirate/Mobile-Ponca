package id.amr.poncaabsensi.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import id.amr.poncaabsensi.R
import id.amr.poncaabsensi.ui.theme.*

@Composable
fun PoncaTopBar(
    onNotificationClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    showNotification: Boolean = true,
    showProfile: Boolean = true,
    profilePhotoUrl: String? = null,
    hasUnreadNotifications: Boolean = false,
    unreadCount: Int = 0
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = surface_container_lowest,
        shadowElevation = 2.dp
    ) {
        Column {
            Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left side: Profile and Logo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Profile Picture with Yellow Border
                    if (showProfile) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(3.dp, Color(0xFFFFCC00), CircleShape) // Yellow border
                                .background(Color.LightGray)
                                .clickable { onProfileClick() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (profilePhotoUrl != null) {
                                coil.compose.AsyncImage(
                                    model = if (profilePhotoUrl.startsWith("http")) profilePhotoUrl else id.amr.poncaabsensi.data.api.ApiClient.BASE_URL.removeSuffix("/") + profilePhotoUrl,
                                    contentDescription = "Profile",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Profile",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }

                    // Logo
                    Image(
                        painter = painterResource(id = R.drawable.logo_ponca),
                        contentDescription = "PONCA FOOD Logo",
                        modifier = Modifier.height(32.dp),
                        contentScale = ContentScale.FillHeight
                    )
                }

                // Right side: Notification Bell with Unread Badge Dot
                if (showNotification) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        IconButton(
                            onClick = onNotificationClick,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notification",
                                tint = Color(0xFF8B7330), // Brownish/gold color
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        if (hasUnreadNotifications || unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(md_theme_light_error)
                            )
                        }
                    }
                }
            }
        }
    }
}
