package com.example.components

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.auth.GoogleAuthHelper
import com.example.billing.DirectUpiPaymentEngine
import com.example.data.PaymentItemType
import com.example.data.UpiAppTarget
import com.example.data.UpiCallbackResult
import com.example.data.UpiCallbackStatus
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import com.example.util.CyberSoundEngine
import com.example.util.StoreDistributionChannel
import com.example.util.StoreInstallerDetector
import com.example.viewmodel.PaymentViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DirectUpiCheckoutDialog(
    paymentViewModel: PaymentViewModel,
    itemType: PaymentItemType,
    itemKey: String,
    itemTitle: String,
    amountInr: Int,
    onDismiss: () -> Unit,
    onPaymentUnlocked: (orderReference: String, autoVerified: Boolean) -> Unit = { _, _ -> },
    onOpenFounderSetup: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val auth = remember { GoogleAuthHelper.getFirebaseAuthOrNull(context) }

    val ownerConfig by paymentViewModel.ownerPayoutConfig.collectAsState()
    val activePaytmOrderId by paymentViewModel.activePaytmOrderId.collectAsState()
    val isBusy by paymentViewModel.isBusy.collectAsState()
    val actionMessage by paymentViewModel.actionMessage.collectAsState()
    val storeInstallInfo = remember(context) { StoreInstallerDetector.detect(context) }
    val isPlayStoreRestricted =
        storeInstallInfo.channel == StoreDistributionChannel.GOOGLE_PLAY &&
            !paymentViewModel.isVerifiedFounder

    val installedUpiApps = remember(context) { DirectUpiPaymentEngine.detectInstalledUpiApps(context) }
    var orderRef by remember(itemKey, amountInr) {
        mutableStateOf(DirectUpiPaymentEngine.generateOrderReference())
    }
    var lastSelectedApp by remember { mutableStateOf(UpiAppTarget.ANY_UPI) }
    var callbackResult by remember { mutableStateOf<UpiCallbackResult?>(null) }
    var showQrCode by remember { mutableStateOf(false) }
    var showProofSection by remember { mutableStateOf(true) }

    var utrInput by remember { mutableStateOf("") }
    var capturedTxnId by remember { mutableStateOf("") }
    var proofNote by remember { mutableStateOf("") }
    var screenshotBase64 by remember { mutableStateOf("") }
    var screenshotPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isCompressingShot by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val userProfileId = paymentViewModel.userProfileId
    val upiUri = remember(ownerConfig, orderRef, amountInr, itemTitle, userProfileId) {
        if (!ownerConfig.isConfigured) null
        else {
            val profileTag = userProfileId.takeIf { it.isNotBlank() }?.let { " [$it]" }.orEmpty()
            DirectUpiPaymentEngine.buildUpiPayUri(
                upiId = ownerConfig.upiId,
                payeeName = ownerConfig.payeeName,
                orderRef = orderRef,
                note = "${ownerConfig.notePrefix.ifBlank { "03 Global ASI" }} - $itemTitle$profileTag",
                amountInr = amountInr,
                merchantCode = ownerConfig.merchantCode
            )
        }
    }

    val qrBitmap = remember(upiUri, showQrCode) {
        if (showQrCode && upiUri != null) {
            DirectUpiPaymentEngine.generateUpiQrBitmap(upiUri.toString(), 512)
        } else {
            null
        }
    }

    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val parsed = DirectUpiPaymentEngine.parseUpiActivityResponse(
            resultCode = activityResult.resultCode,
            data = activityResult.data
        )
        callbackResult = parsed
        val confirmedTxnId = parsed.txnId.ifBlank { parsed.approvalRefNo }.trim()
        if (confirmedTxnId.isNotBlank()) {
            capturedTxnId = confirmedTxnId
        }
        if (DirectUpiPaymentEngine.isValidNpciUtr(confirmedTxnId)) {
            utrInput = confirmedTxnId
        } else if (parsed.txnId.isNotBlank() && utrInput.isBlank()) {
            utrInput = parsed.txnId.filter { it.isDigit() }.take(12)
        }
        if (parsed.status == UpiCallbackStatus.SUCCESS) {
            CyberSoundEngine.playQuantumPulse(context)
        }
        showProofSection = true
    }

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri == null) return@rememberLauncherForActivityResult
        isCompressingShot = true
        localError = null
        scope.launch {
            val encoded = withContext(Dispatchers.IO) {
                DirectUpiPaymentEngine.compressScreenshotToBase64(context, pickedUri)
            }
            isCompressingShot = false
            if (encoded.isNullOrBlank()) {
                localError = "Could not compress screenshot. Please choose a clearer payment screenshot."
            } else {
                screenshotBase64 = encoded
                screenshotPreviewBitmap = withContext(Dispatchers.Default) {
                    DirectUpiPaymentEngine.decodeBase64Bitmap(encoded)
                }
                Toast.makeText(context, "Payment screenshot attached!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            paymentViewModel.clearActionMessage()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, activePaytmOrderId, ownerConfig.isPaytmGatewayReady) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val pendingOrder = activePaytmOrderId
                if (!pendingOrder.isNullOrBlank() && ownerConfig.isPaytmGatewayReady) {
                    paymentViewModel.verifyPaytmGatewayOrder(pendingOrder) { verifyRes ->
                        if (verifyRes.unlocked) {
                            CyberSoundEngine.playQuantumPulse(context)
                            onPaymentUnlocked("PAYTM_$pendingOrder", true)
                        } else if (verifyRes.message.isNotBlank()) {
                            localError = verifyRes.message
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .clickable { onDismiss() }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .fillMaxHeight(0.94f)
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(CyberGreen, CyberCyan, Color(0xFFF59E0B))),
                        RoundedCornerShape(22.dp)
                    )
                    .testTag("direct_upi_checkout_dialog"),
                color = Color(0xFF07111E)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DIRECT OWNER UPI CHECKOUT",
                                color = CyberGreen,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "PhonePe • GPay • Paytm • BHIM (0% Store Fee)",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.5.sp
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_direct_upi_dialog")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Direct UPI", tint = Color.White)
                        }
                    }

                    localError?.takeIf { it.isNotBlank() }?.let { topErr ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF3B1219))
                                .border(1.dp, Color(0xFFF87171), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = topErr,
                                color = Color(0xFFFECACA),
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isPlayStoreRestricted) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF281908))
                                    .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(14.dp))
                                    .padding(14.dp)
                                    .testTag("play_policy_upi_notice")
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Google Play Store Billing Policy Active",
                                        color = Color(0xFFFBBF24),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Because this app was installed via Google Play Store, digital VIP & Pro Tool upgrades must use Google Play Checkout. Please close and tap Subscribe / Buy via Google Play.",
                                        color = Color(0xFFFDE68A),
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )
                                    Button(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFF59E0B),
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Use Google Play Checkout", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    }
                                }
                            }
                        } else {
                        // Google Sign-In Gate when not signed in
                        if (!paymentViewModel.isSignedIn) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF0C2238))
                                    .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                    .padding(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Step 1: Sign in with Google First",
                                        color = CyberCyan,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Link your Google account so UPI receipt, UTR proof & VIP unlock stay saved across devices.",
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp
                                    )
                                    Button(
                                        onClick = {
                                            if (isSigningIn) return@Button
                                            val firebaseAuth = auth
                                            if (firebaseAuth == null) {
                                                localError = "Google Sign-In unavailable in preview mode."
                                                return@Button
                                            }
                                            isSigningIn = true
                                            localError = null
                                            scope.launch {
                                                val res = GoogleAuthHelper.signInWithGoogleInteractive(context, firebaseAuth)
                                                isSigningIn = false
                                                res.onFailure { err ->
                                                    localError = err.message ?: "Google Sign-In failed."
                                                }
                                            }
                                        },
                                        enabled = !isSigningIn,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("upi_checkout_sign_in_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CyberCyan,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = if (isSigningIn) "Signing in..." else "Continue with Google",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Order Summary & Direct Owner Receiver Details
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0A1D30))
                                .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = itemTitle,
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 17.sp,
                                            maxLines = 2
                                        )
                                        Text(
                                            text = "Order Ref: $orderRef",
                                            color = Color(0xFF94A3B8),
                                            fontSize = 10.sp
                                        )
                                        if (userProfileId.isNotBlank()) {
                                            Text(
                                                text = "03 Profile ID: $userProfileId",
                                                color = CyberCyan,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF064E3B))
                                            .border(1.dp, CyberGreen, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 11.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "₹$amountInr",
                                            color = CyberGreen,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                HorizontalDivider(color = Color(0xFF173350))

                                if (ownerConfig.isConfigured) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Direct Receiver (Owner Original Account):",
                                                color = Color(0xFFFBBF24),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${ownerConfig.payeeName} • ${ownerConfig.upiId}",
                                                color = Color.White,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                lineHeight = 15.sp
                                            )
                                            Text(
                                                text = "Verified Merchant UPI (Receive-Only • Founder Bank Check)",
                                                color = Color(0xFF94A3B8),
                                                fontSize = 10.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(ownerConfig.upiId))
                                                Toast.makeText(context, "Owner UPI ID copied!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("copy_owner_upi_button"),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy Owner UPI ID",
                                                tint = CyberCyan,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Copy", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF281908))
                                            .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(12.dp))
                                            .padding(10.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = if (paymentViewModel.isVerifiedFounder) {
                                                    "Owner Bank UPI ID Not Configured Yet"
                                                } else {
                                                    "Direct UPI Checkout Initializing"
                                                },
                                                color = Color(0xFFFBBF24),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = when {
                                                    paymentViewModel.isVerifiedFounder ->
                                                        "CEO Pankaj Barman: Set your original PhonePe/GPay/Bank UPI ID once so every app payment arrives straight into your bank account."
                                                    storeInstallInfo.isPlayBillingSupported ->
                                                        "Merchant UPI channel is updating. Please try Google Play Billing or retry shortly."
                                                    else ->
                                                        "Founder UPI receiving channel is updating. Please retry shortly or contact global03official@gmail.com."
                                                },
                                                color = Color(0xFFFDE68A),
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp
                                            )
                                            if (paymentViewModel.isVerifiedFounder) {
                                                Button(
                                                    onClick = {
                                                        onDismiss()
                                                        onOpenFounderSetup()
                                                    },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("open_founder_upi_setup_from_checkout"),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color(0xFFF59E0B),
                                                        contentColor = Color.Black
                                                    ),
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Text("Set Owner UPI ID Now", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Callback status banner if returning from UPI app
                        callbackResult?.let { res ->
                            val bannerColor = when (res.status) {
                                UpiCallbackStatus.SUCCESS -> CyberGreen
                                UpiCallbackStatus.SUBMITTED -> Color(0xFFFBBF24)
                                UpiCallbackStatus.FAILURE, UpiCallbackStatus.CANCELLED -> Color(0xFFF87171)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bannerColor.copy(alpha = 0.14f))
                                    .border(1.dp, bannerColor, RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = when (res.status) {
                                            UpiCallbackStatus.SUCCESS -> "✅ UPI APP RETURNED — ATTACH SCREENSHOT & SUBMIT PROOF"
                                            UpiCallbackStatus.SUBMITTED -> "⏳ UPI PENDING — SUBMIT UTR + SCREENSHOT BELOW"
                                            else -> "⚠️ PAYMENT NOT CONFIRMED — NEED PROOF OR RETRY"
                                        },
                                        color = bannerColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = res.message,
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp
                                    )
                                    if (res.status == UpiCallbackStatus.SUCCESS || res.status == UpiCallbackStatus.SUBMITTED) {
                                        Text(
                                            text = "Neeche 12-digit UTR confirm karein, Payment Screenshot attach karein, aur apna 03 Profile ID ke saath Submit dabayein.",
                                            color = Color(0xFFFDE68A),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Step 2: Instant Automatic Paytm Business Gateway (when backend server URL is live)
                        if (ownerConfig.isPaytmGatewayReady) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF06251F))
                                    .border(1.5.dp, CyberGreen, RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "⚡ PAYTM BUSINESS • AUTOMATIC INSTANT VIP",
                                        color = CyberGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Paytm, PhonePe, GPay ya Card se pay karein — server real-time verify karke bina wait ke VIP turant ON karega (MID: ${ownerConfig.paytmMid}).",
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                    Button(
                                        onClick = {
                                            if (!paymentViewModel.isSignedIn) {
                                                localError = "Step 1 me pehle Google Sign-In karein."
                                                return@Button
                                            }
                                            localError = null
                                            paymentViewModel.initiatePaytmGatewayOrder(
                                                itemType = itemType,
                                                itemKey = itemKey,
                                                itemTitle = itemTitle,
                                                amountInr = amountInr,
                                                onInitiated = { initRes ->
                                                    if (!com.example.billing.PaytmGatewayClient.isSafeHttpsUrl(initRes.checkoutPageUrl)) {
                                                        localError = "Unsafe checkout URL blocked. Please use UPI QR below."
                                                        return@initiatePaytmGatewayOrder
                                                    }
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(initRes.checkoutPageUrl))
                                                    runCatching { context.startActivity(intent) }
                                                        .onFailure {
                                                            localError = "Browser launch failed. Please install a web browser or use UPI QR below."
                                                        }
                                                },
                                                onError = { errMsg ->
                                                    localError = errMsg
                                                }
                                            )
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("pay_automatic_paytm_gateway_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CyberGreen,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = if (isBusy) "Connecting Paytm..." else "Pay ₹$amountInr Automatically via Paytm",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.5.sp
                                        )
                                    }

                                    if (!activePaytmOrderId.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                val pendingOrder = activePaytmOrderId ?: return@OutlinedButton
                                                paymentViewModel.verifyPaytmGatewayOrder(pendingOrder) { verifyRes ->
                                                    if (verifyRes.unlocked) {
                                                        CyberSoundEngine.playQuantumPulse(context)
                                                        onPaymentUnlocked("PAYTM_$pendingOrder", true)
                                                    } else {
                                                        localError = verifyRes.message
                                                    }
                                                }
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("recheck_paytm_gateway_order_button"),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, CyberCyan),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = "Re-Check Paytm Payment Status",
                                                color = CyberCyan,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Launch Any Payment App (PhonePe, GPay, Paytm, BHIM, Chooser)
                        if (ownerConfig.isConfigured && upiUri != null) {
                            Text(
                                text = "Choose Your Payment App (Enter PIN to Send Directly)",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )

                            val rows = UpiAppTarget.entries.chunked(2)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rows.forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { appTarget ->
                                            val isInstalled = installedUpiApps[appTarget] == true
                                            val accent = Color(appTarget.accentHex)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 56.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(0xFF0B1C2E))
                                                    .border(
                                                        1.5.dp,
                                                        if (isInstalled) accent else Color(0xFF1F3854),
                                                        RoundedCornerShape(14.dp)
                                                    )
                                                    .clickable(enabled = !isBusy) {
                                                        CyberSoundEngine.playQuantumPulse(context)
                                                        localError = null
                                                        lastSelectedApp = appTarget
                                                        val launchIntent = DirectUpiPaymentEngine.buildPaymentLaunchIntent(
                                                            context = context,
                                                            upiUri = upiUri,
                                                            target = appTarget
                                                        )
                                                        if (launchIntent != null) {
                                                            upiLauncher.launch(launchIntent)
                                                        } else {
                                                            // Graceful fallback: open generic chooser or QR
                                                            val anyChooser = DirectUpiPaymentEngine.buildPaymentLaunchIntent(
                                                                context = context,
                                                                upiUri = upiUri,
                                                                target = UpiAppTarget.ANY_UPI
                                                            )
                                                            if (anyChooser != null) {
                                                                lastSelectedApp = UpiAppTarget.ANY_UPI
                                                                upiLauncher.launch(anyChooser)
                                                            } else {
                                                                showQrCode = true
                                                                localError = "${appTarget.label} is not installed on this device. Scan the UPI QR code or copy Owner UPI ID to pay, then submit UTR/Screenshot below."
                                                            }
                                                        }
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                                    .testTag("upi_pay_btn_${appTarget.name.lowercase()}"),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = appTarget.label,
                                                            color = Color.White,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = if (isInstalled) "Tap to Pay ₹$amountInr" else "Open / Fallback",
                                                            color = if (isInstalled) accent else Color(0xFF64748B),
                                                            fontSize = 10.sp,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Default.ArrowOutward,
                                                        contentDescription = "Launch ${appTarget.label}",
                                                        tint = accent,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Show / Hide Bharat UPI QR Card
                            OutlinedButton(
                                onClick = { showQrCode = !showQrCode },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("toggle_upi_qr_button"),
                                border = androidx.compose.foundation.BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = "Toggle UPI QR Code",
                                    tint = CyberCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (showQrCode) "Hide Bharat UPI QR Code" else "Show Scannable Bharat UPI QR (₹$amountInr)",
                                    color = CyberCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (showQrCode && qrBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White)
                                        .padding(14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Image(
                                            bitmap = qrBitmap.asImageBitmap(),
                                            contentDescription = "Bharat UPI QR Code for ₹$amountInr",
                                            modifier = Modifier.size(190.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Scan in PhonePe / GPay / Paytm • ₹$amountInr",
                                            color = Color.Black,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = ownerConfig.upiId,
                                            color = Color(0xFF334155),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Step 3: Payment Problem Fallback — Submit UTR Number or Payment Screenshot
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF101929))
                                .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { showProofSection = !showProofSection }
                                        .testTag("toggle_payment_proof_section"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Paid? Submit UTR + Screenshot + Profile ID",
                                            color = Color(0xFFFBBF24),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "12-digit UTR, Payment Screenshot aur aapka 03 Profile ID teeno zaroori hain — Founder verify karte hi plan ON hoga.",
                                            color = Color(0xFF94A3B8),
                                            fontSize = 10.5.sp,
                                            lineHeight = 14.sp
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showProofSection) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Expand proof form",
                                        tint = Color(0xFFFBBF24)
                                    )
                                }

                                if (showProofSection) {
                                    // Auto-locked 03 Profile ID row (cannot be spoofed to another account)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF081423))
                                            .border(1.dp, CyberCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "03 Profile ID (Auto-Locked to Your Google Account)",
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 10.sp
                                                )
                                                Text(
                                                    text = userProfileId.ifBlank { "Sign in with Google above to activate ID" },
                                                    color = if (userProfileId.isNotBlank()) CyberCyan else Color(0xFFFBBF24),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.testTag("checkout_locked_profile_id")
                                                )
                                            }
                                            if (userProfileId.isNotBlank()) {
                                                TextButton(
                                                    onClick = {
                                                        clipboard.setText(AnnotatedString(userProfileId))
                                                        Toast.makeText(context, "Profile ID copied: $userProfileId", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier
                                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                        .testTag("copy_checkout_profile_id_button")
                                                ) {
                                                    Text("Copy ID", color = CyberGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = utrInput,
                                        onValueChange = { utrInput = it.filter { ch -> ch.isDigit() }.take(12); localError = null },
                                        label = { Text("12-Digit UTR / UPI Ref No. (Required)", fontSize = 11.sp) },
                                        placeholder = { Text("e.g. 432819283746", fontSize = 12.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = CyberCyan,
                                            unfocusedBorderColor = Color(0xFF1E3A5F),
                                            focusedContainerColor = Color(0xFF081423),
                                            unfocusedContainerColor = Color(0xFF081423),
                                            focusedLabelColor = CyberCyan,
                                            unfocusedLabelColor = Color(0xFF94A3B8)
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("utr_number_input")
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf("PhonePe", "Google Pay", "Paytm", "BHIM UPI", "QR / Bank").forEach { appLabel ->
                                            val sel = proofNote == "Paid via $appLabel"
                                            FilterChip(
                                                selected = sel,
                                                onClick = { proofNote = "Paid via $appLabel" },
                                                label = { Text(appLabel, fontSize = 11.sp) }
                                            )
                                        }
                                    }

                                    // Zero-permission Photo Picker for Payment Screenshot
                                    OutlinedButton(
                                        onClick = {
                                            screenshotPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !isCompressingShot,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("pick_payment_screenshot_button"),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (screenshotBase64.isNotBlank()) CyberGreen else CyberCyan
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddPhotoAlternate,
                                            contentDescription = "Attach Payment Screenshot",
                                            tint = if (screenshotBase64.isNotBlank()) CyberGreen else CyberCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = when {
                                                isCompressingShot -> "Compressing screenshot..."
                                                screenshotBase64.isNotBlank() -> "Payment Screenshot Attached ✓ (Tap to Change)"
                                                else -> "Attach Payment Screenshot (Required)"
                                            },
                                            color = if (screenshotBase64.isNotBlank()) CyberGreen else CyberCyan,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    screenshotPreviewBitmap?.let { bmp ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(160.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .border(1.dp, CyberGreen, RoundedCornerShape(12.dp))
                                        ) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Selected payment screenshot preview",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color(0xFF060E18))
                                            )
                                            IconButton(
                                                onClick = {
                                                    screenshotBase64 = ""
                                                    screenshotPreviewBitmap = null
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Cancel,
                                                    contentDescription = "Remove screenshot",
                                                    tint = Color(0xFFEF4444)
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = proofNote,
                                        onValueChange = { proofNote = it.take(200) },
                                        label = { Text("Payment Note (Optional)", fontSize = 11.sp) },
                                        placeholder = { Text("e.g. Paid via PhonePe at 10:35 AM", fontSize = 12.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = CyberCyan,
                                            unfocusedBorderColor = Color(0xFF1E3A5F),
                                            focusedContainerColor = Color(0xFF081423),
                                            unfocusedContainerColor = Color(0xFF081423),
                                            focusedLabelColor = CyberCyan,
                                            unfocusedLabelColor = Color(0xFF94A3B8)
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Button(
                                        onClick = {
                                            val cleanUtr = utrInput.trim()
                                            val validUtr = DirectUpiPaymentEngine.isValidNpciUtr(cleanUtr)
                                            when {
                                                !paymentViewModel.isSignedIn || !userProfileId.matches(Regex("^ASI03-[0-9]{8}$")) -> {
                                                    localError = "Step 1 me Google Sign-In karein taaki aapka 03 Profile ID active ho sake."
                                                }
                                                !ownerConfig.isConfigured -> {
                                                    localError = "Payment receiver is initializing. Please retry shortly."
                                                }
                                                !validUtr -> {
                                                    localError = "Valid 12-digit numeric UTR number daalein (e.g. 432819283746)."
                                                }
                                                screenshotBase64.length < 100 -> {
                                                    localError = "Payment Screenshot attach karna zaroori hai (UTR + Screenshot + Profile ID teeno required)."
                                                }
                                                else -> {
                                                    localError = null
                                                    CyberSoundEngine.playQuantumPulse(context)
                                                    paymentViewModel.submitDirectUpiProof(
                                                        itemType = itemType,
                                                        itemKey = itemKey,
                                                        itemTitle = itemTitle,
                                                        amountInr = amountInr,
                                                        orderRef = orderRef,
                                                        ownerUpiId = ownerConfig.upiId,
                                                        paymentApp = lastSelectedApp.label,
                                                        upiTxnId = capturedTxnId,
                                                        utrNumber = cleanUtr,
                                                        screenshotBase64 = screenshotBase64,
                                                        proofNote = proofNote,
                                                        autoVerified = false,
                                                        onSubmitted = { proofId, unlocked ->
                                                            onPaymentUnlocked(
                                                                if (unlocked) "UPI_${cleanUtr.ifBlank { proofId }}" else "PROOF_$proofId",
                                                                unlocked
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        },
                                        enabled = !isBusy && !isCompressingShot,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("submit_upi_proof_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CyberGreen,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = if (isBusy) "Submitting Proof..." else "Submit UTR + Screenshot + Profile ID",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        localError?.takeIf { it.isNotBlank() }?.let { errMsg ->
                            Text(
                                text = errMsg,
                                color = Color(0xFFFCA5A5),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        }
                    }
                }
            }
        }
    }
}
