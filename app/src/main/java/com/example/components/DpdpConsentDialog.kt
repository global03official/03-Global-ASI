package com.example.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GppGood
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
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen

object DpdpConsentStorage {
    const val PREFS_NAME = "asi_dpdp_consent_v1"
    private const val KEY_ACCEPTED_DPDP_V1 = "accepted_dpdp_v1"
    private const val KEY_ACCEPTED_TIMESTAMP_MS = "accepted_dpdp_timestamp_ms"

    fun hasAcceptedConsent(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ACCEPTED_DPDP_V1, false)
    }

    fun recordConsentAccepted(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ACCEPTED_DPDP_V1, true)
            .putLong(KEY_ACCEPTED_TIMESTAMP_MS, System.currentTimeMillis())
            .apply()
    }

    fun resetConsent(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}

@Composable
fun DpdpConsentDialog(
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsAndGrievance: () -> Unit,
    onAcceptAndContinue: () -> Unit,
    onWithdrawOrClose: (() -> Unit)? = null
) {
    Dialog(
        onDismissRequest = { onWithdrawOrClose?.invoke() },
        properties = DialogProperties(
            dismissOnBackPress = onWithdrawOrClose != null,
            dismissOnClickOutside = onWithdrawOrClose != null,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.90f))
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .fillMaxHeight(0.88f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(CyberGreen, CyberCyan)),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("dpdp_consent_dialog"),
                color = Color(0xFF071321)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.GppGood,
                            contentDescription = "DPDP Data Consent & Notice",
                            tint = CyberGreen,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "DATA PRIVACY & 18+ CONSENT NOTICE",
                                color = CyberGreen,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "DPDP Act (India) & Multi-Store Compliance",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ConsentNoticeCard(
                            title = "1. Clear Permission & Data Usage",
                            body = "• Microphone: Accessed ONLY when you actively tap Voice 03 AI.\n" +
                                "• Media Picker: Uses Android's zero-permission Photo Picker (no broad gallery permission requested).\n" +
                                "• Cloud AI: Prompts sent via encrypted SSL/Firebase AI Logic solely to generate your outputs."
                        )
                        ConsentNoticeCard(
                            title = "2. Google Sign-In & Strict 18+ Rule",
                            body = "Account creation requires Google Sign-In (native Google password verification — 03 Global ASI never sees your password), plus your Full Name and Date of Birth to verify that you are strictly 18+ years old. Users under 18 are blocked."
                        )
                        ConsentNoticeCard(
                            title = "3. Zero Minor Ads & RBI-Compliant Payments",
                            body = "We do NOT use Advertising ID (AD_ID) or show targeted behavioral ads to minors. Paid upgrades use Google Play Billing (Play Store) or RBI-regulated NPCI UPI / Paytm Business (Indus, Vivo, Mi, Samsung, Realme)."
                        )
                        ConsentNoticeCard(
                            title = "4. Permanent Delete Account & Grievance Officer",
                            body = "You can permanently delete your account and all personal records anytime inside Settings -> Delete Account.\n" +
                                "Grievance Officer: Pankaj Barman\n" +
                                "Email: global03official@gmail.com (24h acknowledgement, 15-day resolution)"
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenPrivacyPolicy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dpdp_view_privacy_button"),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CyberCyan.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Privacy Policy",
                                color = CyberCyan,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenTermsAndGrievance,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dpdp_view_terms_button"),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF38BDF8)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Terms & Grievance",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = onAcceptAndContinue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dpdp_accept_continue_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberGreen,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "I Agree & Continue",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    if (onWithdrawOrClose != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = onWithdrawOrClose,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dpdp_withdraw_consent_button")
                        ) {
                            Text(
                                text = "Withdraw Consent & Close",
                                color = Color(0xFFFCA5A5),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsentNoticeCard(
    title: String,
    body: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0A1B2E))
            .border(1.dp, Color(0xFF193554), RoundedCornerShape(12.dp))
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
