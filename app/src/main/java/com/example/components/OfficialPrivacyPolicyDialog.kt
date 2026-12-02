package com.example.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen

@Composable
fun OfficialPrivacyPolicyDialog(
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .clickable { onDismiss() }
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .fillMaxHeight(0.90f)
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(CyberCyan, CyberGreen)),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("official_privacy_policy_dialog"),
                color = Color(0xFF07111E)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = "Privacy Policy Verified",
                                tint = CyberCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "03 GLOBAL ASI PRIVACY POLICY",
                                    color = CyberCyan,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Effective Date: 2026 • Package: ${BuildConfig.APPLICATION_ID}",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_privacy_policy_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Privacy Policy",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PolicySection(
                            title = "1. Developer & Data Controller",
                            body = "03 Global ASI is operated by Founder & CEO Pankaj Barman (India). Official support & privacy contact: global03official@gmail.com."
                        )
                        PolicySection(
                            title = "2. Google Sign-In & Account Authentication",
                            body = "When you sign in using Google Identity (Credential Manager & Firebase Auth), we store your Firebase UID, display name, and verified email strictly to authenticate your account, protect your campaigns, and sync your profile."
                        )
                        PolicySection(
                            title = "3. 03 AdExchange Sponsored Campaigns",
                            body = "If you submit a sponsored campaign (for a Shopping Mall, Medical Clinic, YouTube/Facebook Channel, Shop, or App), the business name, category, headline, description, destination link/phone, and impression/click counters are stored in Google Cloud Firestore and displayed publicly inside the 03 Global ASI Master Suite."
                        )
                        PolicySection(
                            title = "4. On-Device Photo, Video & Audio Studios",
                            body = "Photos, videos, and audio edited in Photo Studio, Video Studio, or Audio Studio are processed locally on your device. Selected images and clips use Android's privacy-preserving Photo Picker without requesting broad storage read permissions."
                        )
                        PolicySection(
                            title = "5. Permissions Used",
                            body = "• INTERNET / ACCESS_NETWORK_STATE: Required for Google Sign-In, Cloud Firestore AdExchange sync, and billing verification.\n" +
                                "• RECORD_AUDIO: Used solely when you tap the Voice 03 AI microphone.\n" +
                                "• VIBRATE: Optional tactile haptic feedback.\n" +
                                "• BILLING: Google Play Billing validation on Google Play Store installs."
                        )
                        PolicySection(
                            title = "6. Billing & Store Distribution (Play Store & Indus Appstore)",
                            body = "Payment card numbers, UPI PINs, or bank credentials are never collected or stored by 03 Global ASI. All Play Store purchases are processed securely by Google Play Billing. On PhonePe Indus Appstore builds, any direct checkout uses verified third-party Indian payment gateways."
                        )
                        PolicySection(
                            title = "7. Data Control & Account Deletion",
                            body = "You can pause or permanently delete any of your AdExchange campaigns anytime under AdExchange -> My Campaigns, or sign out in Settings. To request full account deletion, email global03official@gmail.com with your signed-in Google email address."
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("accept_close_privacy_policy_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Close Privacy Policy",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicySection(
    title: String,
    body: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0A192A))
            .border(1.dp, Color(0xFF17324F), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                color = CyberCyan,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = body,
                color = Color(0xFFCBD5E1),
                fontSize = 11.5.sp,
                lineHeight = 16.5.sp
            )
        }
    }
}
