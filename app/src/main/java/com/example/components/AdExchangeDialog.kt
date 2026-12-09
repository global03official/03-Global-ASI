package com.example.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.auth.GoogleAuthHelper
import com.example.billing.BillingConnectionState
import com.example.data.AdCategory
import com.example.data.AdPackageTier
import com.example.data.PaymentItemType
import com.example.data.SponsoredAd
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.util.StoreDistributionChannel
import com.example.util.StoreInstallerDetector
import com.example.viewmodel.AdFeedUiState
import com.example.viewmodel.AdViewModel
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.PaymentViewModel
import kotlinx.coroutines.launch

private tailrec fun Context.findAdActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findAdActivity()
    else -> null
}

@Composable
fun AdExchangeDialog(
    asiViewModel: AsiViewModel,
    adViewModel: AdViewModel,
    paymentViewModel: PaymentViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findAdActivity() }
    val scope = rememberCoroutineScope()
    val auth = remember { GoogleAuthHelper.getFirebaseAuthOrNull(context) }
    val storeInstallInfo = remember(context) { StoreInstallerDetector.detect(context) }
    val billingState by asiViewModel.billingState.collectAsState()
    val myAdsState by adViewModel.myAdsState.collectAsState()
    val isSubmitting by adViewModel.isSubmitting.collectAsState()
    val actionMessage by adViewModel.actionMessage.collectAsState()
    val preselectedCategory by adViewModel.preselectedCategory.collectAsState()
    val myPaymentProofs by paymentViewModel.myPaymentProofs.collectAsState()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Post Paid Ad, 1 = My Campaigns
    var selectedCategory by remember(preselectedCategory) { mutableStateOf(preselectedCategory) }
    var selectedPackage by remember { mutableStateOf(AdPackageTier.STARTER_24H) }

    var advertiserName by remember { mutableStateOf("") }
    var headline by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var actionUrl by remember { mutableStateOf("") }
    var ctaLabel by remember { mutableStateOf("Visit Now") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSigningIn by remember { mutableStateOf(false) }
    var showDirectUpiCheckout by remember { mutableStateOf(false) }

    val availablePackages = remember(adViewModel.isVerifiedFounder) {
        if (adViewModel.isVerifiedFounder) AdPackageTier.entries.toList()
        else AdPackageTier.paidPackages
    }

    val approvedUpiProof = remember(myPaymentProofs, selectedPackage) {
        paymentViewModel.findApprovedProofForAdPackage(selectedPackage)
    }

    val isPlayStoreStrict =
        storeInstallInfo.channel == StoreDistributionChannel.GOOGLE_PLAY &&
            !adViewModel.isVerifiedFounder

    if (showDirectUpiCheckout && !selectedPackage.founderOnly && !isPlayStoreStrict) {
        DirectUpiCheckoutDialog(
            paymentViewModel = paymentViewModel,
            itemType = PaymentItemType.SPONSORED_AD,
            itemKey = selectedPackage.wireValue,
            itemTitle = "${selectedPackage.title} Ad (${advertiserName.trim()})",
            amountInr = selectedPackage.amountInr,
            onDismiss = { showDirectUpiCheckout = false },
            onPaymentUnlocked = { orderRef, autoVerified ->
                if (autoVerified) {
                    adViewModel.publishPaidAd(
                        advertiserName = advertiserName.trim(),
                        category = selectedCategory,
                        headline = headline.trim(),
                        description = description.trim(),
                        actionUrl = actionUrl.trim(),
                        ctaLabel = ctaLabel.trim(),
                        packageTier = selectedPackage,
                        playOrderId = orderRef,
                        onSuccess = {
                            advertiserName = ""
                            headline = ""
                            description = ""
                            actionUrl = ""
                            activeTab = 1
                        }
                    )
                    showDirectUpiCheckout = false
                }
            },
            onOpenFounderSetup = {
                showDirectUpiCheckout = false
                onDismiss()
                paymentViewModel.openOwnerPayoutHub()
            }
        )
    }

    // Consume verified Play Billing payment and publish ad automatically to Cloud Firestore
    val verifiedPayment = billingState.verifiedAdPayment
    LaunchedEffect(verifiedPayment) {
        if (verifiedPayment != null && advertiserName.trim().length >= 2 && headline.trim().length >= 3) {
            adViewModel.publishPaidAd(
                advertiserName = advertiserName,
                category = selectedCategory,
                headline = headline,
                description = description,
                actionUrl = actionUrl,
                ctaLabel = ctaLabel,
                packageTier = verifiedPayment.packageTier,
                playOrderId = verifiedPayment.orderId,
                onSuccess = {
                    advertiserName = ""
                    headline = ""
                    description = ""
                    actionUrl = ""
                    activeTab = 1
                }
            )
            asiViewModel.playBillingManager.clearVerifiedAdPayment()
        }
    }

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            adViewModel.clearActionMessage()
        }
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
                .padding(horizontal = 14.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .fillMaxHeight(0.94f)
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(CyberCyan, Color(0xFFF59E0B), CyberPink)),
                        RoundedCornerShape(22.dp)
                    )
                    .testTag("ad_exchange_dialog"),
                color = Color(0xFF07111E)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("📢", fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "03 ADEXCHANGE PORTAL",
                                    color = CyberCyan,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                )
                                Text(
                                    text = "Paid Sponsored Ads • Shopping Mall, Medical, Creator, Shop & Apps",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_ad_exchange_dialog")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close AdExchange", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 2 Tabs: Post Paid Ad | My Campaigns
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0C1B2E))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Post Paid Ad", "My Campaigns").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) CyberCyan else Color.Transparent)
                                    .clickable { activeTab = idx }
                                    .padding(vertical = 10.dp)
                                    .testTag("ad_exchange_tab_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.Black else Color(0xFFCBD5E1),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (!adViewModel.isSignedIn) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0C2238))
                                .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Google Sign-In Required for Cloud AdExchange",
                                    color = CyberCyan,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Sign in with Google to publish live paid ads or manage your campaigns.",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.sp
                                )
                                Button(
                                    onClick = {
                                        if (isSigningIn) return@Button
                                        val firebaseAuth = auth
                                        if (firebaseAuth == null) {
                                            validationError = "Google Sign-In unavailable in preview mode."
                                            return@Button
                                        }
                                        isSigningIn = true
                                        validationError = null
                                        scope.launch {
                                            val res = GoogleAuthHelper.signInWithGoogleInteractive(context, firebaseAuth)
                                            isSigningIn = false
                                            res.onFailure { err ->
                                                validationError = err.message ?: "Google Sign-In failed."
                                            }
                                        }
                                    },
                                    enabled = !isSigningIn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("ad_exchange_sign_in_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyberCyan,
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = if (isSigningIn) "Signing in..." else "Continue with Google",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (activeTab == 0) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Play Billing SKU status banner
                            val isPlayConnected = billingState.connectionState == BillingConnectionState.CONNECTED
                            val adSkuConfigured = selectedPackage.playProductId != null &&
                                billingState.availableProductIds.contains(selectedPackage.playProductId)

                            if (!selectedPackage.founderOnly) {
                                val oemDirectUpiMode = !storeInstallInfo.isPlayBillingSupported
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF0B1A2B))
                                        .border(
                                            1.dp,
                                            if (adSkuConfigured || oemDirectUpiMode) CyberGreen.copy(alpha = 0.55f) else Color(0xFFF59E0B).copy(alpha = 0.5f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = when {
                                            oemDirectUpiMode -> "${storeInstallInfo.displayName} (0% Store Commission) • Direct UPI (PhonePe / GPay / Paytm / QR) & UTR verification active."
                                            adSkuConfigured -> "Google Play SKU '${selectedPackage.playProductId}' Live (${billingState.livePrices[selectedPackage.playProductId] ?: selectedPackage.badgeText})"
                                            isPlayConnected -> "Google Play Connected • Play Console SKU '${selectedPackage.playProductId}' will process real payment once published in Play Console."
                                            else -> billingState.statusMessage
                                        },
                                        color = if (adSkuConfigured || oemDirectUpiMode) CyberGreen else Color(0xFFFCD34D),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                            }

                            Text(
                                text = "1. Select Business / Creator Category",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdCategory.entries.forEach { cat ->
                                    val sel = selectedCategory == cat
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(if (sel) CyberCyan else Color(0xFF0E2138))
                                            .border(1.dp, if (sel) CyberCyan else Color(0xFF1D3B5E), RoundedCornerShape(20.dp))
                                            .clickable { selectedCategory = cat }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("ad_category_${cat.wireValue}")
                                    ) {
                                        Text(
                                            text = "${cat.emoji} ${cat.label}",
                                            color = if (sel) Color.Black else Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "2. Ad Slot Package (Master Suite Placement)",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                availablePackages.forEach { pkg ->
                                    val sel = selectedPackage == pkg
                                    val livePrice = pkg.playProductId?.let { billingState.livePrices[it] }
                                    val displayPrice = livePrice ?: if (pkg.amountInr == 0) "₹0 (CEO)" else "₹${pkg.amountInr}"

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (sel) Color(0xFF0D2842) else Color(0xFF0A1727))
                                            .border(
                                                1.5.dp,
                                                if (sel) Color(0xFFFBBF24) else Color(0xFF17324F),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { selectedPackage = pkg }
                                            .padding(12.dp)
                                            .testTag("ad_package_${pkg.wireValue}")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pkg.title,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${pkg.durationLabel} • Shown in 03 Global ASI Master Suite",
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 10.5.sp
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) Color(0xFFFBBF24) else Color(0xFF132D49))
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = displayPrice,
                                                    color = if (sel) Color.Black else Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "3. Ad Creative Details",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )

                            AdFormField(
                                label = "Business / Mall / Clinic / Channel Name (2-60 chars)",
                                value = advertiserName,
                                onValueChange = { advertiserName = it.take(60); validationError = null },
                                placeholder = "e.g. City Central Mall / Dr. Verma Clinic / TechVlogger",
                                testTag = "ad_advertiser_input"
                            )

                            AdFormField(
                                label = "Headline / Offer Title (3-80 chars)",
                                value = headline,
                                onValueChange = { headline = it.take(80); validationError = null },
                                placeholder = "e.g. Grand Mega Sale 50% OFF Today!",
                                testTag = "ad_headline_input"
                            )

                            AdFormField(
                                label = "Offer Description / Address / Contact (5-200 chars)",
                                value = description,
                                onValueChange = { description = it.take(200); validationError = null },
                                placeholder = "e.g. Electronics, fashion, food court or full-body checkup open till 10 PM.",
                                singleLine = false,
                                testTag = "ad_description_input"
                            )

                            AdFormField(
                                label = "Website / YouTube / FB / App URL or Phone",
                                value = actionUrl,
                                onValueChange = { actionUrl = it.take(300); validationError = null },
                                placeholder = "e.g. https://youtube.com/@yourchannel or https://yourshop.in",
                                testTag = "ad_url_input"
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Visit Now", "Shop Offer", "Watch Video", "Book Now", "Download App").forEach { preset ->
                                    val isPreset = ctaLabel == preset
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isPreset) Color(0xFF0E3A54) else Color(0xFF0B1929))
                                            .border(1.dp, if (isPreset) CyberCyan else Color(0xFF1A3450), RoundedCornerShape(14.dp))
                                            .clickable { ctaLabel = preset }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = preset,
                                            color = if (isPreset) CyberCyan else Color(0xFFCBD5E1),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            validationError?.takeIf { it.isNotBlank() }?.let { errMsg ->
                                Text(
                                    text = errMsg,
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            val lastBillingMsg = billingState.lastEventMessage?.takeIf { it.isNotBlank() }
                            if ((storeInstallInfo.isPlayBillingSupported || billingState.verifiedAdPayment != null) && lastBillingMsg != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF0F2237))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = lastBillingMsg,
                                        color = Color(0xFF38BDF8),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            if (!selectedPackage.founderOnly) {
                                if (approvedUpiProof != null) {
                                    Button(
                                        onClick = {
                                            CyberSoundEngine.playQuantumPulse(context)
                                            val nameTrim = advertiserName.trim()
                                            val headTrim = headline.trim()
                                            val descTrim = description.trim()
                                            val ctaTrim = ctaLabel.trim()
                                            when {
                                                nameTrim.length < 2 -> validationError = "Please enter Advertiser / Shop / Channel name (at least 2 chars)."
                                                headTrim.length < 3 -> validationError = "Please enter Ad Headline (at least 3 chars)."
                                                descTrim.length < 5 -> validationError = "Please enter Ad Description (at least 5 chars)."
                                                ctaTrim.length < 2 -> validationError = "Please select or enter a button label."
                                                else -> {
                                                    adViewModel.publishPaidAd(
                                                        advertiserName = nameTrim,
                                                        category = selectedCategory,
                                                        headline = headTrim,
                                                        description = descTrim,
                                                        actionUrl = actionUrl.trim(),
                                                        ctaLabel = ctaTrim,
                                                        packageTier = selectedPackage,
                                                        playOrderId = "UPI_${approvedUpiProof.utrNumber.ifBlank { approvedUpiProof.orderRef }}",
                                                        onSuccess = {
                                                            advertiserName = ""
                                                            headline = ""
                                                            description = ""
                                                            actionUrl = ""
                                                            activeTab = 1
                                                        }
                                                    )
                                                }
                                            }
                                        },
                                        enabled = adViewModel.isSignedIn && !isSubmitting,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("publish_approved_upi_ad_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CyberGreen,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(
                                            text = "Verified UPI Found (${approvedUpiProof.orderRef}) • Go Live Now",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                if (!isPlayStoreStrict) {
                                    Button(
                                        onClick = {
                                            CyberSoundEngine.playQuantumPulse(context)
                                            val nameTrim = advertiserName.trim()
                                            val headTrim = headline.trim()
                                            val descTrim = description.trim()
                                            val ctaTrim = ctaLabel.trim()
                                            when {
                                                nameTrim.length < 2 -> validationError = "Please enter Advertiser / Shop / Channel name (at least 2 chars)."
                                                headTrim.length < 3 -> validationError = "Please enter Ad Headline (at least 3 chars)."
                                                descTrim.length < 5 -> validationError = "Please enter Ad Description (at least 5 chars)."
                                                ctaTrim.length < 2 -> validationError = "Please select or enter a button label."
                                                else -> showDirectUpiCheckout = true
                                            }
                                        },
                                        enabled = adViewModel.isSignedIn && !isSubmitting,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("ad_pay_direct_upi_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CyberCyan,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(
                                            text = "Pay ${selectedPackage.badgeText} via PhonePe / GPay / Paytm (Direct UPI)",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }

                            if (selectedPackage.founderOnly || storeInstallInfo.isPlayBillingSupported) {
                                Button(
                                    onClick = {
                                        CyberSoundEngine.playQuantumPulse(context)
                                        val nameTrim = advertiserName.trim()
                                        val headTrim = headline.trim()
                                        val descTrim = description.trim()
                                        val ctaTrim = ctaLabel.trim()
                                        when {
                                            nameTrim.length < 2 -> validationError = "Please enter Advertiser / Shop / Channel name (at least 2 chars)."
                                            headTrim.length < 3 -> validationError = "Please enter Ad Headline (at least 3 chars)."
                                            descTrim.length < 5 -> validationError = "Please enter Ad Description (at least 5 chars)."
                                            ctaTrim.length < 2 -> validationError = "Please select or enter a button label."
                                            selectedPackage.founderOnly && adViewModel.isVerifiedFounder -> {
                                                adViewModel.publishPaidAd(
                                                    advertiserName = nameTrim,
                                                    category = selectedCategory,
                                                    headline = headTrim,
                                                    description = descTrim,
                                                    actionUrl = actionUrl.trim(),
                                                    ctaLabel = ctaTrim,
                                                    packageTier = AdPackageTier.FOUNDER_SHOWCASE,
                                                    playOrderId = "FOUNDER_VERIFIED",
                                                    onSuccess = {
                                                        advertiserName = ""
                                                        headline = ""
                                                        description = ""
                                                        actionUrl = ""
                                                        activeTab = 1
                                                    }
                                                )
                                            }
                                            activity != null -> {
                                                asiViewModel.playBillingManager.launchAdPurchase(activity, selectedPackage)
                                            }
                                            else -> {
                                                validationError = "Unable to open Google Play checkout from this screen context."
                                            }
                                        }
                                    },
                                    enabled = adViewModel.isSignedIn && !isSubmitting && !billingState.isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("publish_paid_ad_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFD97706),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(
                                        text = if (isSubmitting || billingState.isBusy) {
                                            "Processing..."
                                        } else if (selectedPackage.founderOnly) {
                                            "Publish Verified Founder Showcase"
                                        } else {
                                            "Pay ${selectedPackage.badgeText} via Google Play & Go Live"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    } else {
                        // Tab 2: My Campaigns
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when (val state = myAdsState) {
                                is AdFeedUiState.SignedOut -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF0A192A))
                                            .border(1.dp, Color(0xFF17324F), RoundedCornerShape(14.dp))
                                            .padding(20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Sign in with Google above to view & manage your AdExchange campaigns.",
                                            color = Color(0xFF94A3B8),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                is AdFeedUiState.Loading -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = CyberCyan)
                                    }
                                }
                                is AdFeedUiState.Error -> {
                                    Text(
                                        text = state.message,
                                        color = Color(0xFFFCA5A5),
                                        fontSize = 12.sp
                                    )
                                }
                                is AdFeedUiState.Success -> {
                                    if (state.ads.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color(0xFF0A192A))
                                                .border(1.dp, Color(0xFF17324F), RoundedCornerShape(14.dp))
                                                .padding(22.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("📢", fontSize = 28.sp)
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = "No Sponsored Campaigns Yet",
                                                    color = Color.White,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Post a paid ad from the first tab to promote your Mall, Medical Clinic, YouTube/FB Channel, Shop, or App.",
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                        }
                                    } else {
                                        state.ads.forEach { ad ->
                                            MyCampaignRow(
                                                ad = ad,
                                                onToggleActive = { active -> adViewModel.toggleAdStatus(ad.id, active) },
                                                onDelete = { adViewModel.deleteAd(ad.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, color = Color(0xFF94A3B8), fontSize = 11.sp)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = Color(0xFF475569), fontSize = 12.sp) },
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 2,
            maxLines = if (singleLine) 1 else 4,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = Color(0xFF1B3552),
                cursorColor = CyberCyan,
                focusedContainerColor = Color(0xFF0A1727),
                unfocusedContainerColor = Color(0xFF0A1727)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun MyCampaignRow(
    ad: SponsoredAd,
    onToggleActive: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A192B))
            .border(
                1.dp,
                if (ad.isActive) CyberCyan.copy(alpha = 0.6f) else Color(0xFF334155),
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${ad.categoryEnum.emoji} ${ad.advertiserName}",
                    color = CyberCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (ad.isActive) Color(0xFF064E3B) else Color(0xFF334155))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (ad.isActive) "LIVE" else "PAUSED",
                        color = if (ad.isActive) CyberGreen else Color(0xFFCBD5E1),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(text = ad.headline, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            Text(text = ad.description, color = Color(0xFF94A3B8), fontSize = 11.5.sp, lineHeight = 15.sp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "👁️ ${ad.impressions} Views • 👆 ${ad.clicks} Clicks • ${ad.packageEnum.badgeText}",
                    color = Color(0xFFFBBF24),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = ad.isActive,
                        onCheckedChange = onToggleActive,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = CyberCyan
                        )
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete ad",
                            tint = Color(0xFFEF4444)
                        )
                    }
                }
            }
        }
    }
}
