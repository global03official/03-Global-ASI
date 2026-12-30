package com.example.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.GeminiMultiTaskEngine
import com.example.data.AgentDeliverable
import com.example.engine.AiAgentEngine
import com.example.ui.theme.*
import com.example.viewmodel.AsiViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

@Composable
fun AutonomousMissionDispatcherDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val quotaState by viewModel.dailyQuotaState.collectAsState()

    val presets = listOf(
        "Design a clean-water & solar microgrid rollout blueprint for 1,000 rural Indian villages",
        "Build a 90-day SaaS product launch, pricing & security audit checklist",
        "Analyze climate-resilient agri supply chain & cold-storage ROI in India",
        "Design an enterprise zero-trust API & Android security hardening blueprint"
    )

    var customMissionInput by remember { mutableStateOf(presets[0]) }
    var isRunning by remember { mutableStateOf(false) }
    var missionReport by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .clickable { onDismiss() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.5.dp, CyberCyan, RoundedCornerShape(24.dp))
                    .testTag("autonomous_mission_dispatcher_dialog"),
                color = Color(0xFF06101E)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0F263E)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Public, contentDescription = "Mission", tint = CyberCyan, modifier = Modifier.size(22.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("AUTONOMOUS MISSION DISPATCHER", color = CyberTextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                                Text("Live 03 AI Blueprint Compiler & Exporter", color = Color(0xFF38BDF8), fontSize = 11.sp)
                            }
                        }

                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = CyberTextSecondary)
                        }
                    }

                    DailyQuotaCompactStrip(
                        status = quotaState.vipAiLabs,
                        tier = quotaState.tier,
                        onUpgradeClick = {
                            onDismiss()
                            viewModel.toggleSubscriptionDialog(true)
                        }
                    )

                    Text("TARGET DIRECTIVE / GOAL", color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                    OutlinedTextField(
                        value = customMissionInput,
                        onValueChange = { customMissionInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = Color(0xFF163E66),
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary,
                            focusedContainerColor = Color(0xFF040A14),
                            unfocusedContainerColor = Color(0xFF040A14)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("Enter any technical, business, or strategic goal...", color = CyberTextSecondary, fontSize = 12.5.sp) }
                    )

                    Text("QUICK PRESET DIRECTIVES", color = Color(0xFFFBBF24), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { preset ->
                            val isSelected = customMissionInput == preset
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) Color(0xFF0D253E) else Color(0xFF081525))
                                    .border(1.dp, if (isSelected) CyberCyan else Color(0xFF132B44), RoundedCornerShape(10.dp))
                                    .clickable { customMissionInput = preset }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (isSelected) CyberCyan else CyberTextSecondary))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(preset, color = if (isSelected) CyberTextPrimary else CyberTextSecondary, fontSize = 11.5.sp)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (isRunning) return@Button
                            val quota = viewModel.tryConsumeAiQuota(com.example.data.DailyQuotaBucket.VIP_AI_LABS)
                            if (!quota.allowed) {
                                isError = true
                                missionReport = quota.message
                                return@Button
                            }
                            viewModel.soundSynthesizer.playQuantumWarpPulse()
                            viewModel.voiceAssistant.vibrate(40)
                            val goal = customMissionInput.trim().ifBlank { presets[0] }
                            isRunning = true
                            isError = false
                            missionReport = "Compiling real 5-phase mission blueprint via 03 AI..."
                            coroutineScope.launch {
                                try {
                                    GeminiMultiTaskEngine.streamText(
                                        systemInstruction = """
                                            You are the 03 Autonomous Mission Dispatcher inside 03 Global ASI.
                                            Compile a realistic, structured 5-Phase Execution Blueprint for the user's goal in Markdown:
                                            - Executive Summary & Success Metrics
                                            - Phase 1 to Phase 5 concrete steps, architecture/tools, cost & risk checks
                                            - Immediate Day-1 Action Checklist
                                            Do NOT invent fake hardware ZettaFLOP claims.
                                        """.trimIndent(),
                                        prompt = "Mission Goal:\n$goal",
                                        preferFastLite = false,
                                        maxTokens = 3072
                                    ).collect { text ->
                                        missionReport = text
                                    }
                                } catch (e: CancellationException) {
                                    if (e !is TimeoutCancellationException) throw e
                                    isError = true
                                    missionReport = GeminiMultiTaskEngine.formatReadableError(e)
                                } catch (t: Throwable) {
                                    isError = true
                                    missionReport = GeminiMultiTaskEngine.formatReadableError(t)
                                } finally {
                                    isRunning = false
                                }
                            }
                        },
                        enabled = !isRunning,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isRunning) "COMPILING BLUEPRINT..." else "EXECUTE LIVE AI BLUEPRINT", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }

                    missionReport?.let { report ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF081B2E))
                                .border(1.dp, if (isError) CyberRed else CyberGreen, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isError) "EXECUTION ERROR" else "COMPILED 5-PHASE BLUEPRINT",
                                    color = if (isError) CyberRed else CyberGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(report, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.5.sp)

                                if (!isRunning && !isError) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("03 Mission Blueprint", report))
                                                Toast.makeText(context, "Blueprint copied!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("Copy", fontSize = 11.sp)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    val del = AgentDeliverable(
                                                        title = "03 Mission Blueprint",
                                                        fileName = "03_mission_blueprint.md",
                                                        fileExtension = "md",
                                                        summary = customMissionInput,
                                                        rawContent = report,
                                                        contentType = "text/markdown"
                                                    )
                                                    val ok = AiAgentEngine.saveDeliverableToDevice(context, del)
                                                    Toast.makeText(
                                                        context,
                                                        if (ok) "Saved to Downloads/03_ASI_Deliverables" else "Save failed",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Save", fontSize = 11.sp)
                                        }
                                        Button(
                                            onClick = {
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, report)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "Share Mission Blueprint").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Share", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
