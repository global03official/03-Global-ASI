package com.example.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.components.mastertools.MasterToolUnlockDialog
import com.example.data.AgentDeliverable
import com.example.data.AgentRole
import com.example.data.AgentStepStatus
import com.example.data.AttachedFile
import com.example.data.MasterToolAccessPolicy
import com.example.data.SampleProjectFiles
import com.example.data.SubscriptionTier
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCardBg
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberPink
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.PaymentViewModel
import java.io.BufferedReader
import java.io.InputStreamReader

@Composable
fun AiAgentWorkspaceScreen(
    viewModel: AsiViewModel,
    paymentViewModel: PaymentViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val selectedRole by viewModel.selectedAgentRole.collectAsState()
    val attachedFiles by viewModel.attachedAgentFiles.collectAsState()
    val goalInput by viewModel.agentGoalInput.collectAsState()
    val isExecuting by viewModel.isAgentExecuting.collectAsState()
    val currentTask by viewModel.currentAgentTask.collectAsState()
    val deliverable by viewModel.activeDeliverable.collectAsState()
    val terminalLogs by viewModel.agentTerminalLogs.collectAsState()

    var showSampleDialog by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var previewFile by remember { mutableStateOf<AttachedFile?>(null) }

    // SAF Document Picker for any real device files
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            readAndAttachFile(context, uri, viewModel)
        }
    }

    val terminalScrollState = rememberLazyListState()
    LaunchedEffect(terminalLogs.size) {
        if (terminalLogs.isNotEmpty()) {
            terminalScrollState.animateScrollToItem(terminalLogs.size - 1)
        }
    }

    val currentTier by viewModel.currentSubscriptionTier.collectAsState()
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    val agentBucket = quotaState.agentAndCode
    val remainingFreeTasks by viewModel.remainingFreeAgentTasksToday.collectAsState()
    val activeVipDaysRemaining by paymentViewModel.activeVipDaysRemaining.collectAsState()
    val hasExpiredPaidPlan by paymentViewModel.hasExpiredPaidPlan.collectAsState()
    val isFounder = paymentViewModel.isVerifiedFounder
    var showAgentUnlockDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .imePadding()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Dual-Mode Switcher Header (Assistant vs Autonomous Agent)
        DualModeHeader(
            isAgentActive = true,
            onSwitchToAssistant = { viewModel.toggleAgentMode(false) },
            onSwitchToAgent = { /* Already active */ }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // VIP Subscription Quota / Status Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (currentTier == SubscriptionTier.FREE) Color(0xFF131D2E)
                    else Color(0xFF062820)
                )
                .border(
                    1.dp,
                    if (currentTier == SubscriptionTier.FREE) Color(0xFFF59E0B)
                    else Color(0xFF10B981),
                    RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val hasPaidAgentTier = isFounder || currentTier.rank >= SubscriptionTier.AGENT_PRO.rank
            val hasQuotaLeft = !agentBucket.isExhausted
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (currentTier == SubscriptionTier.FREE) "⚡" else "👑",
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        val daysLeft = activeVipDaysRemaining
                        val validityBadge = when {
                            isFounder -> "Founder Access"
                            daysLeft == Int.MAX_VALUE -> "Lifetime Active"
                            daysLeft != null -> "$daysLeft days left (28-day plan)"
                            else -> "28-day plan active"
                        }
                        Text(
                            text = when {
                                isFounder -> "FOUNDER ACCESS ACTIVE • Unlimited Testing"
                                hasPaidAgentTier && hasQuotaLeft ->
                                    "${currentTier.title.uppercase()} • ${agentBucket.remainingToday}/${agentBucket.dailyLimit} Runs Left Today ($validityBadge)"
                                hasPaidAgentTier && !hasQuotaLeft ->
                                    "${currentTier.title.uppercase()} • Daily Limit Reached (${agentBucket.usedToday}/${agentBucket.dailyLimit})"
                                hasExpiredPaidPlan ->
                                    "28-Day Plan Expired • $remainingFreeTasks/${agentBucket.dailyLimit} Free Task Left Today"
                                remainingFreeTasks > 0 ->
                                    "${currentTier.title}: $remainingFreeTasks/${agentBucket.dailyLimit} Daily Agent Task Left"
                                else ->
                                    "Daily Quota Full (${agentBucket.usedToday}/${agentBucket.dailyLimit}) • Upgrade for Higher Limit"
                            },
                            color = if (!hasPaidAgentTier || !hasQuotaLeft) Color(0xFFFDE68A) else Color(0xFF6EE7B7),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                isFounder -> "Full codebase & deep document synthesis unlocked"
                                !hasPaidAgentTier ->
                                    "Agent Pro ₹599 gives 20 runs/day • Sovereign VIP ₹999 gives 35 runs/day"
                                hasQuotaLeft ->
                                    "Fair daily limit: ${agentBucket.dailyLimit} autonomous runs/day (resets midnight)"
                                else ->
                                    "Today's ${agentBucket.dailyLimit} daily runs used • Resets automatically at midnight"
                            },
                            color = CyberTextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                if (!isFounder && currentTier.rank < SubscriptionTier.LIFETIME_VIP.rank && (!hasPaidAgentTier || !hasQuotaLeft)) {
                    Button(
                        onClick = { viewModel.toggleSubscriptionDialog(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("agent_pro_upgrade_button")
                    ) {
                        Text(
                            text = "UPGRADE",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (agentBucket.isExhausted) Color(0xFF991B1B) else Color(0xFF047857))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isFounder) "FOUNDER" else "${agentBucket.remainingToday}/${agentBucket.dailyLimit} TODAY",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Agent Banner Card
        AgentBannerCard(selectedRole = selectedRole)

        Spacer(modifier = Modifier.height(14.dp))

        // 1. Role Selection
        Text(
            text = "1. CHOOSE AUTONOMOUS AGENT PERSONA",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = CyberCyan,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(AgentRole.values()) { role ->
                AgentRoleChip(
                    role = role,
                    isSelected = role == selectedRole,
                    onClick = { viewModel.selectAgentRole(role) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Ingest Files & Documents
        Text(
            text = "2. INGEST PROJECT FILES & DOCUMENTS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = CyberCyan,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Pick Real File
            Button(
                onClick = {
                    documentPickerLauncher.launch(
                        arrayOf(
                            "*/*",
                            "text/*",
                            "application/pdf",
                            "application/json",
                            "application/octet-stream"
                        )
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .testTag("btn_pick_file"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF132A44)
                )
            ) {
                Icon(
                    imageVector = Icons.Default.AttachFile,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("+ Pick File", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            // Load Sample
            Button(
                onClick = { showSampleDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .testTag("btn_sample_file"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF132A44)
                )
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = CyberPink,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sample Files", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            // Paste Content
            Button(
                onClick = { showPasteDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .testTag("btn_paste_content"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF132A44)
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = Color(0xFF00E676),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Paste Text", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Attached Files Badges
        if (attachedFiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A121E))
                    .border(1.dp, Color(0xFF14243B), RoundedCornerShape(10.dp))
                    .padding(vertical = 12.dp, horizontal = 14.dp)
            ) {
                Text(
                    text = "No files attached yet. Pick a file or load a sample file to assign work to the agent.",
                    color = CyberTextSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                attachedFiles.forEach { file ->
                    AttachedFileCard(
                        file = file,
                        onPreview = { previewFile = file },
                        onRemove = { viewModel.removeAttachedFile(file.id) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. User Goal & Mission Directive
        Text(
            text = "3. DEFINE WORK / MISSION DIRECTIVE",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = CyberCyan,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
            value = goalInput,
            onValueChange = { viewModel.setAgentGoalInput(it) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("agent_goal_input"),
            placeholder = {
                Text(
                    text = selectedRole.defaultPromptPlaceholder,
                    color = CyberTextSecondary.copy(alpha = 0.6f),
                    fontSize = 13.sp
                )
            },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CyberCardBg,
                unfocusedContainerColor = CyberCardBg,
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = Color(0xFF14243B),
                focusedTextColor = CyberTextPrimary,
                unfocusedTextColor = CyberTextPrimary
            ),
            minLines = 3,
            maxLines = 6
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Quick Suggestion Chips
        QuickSuggestionsRow(
            role = selectedRole,
            onSelectSuggestion = { viewModel.setAgentGoalInput(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Big Primary CTA: START AUTONOMOUS WORK
        Button(
            onClick = {
                if (viewModel.isAgentWorkAllowedNow(isFounder)) {
                    viewModel.startAutonomousAgentWork(context)
                } else if (currentTier.rank < SubscriptionTier.AGENT_PRO.rank) {
                    showAgentUnlockDialog = true
                } else {
                    viewModel.startAutonomousAgentWork(context)
                }
            },
            enabled = !isExecuting,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(CyberCyan, Color(0xFF7928CA), CyberPink)
                    )
                )
                .testTag("btn_execute_agent_work"),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
        ) {
            if (isExecuting) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "AUTONOMOUS AGENT EXECUTING...",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            } else {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "START 03 AUTONOMOUS WORK",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 4. Live Multi-Step Execution Pipeline
        currentTask?.let { task ->
            ExecutionPipelineCard(task = task)
            Spacer(modifier = Modifier.height(16.dp))
        }

        // 5. Live Agent Reasoning Terminal
        AgentTerminalCard(
            logs = terminalLogs,
            isExecuting = isExecuting
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 6. Deliverable Artifact View (When ready)
        deliverable?.let { del ->
            DeliverableArtifactCard(
                deliverable = del,
                onDownload = { viewModel.downloadAgentDeliverable(context) },
                onCopy = {
                    clipboardManager.setText(AnnotatedString(del.rawContent))
                    Toast.makeText(context, "Deliverable copied to clipboard!", Toast.LENGTH_SHORT).show()
                },
                onShare = {
                    shareContent(context, del.title, del.rawContent)
                },
                onSendToAssistant = {
                    viewModel.sendDeliverableToAssistantChat()
                    Toast.makeText(context, "Transferred to 03 ASI Bot chat!", Toast.LENGTH_SHORT).show()
                }
            )
        }

        Spacer(modifier = Modifier.height(40.dp))
    }

    // Modal: Load Sample Project File
    if (showSampleDialog) {
        Dialog(onDismissRequest = { showSampleDialog = false }) {
            SampleFilesDialog(
                onSelect = { sample ->
                    viewModel.loadSampleFile(sample)
                    showSampleDialog = false
                },
                onDismiss = { showSampleDialog = false }
            )
        }
    }

    // Modal: Paste Text Content
    if (showPasteDialog) {
        Dialog(onDismissRequest = { showPasteDialog = false }) {
            PasteContentDialog(
                onSave = { name, content ->
                    viewModel.attachFile(
                        name = name,
                        extension = "txt",
                        mimeType = "text/plain",
                        content = content,
                        sizeBytes = content.toByteArray().size.toLong()
                    )
                    showPasteDialog = false
                },
                onDismiss = { showPasteDialog = false }
            )
        }
    }

    // Modal: Preview Attached File
    previewFile?.let { file ->
        Dialog(onDismissRequest = { previewFile = null }) {
            FilePreviewDialog(
                file = file,
                onDismiss = { previewFile = null }
            )
        }
    }

    if (showAgentUnlockDialog) {
        MasterToolAccessPolicy.specForTool(MasterToolAccessPolicy.TOOL_ID_AI_WORK_AGENT)?.let { spec ->
            MasterToolUnlockDialog(
                spec = spec,
                viewModel = viewModel,
                paymentViewModel = paymentViewModel,
                onUnlockedAndOpenTool = {
                    showAgentUnlockDialog = false
                    viewModel.startAutonomousAgentWork(context)
                },
                onDismiss = { showAgentUnlockDialog = false },
                showFreeTrialButton = false
            )
        }
    }
}

@Composable
private fun DualModeHeader(
    isAgentActive: Boolean,
    onSwitchToAssistant: () -> Unit,
    onSwitchToAgent: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF091422))
            .border(1.dp, Color(0xFF132A44), RoundedCornerShape(14.dp))
            .padding(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Assistant Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (!isAgentActive) Color(0xFF0F2C44) else Color.Transparent)
                    .clickable { onSwitchToAssistant() }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = if (!isAgentActive) CyberCyan else CyberTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AI Assistant (Chat)",
                        fontSize = 12.sp,
                        fontWeight = if (!isAgentActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (!isAgentActive) CyberCyan else CyberTextSecondary
                    )
                }
            }

            // Agent Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isAgentActive) Color(0xFF1E1033) else Color.Transparent)
                    .border(
                        1.dp,
                        if (isAgentActive) CyberPink else Color.Transparent,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onSwitchToAgent() }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "⚡", fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "03 AI Agent (Work)",
                        fontSize = 12.sp,
                        fontWeight = if (isAgentActive) FontWeight.Black else FontWeight.Medium,
                        color = if (isAgentActive) CyberPink else CyberTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun AgentBannerCard(selectedRole: AgentRole) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CyberCardBg)
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, Color(0xFF1F3554), RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1A38)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = selectedRole.iconEmoji, fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "03 AUTONOMOUS WORK EXECUTIVE",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = CyberCyan
                    )
                    Text(
                        text = selectedRole.title,
                        fontSize = 12.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = selectedRole.subtitle,
                fontSize = 11.sp,
                color = CyberTextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            // Capability pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                selectedRole.capabilities.forEach { cap ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0F1E33))
                            .border(1.dp, Color(0xFF1E3A60), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(text = "✓ $cap", fontSize = 10.sp, color = CyberCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentRoleChip(
    role: AgentRole,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) CyberCyan else Color(0xFF14243B)
    val bgColor = if (isSelected) Color(0xFF0F263E) else Color(0xFF0A121E)

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = role.iconEmoji, fontSize = 16.sp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = role.title.split(" ").take(2).joinToString(" "),
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) Color.White else CyberTextSecondary
            )
        }
    }
}

@Composable
private fun AttachedFileCard(
    file: AttachedFile,
    onPreview: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0F1E33))
            .border(1.dp, Color(0xFF1B355A), RoundedCornerShape(10.dp))
            .clickable { onPreview() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = when (file.extension) {
                "kt", "java", "py", "js" -> "💻"
                "pdf" -> "📕"
                "txt", "md" -> "📄"
                "csv", "json" -> "📊"
                else -> "📁"
            },
            fontSize = 18.sp
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "${file.sizeFormatted} • Tap to view content",
                fontSize = 10.sp,
                color = CyberTextSecondary
            )
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove file",
                tint = Color(0xFFFF5252),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun QuickSuggestionsRow(
    role: AgentRole,
    onSelectSuggestion: (String) -> Unit
) {
    val suggestions = when (role) {
        AgentRole.SOFTWARE_ARCHITECT -> listOf(
            "Refactor into Coroutines & Result<T>",
            "Add idempotency & retry loop",
            "Generate JUnit5 & Mockk tests",
            "Optimize memory & eliminate thread leaks"
        )
        AgentRole.DOCUMENT_SYNTHESIZER -> listOf(
            "Extract quantitative metrics table",
            "Identify top 3 operational risks",
            "Synthesize 30-day executive roadmap",
            "Fact-check all statistical claims"
        )
        AgentRole.LEGAL_AUDITOR -> listOf(
            "Spot one-sided liability caps",
            "Rewrite IP ownership clause to client",
            "Audit termination notice period",
            "Score overall agreement risk"
        )
        AgentRole.FINANCIAL_ARCHITECT -> listOf(
            "Build 3-year pro forma cash flow",
            "Calculate compute unit economics",
            "Determine ARR break-even month",
            "Format CSV export for Excel"
        )
        AgentRole.OMNI_WORK_AGENT -> listOf(
            "Full-stack SaaS architecture breakdown",
            "Complete microservice schema",
            "Zero-trust security audit & deliverable",
            "Self-healing fault-tolerance plan"
        )
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        suggestions.forEach { suggestion ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0C1929))
                    .border(1.dp, Color(0xFF193252), RoundedCornerShape(8.dp))
                    .clickable { onSelectSuggestion(suggestion) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "✦ $suggestion",
                    fontSize = 11.sp,
                    color = CyberCyan
                )
            }
        }
    }
}

@Composable
private fun ExecutionPipelineCard(task: com.example.data.AgentWorkTask) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CyberCardBg)
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, Color(0xFF1F3554), RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EXECUTION PIPELINE (${task.steps.count { it.status == AgentStepStatus.COMPLETED }}/5)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberCyan
                )
                Text(
                    text = if (task.isCompleted) "COMPLETED" else "RUNNING",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = if (task.isCompleted) Color(0xFF00E676) else CyberPink
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            task.steps.forEach { step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (step.status) {
                        AgentStepStatus.COMPLETED -> {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF00E676),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        AgentStepStatus.RUNNING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = CyberPink
                            )
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, Color(0xFF334E68), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "${step.stepNumber}", fontSize = 9.sp, color = CyberTextSecondary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${step.stepNumber}. ${step.title}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (step.status == AgentStepStatus.COMPLETED) Color.White else CyberTextSecondary
                        )
                        if (step.outputLog.isNotBlank()) {
                            Text(
                                text = step.outputLog,
                                fontSize = 10.sp,
                                color = if (step.status == AgentStepStatus.RUNNING) CyberPink else CyberCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentTerminalCard(
    logs: List<String>,
    isExecuting: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF050B14))
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, Color(0xFF132A44), RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Terminal,
                        contentDescription = null,
                        tint = Color(0xFF00E676),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AGENT REASONING LOG STREAM",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace
                    )
                }
                if (isExecuting) {
                    Text(
                        text = "LIVE SWARM ACTIVE",
                        fontSize = 9.sp,
                        color = CyberPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF02060D))
                    .padding(8.dp)
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(logs) { log ->
                        Text(
                            text = log,
                            color = when {
                                log.contains("[ERROR]") -> Color(0xFFFF5252)
                                log.contains("[COMPLETED]") -> Color(0xFF00E676)
                                log.contains("[STEP") -> CyberCyan
                                log.contains("[TASK") -> CyberPink
                                else -> Color(0xFF90CAF9)
                            },
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeliverableArtifactCard(
    deliverable: AgentDeliverable,
    onDownload: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSendToAssistant: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CyberCardBg)
    ) {
        Column(
            modifier = Modifier
                .border(1.5.dp, Color(0xFF00E676), RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0F3826)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF00E676),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "COMPLETED DELIVERABLE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00E676)
                        )
                        Text(
                            text = deliverable.fileName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0F2C44))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = ".${deliverable.fileExtension.uppercase()}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Summary
            Text(
                text = deliverable.summary,
                fontSize = 12.sp,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                deliverable.metrics.entries.take(4).forEach { (k, v) ->
                    Column {
                        Text(text = k, fontSize = 9.sp, color = CyberTextSecondary)
                        Text(text = v, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyberCyan)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Code / Document Preview Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF02060D))
                    .border(1.dp, Color(0xFF14243B), RoundedCornerShape(8.dp))
                    .padding(10.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = deliverable.rawContent,
                    color = Color(0xFFB0BEC5),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Download
                Button(
                    onClick = onDownload,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("btn_download_deliverable"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676))
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save / Download", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // Copy
                Button(
                    onClick = onCopy,
                    modifier = Modifier
                        .weight(0.8f)
                        .height(44.dp)
                        .testTag("btn_copy_deliverable"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF132A44))
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // Share
                Button(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(0.8f)
                        .height(44.dp)
                        .testTag("btn_share_deliverable"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF132A44))
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = CyberPink,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Transfer to Chat Assistant
            Button(
                onClick = onSendToAssistant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .testTag("btn_transfer_assistant"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E1A2C))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Hand off to 03 AI Assistant Chat for follow-up →",
                    color = CyberCyan,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            com.example.components.ReportAiContentButton(
                sourceScreen = "AI Agent Workspace",
                contentExcerpt = deliverable.summary + "\n" + deliverable.rawContent.take(300),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SampleFilesDialog(
    onSelect: (AttachedFile) -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CyberCardBg)
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, CyberCyan, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SELECT SAMPLE PROJECT FILE",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberCyan
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            SampleProjectFiles.sampleFiles.forEach { file ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0D1B2D))
                        .clickable { onSelect(file) }
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = file.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                        Text(text = file.sizeFormatted, color = CyberCyan, fontSize = 11.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = file.contentSnippet, color = CyberTextSecondary, fontSize = 10.sp, maxLines = 2)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PasteContentDialog(
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var fileName by remember { mutableStateOf("UserDocument.txt") }
    var contentText by remember { mutableStateOf("") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CyberCardBg)
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, CyberPink, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Text(
                text = "PASTE DOCUMENT / CODE CONTENT",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = CyberPink
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text("File Name", color = CyberTextSecondary, fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = contentText,
                onValueChange = { contentText = it },
                label = { Text("Paste Raw Code, Contract, or Report Content", color = CyberTextSecondary, fontSize = 11.sp) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                ) {
                    Text("Cancel", color = CyberTextSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (contentText.isNotBlank()) {
                            onSave(fileName.ifBlank { "UntitledDocument.txt" }, contentText)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberPink)
                ) {
                    Text("Attach Document", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FilePreviewDialog(
    file: AttachedFile,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CyberCardBg)
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, CyberCyan, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = file.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberCyan
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = Color.White)
                }
            }
            Text(text = "${file.sizeFormatted} • ${file.mimeType}", fontSize = 10.sp, color = CyberTextSecondary)
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF02060D))
                    .padding(8.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = file.fullContent,
                    color = Color.LightGray,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

private fun readAndAttachFile(context: Context, uri: Uri, viewModel: AsiViewModel) {
    try {
        var fileName = "Document_${System.currentTimeMillis()}"
        var fileSize = 0L

        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIndex != -1) fileName = cursor.getString(nameIndex) ?: fileName
                if (sizeIndex != -1) fileSize = cursor.getLong(sizeIndex)
            }
        }

        val extension = fileName.substringAfterLast('.', "txt")
        val mimeType = context.contentResolver.getType(uri) ?: "text/plain"

        val stringBuilder = StringBuilder()
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                var line: String? = reader.readLine()
                var lineCount = 0
                while (line != null && lineCount < 2000) {
                    stringBuilder.appendLine(line)
                    line = reader.readLine()
                    lineCount++
                }
            }
        }
        val content = stringBuilder.toString()
        if (fileSize == 0L) fileSize = content.toByteArray().size.toLong()

        viewModel.attachFile(
            name = fileName,
            extension = extension,
            mimeType = mimeType,
            content = content,
            sizeBytes = fileSize
        )
        Toast.makeText(context, "Attached: $fileName", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "File read error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}

private fun shareContent(context: Context, title: String, content: String) {
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TITLE, title)
        putExtra(Intent.EXTRA_TEXT, content)
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, "Export 03 Deliverable")
    shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(shareIntent)
}
