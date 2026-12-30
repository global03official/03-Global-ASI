package com.example.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import com.example.billing.BillingConnectionState
import com.example.data.PaymentItemType
import com.example.data.SubscriptionTier
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.util.StoreDistributionChannel
import com.example.util.StoreInstallerDetector
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.PaymentViewModel

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun SubscriptionTier.inrAmount(): Int = when (this) {
    SubscriptionTier.CREATOR_PRO -> 299
    SubscriptionTier.AGENT_PRO -> 599
    SubscriptionTier.SOVEREIGN_VIP -> 999
    SubscriptionTier.LIFETIME_VIP -> 2499
    SubscriptionTier.FREE -> 0
}

@Composable
fun SovereignSubscriptionDialog(
    viewModel: AsiViewModel,
    paymentViewModel: PaymentViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val storeInstallInfo = remember(context) { StoreInstallerDetector.detect(context) }
    val currentTier by viewModel.currentSubscriptionTier.collectAsState()
    val billingState by viewModel.billingState.collectAsState()
    val activeVipDaysRemaining by paymentViewModel.activeVipDaysRemaining.collectAsState()
    val hasExpiredPaidPlan by paymentViewModel.hasExpiredPaidPlan.collectAsState()

    val paidTiers = remember {
        listOf(
            SubscriptionTier.CREATOR_PRO,
            SubscriptionTier.AGENT_PRO,
            SubscriptionTier.SOVEREIGN_VIP,
            SubscriptionTier.LIFETIME_VIP
        )
    }

    var selectedTier by remember {
        mutableStateOf(
            if (currentTier != SubscriptionTier.FREE) currentTier else SubscriptionTier.SOVEREIGN_VIP
        )
    }
    var showFounderGuide by remember { mutableStateOf(false) }
    var showDirectUpiCheckout by remember { mutableStateOf(false) }

    if (showDirectUpiCheckout) {
        DirectUpiCheckoutDialog(
            paymentViewModel = paymentViewModel,
            itemType = PaymentItemType.VIP_PLAN,
            itemKey = selectedTier.name,
            itemTitle = "${selectedTier.title} • ${selectedTier.period}",
            amountInr = selectedTier.inrAmount().coerceAtLeast(1),
            onDismiss = { showDirectUpiCheckout = false },
            onPaymentUnlocked = { _, autoVerified ->
                if (autoVerified) {
                    viewModel.syncDirectUpiTier(selectedTier)
                    showDirectUpiCheckout = false
                    Toast.makeText(
                        context,
                        "${selectedTier.title} is now ACTIVE ON!",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            onOpenFounderSetup = {
                showDirectUpiCheckout = false
                onDismiss()
                paymentViewModel.openOwnerPayoutHub()
            }
        )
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
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .fillMaxHeight(0.92f)
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(
                            listOf(Color(0xFFF59E0B), Color(0xFFD97706), Color(0xFFB45309))
                        ),
                        RoundedCornerShape(22.dp)
                    )
                    .testTag("sovereign_subscription_dialog"),
                color = Color(0xFF0A111D)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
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
                            Text(text = "👑", fontSize = 24.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (storeInstallInfo.isPlayBillingSupported) "03 SOVEREIGN PLAY BILLING" else "03 SOVEREIGN DIRECT UPI",
                                    color = Color(0xFFFBBF24),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                )
                                Text(
                                    text = "Founder: Pankaj Barman • ${storeInstallInfo.displayName}",
                                    color = Color(0xFF38BDF8),
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_subscription_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close subscription dialog",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Active Entitlement & Store/Play Connection Status Card
                        val isConnected = billingState.connectionState == BillingConnectionState.CONNECTED
                        val hasLiveSkus = billingState.availableProductIds.isNotEmpty()
                        val statusColor = when {
                            !storeInstallInfo.isPlayBillingSupported -> CyberGreen
                            hasLiveSkus -> CyberGreen
                            isConnected -> Color(0xFFFBBF24)
                            else -> Color(0xFF94A3B8)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF111C2D))
                                .border(1.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = buildString {
                                            append("ACTIVE PLAN: ${currentTier.title.uppercase()}")
                                            val daysLeft = activeVipDaysRemaining
                                            if (currentTier != SubscriptionTier.FREE && daysLeft != null) {
                                                if (daysLeft == Int.MAX_VALUE) {
                                                    append(" • LIFETIME")
                                                } else {
                                                    append(" • $daysLeft DAY${if (daysLeft == 1) "" else "S"} LEFT")
                                                }
                                            }
                                        },
                                        color = if (currentTier == SubscriptionTier.FREE) Color(0xFFFBBF24) else CyberGreen,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 15.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(statusColor.copy(alpha = 0.16f))
                                            .border(1.dp, statusColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                !storeInstallInfo.isPlayBillingSupported -> "DIRECT UPI READY"
                                                hasLiveSkus -> "PLAY SKUS LIVE"
                                                isConnected -> "PLAY READY"
                                                billingState.connectionState == BillingConnectionState.CONNECTING -> "CONNECTING"
                                                else -> "DIRECT UPI READY"
                                            },
                                            color = if (!storeInstallInfo.isPlayBillingSupported) CyberGreen else statusColor,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                if (hasExpiredPaidPlan && currentTier == SubscriptionTier.FREE) {
                                    Text(
                                        text = "⏳ Aapka pichhla 28-din ka VIP plan expire ho gaya hai aur tools dubara lock ho gaye hain. Dobara unlock karne ke liye plan renew karein.",
                                        color = Color(0xFFF87171),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 15.sp
                                    )
                                }

                                Text(
                                    text = if (!storeInstallInfo.isPlayBillingSupported) {
                                        "${storeInstallInfo.displayName}: ${storeInstallInfo.summaryNote}"
                                    } else {
                                        billingState.statusMessage
                                    },
                                    color = if (storeInstallInfo.channel == StoreDistributionChannel.INDUS_APPSTORE) Color(0xFFD8B4FE) else Color(0xFFCBD5E1),
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )

                                Text(
                                    text = if (paymentViewModel.userProfileId.isNotBlank()) {
                                        "03 Profile ID: ${paymentViewModel.userProfileId} (Required for VIP Payment Verify)"
                                    } else {
                                        "Sign in with Google at checkout to generate your unique 03 Profile ID"
                                    },
                                    color = CyberCyan,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("subscription_profile_id_label")
                                )

                                if (storeInstallInfo.isPlayBillingSupported && !billingState.activeOrderId.isNullOrBlank()) {
                                    Text(
                                        text = "Play Order ID: ${billingState.activeOrderId}",
                                        color = CyberCyan,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                if (storeInstallInfo.isPlayBillingSupported && billingState.isPendingPurchase) {
                                    Text(
                                        text = "⏳ Pending transaction detected. Entitlement unlocks automatically once Google Play confirms payment.",
                                        color = Color(0xFFFBBF24),
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                        }

                        // Billing Event Feedback Banner (relevant on Google Play builds or when Play entitlement is active)
                        if (storeInstallInfo.isPlayBillingSupported || billingState.entitledTier != SubscriptionTier.FREE) {
                            billingState.lastEventMessage?.let { eventMsg ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF1F160A))
                                        .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = eventMsg,
                                            color = Color(0xFFFDE68A),
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { viewModel.clearBillingMessage() },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Dismiss billing message",
                                                tint = Color(0xFFFDE68A),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Tier Selection Cards
                        paidTiers.forEach { tier ->
                            val isSelected = selectedTier == tier
                            val isOwned = currentTier == tier
                            val skuId = tier.productId
                            val displayPrice = (skuId?.let { billingState.livePrices[it] }) ?: tier.priceDisplay
                            val isLiveOnPlay = skuId != null && billingState.availableProductIds.contains(skuId)

                            val badgeText = when {
                                isOwned -> "OWNED"
                                tier == SubscriptionTier.SOVEREIGN_VIP -> "POPULAR"
                                tier == SubscriptionTier.LIFETIME_VIP -> "BEST VALUE"
                                else -> null
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) Color(0xFF1D170C) else Color(0xFF0E1726)
                                    )
                                    .border(
                                        width = if (isSelected) 1.8.dp else 1.dp,
                                        color = when {
                                            isOwned -> CyberGreen
                                            isSelected -> Color(0xFFF59E0B)
                                            else -> Color(0xFF1E293B)
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        CyberSoundEngine.playTactileChime(context)
                                        selectedTier = tier
                                    }
                                    .padding(14.dp)
                                    .testTag("tier_card_${tier.name.lowercase()}")
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                                                imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (isSelected) Color(0xFFFBBF24) else Color(0xFF64748B),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = tier.title,
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 18.sp,
                                                maxLines = 2,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (badgeText != null) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(
                                                            if (isOwned) CyberGreen.copy(alpha = 0.2f)
                                                            else Color(0xFFD97706).copy(alpha = 0.24f)
                                                        )
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = badgeText,
                                                        color = if (isOwned) CyberGreen else Color(0xFFFBBF24),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = displayPrice,
                                                color = Color(0xFFFBBF24),
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = tier.period,
                                                color = Color(0xFF94A3B8),
                                                fontSize = 9.5.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    Text(
                                        text = tier.description,
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp
                                    )

                                    Text(
                                        text = com.example.data.DailyQuotaPolicy.summaryLineFor(tier),
                                        color = CyberCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 13.sp
                                    )

                                    if (tier != SubscriptionTier.LIFETIME_VIP && !isOwned) {
                                        val trialMap by viewModel.freeTrialRemaining.collectAsState()
                                        val maxT = com.example.data.FreeTrialPolicy.maxTrialsForKey(tier.name)
                                        val remT = trialMap[tier.name] ?: maxT
                                        Text(
                                            text = "Free Testing: $remT/$maxT trial runs left (open any locked tool of this plan to test)",
                                            color = if (remT > 0) CyberGreen else Color(0xFF94A3B8),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            lineHeight = 13.sp
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = when {
                                                storeInstallInfo.isPlayBillingSupported -> "SKU: ${skuId ?: "-"}"
                                                !tier.isSubscription -> "One-Time Lifetime Access"
                                                else -> "28-Day Direct UPI Access"
                                            },
                                            color = Color(0xFF64748B),
                                            fontSize = 9.5.sp
                                        )
                                        Text(
                                            text = when {
                                                !storeInstallInfo.isPlayBillingSupported -> "● Direct UPI Checkout"
                                                isLiveOnPlay -> "● Live on Google Play"
                                                else -> "○ Syncs on Play Console"
                                            },
                                            color = if (!storeInstallInfo.isPlayBillingSupported || isLiveOnPlay) CyberGreen else Color(0xFF64748B),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        // Expandable Founder Monetization & Payout Guide (Strictly Verified Founder Login Only)
                        if (paymentViewModel.isVerifiedFounder) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF071625))
                                    .border(1.dp, Color(0xFF143554), RoundedCornerShape(14.dp))
                                    .clickable { showFounderGuide = !showFounderGuide }
                                    .padding(14.dp)
                                    .testTag("founder_payout_guide_toggle")
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                                imageVector = Icons.Default.AccountBalance,
                                                contentDescription = null,
                                                tint = CyberCyan,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (storeInstallInfo.isPlayBillingSupported) {
                                                    "Founder Play Console & Bank Payout Guide (CEO Only)"
                                                } else {
                                                    "Founder OEM Store & 0% Fee UPI Payout Guide (CEO Only)"
                                                },
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 16.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = if (showFounderGuide) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Toggle founder guide",
                                            tint = CyberCyan
                                        )
                                    }

                                    if (showFounderGuide) {
                                        Text(
                                            text = if (storeInstallInfo.isPlayBillingSupported) {
                                                "1. Upload signed AAB (package: com.global03.asi.v3) to Google Play Console Internal/Closed Testing.\n" +
                                                    "2. Play Console → Monetize → Subscriptions: create IDs 'creator_pro_monthly' (₹299), 'agent_pro_monthly' (₹599), 'sovereign_vip_monthly' (₹999) and activate Base Plans.\n" +
                                                    "3. Monetize → In-app products: create one-time product 'lifetime_vip_unlock' (₹2,499).\n" +
                                                    "4. Play Console → Payments Profile (global03official@gmail.com): link your Indian Bank Account."
                                            } else {
                                                "1. Export Signed Release APK (package: com.global03.asi.v3) from GitHub Actions Release workflow.\n" +
                                                    "2. Upload the Signed Release APK to PhonePe Indus Appstore, Samsung Galaxy Store, Vivo V-Appstore & Xiaomi Mi GetApps.\n" +
                                                    "3. Register your Release SHA-1 & SHA-256 (from release-sha-fingerprints.txt) in Firebase Console so Google Sign-In & Gemini AI work in release builds.\n" +
                                                    "4. Sign in as Founder (global03official@gmail.com) and set your UPI ID in Settings → CEO Bank UPI Hub to collect 100% direct UPI payouts at 0% store commission."
                                            },
                                            color = Color(0xFFCBD5E1),
                                            fontSize = 11.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }

                        // 28-Day Direct UPI Validity Disclosure
                        Text(
                            text = if (storeInstallInfo.isPlayBillingSupported) {
                                "Direct UPI plans (₹299 / ₹499 / ₹599 / ₹699 / ₹999) stay active for 28 days (1 month). After 28 days, locked tools automatically re-lock until you renew. Google Play subscriptions renew per Play Store schedule."
                            } else {
                                "Direct UPI plans (₹299 / ₹499 / ₹599 / ₹699 / ₹999) stay active for 28 days (1 month). After 28 days, locked tools automatically re-lock until renewed via PhonePe / GPay / Paytm UPI."
                            },
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Primary Direct UPI Checkout (Works across Indus, Vivo, Mi, Realme & Direct APK — 0% Fee; hidden on Google Play builds for Play Billing Policy safety)
                    val selectedPrice = (selectedTier.productId?.let { billingState.livePrices[it] })
                        ?: selectedTier.priceDisplay
                    val isSelectedOwned = currentTier == selectedTier
                    val isPlayStoreStrict =
                        storeInstallInfo.channel == StoreDistributionChannel.GOOGLE_PLAY &&
                            !paymentViewModel.isVerifiedFounder

                    if (!isPlayStoreStrict) {
                        Button(
                            onClick = {
                                CyberSoundEngine.playQuantumPulse(context)
                                showDirectUpiCheckout = true
                            },
                            enabled = !isSelectedOwned,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("direct_upi_vip_buy_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberGreen,
                                contentColor = Color.Black,
                                disabledContainerColor = Color(0xFF1E293B),
                                disabledContentColor = Color(0xFF94A3B8)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val shortPlanLabel = when (selectedTier) {
                                SubscriptionTier.CREATOR_PRO -> "CREATOR PRO"
                                SubscriptionTier.AGENT_PRO -> "AGENT PRO"
                                SubscriptionTier.SOVEREIGN_VIP -> "SOVEREIGN VIP"
                                SubscriptionTier.LIFETIME_VIP -> "LIFETIME VIP"
                                else -> selectedTier.title.uppercase()
                            }
                            Text(
                                text = if (isSelectedOwned) {
                                    "$shortPlanLabel IS ACTIVE"
                                } else {
                                    "PAY $shortPlanLabel • $selectedPrice (UPI)"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Google Play Purchase CTA (only shown on Google Play installs)
                    if (storeInstallInfo.isPlayBillingSupported) {
                        Button(
                            onClick = {
                                CyberSoundEngine.playQuantumPulse(context)
                                if (activity != null) {
                                    viewModel.launchBillingPurchase(activity, selectedTier)
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Unable to locate Activity context for Google Play Checkout",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            enabled = !billingState.isBusy && !isSelectedOwned,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("play_billing_buy_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFD97706),
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFF1E293B),
                                disabledContentColor = Color(0xFF94A3B8)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (billingState.isBusy) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "SYNCING WITH GOOGLE PLAY...",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            } else if (isSelectedOwned) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = CyberGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${selectedTier.title.uppercase()} IS ACTIVE",
                                    color = CyberGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val ctaLabel = if (selectedTier.isSubscription) {
                                    "SUBSCRIBE VIA GOOGLE PLAY • $selectedPrice"
                                } else {
                                    "BUY LIFETIME VIP • $selectedPrice"
                                }
                                Text(
                                    text = ctaLabel,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Restore Purchases & Manage on Google Play
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    CyberSoundEngine.playTactileChime(context)
                                    viewModel.restorePlayPurchases()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("restore_purchases_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = CyberCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Restore",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    CyberSoundEngine.playTactileChime(context)
                                    val subUrl = "https://play.google.com/store/account/subscriptions"
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(subUrl)))
                                    }.onFailure {
                                        Toast.makeText(context, "Open Play Store → Subscriptions", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("manage_play_subscriptions_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInNew,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Manage Sub",
                                    color = Color.White,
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
}
