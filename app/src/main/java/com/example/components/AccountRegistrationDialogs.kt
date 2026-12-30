package com.example.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.auth.GoogleAuthHelper
import com.example.data.AgeVerificationPolicy
import com.example.data.UserAccountProfile
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import kotlinx.coroutines.launch

@Composable
fun AdultAccountRegistrationDialog(
    email: String,
    initialFullName: String,
    initialIsoDob: String = "",
    isEditMode: Boolean = false,
    isBusy: Boolean = false,
    onSaveProfile: (fullName: String, day: String, month: String, year: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onSignOutUnderageOrCancel: () -> Unit,
    onDismissEdit: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val initialParts = remember(initialIsoDob) { AgeVerificationPolicy.splitIsoDob(initialIsoDob) }

    var fullName by remember(initialFullName) { mutableStateOf(initialFullName.take(80)) }
    var dayInput by remember(initialParts) { mutableStateOf(initialParts.first) }
    var monthInput by remember(initialParts) { mutableStateOf(initialParts.second) }
    var yearInput by remember(initialParts) { mutableStateOf(initialParts.third) }
    var consentChecked by remember { mutableStateOf(isEditMode) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val dobEval = remember(dayInput, monthInput, yearInput) {
        AgeVerificationPolicy.evaluateDobParts(dayInput, monthInput, yearInput)
    }
    val isAllDobTyped = dayInput.isNotBlank() && monthInput.isNotBlank() && yearInput.length == 4

    if (showPrivacyPolicy) {
        OfficialPrivacyPolicyDialog(onDismiss = { showPrivacyPolicy = false })
    }

    Dialog(
        onDismissRequest = {
            if (isEditMode) onDismissEdit?.invoke()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = isEditMode,
            dismissOnClickOutside = isEditMode
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(CyberCyan, CyberGreen)),
                        RoundedCornerShape(22.dp)
                    )
                    .testTag("adult_account_registration_dialog"),
                color = Color(0xFF07111E)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CyberCyan.copy(alpha = 0.14f))
                                .border(1.dp, CyberCyan, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "18+ Account Registration",
                                tint = CyberCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEditMode) "EDIT 18+ ACCOUNT PROFILE" else "COMPLETE 18+ ACCOUNT SETUP",
                                color = CyberCyan,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp
                            )
                            Text(
                                text = "03 Global ASI strictly requires 18+ years for accounts",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A2034))
                            .border(1.dp, Color(0xFF174066), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Google Verified",
                                tint = CyberGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Google Account Verified (Gmail & Password by Google)",
                                    color = CyberGreen,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = email.ifBlank { "Google Account Active" },
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Full Name (Required)",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it.take(80)
                                localError = null
                            },
                            placeholder = { Text("Enter your full legal name", color = Color(0xFF64748B), fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_full_name_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = Color(0xFF1E3A5F),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = Color(0xFF050D18),
                                unfocusedContainerColor = Color(0xFF050D18)
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Date of Birth (18+ Mandatory — DD / MM / YYYY)",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = dayInput,
                                onValueChange = { raw ->
                                    dayInput = raw.filter { it.isDigit() }.take(2)
                                    localError = null
                                },
                                label = { Text("DD", fontSize = 11.sp) },
                                placeholder = { Text("15", color = Color(0xFF64748B), fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("account_dob_day_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyberCyan,
                                    unfocusedBorderColor = Color(0xFF1E3A5F),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedLabelColor = CyberCyan,
                                    unfocusedLabelColor = Color(0xFF94A3B8),
                                    focusedContainerColor = Color(0xFF050D18),
                                    unfocusedContainerColor = Color(0xFF050D18)
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = monthInput,
                                onValueChange = { raw ->
                                    monthInput = raw.filter { it.isDigit() }.take(2)
                                    localError = null
                                },
                                label = { Text("MM", fontSize = 11.sp) },
                                placeholder = { Text("08", color = Color(0xFF64748B), fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("account_dob_month_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyberCyan,
                                    unfocusedBorderColor = Color(0xFF1E3A5F),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedLabelColor = CyberCyan,
                                    unfocusedLabelColor = Color(0xFF94A3B8),
                                    focusedContainerColor = Color(0xFF050D18),
                                    unfocusedContainerColor = Color(0xFF050D18)
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = yearInput,
                                onValueChange = { raw ->
                                    yearInput = raw.filter { it.isDigit() }.take(4)
                                    localError = null
                                },
                                label = { Text("YYYY", fontSize = 11.sp) },
                                placeholder = { Text("1999", color = Color(0xFF64748B), fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("account_dob_year_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyberCyan,
                                    unfocusedBorderColor = Color(0xFF1E3A5F),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedLabelColor = CyberCyan,
                                    unfocusedLabelColor = Color(0xFF94A3B8),
                                    focusedContainerColor = Color(0xFF050D18),
                                    unfocusedContainerColor = Color(0xFF050D18)
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }

                        if (isAllDobTyped) {
                            val badgeColor = if (dobEval.isValidDate && dobEval.isAdult18Plus) CyberGreen else Color(0xFFF87171)
                            val badgeText = when {
                                !dobEval.isValidDate -> dobEval.errorMessage ?: "Invalid calendar date"
                                dobEval.isAdult18Plus -> "Verified Age: ${dobEval.ageYears} years • 18+ Eligible ✅"
                                else -> "Age: ${dobEval.ageYears} years • 18+ Required ❌ (Under-18 Blocked)"
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(badgeColor.copy(alpha = 0.14f))
                                    .border(1.dp, badgeColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("dob_age_status_banner")
                            ) {
                                Text(
                                    text = badgeText,
                                    color = badgeColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { consentChecked = !consentChecked }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = consentChecked,
                            onCheckedChange = { consentChecked = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = CyberCyan,
                                checkmarkColor = Color.Black,
                                uncheckedColor = Color(0xFF64748B)
                            ),
                            modifier = Modifier.testTag("age_18_policy_checkbox")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "I confirm I am 18+ years old and agree to the 03 Global ASI Privacy Policy.",
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                            Text(
                                text = "Read Privacy Policy ->",
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .clickable { showPrivacyPolicy = true }
                            )
                        }
                    }

                    localError?.takeIf { it.isNotBlank() }?.let { err ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF311018))
                                .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = err,
                                color = Color(0xFFFCA5A5),
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val nameErr = AgeVerificationPolicy.validateFullName(fullName)
                            if (nameErr != null) {
                                localError = nameErr
                                return@Button
                            }
                            if (!dobEval.isValidDate) {
                                localError = dobEval.errorMessage ?: "Enter a valid Date of Birth."
                                return@Button
                            }
                            if (!dobEval.isAdult18Plus) {
                                localError = "Account Blocked: 03 Global ASI is strictly 18+ only. Users under 18 cannot create an account."
                                return@Button
                            }
                            if (!consentChecked) {
                                localError = "Please tick the 18+ & Privacy Policy confirmation box."
                                return@Button
                            }
                            localError = null
                            onSaveProfile(
                                fullName,
                                dayInput,
                                monthInput,
                                yearInput,
                                {
                                    Toast.makeText(context, "18+ Account Verified & Active!", Toast.LENGTH_SHORT).show()
                                },
                                { saveErr ->
                                    localError = saveErr
                                }
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_adult_profile_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (isBusy) "Saving Verified 18+ Profile..." else if (isEditMode) "Save 18+ Profile" else "Verify 18+ & Create Account",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }

                    if (isEditMode && onDismissEdit != null) {
                        OutlinedButton(
                            onClick = onDismissEdit,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancel", color = Color(0xFFCBD5E1), fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSignOutUnderageOrCancel,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("underage_sign_out_button"),
                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Under 18 / Not Now — Sign Out",
                                color = Color(0xFFFCA5A5),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PermanentDeleteAccountDialog(
    profile: UserAccountProfile?,
    fallbackEmail: String?,
    fallbackProfileId: String,
    isBusy: Boolean,
    needsRecentLogin: Boolean,
    errorMessage: String?,
    onConfirmDelete: () -> Unit,
    onReverifyGoogleAndDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmChecked by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.90f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.5.dp, Color(0xFFEF4444), RoundedCornerShape(22.dp))
                    .testTag("permanent_delete_account_dialog"),
                color = Color(0xFF150A0E)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF3F1219))
                                .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = "Delete Account Permanently",
                                tint = Color(0xFFF87171),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DELETE ACCOUNT PERMANENTLY",
                                color = Color(0xFFF87171),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "This action is instant and cannot be undone",
                                color = Color(0xFFFCA5A5),
                                fontSize = 11.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF230E14))
                            .border(1.dp, Color(0xFF5C1E2B), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Account to delete:",
                                color = Color(0xFFFBBF24),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Name: ${profile?.fullName?.ifBlank { "Signed-in User" } ?: "Signed-in User"}\n" +
                                    "Email: ${profile?.email?.ifBlank { fallbackEmail.orEmpty() } ?: fallbackEmail.orEmpty()}\n" +
                                    "03 Profile ID: ${profile?.userProfileId?.ifBlank { fallbackProfileId } ?: fallbackProfileId}",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                            HorizontalDivider(color = Color(0xFF471824), modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "• Your 18+ profile (Name, Date of Birth, 03 Profile ID) will be erased.\n" +
                                    "• Your AdExchange campaigns & pending payment submissions will be deleted.\n" +
                                    "• All local device vault notes, Khata records & quotas will be wiped.\n" +
                                    "• Your Google login session in 03 Global ASI will be permanently removed.",
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF3B1219))
                                .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = err,
                                color = Color(0xFFFDE68A),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    if (!needsRecentLogin) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { confirmChecked = !confirmChecked }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = confirmChecked,
                                onCheckedChange = { confirmChecked = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Color(0xFFEF4444),
                                    checkmarkColor = Color.White,
                                    uncheckedColor = Color(0xFF94A3B8)
                                ),
                                modifier = Modifier.testTag("confirm_delete_account_checkbox")
                            )
                            Text(
                                text = "Yes, permanently delete my 03 Global ASI account and all personal data.",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }

                        Button(
                            onClick = onConfirmDelete,
                            enabled = confirmChecked && !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("confirm_delete_account_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFDC2626),
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFF451A1A),
                                disabledContentColor = Color(0xFF94A3B8)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isBusy) "Deleting Account Forever..." else "Delete My Account Forever",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Button(
                            onClick = onReverifyGoogleAndDelete,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("reauth_delete_account_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF59E0B),
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isBusy) "Verifying & Deleting..." else "Verify Google Account & Finish Deletion",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cancel_delete_account_button"),
                        border = BorderStroke(1.dp, Color(0xFF475569)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Keep My Account", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
