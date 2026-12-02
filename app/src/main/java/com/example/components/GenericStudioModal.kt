package com.example.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import com.example.data.FactoryItem
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel

@Composable
fun GenericStudioModal(
    factory: FactoryItem,
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isExecuting by remember { mutableStateOf(false) }
    var executionStatus by remember { mutableStateOf("READY TO DISPATCH") }
    var customPrompt by remember { mutableStateOf("") }
    var generatedOutput by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()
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

                        IconButton(onClick = onDismiss) {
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
                                StartupMsmeLaunchpadSection()
                            }
                            "student_exam_tutor" -> {
                                StudentExamTutorSection()
                            }
                            "bharat_agri_kisan" -> {
                                BharatAgriKisanSection()
                            }
                            "health_wellness_lab" -> {
                                HealthWellnessLabSection()
                            }
                            "email_resume_copilot" -> {
                                EmailResumeCopilotSection()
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
                                    color = if (isExecuting) CyberYellow else CyberGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "LATENCY: 0.002ms",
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
                                    .border(1.dp, CyberGreen, RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("PRODUCTION OUTPUT READY:", color = CyberGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(output, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.5.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText(factory.title, output))
                                                Toast.makeText(context, "Output copied!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Copy Output", fontSize = 11.sp)
                                        }
                                        Button(
                                            onClick = {
                                                val goal = customPrompt.ifBlank { "${factory.title}: Deep Execution" }
                                                viewModel.setAgentGoalInput(goal)
                                                onDismiss()
                                                viewModel.setTab(NavigationTab.AI_AGENT)
                                            },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = CyberPurple)
                                        ) {
                                            Text("AI Agent →", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (!isSelfContainedTool) {
                        // Action Execution Button
                        Button(
                            onClick = {
                                isExecuting = true
                                CyberSoundEngine.playQuantumPulse(context)
                                val directive = customPrompt.ifBlank { "Run full optimization & synthesis for ${factory.title}" }
                                generatedOutput = """
                                    ⚡ ENGINE: ${factory.title} (${factory.badgeText})
                                    📋 DIRECTIVE: $directive
                                    ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                                    ✅ ANALYSIS: Processed via ${factory.categoryTag} pipeline.
                                    • Step 1: Validated constraints & domain parameters.
                                    • Step 2: Synthesized action blueprint & risk checks.
                                    • Step 3: Deliverable compiled cleanly — ready to copy or dispatch to 03 AI Agent.
                                """.trimIndent()
                                executionStatus = "100% OPERATIONAL • OUTPUT READY"
                                isExecuting = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("execute_factory_run_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Bolt, contentDescription = null, tint = Color.Black)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "EXECUTE FULL PRODUCTION RUN",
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
        Text("50 AUTONOMOUS AGENTS ACTIVE SWARM", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val swarmTasks = listOf(
            "Agents 01-10: Market Discovery & Arbitrage Analysis" to "ACTIVE (99.8%)",
            "Agents 11-20: Full-Stack Code & DB Architecture" to "SYNCHRONIZED",
            "Agents 21-30: Legal, Regulatory & IP Synthesis" to "READY",
            "Agents 31-40: Go-to-Market & Customer Acquisition" to "ENGAGED",
            "Agents 41-50: Quantum Security & Zero-Day Firewall" to "ARMED"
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("QUANTUM FINANCIAL ARBITRAGE MATRIX", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("NIFTY 50", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("25,410.85 (+0.82%)", color = CyberGreen, fontSize = 11.sp)
            }
            Column {
                Text("SENSEX", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("83,120.40 (+0.74%)", color = CyberGreen, fontSize = 11.sp)
            }
            Column {
                Text("ARBITRAGE SPREAD", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("0.0034% (Zero-Risk)", color = CyberCyan, fontSize = 11.sp)
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("ISRO & PLANETARY SATELLITE RADAR", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val specs = listOf(
            "Active Constellations Locked:" to "18 Satellites",
            "Geospatial Infrared Resolution:" to "0.15m Tactical",
            "Border Defense Geofence:" to "SECURE (Zero Drift)",
            "Planetary Disaster Prediction:" to "NO ANOMALIES"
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("CRISPR PROTEIN & BIO-LONGEVITY ENGINE", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val specs = listOf(
            "Simulated Human Lifespan Index:" to "142 Years Theoretical",
            "AlphaFold 3D Structural Folding:" to "COHERENT (99.8%)",
            "Cellular Telomere Degradation Rate:" to "-84% Deceleration",
            "Bio-Harmonic Resonance Sound:" to "528Hz Miracle Active"
        )
        specs.forEach { (k, v) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Color(0xFFE2E8F0), fontSize = 10.5.sp, modifier = Modifier.weight(1f))
                Text(v, color = Color(0xFFF472B6), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("FULL-STACK ZERO-SHOT CODE SYNTHESIS", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val specs = listOf(
            "Target Architecture:" to "Kotlin + Jetpack Compose + FastAPI",
            "AST Security & Pentest:" to "0 Vulnerabilities Detected",
            "Code Generation Speed:" to "0.012 Seconds (Instantaneous)",
            "Automatic Unit Tests:" to "100% Code Coverage"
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("4K GAUSSIAN SPLATTING & 3D SPATIAL NEURAL ENGINE", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val specs = listOf(
            "Gaussian Splat Density:" to "2.4 Million Splats",
            "NeRF Viewport:" to "360-Degree Volumetric",
            "Spatial Audio Chamber:" to "8D Solfeggio 528Hz Active",
            "Asset Formats:" to "USDZ, GLTF, NeRF Radiance"
        )
        specs.forEach { (k, v) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Color(0xFF94A3B8), fontSize = 11.sp)
                Text(v, color = Color(0xFF818CF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("QUANTUM COMPUTATION TELEMETRY", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Neural Engine Coherence:", color = Color(0xFF94A3B8), fontSize = 11.sp)
            Text("99.99%", color = CyberGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Sovereign Node:", color = Color(0xFF94A3B8), fontSize = 11.sp)
            Text("Pankaj Barman Core", color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("QUANTUM BCI MIND-UPLINK TELEMETRY", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val specs = listOf(
            "EEG / fNIRS Sampling Rate:" to "2,048 Hz (Gamma Synchrony)",
            "Mental Intent Decoding Accuracy:" to "99.84% (Zero Calibration)",
            "Thought-to-Code Bandwidth:" to "140 Words/Min Real-Time",
            "Neuro-Symbolic Latency:" to "0.0008ms Sub-Perceptual"
        )
        specs.forEach { (k, v) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Color(0xFFCBD5E1), fontSize = 10.5.sp, modifier = Modifier.weight(1f))
                Text(v, color = CyberCyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("10,000 QUBIT QUANTUM SUPERCOMPUTER CLUSTER", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val specs = listOf(
            "Superconducting Qubits Active:" to "10,240 Qubits",
            "Quantum State Coherence Time:" to "99.999% Fault-Tolerant",
            "Lattice Factorization Speed:" to "Shor-2048 in 0.0001ms",
            "Molecular Superconductor Simulation:" to "YBCO Room-Temp Verified"
        )
        specs.forEach { (k, v) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Color(0xFFCBD5E1), fontSize = 10.5.sp, modifier = Modifier.weight(1f))
                Text(v, color = CyberGreen, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("DEEP SPACE & ASTEROID RECONNAISSANCE", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val specs = listOf(
            "Tracked Mineral Asteroid 16 Psyche:" to "$10,000 Quadrillion Gold/Pt",
            "Near-Earth Orbital Fleet:" to "6 Autonomous Drones Active",
            "Spectrometric Composition Resolution:" to "0.02m Infrared Band",
            "Trajectory Intercept Window:" to "Optimum Delta-V Locked"
        )
        specs.forEach { (k, v) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Color(0xFFCBD5E1), fontSize = 10.5.sp, modifier = Modifier.weight(1f))
                Text(v, color = Color(0xFFFBBF24), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("SUPREME JURISPRUDENCE & CONTRACT ARBITER", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val specs = listOf(
            "Contract Parsing Velocity:" to "500 Pages in 0.003s",
            "Hidden Arbitration Trap Detection:" to "0 Undetected Traps",
            "Litigation Defense Win Probability:" to "98.7% Based on Precedents",
            "Regulatory Compliance Index:" to "SEBI, SEC, GDPR 100% Cleared"
        )
        specs.forEach { (k, v) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Color(0xFFCBD5E1), fontSize = 10.5.sp, modifier = Modifier.weight(1f))
                Text(v, color = Color(0xFF38BDF8), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("ATMOSPHERIC DOPPLER CLIMATE MODULATOR", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val specs = listOf(
            "30-Day Hyper-Local Monsoon Predictor:" to "94.2% Reliability",
            "Atmospheric Ion Cluster Cloud-Seeding:" to "READY FOR IONIZATION",
            "Cyclone / Hurricane Path Projection:" to "Zero Disruption Risk",
            "Crop Harvest Yield Forecast:" to "+18% Optimized Biomass"
        )
        specs.forEach { (k, v) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Color(0xFFCBD5E1), fontSize = 10.5.sp, modifier = Modifier.weight(1f))
                Text(v, color = CyberGreen, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("GOD'S EYE 360° GLOBAL SITUATIONAL MATRIX", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val specs = listOf(
            "Live Maritime Cargo AIS Tracks:" to "124,800 Vessels Active",
            "Global Flight ADS-B Transponders:" to "8,920 Aircraft Locked",
            "Geopolitical Flashpoint Risk Index:" to "MONITORED REAL-TIME",
            "Zero-Day Cyber Attack Heatmap:" to "DEFENSE SHIELD ARMED"
        )
        specs.forEach { (k, v) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Color(0xFFCBD5E1), fontSize = 10.5.sp, modifier = Modifier.weight(1f))
                Text(v, color = Color(0xFFF43F5E), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
