package com.example.components

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.auth.GoogleAuthHelper
import com.example.billing.DirectUpiPaymentEngine
import com.example.data.OwnerPayoutConfig
import com.example.data.PaymentItemType
import com.example.data.PaymentProof
import com.example.data.PaymentVerificationStatus
import com.example.data.SponsoredAdRepository
import com.example.data.UserProfileIdGenerator
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import com.example.util.CyberSoundEngine
import com.example.viewmodel.PaymentViewModel
import kotlinx.coroutines.launch

@Composable
fun OwnerPayoutHubDialog(
    paymentViewModel: PaymentViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val auth = remember { GoogleAuthHelper.getFirebaseAuthOrNull(context) }

    val ownerConfig by paymentViewModel.ownerPayoutConfig.collectAsState()
    val myProofs by paymentViewModel.myPaymentProofs.collectAsState()
    val founderProofs by paymentViewModel.founderAllProofs.collectAsState()
    val isBusy by paymentViewModel.isBusy.collectAsState()
    val actionMessage by paymentViewModel.actionMessage.collectAsState()

    val isFounder = paymentViewModel.isVerifiedFounder
    var activeTab by remember(isFounder) { mutableIntStateOf(if (isFounder) 1 else 0) }
    var depositAmountInput by remember { mutableStateOf("499") }
    var depositPurposeInput by remember { mutableStateOf("03 Global ASI Direct Deposit") }
    var showCheckoutAmount by remember { mutableStateOf<Int?>(null) }

    // Founder UPI Setup fields
    var upiIdInput by remember(ownerConfig.upiId) { mutableStateOf(ownerConfig.upiId) }
    var payeeNameInput by remember(ownerConfig.payeeName) { mutableStateOf(ownerConfig.payeeName.ifBlank { "Pankaj Barman" }) }
    var bankLabelInput by remember(ownerConfig.bankLabel) { mutableStateOf(ownerConfig.bankLabel) }
    var merchantCodeInput by remember(ownerConfig.merchantCode) { mutableStateOf(ownerConfig.merchantCode) }
    var paytmMidInput by remember(ownerConfig.paytmMid) {
        mutableStateOf(ownerConfig.paytmMid.ifBlank { OwnerPayoutConfig.DEFAULT_PAYTM_MID })
    }
    var paytmGatewayUrlInput by remember(ownerConfig.paytmGatewayUrl) {
        mutableStateOf(ownerConfig.paytmGatewayUrl)
    }
    var gatewayHealthMessage by remember { mutableStateOf<String?>(null) }
    var ceoFilter by remember { mutableIntStateOf(0) } // 0 = Pending, 1 = Verified, 2 = All
    var zoomScreenshotBase64 by remember { mutableStateOf<String?>(null) }
    var isSigningIn by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            paymentViewModel.clearActionMessage()
        }
    }

    showCheckoutAmount?.let { checkoutAmt ->
        DirectUpiCheckoutDialog(
            paymentViewModel = paymentViewModel,
            itemType = PaymentItemType.DIRECT_DEPOSIT,
            itemKey = "DIRECT_DEPOSIT_$checkoutAmt",
            itemTitle = depositPurposeInput.trim().ifBlank { "03 Global ASI Direct Deposit" }.take(75),
            amountInr = checkoutAmt,
            onDismiss = { showCheckoutAmount = null },
            onPaymentUnlocked = { _, autoVerified ->
                if (autoVerified) {
                    showCheckoutAmount = null
                }
            },
            onOpenFounderSetup = {
                showCheckoutAmount = null
                activeTab = 1
            }
        )
    }

    zoomScreenshotBase64?.takeIf { it.isNotBlank() }?.let { zoomBase64 ->
        val fullBmp = remember(zoomBase64) {
            DirectUpiPaymentEngine.decodeBase64Bitmap(zoomBase64)
        }
        Dialog(onDismissRequest = { zoomScreenshotBase64 = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF07111E),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, CyberCyan, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Payment Screenshot Proof", color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        IconButton(onClick = { zoomScreenshotBase64 = null }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close screenshot preview", tint = Color.White)
                        }
                    }
                    if (fullBmp != null) {
                        Image(
                            bitmap = fullBmp.asImageBitmap(),
                            contentDescription = "Full size user payment screenshot",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Text("Unable to decode image preview.", color = Color(0xFFFCA5A5), fontSize = 12.sp)
                    }
                }
            }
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
                        Brush.linearGradient(listOf(Color(0xFFF59E0B), CyberGreen, CyberCyan)),
                        RoundedCornerShape(22.dp)
                    )
                    .testTag("owner_payout_hub_dialog"),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "03 DIRECT OWNER UPI & PROOF HUB",
                                color = Color(0xFFFBBF24),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Pay straight to Owner Pankaj Barman • Auto-Verify + UTR / Screenshot",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.5.sp
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_owner_payout_hub")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Payout Hub", tint = Color.White)
                        }
                    }

                    if (paymentViewModel.userProfileId.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A1D30))
                                .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Your 03 Profile ID: ${paymentViewModel.userProfileId}",
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(paymentViewModel.userProfileId))
                                    Toast.makeText(context, "03 Profile ID copied!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Text("Copy ID", color = CyberGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0C1B2E))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val tabs = if (isFounder) {
                            listOf("Deposit & My Proofs", "CEO Bank UPI & Approvals")
                        } else {
                            listOf("Deposit / Pay Direct", "My Payment Proofs (${myProofs.size})")
                        }
                        tabs.forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) Color(0xFFF59E0B) else Color.Transparent)
                                    .clickable { activeTab = idx }
                                    .padding(vertical = 10.dp)
                                    .testTag("payout_hub_tab_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.Black else Color(0xFFCBD5E1),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (!paymentViewModel.isSignedIn) {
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
                                    text = "Google Sign-In Required for Synced Payments",
                                    color = CyberCyan,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Users sign in to track deposits/proofs. CEO (${SponsoredAdRepository.FOUNDER_EMAIL}) signs in to link Bank UPI & approve proofs.",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.sp
                                )
                                Button(
                                    onClick = {
                                        if (isSigningIn) return@Button
                                        val firebaseAuth = auth ?: return@Button
                                        isSigningIn = true
                                        scope.launch {
                                            val res = GoogleAuthHelper.signInWithGoogleInteractive(context, firebaseAuth)
                                            isSigningIn = false
                                            res.onFailure { localError = it.message }
                                        }
                                    },
                                    enabled = !isSigningIn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("payout_hub_sign_in_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (isSigningIn) "Signing in..." else "Continue with Google", fontWeight = FontWeight.Bold)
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
                            // Direct Deposit / Pay Owner Card
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF0A1D30))
                                    .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                    .padding(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Deposit / Pay Directly to Owner Account",
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (ownerConfig.isConfigured) {
                                            "Receiver: ${ownerConfig.payeeName} (${ownerConfig.upiId})"
                                        } else {
                                            "Receiver: Pankaj Barman (Owner UPI Setup Pending)"
                                        },
                                        color = CyberGreen,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf("99", "199", "499", "999", "1999", "2499").forEach { preset ->
                                            val sel = depositAmountInput == preset
                                            FilterChip(
                                                selected = sel,
                                                onClick = { depositAmountInput = preset },
                                                label = { Text("₹$preset", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = depositAmountInput,
                                        onValueChange = { depositAmountInput = it.filter { ch -> ch.isDigit() }.take(6) },
                                        label = { Text("Deposit Amount (INR ₹)", fontSize = 11.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = CyberCyan,
                                            unfocusedBorderColor = Color(0xFF1E3A5F),
                                            focusedContainerColor = Color(0xFF081423),
                                            unfocusedContainerColor = Color(0xFF081423)
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("deposit_amount_input")
                                    )

                                    OutlinedTextField(
                                        value = depositPurposeInput,
                                        onValueChange = { depositPurposeInput = it.take(80) },
                                        label = { Text("Payment Purpose / Note", fontSize = 11.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = CyberCyan,
                                            unfocusedBorderColor = Color(0xFF1E3A5F),
                                            focusedContainerColor = Color(0xFF081423),
                                            unfocusedContainerColor = Color(0xFF081423)
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Button(
                                        onClick = {
                                            val amt = depositAmountInput.toIntOrNull() ?: 0
                                            if (amt < 1 || amt > 500000) {
                                                localError = "Enter a valid amount between ₹1 and ₹5,00,000."
                                            } else {
                                                localError = null
                                                CyberSoundEngine.playQuantumPulse(context)
                                                showCheckoutAmount = amt
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("open_direct_deposit_upi_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CyberGreen,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Pay ₹${depositAmountInput.ifBlank { "0" }} via PhonePe / GPay / Paytm",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                            }

                            localError?.takeIf { it.isNotBlank() }?.let { errMsg ->
                                Text(errMsg, color = Color(0xFFFCA5A5), fontSize = 11.5.sp)
                            }

                            Text(
                                text = "My Submitted Payment Proofs & Auto-Verified Receipts",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )

                            if (myProofs.isEmpty()) {
                                Text(
                                    text = "No direct UPI payments or UTR/Screenshot proofs submitted yet.",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.5.sp
                                )
                            } else {
                                myProofs.forEach { proof ->
                                    ProofStatusRowCard(
                                        proof = proof,
                                        isFounderMode = false,
                                        onCopyUtr = { text ->
                                            clipboard.setText(AnnotatedString(text))
                                            Toast.makeText(context, "Ref/UTR copied", Toast.LENGTH_SHORT).show()
                                        },
                                        onViewScreenshot = { b64 -> zoomScreenshotBase64 = b64 },
                                        onApprove = {},
                                        onReject = {}
                                    )
                                }
                            }
                        }
                    } else if (isFounder) {
                        // CEO BANK UPI SETUP & PROOF APPROVAL QUEUE
                        val totalCollected = remember(founderProofs) {
                            founderProofs.filter { it.statusEnum.isUnlocked }.sumOf { it.amountInr }
                        }
                        val pendingCount = remember(founderProofs) {
                            founderProofs.count { it.statusEnum == PaymentVerificationStatus.PENDING_REVIEW }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Revenue Summary
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF062C22))
                                        .border(1.dp, CyberGreen, RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Column {
                                        Text("Verified Received", color = Color(0xFFA7F3D0), fontSize = 10.5.sp)
                                        Text("₹$totalCollected", color = CyberGreen, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF2B1C06))
                                        .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Column {
                                        Text("Pending Proofs", color = Color(0xFFFDE68A), fontSize = 10.5.sp)
                                        Text("$pendingCount", color = Color(0xFFFBBF24), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }

                            // Owner Bank UPI Configuration Card
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF0A1D30))
                                    .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                    .padding(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Owner Original Bank / Merchant UPI Setup",
                                        color = CyberCyan,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Tip: Use a Merchant/Business UPI ID (PhonePe Business / Paytm for Business / GPay Business — ₹0 fee) + 4-digit MCC (e.g. 5734) for highest auto-success rate.",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp
                                    )

                                    OutlinedTextField(
                                        value = upiIdInput,
                                        onValueChange = { upiIdInput = it.trim().take(100) },
                                        label = { Text("Your Real UPI ID (VPA)*", fontSize = 11.sp) },
                                        placeholder = { Text("e.g. pankajbusiness@ybl", fontSize = 12.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = CyberCyan,
                                            unfocusedBorderColor = Color(0xFF1E3A5F),
                                            focusedContainerColor = Color(0xFF081423),
                                            unfocusedContainerColor = Color(0xFF081423)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ceo_upi_id_input")
                                    )

                                    OutlinedTextField(
                                        value = payeeNameInput,
                                        onValueChange = { payeeNameInput = it.take(60) },
                                        label = { Text("Account / Business Name", fontSize = 11.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = CyberCyan,
                                            unfocusedBorderColor = Color(0xFF1E3A5F),
                                            focusedContainerColor = Color(0xFF081423),
                                            unfocusedContainerColor = Color(0xFF081423)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = bankLabelInput,
                                            onValueChange = { bankLabelInput = it.take(80) },
                                            label = { Text("Bank Label", fontSize = 11.sp) },
                                            placeholder = { Text("SBI / HDFC", fontSize = 12.sp) },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = CyberCyan,
                                                unfocusedBorderColor = Color(0xFF1E3A5F),
                                                focusedContainerColor = Color(0xFF081423),
                                                unfocusedContainerColor = Color(0xFF081423)
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1.4f)
                                        )
                                        OutlinedTextField(
                                            value = merchantCodeInput,
                                            onValueChange = { merchantCodeInput = it.filter { c -> c.isDigit() }.take(4) },
                                            label = { Text("MCC (Opt)", fontSize = 11.sp) },
                                            placeholder = { Text("5734", fontSize = 12.sp) },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = CyberCyan,
                                                unfocusedBorderColor = Color(0xFF1E3A5F),
                                                focusedContainerColor = Color(0xFF081423),
                                                unfocusedContainerColor = Color(0xFF081423)
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                     OutlinedTextField(
                                        value = paytmMidInput,
                                        onValueChange = { paytmMidInput = it.trim().take(40) },
                                        label = { Text("Paytm Business Merchant ID (MID)", fontSize = 11.sp) },
                                        placeholder = { Text("sIuiDe59923479807212", fontSize = 12.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = CyberCyan,
                                            unfocusedBorderColor = Color(0xFF1E3A5F),
                                            focusedContainerColor = Color(0xFF081423),
                                            unfocusedContainerColor = Color(0xFF081423)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ceo_paytm_mid_input")
                                    )

                                    OutlinedTextField(
                                        value = paytmGatewayUrlInput,
                                        onValueChange = {
                                            paytmGatewayUrlInput = it.trim().take(200)
                                            gatewayHealthMessage = null
                                        },
                                        label = { Text("Paytm Automatic Server URL (https://...)", fontSize = 11.sp) },
                                        placeholder = { Text("https://asi03-paytm-gateway-xxxx.a.run.app", fontSize = 12.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = CyberGreen,
                                            unfocusedBorderColor = Color(0xFF1E3A5F),
                                            focusedContainerColor = Color(0xFF081423),
                                            unfocusedContainerColor = Color(0xFF081423)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ceo_paytm_gateway_url_input")
                                    )

                                    gatewayHealthMessage?.let { statusMsg ->
                                        Text(
                                            text = statusMsg,
                                            color = if (statusMsg.contains("LIVE", ignoreCase = true)) CyberGreen else Color(0xFFFBBF24),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 14.sp
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                paymentViewModel.testPaytmGatewayServer(paytmGatewayUrlInput) { res ->
                                                    gatewayHealthMessage = res.message
                                                }
                                            },
                                            enabled = !isBusy && paytmGatewayUrlInput.isNotBlank(),
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .height(48.dp)
                                                .testTag("test_paytm_gateway_button"),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, CyberGreen),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Test Server", color = CyberGreen, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }

                                        Button(
                                            onClick = {
                                                paymentViewModel.saveOwnerUpiSettings(
                                                    upiId = upiIdInput,
                                                    payeeName = payeeNameInput,
                                                    bankLabel = bankLabelInput,
                                                    merchantCode = merchantCodeInput,
                                                    notePrefix = "03 Global ASI",
                                                    paytmMid = paytmMidInput,
                                                    paytmGatewayUrl = paytmGatewayUrlInput
                                                )
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .height(48.dp)
                                                .testTag("save_owner_upi_settings_button"),
                                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = if (isBusy) "Saving..." else "Save UPI & Gateway",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }

                            // Proof Review Queue Filter
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Pending ($pendingCount)", "Verified", "All (${founderProofs.size})").forEachIndexed { idx, lbl ->
                                    FilterChip(
                                        selected = ceoFilter == idx,
                                        onClick = { ceoFilter = idx },
                                        label = { Text(lbl, fontSize = 11.sp) }
                                    )
                                }
                            }

                            val displayed = remember(founderProofs, ceoFilter) {
                                when (ceoFilter) {
                                    0 -> founderProofs.filter { it.statusEnum == PaymentVerificationStatus.PENDING_REVIEW }
                                    1 -> founderProofs.filter { it.statusEnum.isUnlocked }
                                    else -> founderProofs
                                }
                            }

                            val duplicateCounts = remember(founderProofs) {
                                founderProofs
                                    .mapNotNull { it.utrNumber.ifBlank { it.upiTxnId }.trim().takeIf { id -> id.isNotBlank() } }
                                    .groupingBy { it }
                                    .eachCount()
                            }

                            if (displayed.isEmpty()) {
                                Text(
                                    text = "No payments in this filter.",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp
                                )
                            } else {
                                displayed.forEach { proof ->
                                    val refId = proof.utrNumber.ifBlank { proof.upiTxnId }.trim()
                                    val dupCount = if (refId.isNotBlank()) (duplicateCounts[refId] ?: 1) else 1
                                    ProofStatusRowCard(
                                        proof = proof,
                                        isFounderMode = true,
                                        duplicateUtrCount = dupCount,
                                        onCopyUtr = { text ->
                                            clipboard.setText(AnnotatedString(text))
                                            Toast.makeText(context, "UTR copied!", Toast.LENGTH_SHORT).show()
                                        },
                                        onViewScreenshot = { b64 -> zoomScreenshotBase64 = b64 },
                                        onApprove = {
                                            paymentViewModel.reviewProofAsFounder(
                                                proofId = proof.id,
                                                approve = true,
                                                note = "Verified in Owner bank statement & approved."
                                            )
                                        },
                                        onReject = {
                                            paymentViewModel.reviewProofAsFounder(
                                                proofId = proof.id,
                                                approve = false,
                                                note = "UTR/Screenshot not matched in bank credit."
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        // Regular user Tab 1: My Payment Proofs
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (myProofs.isEmpty()) {
                                Text(
                                    text = "You haven't submitted any UPI payments or UTR proofs yet.",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp
                                )
                            } else {
                                myProofs.forEach { proof ->
                                    ProofStatusRowCard(
                                        proof = proof,
                                        isFounderMode = false,
                                        onCopyUtr = { text ->
                                            clipboard.setText(AnnotatedString(text))
                                            Toast.makeText(context, "Ref/UTR copied", Toast.LENGTH_SHORT).show()
                                        },
                                        onViewScreenshot = { b64 -> zoomScreenshotBase64 = b64 },
                                        onApprove = {},
                                        onReject = {}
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

@Composable
private fun ProofStatusRowCard(
    proof: PaymentProof,
    isFounderMode: Boolean,
    duplicateUtrCount: Int = 1,
    onCopyUtr: (String) -> Unit,
    onViewScreenshot: (String) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val statusColor = when (proof.statusEnum) {
        PaymentVerificationStatus.AUTO_VERIFIED, PaymentVerificationStatus.APPROVED -> CyberGreen
        PaymentVerificationStatus.PENDING_REVIEW -> Color(0xFFFBBF24)
        PaymentVerificationStatus.REJECTED -> Color(0xFFEF4444)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A192B))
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
                    text = "₹${proof.amountInr} • ${proof.itemTitle}",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = proof.statusEnum.displayLabel,
                        color = statusColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            val resolvedProfileId = proof.userProfileId.ifBlank {
                UserProfileIdGenerator.forUid(proof.userId)
            }
            if (isFounderMode) {
                Text(
                    text = "Payer: ${proof.payerName} (${proof.userEmail})",
                    color = CyberCyan,
                    fontSize = 11.sp
                )
                if (resolvedProfileId.isNotBlank()) {
                    Text(
                        text = "03 Profile ID: $resolvedProfileId",
                        color = CyberGreen,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                if (duplicateUtrCount > 1) {
                    Text(
                        text = "⚠️ DUPLICATE UTR/TXN ALERT: Used in $duplicateUtrCount orders! Check bank credit carefully before approving.",
                        color = Color(0xFFFCA5A5),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 14.sp
                    )
                }
            } else if (resolvedProfileId.isNotBlank()) {
                Text(
                    text = "03 Profile ID: $resolvedProfileId",
                    color = CyberCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = "App: ${proof.paymentApp} • Ref: ${proof.orderRef}",
                color = Color(0xFF94A3B8),
                fontSize = 10.5.sp
            )

            if (proof.statusEnum.isUnlocked && (proof.itemTypeEnum == PaymentItemType.VIP_PLAN || proof.itemTypeEnum == PaymentItemType.PRO_TOOL)) {
                val daysLeft = proof.remainingValidityDays()
                val validityText = when {
                    proof.isPermanentLifetime() -> "Validity: Lifetime Active"
                    proof.isExpiredAfter28Days() -> "EXPIRED (28 days completed — re-lock active)"
                    else -> "Valid: $daysLeft day${if (daysLeft == 1) "" else "s"} left (28-day plan)"
                }
                Text(
                    text = validityText,
                    color = if (proof.isExpiredAfter28Days()) Color(0xFFEF4444) else CyberGreen,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val utrOrTxn = proof.utrNumber.ifBlank { proof.upiTxnId }
            if (utrOrTxn.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "UTR / Txn ID: $utrOrTxn",
                        color = Color(0xFFFDE68A),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onCopyUtr(utrOrTxn) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Copy UTR", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (proof.screenshotBase64.isNotBlank()) {
                OutlinedButton(
                    onClick = { onViewScreenshot(proof.screenshotBase64) },
                    modifier = Modifier.height(48.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Payment Screenshot", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (proof.proofNote.isNotBlank()) {
                Text(
                    text = "Note: ${proof.proofNote}",
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.sp
                )
            }

            if (isFounderMode && proof.statusEnum == PaymentVerificationStatus.PENDING_REVIEW) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberGreen, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Approve & Unlock", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Reject", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
