package com.example.components.mastertools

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
import com.example.components.DirectUpiCheckoutDialog
import com.example.data.MasterToolPricingSpec
import com.example.data.PaymentItemType
import com.example.data.SubscriptionTier
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import com.example.util.CyberSoundEngine
import com.example.util.StoreDistributionChannel
import com.example.util.StoreInstallerDetector
import com.example.util.findHostActivity
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.PaymentViewModel

@Composable
fun MasterToolUnlockDialog(
    spec: MasterToolPricingSpec,
    viewModel: AsiViewModel,
    paymentViewModel: PaymentViewModel,
    onUnlockedAndOpenTool: () -> Unit,
    onDismiss: () -> Unit,
    onTrialGranted: (() -> Unit)? = null,
    showFreeTrialButton: Boolean = true
) {
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findHostActivity() }
    val storeInstallInfo = remember(context) { StoreInstallerDetector.detect(context) }
    val isPlayStoreStrict =
        storeInstallInfo.channel == StoreDistributionChannel.GOOGLE_PLAY &&
            !paymentViewModel.isVerifiedFounder
    val hasExpiredPaidPlan by paymentViewModel.hasExpiredPaidPlan.collectAsState()
    val freeTrialRemainingMap by viewModel.freeTrialRemaining.collectAsState()
    val trialKey = remember(spec) { com.example.data.FreeTrialPolicy.trialKeyForSpec(spec) }
    val maxTrials = remember(spec) { com.example.data.FreeTrialPolicy.maxTrialsForSpec(spec) }
    val remainingTrials = freeTrialRemainingMap[trialKey] ?: maxTrials
    val effectiveNowMs = remember(hasExpiredPaidPlan) {
        com.example.util.MonotonicTimeGuard.getEffectiveNowMillis(context)
    }
    val isToolExpired = paymentViewModel.myPaymentProofs.collectAsState().value.any { proof ->
        proof.isExpiredAfter28Days(effectiveNowMs) && (
            (proof.itemTypeEnum == PaymentItemType.PRO_TOOL && proof.itemKey == spec.passItemKey) ||
                (proof.itemTypeEnum == PaymentItemType.VIP_PLAN &&
                    (proof.itemKey == spec.includedVipTier?.name || proof.itemKey == spec.upgradeVipTier.name))
            )
    }
    var checkoutTarget by remember { mutableStateOf<CheckoutTarget?>(null) }

    checkoutTarget?.let { target ->
        DirectUpiCheckoutDialog(
            paymentViewModel = paymentViewModel,
            itemType = target.itemType,
            itemKey = target.itemKey,
            itemTitle = target.itemTitle,
            amountInr = target.amountInr,
            onDismiss = { checkoutTarget = null },
            onPaymentUnlocked = { _, autoVerified ->
                if (autoVerified) {
                    target.vipTierToSync?.let { tier ->
                        viewModel.syncDirectUpiTier(tier)
                    }
                    checkoutTarget = null
                    Toast.makeText(
                        context,
                        "${target.successLabel} ACTIVE ON! Opening tool...",
                        Toast.LENGTH_LONG
                    ).show()
                    onUnlockedAndOpenTool()
                }
            },
            onOpenFounderSetup = {
                checkoutTarget = null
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
                .background(Color.Black.copy(alpha = 0.86f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 16.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.6.dp,
                        Brush.linearGradient(listOf(Color(0xFFFACC15), CyberCyan, Color(0xFFA855F7))),
                        RoundedCornerShape(22.dp)
                    )
                    .testTag("master_tool_unlock_dialog"),
                color = Color(0xFF071322)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFF59E0B).copy(alpha = 0.18f))
                                    .border(1.dp, Color(0xFFFACC15), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = "Pro Tool Lock",
                                    tint = Color(0xFFFACC15),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "PRO MASTER TOOL",
                                    color = Color(0xFFFACC15),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = spec.displayTitle,
                                    color = Color.White,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_tool_unlock_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close unlock dialog",
                                tint = Color.White
                            )
                        }
                    }

                    // Highlighted Pass Badge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0D2136))
                            .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${spec.tierLabel.uppercase()} ACCESS",
                                        color = CyberCyan,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "28-day validity • Fair daily AI limits active • Auto re-locks",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.sp
                                    )
                                }
                                Text(
                                    text = "₹${spec.priceInr}",
                                    color = Color(0xFFFACC15),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            if (isToolExpired || hasExpiredPaidPlan) {
                                Text(
                                    text = "⏳ Your 28-day plan expired. Renew via UPI to unlock this feature again.",
                                    color = Color(0xFFF87171),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            spec.highlightFeatures.forEach { feat ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = CyberGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = feat,
                                        color = Color(0xFFE2E8F0),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    // Free Testing Trial CTA (3-4 max uses per VIP plan / pass before buying)
                    if (showFreeTrialButton) {
                        OutlinedButton(
                            onClick = {
                                CyberSoundEngine.playTactileChime(context)
                                val trialResult = viewModel.consumeTrialFor(spec)
                                Toast.makeText(context, trialResult.message, Toast.LENGTH_LONG).show()
                                if (trialResult.allowed) {
                                    viewModel.grantSessionTrial(spec.toolId)
                                    if (onTrialGranted != null) {
                                        onTrialGranted()
                                    } else {
                                        onUnlockedAndOpenTool()
                                    }
                                }
                            },
                            enabled = remainingTrials > 0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("free_trial_test_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.2.dp,
                                if (remainingTrials > 0) CyberCyan else Color(0xFF334155)
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (remainingTrials > 0) CyberCyan.copy(alpha = 0.12f) else Color.Transparent,
                                contentColor = if (remainingTrials > 0) CyberCyan else Color(0xFF64748B)
                            )
                        ) {
                            Icon(
                                imageVector = if (remainingTrials > 0) Icons.Default.Science else Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (remainingTrials > 0) {
                                    "FREE TEST • $remainingTrials/$maxTrials LEFT (${spec.tierLabel.uppercase()})"
                                } else {
                                    "FREE TESTS USED (0/$maxTrials) • UPGRADE NOW"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Primary CTA: Direct UPI on Indus/OEM/APK builds, or Google Play Billing on Play Store installs
                    Button(
                        onClick = {
                            CyberSoundEngine.playQuantumPulse(context)
                            if (isPlayStoreStrict) {
                                val targetTier = spec.includedVipTier ?: spec.upgradeVipTier
                                if (hostActivity != null) {
                                    viewModel.launchBillingPurchase(hostActivity, targetTier)
                                } else {
                                    onDismiss()
                                    viewModel.toggleSubscriptionDialog(true)
                                }
                            } else {
                                val shortTitle = spec.displayTitle.take(64)
                                checkoutTarget = CheckoutTarget(
                                    itemType = spec.passItemType,
                                    itemKey = spec.passItemKey,
                                    itemTitle = "${spec.tierLabel} - $shortTitle".take(78),
                                    amountInr = spec.priceInr,
                                    vipTierToSync = if (spec.passItemType == PaymentItemType.VIP_PLAN) {
                                        spec.includedVipTier
                                    } else {
                                        null
                                    },
                                    successLabel = "${spec.tierLabel} (${spec.displayTitle})"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("unlock_single_tool_upi_button"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberGreen,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlayStoreStrict) Icons.Default.Star else Icons.Default.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isPlayStoreStrict) {
                                val targetTier = spec.includedVipTier ?: spec.upgradeVipTier
                                "UNLOCK VIA GOOGLE PLAY • ${targetTier.priceDisplay}"
                            } else {
                                "UNLOCK ${spec.tierLabel.uppercase()} • ₹${spec.priceInr} (UPI)"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Secondary CTA: Sovereign VIP ₹999 (Unlocks ALL Pro Tools) — skip if primary already is Sovereign VIP
                    val isAlreadySovereignVip = spec.passItemType == PaymentItemType.VIP_PLAN &&
                        spec.passItemKey == spec.upgradeVipTier.name
                    if (!isAlreadySovereignVip) {
                        Button(
                            onClick = {
                                CyberSoundEngine.playQuantumPulse(context)
                                if (isPlayStoreStrict) {
                                    if (hostActivity != null) {
                                        viewModel.launchBillingPurchase(hostActivity, SubscriptionTier.SOVEREIGN_VIP)
                                    } else {
                                        onDismiss()
                                        viewModel.toggleSubscriptionDialog(true)
                                    }
                                } else {
                                    checkoutTarget = CheckoutTarget(
                                        itemType = PaymentItemType.VIP_PLAN,
                                        itemKey = SubscriptionTier.SOVEREIGN_VIP.name,
                                        itemTitle = "${SubscriptionTier.SOVEREIGN_VIP.title} • 28 days",
                                        amountInr = spec.upgradeVipPriceInr,
                                        vipTierToSync = SubscriptionTier.SOVEREIGN_VIP,
                                        successLabel = SubscriptionTier.SOVEREIGN_VIP.title
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("unlock_sovereign_vip_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFD97706),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "UNLOCK ALL PRO TOOLS • VIP ₹${spec.upgradeVipPriceInr}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // All Plans / Google Play Option
                    OutlinedButton(
                        onClick = {
                            CyberSoundEngine.playTactileChime(context)
                            onDismiss()
                            viewModel.toggleSubscriptionDialog(true)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_all_vip_plans_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFACC15),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isPlayStoreStrict) "View All VIP Plans & Google Play Billing" else "View All VIP Plans & Direct UPI",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = if (isPlayStoreStrict) {
                            "Google Play Store policy mode: upgrades process securely via Google Play Billing."
                        } else {
                            "Pay via PhonePe / GPay / Paytm. Automatic UPI callback unlocks instantly; manual UTR/Screenshot unlocks after Owner check. Valid 28 days (1 month)."
                        },
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

private data class CheckoutTarget(
    val itemType: PaymentItemType,
    val itemKey: String,
    val itemTitle: String,
    val amountInr: Int,
    val vipTierToSync: SubscriptionTier?,
    val successLabel: String
)
