package com.example.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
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
import com.example.BuildConfig
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen

enum class LegalPolicyTab(val label: String) {
    PRIVACY("Privacy Policy"),
    TERMS("Terms & Rules"),
    GRIEVANCE("Grievance Officer")
}

@Composable
fun OfficialPrivacyPolicyDialog(
    initialTab: LegalPolicyTab = LegalPolicyTab.PRIVACY,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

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
                                imageVector = when (activeTab) {
                                    LegalPolicyTab.PRIVACY -> Icons.Default.VerifiedUser
                                    LegalPolicyTab.TERMS -> Icons.Default.Gavel
                                    LegalPolicyTab.GRIEVANCE -> Icons.Default.SupportAgent
                                },
                                contentDescription = activeTab.label,
                                tint = CyberCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = when (activeTab) {
                                        LegalPolicyTab.PRIVACY -> "03 GLOBAL ASI PRIVACY POLICY"
                                        LegalPolicyTab.TERMS -> "TERMS, AI RULES & PAYMENTS"
                                        LegalPolicyTab.GRIEVANCE -> "GRIEVANCE OFFICER (IT RULES)"
                                    },
                                    color = CyberCyan,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Effective: Dec 2026 • ${BuildConfig.APPLICATION_ID}",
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
                                contentDescription = "Close Legal Policy",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 3-Tab Switcher: Privacy | Terms & Rules | Grievance Officer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LegalPolicyTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) CyberCyan.copy(alpha = 0.2f) else Color(0xFF0A1B2E))
                                    .border(
                                        1.dp,
                                        if (selected) CyberCyan else Color(0xFF17324F),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { activeTab = tab }
                                    .padding(horizontal = 6.dp, vertical = 10.dp)
                                    .testTag("legal_tab_${tab.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    color = if (selected) CyberCyan else Color(0xFFCBD5E1),
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (activeTab) {
                            LegalPolicyTab.PRIVACY -> PrivacyPolicyContent()
                            LegalPolicyTab.TERMS -> TermsAndConditionsContent()
                            LegalPolicyTab.GRIEVANCE -> GrievanceOfficerContent(
                                onEmailGrievanceOfficer = {
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:global03official@gmail.com")
                                        putExtra(
                                            Intent.EXTRA_SUBJECT,
                                            "03 Global ASI - Grievance / DPDP Data Request"
                                        )
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "App Package: ${BuildConfig.APPLICATION_ID}\n" +
                                                "Version: ${BuildConfig.VERSION_NAME}\n" +
                                                "My 03 Profile ID (if any): \n" +
                                                "Issue / Request Details:\n"
                                        )
                                    }
                                    runCatching { context.startActivity(intent) }.onFailure {
                                        Toast.makeText(
                                            context,
                                            "Email global03official@gmail.com from your mail app.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(
                                    android.content.ClipData.newPlainText("03_Global_ASI_Privacy_Policy", FULL_PRIVACY_POLICY_EXPORT)
                                )
                                Toast.makeText(
                                    context,
                                    "Complete Privacy Policy copied! Paste it into Google Sites or GitHub Pages if needed.",
                                    Toast.LENGTH_LONG
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_full_privacy_policy_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Copy Policy Text",
                                color = CyberCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("accept_close_privacy_policy_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Close",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val FULL_PRIVACY_POLICY_EXPORT = """PRIVACY POLICY — 03 GLOBAL ASI
Effective Date: December 2026 | Package: com.global03.asi.v3
Developer / Data Fiduciary: Pankaj Barman (India)
Grievance Officer Email: global03official@gmail.com

1. Multi-Store Scope: Governs all official 03 Global ASI Android releases on Google Play Store, PhonePe Indus Appstore, Vivo V-Appstore, Xiaomi Mi GetApps, Samsung Galaxy Store, Realme App Market, and OPPO App Market.
2. Account Data (18+ Only): Google Sign-In verifies your Gmail natively via Google (we never see or store your Google password). Full Name and Date of Birth (DOB) are collected strictly to verify 18+ age eligibility and bind your 03 Profile ID (ASI03-XXXXXXXX). Under-18 users are automatically blocked.
3. Cloud AI & Safety Controls: Cloud AI features require Google Sign-In. AI prompts and vision/image requests travel strictly over HTTPS/TLS 1.2+ via Firebase AI Logic + App Check solely to generate your response. Prompts do NOT train our models. Automated safety filters (including anti-prompt-injection and anti-phishing checks) and in-app "Report AI" flagging protect against deepfakes, NSFW, hate speech, violence, phishing/scams, and copyright abuse, backed by per-minute anti-spam throttling. Daily fair-use quota counters and 3-4 free VIP test trial counters are synced with your signed-in account in Cloud Firestore and locally to prevent reset/abuse.
4. Payments & Anti-Fraud Protection: We never see or store UPI PINs, bank passwords, or CVVs. Google Play installs use Google Play Billing; OEM Store builds use RBI-approved NPCI UPI / Paytm Business verification with global 12-digit UTR uniqueness locks to prevent duplicate-UTR fraud.
5. Zero Behavioral Ad Tracking & On-Device Privacy: Photo/Video/Audio studios process media locally using Android's zero-permission Photo Picker (no broad storage permission requested). Secret Vault notes use hardware-backed AES-256 encryption locally. We do NOT use Android Advertising ID (AD_ID) or show targeted ads to minors.
6. Permissions: INTERNET/ACCESS_NETWORK_STATE, RECORD_AUDIO (only when tapping Voice AI), VIBRATE, BILLING, USE_BIOMETRIC.
7. User Rights (DPDP Act, India) & Instant Account Deletion:
- Access & Correction: Edit Name or DOB (18+) anytime via Settings -> Edit Profile.
- Consent Withdrawal: Review or reset consent anytime via Settings -> Review / Reset DPDP Data Consent.
- Permanent Erasure: Delete your entire profile, campaigns, pending proofs, vault, and Firebase Auth login anytime via Settings -> Delete Account, or email global03official@gmail.com.
8. Grievance Officer (IT Rules & DPDP Act): Pankaj Barman (global03official@gmail.com) — Acknowledged within 24 hours; resolved within 15 days."""

@Composable
private fun PrivacyPolicyContent() {
    PolicySection(
        title = "1. Developer, App Stores & Multi-Store Scope",
        body = "03 Global ASI is operated by Founder & CEO Pankaj Barman (India). This Privacy Policy governs all official Android releases distributed on Google Play Store, PhonePe Indus Appstore, Vivo V-Appstore, Xiaomi Mi GetApps, Samsung Galaxy Store, Realme App Market, OPPO App Market, and partner global Android app stores. Official privacy & support email: global03official@gmail.com."
    )
    PolicySection(
        title = "2. Google Sign-In, Name, Date of Birth (18+ Only) & 03 Profile ID",
        body = "03 Global ASI accounts are strictly for adults aged 18+. When you create an account, Google Sign-In (Jetpack Credential Manager & Firebase Auth) verifies your Gmail and Google password natively through Google — 03 Global ASI NEVER accesses, sees, or stores your Google password. You also enter your Full Name and Date of Birth (DOB) strictly to verify 18+ age eligibility and bind your unique 03 Profile ID (ASI03-XXXXXXXX) and VIP/AdExchange entitlements. Under-18 users are automatically blocked from creating accounts."
    )
    PolicySection(
        title = "3. Cloud AI, HTTPS-Only Security & In-App Reporting",
        body = "Cloud AI tools require Google Sign-In. Text prompts, AI assistant queries, and AI photo/storyboard prompts you submit in Cloud AI tools are transmitted strictly over encrypted HTTPS/TLS 1.2+ (cleartext HTTP disabled) via Firebase AI Logic and Firebase App Check solely to generate your requested output. We enforce automated AI Safety Filters (including anti-prompt-injection and anti-phishing checks), per-minute anti-spam rate limits, and an in-app Report AI button on AI outputs. Daily fair-use quota counters and 3-4 free VIP test trial counters are synced with your account in Cloud Firestore and locally to prevent reset or abuse; user prompts and Secret Vault notes are never used to train AI models."
    )
    PolicySection(
        title = "4. Payments, UPI Global UTR Lock & Billing Security",
        body = "03 Global ASI NEVER collects, sees, or stores your UPI PIN, bank password, CVV, or card numbers. On Google Play installs, purchases are handled securely by Google Play Billing. On OEM Store / Direct APK installs (Indus, Vivo, Mi, Samsung, Realme) using Paytm Business or UPI, only your Order Ref, 12-digit NPCI UTR, 03 Profile ID, and verification screenshot are stored in encrypted Cloud Firestore with a global cross-account UTR uniqueness lock to prevent duplicate payment fraud."
    )
    PolicySection(
        title = "5. 03 AdExchange Sponsored Campaigns & Zero Ad-ID Tracking",
        body = "If you submit a sponsored campaign (for a Shopping Mall, Medical Clinic, Channel, Shop, or App), the business name, category, headline, description, destination link/phone, and impression/click counters are stored in Cloud Firestore and displayed publicly inside the 03 Global ASI Master Suite. 03 Global ASI does NOT use Android Advertising ID (AD_ID) and does NOT serve targeted behavioral ads to minors."
    )
    PolicySection(
        title = "6. On-Device Studios, Local Vault & Biometric Lock",
        body = "Photos, videos, and audio edited in Photo Studio, Video Studio, or Audio Studio are processed locally on your device using Android's zero-permission Photo Picker (no broad storage permission requested). Notes saved in the AES-256 Secret Vault and optional biometric lock stay strictly on your device."
    )
    PolicySection(
        title = "7. Permissions Used",
        body = "• INTERNET / ACCESS_NETWORK_STATE: Required for Google Sign-In, Cloud AI, Cloud Firestore sync, and payment verification.\n" +
            "• RECORD_AUDIO: Used only when you actively tap the Voice 03 AI microphone.\n" +
            "• VIBRATE: Optional tactile haptic feedback.\n" +
            "• BILLING: Google Play Billing validation on Google Play Store installs.\n" +
            "• USE_BIOMETRIC: Optional device-local unlock for your private vault."
    )
    PolicySection(
        title = "8. Strict 18+ Policy, Data Retention & Instant Account Deletion",
        body = "03 Global ASI is intended strictly for adults aged 18+ and does not knowingly collect personal data from anyone under 18. Data is retained only while your account remains active (tax/verified ledger entries kept solely where Indian law requires). You can pause or delete AdExchange campaigns anytime under AdExchange -> My Campaigns, or PERMANENTLY DELETE your entire account anytime via Settings -> Delete Account, which immediately erases your 18+ profile (Name, Date of Birth, email, 03 Profile ID), AdExchange campaigns, pending proofs, AI reports, local vault records, and Firebase Auth login. You may also request deletion by emailing global03official@gmail.com."
    )
    PolicySection(
        title = "9. DPDP Act Consent & Grievance Officer (India)",
        body = "In compliance with India's Digital Personal Data Protection (DPDP) Act and IT (Intermediary Guidelines) Rules, clear data/permission consent is presented on first launch. Designated Grievance Officer: Pankaj Barman (global03official@gmail.com). Complaints are acknowledged within 24 hours and resolved within 15 days."
    )
    PolicySection(
        title = "10. Right to Correction, Consent Withdrawal & Vault Privacy",
        body = "Under India's DPDP Act, you can correct/update your Full Name or Date of Birth (18+) anytime via Settings -> Edit Profile, withdraw/review your data consent via Settings -> Review / Withdraw Data Consent, flag unsafe AI content via Report AI, or erase all records permanently via Settings -> Delete Account. Notes stored in your device-local AES-256 Secret Vault are NEVER uploaded or used to train AI models."
    )
    PolicySection(
        title = "11. हिंदी सारांश (Hindi Summary — Bharat Users)",
        body = "• 03 Global ASI अकाउंट केवल 18+ वयस्क उपयोगकर्ताओं के लिए है (Google Sign-In + नाम व जन्मतिथि द्वारा उम्र जांच)।\n" +
            "• हम आपका Google पासवर्ड, UPI PIN, या बैंक पासवर्ड कभी नहीं देखते या सेव नहीं करते; सारा इंटरनेट डेटा HTTPS/TLS से सुरक्षित है।\n" +
            "• माइक केवल Voice 03 AI दबाने पर उपयोग होता है; फोटो/वीडियो बिना ब्रॉड स्टोरेज परमिशन के डिवाइस पर प्रोसेस होते हैं। आप किसी भी AI जवाब पर Report AI दबाकर शिकायत भेज सकते हैं।\n" +
            "• आप Settings -> Delete Account से कभी भी अपना पूरा अकाउंट और डेटा स्थायी रूप से हटा सकते हैं।\n" +
            "• शिकायत अधिकारी (Grievance Officer): Pankaj Barman • ईमेल: global03official@gmail.com"
    )
}

@Composable
private fun TermsAndConditionsContent() {
    PolicySection(
        title = "1. Acceptance & Strict 18+ Adult Eligibility",
        body = "By using 03 Global ASI across Google Play Store, PhonePe Indus Appstore, Vivo V-Appstore, Xiaomi Mi GetApps, Samsung Galaxy Store, Realme App Market, or OPPO App Market, you agree to these Terms & Conditions. Registered user accounts are strictly restricted to individuals aged 18 years or older verified via Date of Birth."
    )
    PolicySection(
        title = "2. Prohibited AI Content & Copyright Compliance",
        body = "You MUST NOT use 03 Global ASI AI text, voice, vision, or image generation tools to create, edit, or distribute:\n" +
            "• Non-consensual deepfakes, face-swaps, nudification, or impersonation of any real person;\n" +
            "• Sexually explicit, pornographic, NSFW, or child exploitation content;\n" +
            "• Content threatening India's sovereignty/national security, terrorism, explosives, malware cyber-attacks, communal violence, or riots;\n" +
            "• Counterfeit or copyright-infringing works violating third-party intellectual property.\n" +
            "Violating prompts are blocked automatically and offending accounts face immediate termination."
    )
    PolicySection(
        title = "3. Third-Party Cloud & AI Services",
        body = "Cloud inference, authentication, and database sync rely on Google Firebase (Authentication, Cloud Firestore, Firebase AI Logic, App Check) and store/merchant payment providers (Google Play Billing, Paytm Business / NPCI UPI). Users must comply with applicable upstream AI acceptable-use policies."
    )
    PolicySection(
        title = "4. Payments, Subscriptions, Refunds & Tax Compliance (India)",
        body = "Paid VIP plans, Pro Tool unlocks, and AdExchange listings are processed solely through authorized channels: Google Play Billing on Play Store installs, and RBI-regulated NPCI UPI / Paytm Business Merchant on Indian OEM stores (including OPPO App Market). Users receive 3–4 free test runs per VIP plan/pass before purchasing. Once a verified digital plan is activated, it is non-transferable and generally non-refundable; duplicate or failed debits where access was not activated are eligible for full refund/resolution within 5–7 business days via global03official@gmail.com (Google Play purchases follow Google Play refund rules). Subscriptions on Google Play can be cancelled anytime in Play Store → Subscriptions. Applicable GST and Income Tax reporting follow Indian statutory requirements."
    )
    PolicySection(
        title = "5. Voluntary Account Deletion & Termination",
        body = "You may permanently delete your account anytime inside Settings -> Delete Account, or revoke consent and discontinue use. We reserve the right to suspend accounts involved in payment fraud (fake UTR/screenshots), deepfake abuse, or security tampering."
    )
}

@Composable
private fun GrievanceOfficerContent(
    onEmailGrievanceOfficer: () -> Unit
) {
    PolicySection(
        title = "Designated Grievance Officer (Shikayat Adhikari)",
        body = "Appointed in accordance with India's Information Technology (Intermediary Guidelines and Digital Media Ethics Code) Rules, 2021 and Digital Personal Data Protection (DPDP) Act, 2023:\n\n" +
            "• Name: Pankaj Barman (Founder & Grievance Officer)\n" +
            "• Application: 03 Global ASI (${BuildConfig.APPLICATION_ID})\n" +
            "• Email: global03official@gmail.com\n" +
            "• Country: India"
    )
    Button(
        onClick = onEmailGrievanceOfficer,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("email_grievance_officer_button"),
        colors = ButtonDefaults.buttonColors(
            containerColor = CyberGreen,
            contentColor = Color.Black
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Email,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Email Grievance Officer (global03official@gmail.com)",
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
    PolicySection(
        title = "Complaint Resolution Timeline (SLA)",
        body = "• Acknowledgement: Within 24 hours of receiving your email.\n" +
            "• Urgent AI Safety / Deepfake / Under-18 Data Removal: Priority action within 24 hours.\n" +
            "• General Data, Billing & Account Grievances: Resolved within 15 days from receipt."
    )
    PolicySection(
        title = "What to Include in Your Grievance Email",
        body = "1. Your registered Gmail address and 03 Profile ID (ASI03-XXXXXXXX, if applicable).\n" +
            "2. Screen name / AI tool / AdExchange ID or Payment Order Ref involved.\n" +
            "3. Clear description of your privacy concern, AI content objection, or data erasure request."
    )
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
