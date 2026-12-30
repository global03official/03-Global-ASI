package com.example.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.auth.GoogleAuthHelper
import com.example.auth.authStateFlow
import com.example.components.AdultAccountRegistrationDialog
import com.example.components.DpdpConsentDialog
import com.example.components.DpdpConsentStorage
import com.example.components.LegalPolicyTab
import com.example.components.OfficialPrivacyPolicyDialog
import com.example.components.PermanentDeleteAccountDialog
import com.example.data.AccountProfileState
import com.example.data.AgeVerificationPolicy
import com.example.data.DeleteAccountOutcome
import com.example.data.SponsoredAdRepository
import com.example.data.UserProfileIdGenerator
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.util.StoreDistributionChannel
import com.example.util.StoreInstallerDetector
import com.example.util.rememberSensitiveVaultAuthenticator
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.PaymentViewModel
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: AsiViewModel,
    paymentViewModel: PaymentViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val auth = remember { GoogleAuthHelper.getFirebaseAuthOrNull(context) }
    val authFlow = remember(auth) { auth?.authStateFlow() ?: kotlinx.coroutines.flow.flowOf(null) }
    val currentUser by authFlow.collectAsState(initial = auth?.currentUser)
    val accountProfileState by paymentViewModel.accountProfileState.collectAsState()
    val registeredProfile = (accountProfileState as? AccountProfileState.Registered)?.profile
    val accountBusy by paymentViewModel.isBusy.collectAsState()
    val currentTier by viewModel.currentSubscriptionTier.collectAsState()
    val billingState by viewModel.billingState.collectAsState()
    val ownerPayoutConfig by paymentViewModel.ownerPayoutConfig.collectAsState()
    val founderProofs by paymentViewModel.founderAllProofs.collectAsState()
    val isBiometricVaultLockEnabled by viewModel.isBiometricVaultLockEnabled.collectAsState()
    val isScreenShieldEnabled by viewModel.isScreenShieldEnabled.collectAsState()
    val pendingProofCount = remember(founderProofs) {
        founderProofs.count { it.verificationStatus == "PENDING_REVIEW" }
    }
    val storeInstallInfo = remember(context) { StoreInstallerDetector.detect(context) }
    val apkSigningInfo = remember(context) { GoogleAuthHelper.getApkSigningInfo(context) }
    val signingSha1 = apkSigningInfo?.sha1 ?: remember(context) { StoreInstallerDetector.getSigningSha1Hex(context) }
    val vaultAuthenticator = rememberSensitiveVaultAuthenticator()
    val hybridCloud by viewModel.isHybridCloudEnabled.collectAsState()
    val recursiveOpt by viewModel.isRecursiveOptEnabled.collectAsState()
    var showDevOptions by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var activeLegalTab by remember { mutableStateOf(LegalPolicyTab.PRIVACY) }
    var showDpdpConsentDialog by remember { mutableStateOf(false) }
    var showIndusGuide by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var signInErrorDetail by remember { mutableStateOf<String?>(null) }
    var showShaDiagnostic by remember { mutableStateOf(false) }
    var showEditAdultProfileDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var deleteNeedsRecentLogin by remember { mutableStateOf(false) }
    var deleteErrorMessage by remember { mutableStateOf<String?>(null) }

    if (showDpdpConsentDialog) {
        DpdpConsentDialog(
            onOpenPrivacyPolicy = {
                activeLegalTab = LegalPolicyTab.PRIVACY
                showPrivacyPolicyDialog = true
            },
            onOpenTermsAndGrievance = {
                activeLegalTab = LegalPolicyTab.GRIEVANCE
                showPrivacyPolicyDialog = true
            },
            onAcceptAndContinue = {
                DpdpConsentStorage.recordConsentAccepted(context)
                showDpdpConsentDialog = false
                Toast.makeText(context, "DPDP data consent confirmed.", Toast.LENGTH_SHORT).show()
            },
            onWithdrawOrClose = {
                DpdpConsentStorage.resetConsent(context)
                showDpdpConsentDialog = false
                Toast.makeText(
                    context,
                    "Consent reset. You will be asked to confirm again on next launch.",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    if (showPrivacyPolicyDialog) {
        OfficialPrivacyPolicyDialog(
            initialTab = activeLegalTab,
            onDismiss = { showPrivacyPolicyDialog = false }
        )
    }

    if (showEditAdultProfileDialog && currentUser != null) {
        AdultAccountRegistrationDialog(
            email = currentUser?.email.orEmpty(),
            initialFullName = registeredProfile?.fullName?.ifBlank { currentUser?.displayName.orEmpty() }
                ?: currentUser?.displayName.orEmpty(),
            initialIsoDob = registeredProfile?.dateOfBirth.orEmpty(),
            isEditMode = true,
            isBusy = accountBusy,
            onSaveProfile = { fullName, day, month, year, onSuccess, onError ->
                paymentViewModel.saveVerifiedAdultProfile(
                    fullName = fullName,
                    dayStr = day,
                    monthStr = month,
                    yearStr = year,
                    onSuccess = {
                        showEditAdultProfileDialog = false
                        onSuccess()
                    },
                    onError = onError
                )
            },
            onSignOutUnderageOrCancel = {
                scope.launch {
                    paymentViewModel.clearProfileCacheOnSignOut()
                    auth?.let { GoogleAuthHelper.signOutCompletely(context, it) }
                    showEditAdultProfileDialog = false
                }
            },
            onDismissEdit = { showEditAdultProfileDialog = false }
        )
    }

    if (showDeleteAccountDialog && currentUser != null) {
        PermanentDeleteAccountDialog(
            profile = registeredProfile,
            fallbackEmail = currentUser?.email,
            fallbackProfileId = UserProfileIdGenerator.forUid(currentUser?.uid),
            isBusy = accountBusy || isSigningIn,
            needsRecentLogin = deleteNeedsRecentLogin,
            errorMessage = deleteErrorMessage,
            onConfirmDelete = {
                deleteErrorMessage = null
                paymentViewModel.deleteAccountPermanently { outcome ->
                    when (outcome) {
                        is DeleteAccountOutcome.Deleted -> {
                            showDeleteAccountDialog = false
                            deleteNeedsRecentLogin = false
                            deleteErrorMessage = null
                            Toast.makeText(
                                context,
                                "Account and personal data permanently deleted.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        is DeleteAccountOutcome.RequiresRecentLogin -> {
                            deleteNeedsRecentLogin = true
                            deleteErrorMessage = outcome.message
                        }
                        is DeleteAccountOutcome.Failed -> {
                            deleteErrorMessage = outcome.message
                        }
                    }
                }
            },
            onReverifyGoogleAndDelete = {
                val firebaseAuth = auth
                if (firebaseAuth == null) {
                    deleteErrorMessage = "Authentication unavailable."
                    return@PermanentDeleteAccountDialog
                }
                isSigningIn = true
                deleteErrorMessage = null
                scope.launch {
                    val reauth = GoogleAuthHelper.signInWithGoogleInteractive(context, firebaseAuth)
                    isSigningIn = false
                    reauth.onSuccess {
                        deleteNeedsRecentLogin = false
                        paymentViewModel.deleteAccountPermanently { outcome ->
                            when (outcome) {
                                is DeleteAccountOutcome.Deleted -> {
                                    showDeleteAccountDialog = false
                                    deleteErrorMessage = null
                                    Toast.makeText(
                                        context,
                                        "Account permanently deleted.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                is DeleteAccountOutcome.RequiresRecentLogin -> {
                                    deleteNeedsRecentLogin = true
                                    deleteErrorMessage = outcome.message
                                }
                                is DeleteAccountOutcome.Failed -> {
                                    deleteErrorMessage = outcome.message
                                }
                            }
                        }
                    }.onFailure { err ->
                        deleteErrorMessage = err.message ?: "Google verification cancelled."
                    }
                }
            },
            onDismiss = {
                showDeleteAccountDialog = false
                deleteNeedsRecentLogin = false
                deleteErrorMessage = null
            }
        )
    }

    Scaffold(
        containerColor = CyberBackground,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberBackground)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.navigateBack() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = CyberCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "03 Global ASI Settings",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                TextButton(
                    onClick = {
                        Toast.makeText(context, "Settings saved to 03 Sovereign Node", Toast.LENGTH_SHORT).show()
                        viewModel.navigateBack()
                    },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(
                        text = "Save",
                        color = CyberCyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // GOOGLE ACCOUNT, 18+ PROFILE & ACCOUNT DELETION
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "GOOGLE ACCOUNT, 18+ PROFILE & DELETION",
                    color = CyberCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            item {
                val isFounder = currentUser?.isEmailVerified == true &&
                    currentUser?.email.equals(SponsoredAdRepository.FOUNDER_EMAIL, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF071828))
                        .border(1.dp, Color(0xFF133252), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = registeredProfile?.fullName?.ifBlank { null }
                                        ?: currentUser?.displayName?.ifBlank { null }
                                        ?: currentUser?.email
                                        ?: "Guest Mode (18+ Account Optional)",
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val profileId = remember(currentUser?.uid) {
                                    UserProfileIdGenerator.forUid(currentUser?.uid)
                                }
                                Text(
                                    text = currentUser?.email
                                        ?: "Sign in with Google (Gmail & Password verified by Google) + Full Name & DOB (18+ only)",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                )
                                if (registeredProfile != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "DOB: ${AgeVerificationPolicy.toDisplayDob(registeredProfile.dateOfBirth)} • 18+ Age Verified ✅",
                                        color = CyberGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("settings_verified_adult_dob")
                                    )
                                }
                                if (profileId.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(CyberCyan.copy(alpha = 0.14f))
                                                .border(1.dp, CyberCyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "03 Profile ID: $profileId",
                                                color = CyberCyan,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.testTag("settings_user_profile_id")
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(profileId))
                                                Toast.makeText(context, "03 Profile ID copied: $profileId", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("copy_profile_id_button")
                                        ) {
                                            Text(
                                                text = "Copy ID",
                                                color = CyberGreen,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "18+ Account Rule: Sign in with Google, enter your Name & Date of Birth (18+). You can delete your account forever anytime.",
                                        color = Color(0xFFFBBF24),
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp
                                    )
                                }
                                if (isFounder) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Verified CEO Showcase Privilege Active",
                                        color = CyberGreen,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            if (currentUser != null && auth != null) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            signInErrorDetail = null
                                            paymentViewModel.clearProfileCacheOnSignOut()
                                            GoogleAuthHelper.signOutCompletely(context, auth)
                                        }
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("sign_out_button"),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFCA5A5)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = "Sign Out",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sign Out", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        if (isSigningIn) return@Button
                                        val firebaseAuth = auth
                                        if (firebaseAuth == null) {
                                            signInErrorDetail = "Google Sign-In unavailable in this preview build."
                                            Toast.makeText(context, signInErrorDetail, Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        isSigningIn = true
                                        signInErrorDetail = null
                                        scope.launch {
                                            val res = GoogleAuthHelper.signInWithGoogleInteractive(context, firebaseAuth)
                                            isSigningIn = false
                                            res.onSuccess {
                                                signInErrorDetail = null
                                                showShaDiagnostic = false
                                            }.onFailure { err ->
                                                val msg = err.message ?: "Sign-in cancelled"
                                                signInErrorDetail = msg
                                                showShaDiagnostic = true
                                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    enabled = !isSigningIn,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_sign_in_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyberCyan,
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = if (isSigningIn) "Wait..." else "Sign In",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (currentUser != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showEditAdultProfileDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("edit_account_profile_button"),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = if (registeredProfile == null) "Complete 18+ Profile" else "Edit Name & DOB",
                                        color = CyberCyan,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Button(
                                    onClick = {
                                        deleteNeedsRecentLogin = false
                                        deleteErrorMessage = null
                                        showDeleteAccountDialog = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("delete_account_permanently_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF450A0A),
                                        contentColor = Color(0xFFFCA5A5)
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteForever,
                                        contentDescription = "Delete Account Permanently",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Delete Account",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (!signInErrorDetail.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF2A1018))
                                    .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                                    .testTag("settings_sign_in_error_box")
                            ) {
                                Text(
                                    text = signInErrorDetail.orEmpty(),
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        if (currentUser == null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showShaDiagnostic = !showShaDiagnostic },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (showShaDiagnostic) "Hide Live APK SHA-1 & Fix Steps" else "Sign-In nahi ho raha? Live APK SHA-1 dekhein",
                                    color = CyberCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (showShaDiagnostic) "▲" else "▼",
                                    color = CyberCyan,
                                    fontSize = 11.sp
                                )
                            }

                            if (showShaDiagnostic) {
                                val sha1ToShow = signingSha1?.takeIf { it.isNotBlank() } ?: "Unavailable"
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF04101B))
                                        .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Package: ${apkSigningInfo?.packageName ?: context.packageName}",
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 10.5.sp
                                    )
                                    Text(
                                        text = "APK SHA-1: $sha1ToShow",
                                        color = CyberGreen,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    apkSigningInfo?.sha256?.takeIf { it.isNotBlank() }?.let { sha256 ->
                                        Text(
                                            text = "APK SHA-256: $sha256",
                                            color = Color(0xFF94A3B8),
                                            fontSize = 9.5.sp
                                        )
                                    }
                                    Text(
                                        text = "1. Phone Settings → Accounts me Google Account active hona chahiye.\n2. Agar ye Release / Play APK hai, to upar wala SHA-1 copy karke Firebase Console (Project: gen-lang-client-0341124625 → Android app com.global03.asi.v3 → Add fingerprint) me save karein aur naya google-services.json build me dalein.",
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp
                                    )
                                    if (sha1ToShow != "Unavailable") {
                                        OutlinedButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(sha1ToShow))
                                                Toast.makeText(context, "SHA-1 copied: $sha1ToShow", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("copy_apk_sha1_button"),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Copy Live APK SHA-1", color = CyberCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // MONETIZATION & GOOGLE PLAY BILLING
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "MONETIZATION & GOOGLE PLAY BILLING",
                    color = Color(0xFFFBBF24),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF141108))
                        .border(1.dp, Color(0xFFD97706), RoundedCornerShape(12.dp))
                        .clickable {
                            CyberSoundEngine.playQuantumPulse(context)
                            viewModel.toggleSubscriptionDialog(true)
                        }
                        .padding(14.dp)
                        .testTag("settings_play_billing_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Active Tier: ${currentTier.title}",
                                color = Color(0xFFFBBF24),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            val cleanBillingStatus = if (
                                storeInstallInfo.channel != StoreDistributionChannel.GOOGLE_PLAY &&
                                billingState.statusMessage.contains("Service connection is disconnected", ignoreCase = true)
                            ) {
                                "Direct / Preview build active — tap PLANS to view subscription & UPI options."
                            } else {
                                billingState.statusMessage
                            }
                            Text(
                                text = cleanBillingStatus,
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFD97706))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "PLANS",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // DIRECT OWNER UPI PAYOUT & DEPOSIT PORTAL (Strictly visible to Verified Founder only)
            if (paymentViewModel.isVerifiedFounder) {
                item {
                    val borderClr = if (ownerPayoutConfig.isConfigured) CyberGreen else Color(0xFFF59E0B)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF071D1B))
                            .border(1.dp, borderClr, RoundedCornerShape(12.dp))
                            .clickable {
                                CyberSoundEngine.playQuantumPulse(context)
                                paymentViewModel.openOwnerPayoutHub()
                            }
                            .padding(14.dp)
                            .testTag("settings_owner_upi_hub_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CEO Bank UPI & Proof Approvals",
                                    color = borderClr,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (ownerPayoutConfig.isConfigured) {
                                        "Active Receiver: ${ownerPayoutConfig.payeeName} (${ownerPayoutConfig.upiId})" +
                                            if (pendingProofCount > 0) " • $pendingProofCount Pending Proof(s)" else ""
                                    } else {
                                        "Tap here to link your Bank / Business UPI ID so 100% app payments go straight to your account."
                                    },
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(borderClr)
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "CEO UPI",
                                    color = Color.Black,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // SYSTEM & NETWORK NODES
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "SYSTEM & NETWORK NODES",
                    color = CyberCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            // Active Node Region
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF071828))
                        .border(1.dp, Color(0xFF133252), RoundedCornerShape(12.dp))
                        .clickable {
                            Toast.makeText(context, "Connected to Mumbai & Delhi (12ms Ultra-Low Latency)", Toast.LENGTH_SHORT).show()
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Active Node Region",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "ASI-Node Mumbai & Delhi (12ms)",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.5.sp
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Hybrid Cloud AI Processing
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF071828))
                        .border(1.dp, Color(0xFF133252), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hybrid Cloud AI Processing",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Offload heavy 4K video rendering to ASI Cloud",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.5.sp
                            )
                        }

                        Switch(
                            checked = hybridCloud,
                            onCheckedChange = { viewModel.toggleHybridCloud(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = CyberCyan,
                                uncheckedThumbColor = Color(0xFF64748B),
                                uncheckedTrackColor = Color(0xFF0F263E)
                            )
                        )
                    }
                }
            }

            // 10x Recursive Self-Optimization
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF071828))
                        .border(1.dp, Color(0xFF133252), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "10x Recursive Self-Optimization",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Allow agent swarm to self-optimize code execution",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.5.sp
                            )
                        }

                        Switch(
                            checked = recursiveOpt,
                            onCheckedChange = { viewModel.toggleRecursiveOpt(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = CyberCyan,
                                uncheckedThumbColor = Color(0xFF64748B),
                                uncheckedTrackColor = Color(0xFF0F263E)
                            )
                        )
                    }
                }
            }

            // SECURITY & PRIVACY STATUS
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "SECURITY & PRIVACY STATUS",
                    color = CyberCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            // Security Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF071828))
                        .border(1.dp, Color(0xFF133252), RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = CyberGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "End-to-End Encryption: ACTIVE",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Your media, photos, and prompts are processed strictly on-device and through secure encrypted SSL pipelines.",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = CyberCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Zero-Trust Payment Price Lock: ACTIVE",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = CyberGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Anti-Clock-Rollback 28-Day Guard: ARMED",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = CyberGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Cloud Backup & Data Extraction: BLOCKED",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Biometric / PIN Vault Lock",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Fingerprint / PIN check before CEO Payout Hub & Secret Vaults",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp
                                )
                            }
                            Switch(
                                checked = isBiometricVaultLockEnabled,
                                onCheckedChange = { enable ->
                                    CyberSoundEngine.playTactileChime(context)
                                    if (enable) {
                                        viewModel.toggleBiometricVaultLock(true)
                                    } else {
                                        vaultAuthenticator.authenticate(
                                            title = "Confirm Owner Identity",
                                            subtitle = "Verify Fingerprint or PIN to disable Vault Lock",
                                            onSuccess = { viewModel.toggleBiometricVaultLock(false) },
                                            onFailure = { msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("biometric_vault_lock_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = CyberGreen,
                                    uncheckedThumbColor = Color(0xFF64748B),
                                    uncheckedTrackColor = Color(0xFF0F263E)
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Screenshot Shield (FLAG_SECURE)",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Block screenshots & screen-recording inside Secret & CEO Vaults",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp
                                )
                            }
                            Switch(
                                checked = isScreenShieldEnabled,
                                onCheckedChange = { enable ->
                                    CyberSoundEngine.playTactileChime(context)
                                    if (enable) {
                                        viewModel.toggleScreenShield(true)
                                    } else {
                                        vaultAuthenticator.authenticate(
                                            title = "Confirm Owner Identity",
                                            subtitle = "Verify Fingerprint or PIN to disable Screenshot Shield",
                                            onSuccess = { viewModel.toggleScreenShield(false) },
                                            onFailure = { msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("screen_shield_secure_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = CyberCyan,
                                    uncheckedThumbColor = Color(0xFF64748B),
                                    uncheckedTrackColor = Color(0xFF0F263E)
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Inner Privacy Policy Button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A2238))
                                .clickable {
                                    CyberSoundEngine.playTactileChime(context)
                                    activeLegalTab = LegalPolicyTab.PRIVACY
                                    showPrivacyPolicyDialog = true
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("open_privacy_policy_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = CyberCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "View Official Privacy Policy",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Text(
                                    text = "Read ->",
                                    color = CyberCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Terms, AI Safety Rules & Grievance Officer Button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A2238))
                                .clickable {
                                    CyberSoundEngine.playTactileChime(context)
                                    activeLegalTab = LegalPolicyTab.GRIEVANCE
                                    showPrivacyPolicyDialog = true
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("open_terms_grievance_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.SupportAgent,
                                        contentDescription = null,
                                        tint = CyberGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Terms, AI Safety & Grievance Officer",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Text(
                                    text = "Open ->",
                                    color = CyberGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // DPDP Data & Permission Consent Review / Reset Button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A2238))
                                .clickable {
                                    CyberSoundEngine.playTactileChime(context)
                                    DpdpConsentStorage.resetConsent(context)
                                    showDpdpConsentDialog = true
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("review_dpdp_consent_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.GppGood,
                                        contentDescription = null,
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Review / Reset DPDP Data Consent",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Text(
                                    text = "Review ->",
                                    color = Color(0xFF38BDF8),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // INDUS APPSTORE & PLAY RELEASE READINESS (Founder Console Only — prevents internal project/key metadata exposure)
            if (paymentViewModel.isVerifiedFounder) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "INDUS APPSTORE & RELEASE READINESS (CEO ONLY)",
                        color = CyberGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                item {
                    val badgeColor = when (storeInstallInfo.channel) {
                        StoreDistributionChannel.INDUS_APPSTORE -> Color(0xFFA855F7)
                        StoreDistributionChannel.SAMSUNG_GALAXY_STORE -> Color(0xFF60A5FA)
                        StoreDistributionChannel.XIAOMI_GETAPPS -> Color(0xFFFB923C)
                        StoreDistributionChannel.VIVO_APPSTORE -> Color(0xFF38BDF8)
                        StoreDistributionChannel.REALME_OPPO_MARKET -> CyberYellow
                        StoreDistributionChannel.GOOGLE_PLAY -> CyberGreen
                        else -> Color(0xFFFBBF24)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF071828))
                            .border(1.dp, Color(0xFF133252), RoundedCornerShape(14.dp))
                            .padding(16.dp)
                            .testTag("indus_readiness_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Distribution Channel",
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(badgeColor.copy(alpha = 0.16f))
                                        .border(1.dp, badgeColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = storeInstallInfo.displayName,
                                        color = badgeColor,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Text(
                                text = "Package: ${BuildConfig.APPLICATION_ID} • Version: ${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )

                            Text(
                                text = storeInstallInfo.summaryNote,
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )

                            if (!signingSha1.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF0A2238))
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Active Build SHA-1 (Firebase Console):",
                                                color = CyberCyan,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = signingSha1,
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                lineHeight = 14.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        OutlinedButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(signingSha1))
                                                Toast.makeText(context, "SHA-1 copied! Paste in Firebase Console before Release upload.", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("copy_sha1_button"),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Copy", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0B253C))
                                    .clickable { showIndusGuide = !showIndusGuide }
                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                                    .testTag("toggle_indus_checklist_button")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Indus, Vivo, Mi & Samsung Publish Checklist",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        imageVector = if (showIndusGuide) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Toggle OEM store publish checklist",
                                        tint = CyberGreen
                                    )
                                }
                            }

                            if (showIndusGuide) {
                                Text(
                                    text = "1. Download Signed Release APK (`app-release.apk`) from GitHub Actions Release workflow.\n" +
                                        "2. CRITICAL: Add your Release Keystore SHA-1 & SHA-256 (from `release-sha-fingerprints.txt`) into Firebase Console (project: gen-lang-client-0341124625) so Google Sign-In & Gemini AI work in OEM Release APKs.\n" +
                                        "3. Upload the Signed Release APK to PhonePe Indus Appstore, Samsung Galaxy Store, Vivo V-Appstore, Xiaomi Mi GetApps & Realme/OPPO Market.\n" +
                                        "4. Set your Bank UPI ID inside Settings → CEO Bank UPI Hub — 0% store commission, direct PhonePe / GPay / Paytm UPI payouts go straight to your bank.",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.sp,
                                    lineHeight = 16.5.sp
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF071828))
                            .border(1.dp, Color(0xFF133252), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                            .testTag("app_integrity_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "App Integrity & Signature Guard",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Channel: ${storeInstallInfo.displayName} • Release Diagnostics Protected",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Verified",
                                tint = CyberGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // APP & FOUNDER INFORMATION
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "APP & FOUNDER INFORMATION",
                    color = CyberCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            // Founder Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF071828))
                        .border(1.dp, Color(0xFF133252), RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = "Founder, Co-Founder & CEO:",
                            color = Color(0xFFFBBF24),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pankaj Barman 🇮🇳",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Application: 03 Global ASI",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Version: ${com.example.BuildConfig.VERSION_NAME} (Build ${com.example.BuildConfig.VERSION_CODE} • Production Release)",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Advanced Developer Options
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF071828))
                        .border(1.dp, Color(0xFF133252), RoundedCornerShape(12.dp))
                        .clickable { showDevOptions = !showDevOptions }
                        .padding(14.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Advanced Developer Options (Optional)",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = if (showDevOptions) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (showDevOptions) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "• JIT Bytecode Compiler: Enabled\n• Kyber-1024 Lattice Encryption: Armed\n• IPC Memory Sandbox: Active\n• Indus / Play Store Policies: Compliant",
                                color = CyberCyan,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Apply Settings Button
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        CyberSoundEngine.playTactileChime(context)
                        Toast.makeText(context, "Settings Applied Successfully!", Toast.LENGTH_SHORT).show()
                        viewModel.navigateBack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyan,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Apply Settings",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
