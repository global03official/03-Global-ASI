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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Flag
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
import com.example.data.AiContentReportRepository
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import kotlinx.coroutines.launch

@Composable
fun ReportAiContentButton(
    sourceScreen: String,
    contentExcerpt: String,
    modifier: Modifier = Modifier,
    compactIconOnly: Boolean = false
) {
    var showDialog by remember { mutableStateOf(false) }

    if (showDialog) {
        ReportAiContentDialog(
            sourceScreen = sourceScreen,
            contentExcerpt = contentExcerpt,
            onDismiss = { showDialog = false }
        )
    }

    if (compactIconOnly) {
        IconButton(
            onClick = { showDialog = true },
            modifier = modifier.testTag("report_ai_output_icon_button")
        ) {
            Icon(
                imageVector = Icons.Default.Flag,
                contentDescription = "Report AI Output",
                tint = Color(0xFFFCA5A5),
                modifier = Modifier.size(18.dp)
            )
        }
    } else {
        OutlinedButton(
            onClick = { showDialog = true },
            modifier = modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("report_ai_output_button"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFCA5A5))
        ) {
            Icon(
                imageVector = Icons.Default.Flag,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Report AI",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ReportAiContentDialog(
    sourceScreen: String,
    contentExcerpt: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(context) { AiContentReportRepository.create(context) }

    val reasons = remember {
        listOf(
            "Inappropriate / Explicit Content",
            "Hate Speech, Abuse or Harassment",
            "Deepfake / Impersonation Attempt",
            "Dangerous, Violence or Self-Harm",
            "Copyright / Counterfeit / Misleading"
        )
    }
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var submittedId by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .clickable { onDismiss() }
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(Color(0xFFFCA5A5), CyberCyan)),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("report_ai_content_dialog"),
                color = Color(0xFF07111E)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = "Report AI Output",
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Report / Flag AI Content",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Google Play AI Safety & Indian IT Rules Moderation",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    if (submittedId != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0A2820))
                                .border(1.dp, CyberGreen, RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyberGreen, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Report Logged for Review",
                                        color = CyberGreen,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Ref: $submittedId • Our Grievance & AI Safety Officer (Pankaj Barman) prioritizes harmful AI output reports within 24 hours.",
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            text = "Module: $sourceScreen",
                            color = CyberCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "Select Violation Reason:",
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        reasons.forEach { reason ->
                            val selected = selectedReason == reason
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) Color(0xFF132D48) else Color(0xFF0B192B))
                                    .border(
                                        1.dp,
                                        if (selected) CyberCyan else Color(0xFF1B3350),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedReason = reason }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { selectedReason = reason },
                                    colors = RadioButtonDefaults.colors(selectedColor = CyberCyan)
                                )
                                Text(
                                    text = reason,
                                    color = Color.White,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        OutlinedTextField(
                            value = details,
                            onValueChange = { details = it.take(400) },
                            label = { Text("Additional Details (optional)", fontSize = 11.5.sp) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = Color(0xFF1F3B5C),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )

                        if (errorMsg != null) {
                            Text(
                                text = errorMsg!!,
                                color = Color(0xFFFCA5A5),
                                fontSize = 11.sp
                            )
                        }

                        Button(
                            onClick = {
                                if (isSubmitting) return@Button
                                isSubmitting = true
                                errorMsg = null
                                scope.launch {
                                    val res = repo.submitReport(
                                        sourceScreen = sourceScreen,
                                        reason = selectedReason,
                                        contentExcerpt = contentExcerpt,
                                        details = details
                                    )
                                    isSubmitting = false
                                    res.onSuccess { repId ->
                                        submittedId = repId
                                    }.onFailure { err ->
                                        errorMsg = err.localizedMessage
                                            ?: "Could not submit online. Use Email Grievance Officer below."
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_ai_report_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFEF4444),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isSubmitting) "Submitting Report..." else "Submit Safety Report",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:global03official@gmail.com")
                                    putExtra(Intent.EXTRA_SUBJECT, "03 Global ASI - AI Content Safety Report")
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "App: ${BuildConfig.APPLICATION_ID}\nScreen: $sourceScreen\nReason: $selectedReason\nExcerpt: ${contentExcerpt.take(300)}\nDetails: $details"
                                    )
                                }
                                runCatching { context.startActivity(intent) }.onFailure {
                                    Toast.makeText(context, "Email global03official@gmail.com", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Email Grievance Officer Directly", fontSize = 12.sp, color = CyberCyan)
                        }
                    }
                }
            }
        }
    }
}
