package com.example.components

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberPink
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.viewmodel.AsiViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class MissionPreset(
    val title: String,
    val category: String,
    val allocatedFactories: List<String>,
    val compute: String,
    val confidence: String
)

@Composable
fun AutonomousMissionDispatcherDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val presets = listOf(
        MissionPreset(
            title = "Desalinate Ocean Water for 50M Megacity Citizens",
            category = "Planetary Infrastructure & Life Support",
            allocatedFactories = listOf("Subsea Cable Sentinel", "Tectonic Fault Stabilizer", "Atmospheric Weather Geo-Engineering", "Dyson Sphere Swarm"),
            compute = "4.92 ZettaFLOPs",
            confidence = "99.98%"
        ),
        MissionPreset(
            title = "Defend Global Satellite Mesh from Solar Flare Superstorm",
            category = "Orbital Defense & Space Weather",
            allocatedFactories = listOf("EMP & Directed-Energy Jammer", "Sovereign Satellite Constellation", "Quantum Mesh Cryptography", "Antimatter Containment"),
            compute = "6.14 ZettaFLOPs",
            confidence = "99.99%"
        ),
        MissionPreset(
            title = "Atmospheric Carbon Capture & Global Zero-Emissions Grid",
            category = "Earth Climate Engineering",
            allocatedFactories = listOf("Atmospheric Weather Geo-Engineering", "Nuclear Fusion Breeder", "Quantum Photo-Bio-Synthesizer", "Autonomous Agrotech Swarm"),
            compute = "3.85 ZettaFLOPs",
            confidence = "99.95%"
        ),
        MissionPreset(
            title = "Subsea Quantum Intercept & Fiber Optic Shield",
            category = "Cyber-Sovereignty & Continental Security",
            allocatedFactories = listOf("Subsea Cable Sentinel", "Quantum Mesh Cryptography", "Autonomous Naval Drone Swarm", "Lattice Proof Supercomputer"),
            compute = "5.40 ZettaFLOPs",
            confidence = "99.99%"
        )
    )

    var selectedMissionTitle by remember { mutableStateOf(presets[0].title) }
    var customMissionInput by remember { mutableStateOf(presets[0].title) }
    var isDispatched by remember { mutableStateOf(false) }
    var isExecuting by remember { mutableStateOf(false) }
    var executionProgress by remember { mutableFloatStateOf(0f) }
    var currentPhase by remember { mutableStateOf("Phase 1: Reconnaissance & Orbital Telemetry") }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .border(1.5.dp, CyberCyan, RoundedCornerShape(24.dp))
                .testTag("autonomous_mission_dispatcher_dialog"),
            color = Color(0xFF06101E)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0F263E)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = "Mission",
                                tint = CyberCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "AUTONOMOUS MISSION DISPATCHER",
                                color = CyberTextPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "03 Grand Sovereign Directive Engine",
                                color = Color(0xFF38BDF8),
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = CyberTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Mission Directive Input Field
                Text(
                    text = "TARGET SOVEREIGN GOAL / DIRECTIVE",
                    color = Color(0xFF38BDF8),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = customMissionInput,
                    onValueChange = { customMissionInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = Color(0xFF163E66),
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary,
                        focusedContainerColor = Color(0xFF040A14),
                        unfocusedContainerColor = Color(0xFF040A14)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    placeholder = {
                        Text("Type planetary mission or goal...", color = CyberTextSecondary, fontSize = 13.sp)
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Presets Quick Select Chips
                Text(
                    text = "ONE-CLICK PRESET DIRECTIVES",
                    color = Color(0xFFFBBF24),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        val isSelected = customMissionInput == preset.title
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) Color(0xFF0D253E) else Color(0xFF081525))
                                .border(
                                    1.dp,
                                    if (isSelected) CyberCyan else Color(0xFF132B44),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    customMissionInput = preset.title
                                    selectedMissionTitle = preset.title
                                    isDispatched = false
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) CyberCyan else CyberTextSecondary)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = preset.title,
                                color = if (isSelected) CyberTextPrimary else CyberTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Dispatch Button
                Button(
                    onClick = {
                        viewModel.soundSynthesizer.playQuantumWarpPulse()
                        viewModel.voiceAssistant.vibrate(50)
                        isDispatched = true
                        executionProgress = 0.2f
                        currentPhase = "Phase 1: Reconnaissance & Orbital Telemetry"
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(if (!isDispatched) pulseScale else 1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyan
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Dispatch",
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "DISPATCH AUTONOMOUS DIRECTIVE",
                        color = Color.Black,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // If Dispatched: Show Telemetry, Allocated Factories, and 5-Phase Roadmap
                if (isDispatched) {
                    Spacer(modifier = Modifier.height(18.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF081B2E))
                            .border(1.dp, CyberGreen, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Active",
                                        tint = CyberGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "SOVEREIGN BLUEPRINT COMPILED",
                                        color = CyberGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "CONVERGENCE 99.98%",
                                    color = Color(0xFFFBBF24),
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Telemetry Stats Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("ALLOCATED COMPUTE", color = CyberTextSecondary, fontSize = 10.sp)
                                    Text("5.18 ZettaFLOPs", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text("QPU COHERENCE", color = CyberTextSecondary, fontSize = 10.sp)
                                    Text("99.998% Optimal", color = CyberGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text("RISK PROFILE", color = CyberTextSecondary, fontSize = 10.sp)
                                    Text("ZERO-TOLERANCE", color = CyberPink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Allocated Factories List
                            Text(
                                text = "COUPLED FACTORY UNITS (53 SWARM MESH):",
                                color = Color(0xFF38BDF8),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            val currentPreset = presets.find { it.title == customMissionInput }
                            val factories = currentPreset?.allocatedFactories ?: listOf(
                                "Dyson Sphere Swarm", "Quantum Mesh Cryptography", "Tectonic Fault Stabilizer", "Subsea Cable Sentinel"
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                factories.forEach { factoryName ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF051220))
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Hub,
                                            contentDescription = "Node",
                                            tint = CyberCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(factoryName, color = CyberTextPrimary, fontSize = 11.5.sp)
                                        Spacer(modifier = Modifier.weight(1f))
                                        Text("LINKED", color = CyberGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 5-Phase Execution Progress
                            Text(
                                text = currentPhase,
                                color = Color(0xFFFBBF24),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            LinearProgressIndicator(
                                progress = { executionProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = CyberCyan,
                                trackColor = Color(0xFF132B44)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Execution and Export Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (!isExecuting) {
                                            isExecuting = true
                                            viewModel.soundSynthesizer.playEmpShockwave()
                                            viewModel.voiceAssistant.vibrate(60)
                                            coroutineScope.launch {
                                                currentPhase = "Phase 2: Quantum Swarm Allocation (40%)"
                                                executionProgress = 0.4f
                                                delay(900)
                                                viewModel.soundSynthesizer.playCyberChime()
                                                currentPhase = "Phase 3: Nanomaterial & Kinetic Field Synthesis (70%)"
                                                executionProgress = 0.7f
                                                delay(1000)
                                                viewModel.soundSynthesizer.playQuantumWarpPulse()
                                                currentPhase = "Phase 4: Real-Time Sovereign Stabilization (90%)"
                                                executionProgress = 0.9f
                                                delay(800)
                                                currentPhase = "Phase 5: Sovereign Directive Sealed & Executed (100%)"
                                                executionProgress = 1.0f
                                                isExecuting = false
                                                viewModel.voiceAssistant.vibrate(80)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (executionProgress >= 1f) CyberGreen else Color(0xFF0F3A5C)
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = if (executionProgress >= 1f) "EXECUTED (100%)" else "RUN SEQUENCE",
                                        color = if (executionProgress >= 1f) Color.Black else CyberTextPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Button(
                                    onClick = {
                                        shareMissionDossier(context, customMissionInput, factories)
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F263E)),
                                    shape = RoundedCornerShape(10.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, CyberCyan)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Export",
                                        tint = CyberCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("EXPORT BLUEPRINT", color = CyberTextPrimary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun shareMissionDossier(context: Context, missionTitle: String, factories: List<String>) {
    val dossier = """
        ====================================================
        03 GLOBAL ASI — SOVEREIGN DIRECTIVE BLUEPRINT
        Founder, Co-Founder & CEO: Pankaj Barman (🇮🇳)
        ====================================================
        • MISSION TARGET: $missionTitle
        • SECURITY STATUS: LEVEL 5 SOVEREIGN CLEARANCE
        • COMPUTATIONAL POWER: 5.18 ZettaFLOPs (QPU Vector)
        • ALLOCATED FACTORIES:
        ${factories.joinToString("\n") { "  - $it [ONLINE & SYNCHRONIZED]" }}
        • 5-PHASE EXECUTION STATUS: COMPLETED & CRYPTOGRAPHICALLY SEALED
        • GLOBAL REVERSIBILITY: AIR-GAPPED & PERMANENT
        ====================================================
        [03 SOVEREIGN NETWORK DIRECTIVE AUTHENTICATED]
    """.trimIndent()

    val intent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, dossier)
        type = "text/plain"
    }
    val chooser = Intent.createChooser(intent, "Export 03 Global ASI Directive")
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
}
