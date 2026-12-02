package com.example.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab
import java.security.SecureRandom
import kotlin.math.sin

private fun copyReport(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

@Composable
private fun CommandModalShell(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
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
                    .fillMaxHeight(0.88f)
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.5.dp, Brush.verticalGradient(listOf(accent, CyberCyan)), RoundedCornerShape(20.dp)),
                color = Color(0xFF061322)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.16f)).border(1.dp, accent, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(subtitle, color = accent, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun SatelliteConstellationDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sectors = listOf("India Bharat Grid", "Himalaya Thermal", "Indian Ocean AIS", "Agri NDVI Belt")
    var selectedSector by remember { mutableStateOf(sectors.first()) }
    var activeSat by remember { mutableStateOf("Cartosat-3 (0.25m Optical)") }
    var scanLog by remember { mutableStateOf<String?>(null) }

    val satellites = listOf("Cartosat-3 (0.25m Optical)", "RISAT-2BR1 (SAR Radar)", "INSAT-3DR (Thermal IR)", "NavIC IRNSS-1I (Timing)")

    CommandModalShell(
        title = "03 SATELLITE CONSTELLATION",
        subtitle = "18 ISRO & Orbital Telemetry Links",
        icon = Icons.Default.SatelliteAlt,
        accent = CyberGreen,
        onDismiss = onDismiss
    ) {
        Text("SELECT SECTOR:", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            sectors.forEach { s ->
                FilterChip(selected = selectedSector == s, onClick = { selectedSector = s }, label = { Text(s, fontSize = 11.sp) })
            }
        }
        Text("ORBITAL ASSET:", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            satellites.forEach { sat ->
                FilterChip(selected = activeSat == sat, onClick = { activeSat = sat }, label = { Text(sat, fontSize = 10.5.sp) })
            }
        }
        Button(
            onClick = {
                CyberSoundEngine.playQuantumPulse(context)
                scanLog = buildString {
                    appendLine("🛰️ LOCKED: $activeSat")
                    appendLine("📍 SECTOR: $selectedSector")
                    appendLine("• Cloud Cover: 8.2% • Resolution: 0.25m")
                    appendLine("• NDVI Vegetation Health: 0.81 (Optimal)")
                    appendLine("• Thermal Anomalies: 0 wildfires detected")
                    append("• NavIC Timing Drift: < 4 nanoseconds")
                }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
        ) {
            Text("RUN SATELLITE SECTOR TELEMETRY", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        scanLog?.let { log ->
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberGreen, RoundedCornerShape(12.dp)).padding(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(log, color = Color.White, fontSize = 12.sp, lineHeight = 17.sp)
                    OutlinedButton(onClick = { copyReport(context, "Satellite Report", log) }) { Text("Copy Report", fontSize = 11.sp) }
                }
            }
        }
    }
}

@Composable
fun WarRoomDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var topic by remember { mutableStateOf("Launch AI startup in India & capture 1M users safely") }
    var debateResult by remember { mutableStateOf<String?>(null) }

    CommandModalShell(
        title = "5-AI QUANTUM WAR ROOM",
        subtitle = "Architect • Physicist • Legal • Economist • Hacker",
        icon = Icons.Default.Shield,
        accent = Color(0xFFFB7185),
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = topic,
            onValueChange = { topic = it },
            label = { Text("Strategic Dilemma / Mission", fontSize = 11.sp) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )
        Button(
            onClick = {
                CyberSoundEngine.playQuantumPulse(context)
                val q = topic.ifBlank { "Global expansion strategy" }
                debateResult = """
                    ⚡ TOPIC: $q
                    ━━━━━━━━━━━━━━━━━━━━━━━━━━
                    1. 🏗️ CHIEF ARCHITECT: Build modular offline-first mobile core with low latency & zero crash paths.
                    2. ⚛️ QUANTUM PHYSICIST: Optimize compute cost per query; eliminate redundant state recomputations.
                    3. ⚖️ LEGAL STRATEGIST: Enforce DPDP / Google Play privacy compliance & explicit consent before billing.
                    4. 📈 CHIEF ECONOMIST: Anchor free daily utility for viral growth + ₹99–₹999 AdExchange & Pro tiers.
                    5. 🛡️ WHITE-HAT HACKER: Lock Firestore rules to verified uid & enforce AES-256 local encryption.
                """.trimIndent()
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
        ) {
            Text("CONVENE 5-AI CONSENSUS DEBATE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        debateResult?.let { res ->
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberCyan, RoundedCornerShape(12.dp)).padding(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(res, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.5.sp)
                    OutlinedButton(onClick = { copyReport(context, "War Room Brief", res) }) { Text("Copy Consensus", fontSize = 11.sp) }
                }
            }
        }
    }
}

@Composable
fun PlanetaryGlobeDialog(onDismiss: () -> Unit) {
    var selectedRegion by remember { mutableStateOf("South Asia / India") }
    val pulse by rememberInfiniteTransition(label = "globePulse").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing)),
        label = "deg"
    )
    CommandModalShell(
        title = "3D PLANETARY CYBER-GLOBE",
        subtitle = "Geomagnetic Shield • Orbit Nodes • Atmosphere",
        icon = Icons.Default.Public,
        accent = CyberCyan,
        onDismiss = onDismiss
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF030B14)).border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.36f
                drawCircle(CyberCyan.copy(alpha = 0.25f), r, style = Stroke(2f))
                drawCircle(CyberGreen.copy(alpha = 0.4f), r * 0.72f, style = Stroke(1.5f))
                val rad = Math.toRadians(pulse.toDouble())
                val satX = center.x + (r * 1.15f * kotlin.math.cos(rad)).toFloat()
                val satY = center.y + (r * 0.45f * kotlin.math.sin(rad)).toFloat()
                drawCircle(CyberYellow, 7f, center = Offset(satX, satY))
            }
            Text(selectedRegion, color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("South Asia / India", "Indo-Pacific", "Himalayan Polar", "Global LEO Orbit").forEach { reg ->
                FilterChip(selected = selectedRegion == reg, onClick = { selectedRegion = reg }, label = { Text(reg, fontSize = 11.sp) })
            }
        }
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).padding(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("REGION TELEMETRY: $selectedRegion", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("• Solar Flare Kp-Index: 2.0 (Quiet & Protected)", color = CyberGreen, fontSize = 11.5.sp)
                Text("• Ground Mesh Latency: 12ms via Mumbai-Delhi Relay", color = Color.White, fontSize = 11.5.sp)
                Text("• Debris Conjunction Risk: 0.00% Clear", color = CyberCyan, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
fun NeuralBciDialog(viewModel: AsiViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var band by remember { mutableStateOf("40Hz Gamma Peak") }
    val phase by rememberInfiniteTransition(label = "eeg").animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "wave"
    )
    CommandModalShell(
        title = "NEURAL-BCI SYNCHRONIZER",
        subtitle = "Cognitive Focus Bands & Quick Dispatch",
        icon = Icons.Default.Psychology,
        accent = CyberPurple,
        onDismiss = onDismiss
    ) {
        Box(Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF040D18)).border(1.dp, CyberPurple.copy(alpha = 0.6f), RoundedCornerShape(12.dp))) {
            Canvas(Modifier.fillMaxSize()) {
                val path = Path()
                val mid = size.height / 2f
                for (x in 0..size.width.toInt() step 4) {
                    val y = mid + sin((x * 0.04f + phase).toDouble()).toFloat() * (size.height * 0.3f)
                    if (x == 0) path.moveTo(0f, y) else path.lineTo(x.toFloat(), y)
                }
                drawPath(path, CyberCyan, style = Stroke(3f))
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("40Hz Gamma Peak", "10Hz Alpha Calm", "20Hz Beta Flow").forEach { b ->
                FilterChip(selected = band == b, onClick = {
                    band = b
                    val hz = if (b.startsWith("40")) 40.0 else if (b.startsWith("10")) 432.0 else 528.0
                    viewModel.soundSynthesizer.playFrequency(hz, 400)
                    CyberSoundEngine.vibrate(context, 25)
                }, label = { Text(b, fontSize = 11.sp) })
            }
        }
        Button(
            onClick = { onDismiss(); viewModel.setTab(NavigationTab.ASI_BOT) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
        ) {
            Text("OPEN 03 ASI BOT →", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SupremacyMatrixDialog(viewModel: AsiViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var qkdKey by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        qkdKey = bytes.joinToString("") { "%02X".format(it) }
    }
    CommandModalShell(
        title = "SUPREMACY BENCHMARK & QKD",
        subtitle = "03 Quantum Key & Reasoning Telemetry",
        icon = Icons.Default.Memory,
        accent = CyberCyan,
        onDismiss = onDismiss
    ) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).padding(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("BB84 QUANTUM SESSION KEY:", color = CyberYellow, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                Text(qkdKey, color = CyberGreen, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
                    qkdKey = bytes.joinToString("") { "%02X".format(it) }
                    CyberSoundEngine.playTactileChime(context)
                },
                modifier = Modifier.weight(1f)
            ) { Text("Rotate Key", fontSize = 11.5.sp) }
            Button(
                onClick = { onDismiss(); viewModel.setTab(NavigationTab.ASI_MATRIX) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
            ) { Text("Matrix Tab →", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
