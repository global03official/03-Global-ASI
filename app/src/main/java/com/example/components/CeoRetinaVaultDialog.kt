package com.example.components

import android.app.KeyguardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.FactoryData
import com.example.data.SponsoredAdRepository
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import com.google.firebase.auth.FirebaseAuth
import java.security.KeyStore

@Composable
fun CeoRetinaVaultDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val keyguard = remember {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }
    val isDevicePinSecure = remember { keyguard?.isDeviceSecure == true }
    val currentUser = remember { runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() }
    val isFounderSignedIn = remember(currentUser) {
        currentUser?.isEmailVerified == true &&
            currentUser.email.equals(SponsoredAdRepository.FOUNDER_EMAIL, ignoreCase = true)
    }
    val hasHardwareKey = remember {
        runCatching {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            ks.containsAlias("asi_03_sovereign_ec_key")
        }.getOrDefault(false)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .clickable { onDismiss() }
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFF43F5E))),
                        RoundedCornerShape(22.dp)
                    )
                    .testTag("ceo_retina_vault_dialog"),
                color = Color(0xFF040E1B)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CEO & SOVEREIGN VAULT",
                                color = Color.White,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(
                                2.dp,
                                Brush.sweepGradient(listOf(CyberPink, CyberYellow, CyberGreen, CyberCyan, CyberPink)),
                                CircleShape
                            )
                            .background(Color(0xFF07243B)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = "Biometrics",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(42.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (isFounderSignedIn) "FOUNDER VERIFIED: PANKAJ BARMAN" else "DEVICE SOVEREIGN VAULT",
                        color = Color(0xFFFBBF24),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentUser?.email ?: "Not signed in to Google Account",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF081829))
                            .border(1.dp, Color(0xFF0F3252), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VaultRow(
                            "Device Biometric / PIN:",
                            if (isDevicePinSecure) "SYSTEM LOCK ACTIVE" else "NO SCREEN LOCK SET",
                            if (isDevicePinSecure) CyberGreen else CyberAmber
                        )
                        VaultRow(
                            "Founder Google Auth:",
                            if (isFounderSignedIn) "VERIFIED FOUNDER" else "STANDARD / GUEST",
                            if (isFounderSignedIn) CyberGreen else CyberCyan
                        )
                        VaultRow(
                            "AndroidKeyStore EC Key:",
                            if (hasHardwareKey) "PROVISIONED" else "TAP SHIELD LAB BELOW",
                            if (hasHardwareKey) CyberGreen else CyberAmber
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                CyberSoundEngine.playTactileChime(context)
                                val vaultFactory = FactoryData.allFactories.firstOrNull { it.id == "encrypted_secret_vault" }
                                onDismiss()
                                if (vaultFactory != null) viewModel.openStudioModal(vaultFactory)
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("AES-256 Notes", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }

                        Button(
                            onClick = {
                                CyberSoundEngine.playQuantumPulse(context)
                                onDismiss()
                                viewModel.toggleSavedDeliverablesDialog(true)
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E3354), contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Export Vault", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            CyberSoundEngine.playTactileChime(context)
                            onDismiss()
                            viewModel.toggleSecurityAuditDialog(true)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("OPEN HARDWARE KEYSTORE & SECURITY LAB", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color(0xFF94A3B8), fontSize = 11.sp)
        Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
