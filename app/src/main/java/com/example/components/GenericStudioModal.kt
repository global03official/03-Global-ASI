package com.example.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.example.ai.GeminiMultiTaskEngine
import com.example.data.AgentDeliverable
import com.example.engine.AiAgentEngine
import com.example.viewmodel.NavigationTab
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.example.components.worldclass.*
import com.example.data.DailyQuotaBucket
import com.example.data.FactoryItem
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

@Composable
fun GenericStudioModal(
    factory: FactoryItem,
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    var isExecuting by remember { mutableStateOf(false) }
    var executionStatus by remember { mutableStateOf("READY FOR LIVE 03 AI RUN") }
    var latencyText by remember { mutableStateOf("ON-DEMAND") }
    var customPrompt by remember { mutableStateOf("") }
    var generatedOutput by remember { mutableStateOf<String?>(null) }
    var isErrorOutput by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val localOnlyZeroCloudIds = remember {
        setOf(
            "qr_utility_studio",
            "upi_link_scam_shield",
            "password_breach_vault",
            "encrypted_secret_vault",
            "photo_to_pdf_factory",
            "emi_khata_factory"
        )
    }
    val usesCloudAi = factory.id !in localOnlyZeroCloudIds
    val isSelfContainedTool = factory.id in setOf(
        "creator_viral_factory",
        "qr_utility_studio",
        "smart_doc_scanner",
        "bharat_translator_factory",
        "startup_msme_launchpad",
        "student_exam_tutor",
        "bharat_agri_kisan",
        "health_wellness_lab",
        "email_resume_copilot",
        "upi_link_scam_shield",
        "password_breach_vault",
        "encrypted_secret_vault",
        "photo_to_pdf_factory",
        "emi_khata_factory"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .clickable { onDismiss() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.5.dp,
                        Brush.verticalGradient(listOf(CyberCyan, Color(0xFF0284C7), CyberPink)),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("generic_studio_modal_${factory.id}"),
                color = Color(0xFF061322)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                ) {
                    // Top Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        1.5.dp,
                                        Brush.linearGradient(listOf(CyberCyan, CyberYellow)),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .background(Color(0xFF09253E)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (factory.id) {
                                        "swarm_agent_factory" -> Icons.Default.Groups
                                        "market_oracle_factory" -> Icons.Default.TrendingUp
                                        "satellite_defense_grid" -> Icons.Default.SatelliteAlt
                                        "bio_longevity_lab" -> Icons.Default.Biotech
                                        "zero_shot_software_architect" -> Icons.Default.DeveloperMode
                                        "holographic_nerf_studio" -> Icons.Default.ViewInAr
                                        "quantum_bci_mind_uplink" -> Icons.Default.Hub
                                        "qpu_supercomputing_cluster" -> Icons.Default.Memory
                                        "asteroid_mining_recon" -> Icons.Default.RocketLaunch
                                        "supreme_legal_arbiter" -> Icons.Default.Gavel
                                        "climate_geoengineering_radar" -> Icons.Default.Cloud
                                        "gods_eye_threat_matrix" -> Icons.Default.Visibility
                                        "creator_viral_factory" -> Icons.Default.VideoLibrary
                                        "qr_utility_studio" -> Icons.Default.QrCode2
                                        "smart_doc_scanner" -> Icons.Default.DocumentScanner
                                        "bharat_translator_factory" -> Icons.Default.Translate
                                        "startup_msme_launchpad" -> Icons.Default.Storefront
                                        "student_exam_tutor" -> Icons.Default.School
                                        "bharat_agri_kisan" -> Icons.Default.Grass
                                        "health_wellness_lab" -> Icons.Default.SelfImprovement
                                        "email_resume_copilot" -> Icons.Default.EditNote
                                        "upi_link_scam_shield" -> Icons.Default.Security
                                        "password_breach_vault" -> Icons.Default.VpnKey
                                        "encrypted_secret_vault" -> Icons.Default.Lock
                                        "photo_to_pdf_factory" -> Icons.Default.PictureAsPdf
                                        "emi_khata_factory" -> Icons.Default.Calculate
                                        else -> Icons.Default.Hub
                                    },
                                    contentDescription = null,
                                    tint = CyberCyan,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = factory.title,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(CyberGreen)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = factory.badgeText,
                                        color = CyberGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Scrollable content
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Description Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF091C30))
                                .border(1.dp, Color(0xFF133659), RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            Column {
                                Text(
                                    text = "SOVEREIGN PRODUCTION CAPABILITY",
                                    color = Color(0xFFFBBF24),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = factory.description,
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }

                        if (usesCloudAi) {
                            DailyQuotaCompactStrip(
                                status = quotaState.vipAiLabs,
                                tier = quotaState.tier,
                                onUpgradeClick = {
                                    onDismiss()
                                    viewModel.toggleSubscriptionDialog(true)
                                }
                            )
                        }

                        // Specific Live Telemetry for the World-Class Factories
                        when (factory.id) {
                            "swarm_agent_factory" -> {
                                SwarmAgentStatusSection()
                            }
                            "market_oracle_factory" -> {
                                MarketOracleSection()
                            }
                            "satellite_defense_grid" -> {
                                SatelliteGridSection()
                            }
                            "bio_longevity_lab" -> {
                                BioLongevitySection()
                            }
                            "zero_shot_software_architect" -> {
                                SoftwareArchitectSection()
                            }
                            "holographic_nerf_studio" -> {
                                HolographicNeRfSection()
                            }
                            "quantum_bci_mind_uplink" -> {
                                QuantumBciSection()
                            }
                            "qpu_supercomputing_cluster" -> {
                                QpuSupercomputingSection()
                            }
                            "asteroid_mining_recon" -> {
                                AsteroidMiningSection()
                            }
                            "supreme_legal_arbiter" -> {
                                SupremeLegalSection()
                            }
                            "climate_geoengineering_radar" -> {
                                ClimateRadarSection()
                            }
                            "gods_eye_threat_matrix" -> {
                                GodsEyeSection()
                            }
                            "creator_viral_factory" -> {
                                CreatorViralStudioSection(viewModel = viewModel, onCloseModal = onDismiss)
                            }
                            "qr_utility_studio" -> {
                                QrAndCompressorStudioSection()
                            }
                            "smart_doc_scanner" -> {
                                SmartDocScannerSection(viewModel = viewModel, onCloseModal = onDismiss)
                            }
                            "bharat_translator_factory" -> {
                                BharatTranslatorSection(viewModel = viewModel)
                            }
                            "startup_msme_launchpad" -> {
                                StartupMsmeLaunchpadSection(viewModel = viewModel)
                            }
                            "student_exam_tutor" -> {
                                StudentExamTutorSection(viewModel = viewModel)
                            }
                            "bharat_agri_kisan" -> {
                                BharatAgriKisanSection(viewModel = viewModel)
                            }
                            "health_wellness_lab" -> {
                                HealthWellnessLabSection(viewModel = viewModel)
                            }
                            "email_resume_copilot" -> {
                                EmailResumeCopilotSection(viewModel = viewModel)
                            }
                            "upi_link_scam_shield" -> {
                                UpiScamDetectorSection()
                            }
                            "password_breach_vault" -> {
                                PasswordGeneratorSection()
                            }
                            "encrypted_secret_vault" -> {
                                EncryptedSecretVaultSection()
                            }
                            "photo_to_pdf_factory" -> {
                                PhotoToPdfStudioSection()
                            }
                            "emi_khata_factory" -> {
                                EmiAndKhataStudioSection()
                            }
                            else -> {
                                GenericTelemetrySection(factory = factory)
                            }
                        }

                        if (!isSelfContainedTool) {

                        // Prompt / Command Dispatcher Input
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF071829))
                                .border(1.dp, Color(0xFF0E3150), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = "DISPATCH MISSION DIRECTIVE TO FACTORY",
                                    color = CyberCyan,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(70.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF05101C))
                                        .padding(10.dp)
                                ) {
                                    if (customPrompt.isEmpty()) {
                                        Text(
                                            text = "Enter autonomous execution command or target parameters...",
                                            color = Color(0xFF64748B),
                                            fontSize = 12.sp
                                        )
                                    }
                                    androidx.compose.foundation.text.BasicTextField(
                                        value = customPrompt,
                                        onValueChange = { customPrompt = it },
                                        textStyle = androidx.compose.ui.text.TextStyle(
                                            color = Color.White,
                                            fontSize = 12.sp
                                        ),
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        // Status Log Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF050E18))
                                .border(1.dp, Color(0xFF0D253D), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "STATUS: $executionStatus",
                                    color = if (isErrorOutput) CyberRed else if (isExecuting) CyberYellow else CyberGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = latencyText,
                                    color = Color(0xFF38BDF8),
                                    fontSize = 10.sp
                                )
                            }
                        }

                        generatedOutput?.let { output ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF071D31))
                                    .border(1.dp, if (isErrorOutput) CyberRed else CyberGreen, RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        if (isErrorOutput) "EXECUTION ERROR:" else "LIVE 03 AI PRODUCTION OUTPUT:",
                                        color = if (isErrorOutput) CyberRed else CyberGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(output, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.5.sp)
                                    if (!isExecuting && !isErrorOutput) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText(factory.title, output))
                                                    Toast.makeText(context, "Output copied!", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) {
                                                Text("Copy", fontSize = 11.sp)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        val del = AgentDeliverable(
                                                            title = factory.title,
                                                            fileName = "${factory.id}_output.md",
                                                            fileExtension = "md",
                                                            summary = factory.description,
                                                            rawContent = output,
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
                                                Text("Save", fontSize = 11.sp)
                                            }
                                            Button(
                                                onClick = {
                                                    val goal = customPrompt.ifBlank { "${factory.title}: Deep Execution\n$output" }
                                                    viewModel.setAgentGoalInput(goal.take(2000))
                                                    onDismiss()
                                                    viewModel.setTab(NavigationTab.AI_AGENT)
                                                },
                                                modifier = Modifier.weight(1.1f).heightIn(min = 48.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = CyberPurple)
                                            ) {
                                                Text("AI Agent →", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        com.example.components.ReportAiContentButton(
                                            sourceScreen = factory.title,
                                            contentExcerpt = output,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (!isSelfContainedTool) {
                        Button(
                            onClick = {
                                if (isExecuting) return@Button
                                val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                                if (!quota.allowed) {
                                    isErrorOutput = true
                                    executionStatus = "DAILY LIMIT REACHED"
                                    latencyText = "${quota.dailyLimit}/DAY"
                                    generatedOutput = quota.message
                                    return@Button
                                }
                                CyberSoundEngine.playQuantumPulse(context)
                                val directive = customPrompt.ifBlank {
                                    "Execute a complete, practical domain analysis and action plan for ${factory.title}"
                                }
                                isExecuting = true
                                isErrorOutput = false
                                executionStatus = "RUNNING VIA FIREBASE AI..."
                                latencyText = "STREAMING..."
                                generatedOutput = "Connecting to 03 Gemini Engine..."
                                scope.launch {
                                    val startMs = System.currentTimeMillis()
                                    val sysPrompt = """
                                        You are the specialized domain engine "${factory.title}" (${factory.categoryTag}) inside 03 Global ASI.
                                        Capability domain: ${factory.description}
                                        Produce concrete, accurate, structured, immediately usable engineering/scientific/business output for the user's request.
                                        If a domain involves hardware or physical sensors (e.g. satellites, QPU qubits, BCI hardware, bio labs, radar), clearly note it as AI Modeling & Simulation rather than pretending live external physical hardware is wired to this phone.
                                    """.trimIndent()
                                    try {
                                        GeminiMultiTaskEngine.streamText(
                                            systemInstruction = sysPrompt,
                                            prompt = directive,
                                            preferFastLite = false,
                                            maxTokens = 3072
                                        ).collect { full ->
                                            generatedOutput = full
                                        }
                                        val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                                        executionStatus = "100% COMPLETE"
                                        latencyText = "${elapsed}ms"
                                    } catch (e: CancellationException) {
                                        if (e !is TimeoutCancellationException) throw e
                                        isErrorOutput = true
                                        executionStatus = "TIMED OUT"
                                        latencyText = "RETRY"
                                        generatedOutput = GeminiMultiTaskEngine.formatReadableError(e)
                                    } catch (t: Throwable) {
                                        isErrorOutput = true
                                        executionStatus = "ERROR"
                                        latencyText = "FAILED"
                                        generatedOutput = GeminiMultiTaskEngine.formatReadableError(t)
                                    } finally {
                                        isExecuting = false
                                    }
                                }
                            },
                            enabled = !isExecuting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("execute_factory_run_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isExecuting) {
                                CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("RUNNING LIVE AI...", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            } else {
                                Icon(imageVector = Icons.Default.Bolt, contentDescription = null, tint = Color.Black)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "EXECUTE LIVE AI PRODUCTION RUN",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwarmAgentStatusSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF091F35))
            .border(1.dp, Color(0xFF14416D), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("MULTI-ROLE AI ORCHESTRATION PIPELINE", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val swarmTasks = listOf(
            "Role 01: Market & Product Strategy" to "GEMINI AI READY",
            "Role 02: Full-Stack Code & Schema" to "GEMINI AI READY",
            "Role 03: Legal & Clause Risk Review" to "GEMINI AI READY",
            "Role 04: Go-to-Market & Growth Copy" to "GEMINI AI READY",
            "Role 05: Security & Edge Verification" to "GEMINI AI READY"
        )
        swarmTasks.forEach { (task, status) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(task, color = Color(0xFFCBD5E1), fontSize = 10.5.sp, modifier = Modifier.weight(1f))
                Text(status, color = CyberGreen, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MarketOracleSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF07243B))
            .border(1.dp, Color(0xFF0D436D), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("AI FINANCIAL & MACRO MODELING WORKBENCH", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
            "Enter any ticker, macro policy, portfolio allocation, or arbitrage scenario below to generate a quantitative scenario analysis via 03 AI.",
            color = Color(0xFFCBD5E1),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SatelliteGridSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF081C30))
            .border(1.dp, Color(0xFF10365B), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("AI EARTH OBSERVATION & ORBITAL MODELING", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val specs = listOf(
            "Mode:" to "AI Geospatial Simulation & Brief",
            "Domains:" to "SAR / Multispectral / Orbital Passes",
            "Analysis Engine:" to "03 Gemini 4 Hydrogen"
        )
        specs.forEach { (k, v) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Color(0xFF94A3B8), fontSize = 11.sp)
                Text(v, color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BioLongevitySection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1E1428))
            .border(1.dp, Color(0xFF472863), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("AI BIOINFORMATICS & LONGEVITY RESEARCH BRIEF", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
            "Model protein pathways, biomarker literature summaries, or metabolic protocols (educational/research AI output — not medical diagnosis).",
            color = Color(0xFFE2E8F0),
            fontSize = 10.5.sp
        )
    }
}

@Composable
private fun SoftwareArchitectSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF081C2B))
            .border(1.dp, Color(0xFF103A58), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("FULL-STACK AI ARCHITECTURE SYNTHESIZER", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val specs = listOf(
            "Supported Stacks:" to "Kotlin, Compose, Python, TS, SQL",
            "Outputs:" to "Production Code, APIs, Tests, Schemas",
            "Export:" to "Copy / Downloads / Agent Workspace"
        )
        specs.forEach { (k, v) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Color(0xFF94A3B8), fontSize = 11.sp)
                Text(v, color = CyberGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HolographicNeRfSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF10142C))
            .border(1.dp, Color(0xFF242E6B), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("3D SPATIAL, NERF & SHADER DESIGN STUDIO", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
            "Generate Three.js / GLSL shaders, Blender Python scripts, Gaussian Splatting pipelines, or spatial scene specifications below.",
            color = Color(0xFFCBD5E1),
            fontSize = 10.5.sp
        )
    }
}

@Composable
private fun GenericTelemetrySection(factory: FactoryItem) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF08192A))
            .border(1.dp, Color(0xFF0F3150), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("03 AI DOMAIN EXECUTION ENGINE", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Domain Category:", color = Color(0xFF94A3B8), fontSize = 11.sp)
            Text(factory.categoryTag, color = CyberGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Inference Backend:", color = Color(0xFF94A3B8), fontSize = 11.sp)
            Text("Firebase AI Logic (Gemini)", color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun QuantumBciSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0F1A2E))
            .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("NEURO-SIGNAL & COGNITIVE INTERFACE SIMULATOR", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
            "Simulate EEG signal decoding pipelines (Alpha/Beta/Gamma DSP filtering), P300 speller logic, or thought-to-command workflows via AI.",
            color = Color(0xFFCBD5E1),
            fontSize = 10.5.sp
        )
    }
}

@Composable
private fun QpuSupercomputingSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF061B29))
            .border(1.dp, Color(0xFF0C3D5E), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("QUANTUM CIRCUIT & QISKIT ALGORITHM LAB", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
            "Design Qiskit / Cirq quantum circuits (Grover, QAOA, VQE, Shor, Post-Quantum Kyber math) and verify statevector equations below.",
            color = Color(0xFFCBD5E1),
            fontSize = 10.5.sp
        )
    }
}

@Composable
private fun AsteroidMiningSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1A170F))
            .border(1.dp, Color(0xFF473A18), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("ORBITAL MECHANICS & SPACE MISSION PLANNER", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
            "Calculate Hohmann transfer Delta-V budgets, spectral composition tables, or ISRO/Deep-Space mission architecture briefs.",
            color = Color(0xFFCBD5E1),
            fontSize = 10.5.sp
        )
    }
}

@Composable
private fun SupremeLegalSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF141926))
            .border(1.dp, Color(0xFF263352), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("AI CONTRACT AUDIT & CLAUSE RISK REVIEW", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
            "Paste any contract clause, NDA, or SLA term below to flag liability traps and draft protective counter-clauses (AI research aid, not formal legal counsel).",
            color = Color(0xFFCBD5E1),
            fontSize = 10.5.sp
        )
    }
}

@Composable
private fun ClimateRadarSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF091F26))
            .border(1.dp, Color(0xFF134552), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("CLIMATE SCIENCE & AGRO-WEATHER ANALYZER", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
            "Model regional monsoon risk, heat-stress mitigation, carbon balance, or disaster preparedness plans using 03 AI.",
            color = Color(0xFFCBD5E1),
            fontSize = 10.5.sp
        )
    }
}

@Composable
private fun GodsEyeSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1E0E18))
            .border(1.dp, Color(0xFF4A1A36), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("CYBERSECURITY & OSINT THREAT ANALYST", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
            "Analyze CVE advisories, supply-chain disruption vectors, or defense hardening checklists using 03 AI Security Engine.",
            color = Color(0xFFCBD5E1),
            fontSize = 10.5.sp
        )
    }
}
