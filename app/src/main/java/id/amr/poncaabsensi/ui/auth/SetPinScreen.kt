package id.amr.poncaabsensi.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.amr.poncaabsensi.ui.theme.*

@Composable
fun SetPinScreen(onPinSet: (String) -> Unit) {
    var pinText by remember { mutableStateOf("") }
    val maxPin = 6

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg_base)
    ) {
        id.amr.poncaabsensi.ui.components.PoncaTopBar(
            showNotification = false,
            showProfile = false
        )
        HorizontalDivider(color = md_theme_light_outlineVariant, thickness = 1.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.padding(top = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Buat PIN Keamanan",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Buat 6 digit PIN untuk login cepat selanjutnya tanpa email dan password.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = industrial_gray,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    repeat(maxPin) { index ->
                        val isFilled = index < pinText.length
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isFilled) md_theme_light_primaryContainer else surface_container_lowest)
                                .border(
                                    width = 2.dp,
                                    color = if (isFilled) md_theme_light_primaryContainer else md_theme_light_outlineVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isFilled) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(md_theme_light_onPrimaryContainer)
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.widthIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SetPinNumpadRow(listOf("1", "2", "3")) { key ->
                    if (pinText.length < maxPin) pinText += key
                }
                SetPinNumpadRow(listOf("4", "5", "6")) { key ->
                    if (pinText.length < maxPin) pinText += key
                }
                SetPinNumpadRow(listOf("7", "8", "9")) { key ->
                    if (pinText.length < maxPin) pinText += key
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.weight(1f).height(64.dp)) // Empty space for layout balance
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .shadow(2.dp, RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .background(surface_container_lowest)
                            .clickable { if (pinText.length < maxPin) pinText += "0" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "0", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(surface_container_low)
                            .clickable { if (pinText.isNotEmpty()) pinText = pinText.dropLast(1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⌫", fontSize = 22.sp, color = industrial_gray)
                    }
                }
            }

            Column(
                modifier = Modifier.padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = { if (pinText.length == maxPin) onPinSet(pinText) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = md_theme_light_primaryContainer,
                        contentColor = md_theme_light_onPrimaryFixed
                    ),
                    enabled = pinText.length == maxPin
                ) {
                    Text(text = "Simpan PIN", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
private fun SetPinNumpadRow(keys: List<String>, onKeyPress: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        keys.forEach { key ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .shadow(2.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(surface_container_lowest)
                    .clickable { onKeyPress(key) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = key,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
