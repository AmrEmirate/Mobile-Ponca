package id.amr.poncafood.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import id.amr.poncafood.R
import id.amr.poncafood.ui.theme.*

import id.amr.poncafood.data.local.SecurityManager
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

@Composable
fun LoginScreen(
    onNavigateToDashboard: () -> Unit,
    onNavigateToInitialLogin: () -> Unit
) {
    val context = LocalContext.current
    val securityManager = remember { SecurityManager(context) }
    
    var pinText by remember { mutableStateOf("") }
    val maxPin = 6

    fun validatePin() {
        if (pinText.length == maxPin) {
            val savedPin = securityManager.getPin()
            if (savedPin == pinText) {
                onNavigateToDashboard()
            } else {
                Toast.makeText(context, "PIN salah. Coba lagi.", Toast.LENGTH_SHORT).show()
                pinText = ""
            }
        }
    }

    val showBiometricPrompt = {
        val executor = ContextCompat.getMainExecutor(context)
        val biometricPrompt = BiometricPrompt(
            context as FragmentActivity, 
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    Toast.makeText(context, "Error: $errString", Toast.LENGTH_SHORT).show()
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onNavigateToDashboard()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Toast.makeText(context, "Autentikasi gagal", Toast.LENGTH_SHORT).show()
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Login Biometrik")
            .setSubtitle("Gunakan biometrik Anda untuk login")
            .setNegativeButtonText("Gunakan PIN")
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg_base)
    ) {
        // Top App Bar
        id.amr.poncafood.ui.components.PoncaTopBar(
            showNotification = true,
            showProfile = true
        )

        // Divider line
        HorizontalDivider(color = md_theme_light_outlineVariant, thickness = 1.dp)

        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Section
            Column(
                modifier = Modifier.padding(top = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Validasi Identitas",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Masukkan 6 digit PIN atau gunakan biometrik.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = industrial_gray,
                    textAlign = TextAlign.Center
                )

                // PIN Dots Display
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
                                .background(
                                    if (isFilled) md_theme_light_primaryContainer
                                    else surface_container_lowest
                                )
                                .border(
                                    width = 2.dp,
                                    color = if (isFilled) md_theme_light_primaryContainer
                                    else md_theme_light_outlineVariant,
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

            // Numpad Section
            Column(
                modifier = Modifier.widthIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Row 1: 1, 2, 3
                NumpadRow(
                    keys = listOf("1", "2", "3"),
                    onKeyPress = { key ->
                        if (pinText.length < maxPin) {
                            pinText += key
                            if (pinText.length == maxPin) validatePin()
                        }
                    }
                )
                // Row 2: 4, 5, 6
                NumpadRow(
                    keys = listOf("4", "5", "6"),
                    onKeyPress = { key ->
                        if (pinText.length < maxPin) {
                            pinText += key
                            if (pinText.length == maxPin) validatePin()
                        }
                    }
                )
                // Row 3: 7, 8, 9
                NumpadRow(
                    keys = listOf("7", "8", "9"),
                    onKeyPress = { key ->
                        if (pinText.length < maxPin) {
                            pinText += key
                            if (pinText.length == maxPin) validatePin()
                        }
                    }
                )
                // Row 4: Fingerprint, 0, Backspace
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Fingerprint button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(surface_container_low)
                            .clickable { showBiometricPrompt() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("👆", fontSize = 24.sp)
                    }
                    // 0 button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .shadow(2.dp, RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .background(surface_container_lowest)
                            .clickable {
                                if (pinText.length < maxPin) {
                                    pinText += "0"
                                    if (pinText.length == maxPin) validatePin()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "0",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    // Backspace button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(surface_container_low)
                            .clickable {
                                if (pinText.isNotEmpty()) {
                                    pinText = pinText.dropLast(1)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⌫", fontSize = 22.sp, color = industrial_gray)
                    }
                }
            }

            // Footer Action Buttons
            Column(
                modifier = Modifier.padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // TextButton for login again with email
                TextButton(
                    onClick = { 
                        securityManager.clearAll()
                        onNavigateToInitialLogin() 
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Lupa PIN? Login ulang dengan Email",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Biometric Button
                OutlinedButton(
                    onClick = { showBiometricPrompt() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        2.dp,
                        md_theme_light_secondary
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = md_theme_light_secondary
                    )
                ) {
                    Text("👆", fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Gunakan Biometrik",
                        style = MaterialTheme.typography.titleLarge,
                        color = md_theme_light_secondary
                    )
                }

                // Security footer
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text("🔒", fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Secured by PONCA Corporate Network",
                        style = MaterialTheme.typography.labelMedium,
                        color = industrial_gray.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NumpadRow(
    keys: List<String>,
    onKeyPress: (String) -> Unit
) {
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
