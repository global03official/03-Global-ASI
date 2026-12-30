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
import com.example.ai.GeminiMultiTaskEngine
import com.example.data.DailyQuotaBucket
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.util.Locale
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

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
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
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
fun SatelliteConstellationDialog(viewModel: AsiViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    val sectors = listOf("India Bharat Grid", "Himalaya Thermal", "Indian Ocean Maritime", "Agri NDVI Belt")
    var selectedSector by remember { mutableStateOf(sectors.first()) }
    var activeSat by remember { mutableStateOf("Cartosat-3 (Optical 0.25m)") }
    var customFocus by remember { mutableStateOf("Monsoon vegetation, thermal anomaly & infrastructure corridor brief") }
    var scanLog by remember { mutableStateOf<String?>(null) }
    var isRunning by remember { mutableStateOf(false) }

    val satellites = listOf("Cartosat-3 (Optical 0.25m)", "RISAT-2BR1 (SAR Radar)", "INSAT-3DR (Thermal IR)", "NavIC IRNSS (PNT Timing)")

    CommandModalShell(
        title = "03 EARTH OBSERVATION & SATELLITE AI",
        subtitle = "AI Orbital Sensor Modeling & Geospatial Brief",
        icon = Icons.Default.SatelliteAlt,
        accent = CyberGreen,
        onDismiss = onDismiss
    ) {
        DailyQuotaCompactStrip(
            status = quotaState.vipAiLabs,
            tier = quotaState.tier,
            onUpgradeClick = {
                onDismiss()
                viewModel.toggleSubscriptionDialog(true)
            }
        )
        Text("SELECT REGION:", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            sectors.forEach { s ->
                FilterChip(selected = selectedSector == s, onClick = { selectedSector = s }, label = { Text(s, fontSize = 11.sp) })
            }
        }
        Text("ORBITAL SENSOR SPEC:", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            satellites.forEach { sat ->
                FilterChip(selected = activeSat == sat, onClick = { activeSat = sat }, label = { Text(sat, fontSize = 10.5.sp) })
            }
        }
        OutlinedTextField(
            value = customFocus,
            onValueChange = { customFocus = it },
            label = { Text("Mission Objective / Query", fontSize = 11.sp) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )
        Button(
            onClick = {
                if (isRunning) return@Button
                val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                if (!quota.allowed) {
                    scanLog = "⚠️ ${quota.message}"
                    return@Button
                }
                CyberSoundEngine.playQuantumPulse(context)
                isRunning = true
                scanLog = "Generating orbital & geospatial analysis via 03 AI..."
                scope.launch {
                    try {
                        GeminiMultiTaskEngine.streamText(
                            systemInstruction = "You are a Satellite Remote Sensing & ISRO Orbital Specialist inside 03 Global ASI. Provide a technical geospatial & sensor analysis (clearly marked as AI Geospatial Simulation/Modeling rather than live hardware telemetry) covering swath physics, band suitability, risks, and recommendations.",
                            prompt = "Satellite System: $activeSat\nTarget Sector: $selectedSector\nQuery: $customFocus",
                            preferFastLite = true,
                            maxTokens = 1800
                        ).collect { text -> scanLog = text }
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        scanLog = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
                    } catch (t: Throwable) {
                        scanLog = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
                    } finally {
                        isRunning = false
                    }
                }
            },
            enabled = !isRunning,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
        ) {
            Text(if (isRunning) "ANALYZING SECTOR..." else "GENERATE AI GEOSPATIAL BRIEF", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        scanLog?.let { log ->
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberGreen, RoundedCornerShape(12.dp)).padding(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(log, color = Color.White, fontSize = 12.sp, lineHeight = 17.sp)
                    if (!isRunning) {
                        OutlinedButton(onClick = { copyReport(context, "Geospatial Brief", log) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Copy Report", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WarRoomDialog(viewModel: AsiViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    var topic by remember { mutableStateOf("Launch an AI startup in India & reach 1M users safely") }
    var debateResult by remember { mutableStateOf<String?>(null) }
    var isRunning by remember { mutableStateOf(false) }

    CommandModalShell(
        title = "5-AI STRATEGIC WAR ROOM",
        subtitle = "Architect • Physicist • Legal • Economist • Security",
        icon = Icons.Default.Shield,
        accent = Color(0xFFFB7185),
        onDismiss = onDismiss
    ) {
        DailyQuotaCompactStrip(
            status = quotaState.vipAiLabs,
            tier = quotaState.tier,
            onUpgradeClick = {
                onDismiss()
                viewModel.toggleSubscriptionDialog(true)
            }
        )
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
                if (isRunning) return@Button
                val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                if (!quota.allowed) {
                    debateResult = "⚠️ ${quota.message}"
                    return@Button
                }
                CyberSoundEngine.playQuantumPulse(context)
                val q = topic.trim().ifBlank { "Global product launch strategy" }
                isRunning = true
                debateResult = "Convening 5-AI panel via Firebase AI Logic..."
                scope.launch {
                    try {
                        GeminiMultiTaskEngine.streamText(
                            systemInstruction = """
                                You are moderating a 5-expert War Room inside 03 Global ASI for Founder Pankaj Barman.
                                Structure the response with 5 distinct expert arguments plus 1 Unified Action Plan:
                                1. 🏗️ CHIEF ARCHITECT (scalability, tech stack, bottlenecks)
                                2. ⚛️ SYSTEMS PHYSICIST (first principles, energy/latency limits)
                                3. ⚖️ LEGAL STRATEGIST (DPDP/GDPR, Play Policy, IP risk)
                                4. 📈 CHIEF ECONOMIST (unit economics, pricing, CAC/LTV)
                                5. 🛡️ WHITE-HAT SECURITY LEAD (threat model, auth, abuse prevention)
                                6. ✅ FINAL CONSENSUS ACTION PLAN (3 concrete next steps)
                            """.trimIndent(),
                            prompt = "Topic for 5-AI War Room Debate:\n$q",
                            preferFastLite = false,
                            maxTokens = 3072
                        ).collect { text -> debateResult = text }
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        debateResult = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
                    } catch (t: Throwable) {
                        debateResult = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
                    } finally {
                        isRunning = false
                    }
                }
            },
            enabled = !isRunning,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
        ) {
            Text(if (isRunning) "5-AI PANEL DEBATING..." else "CONVENE 5-AI CONSENSUS DEBATE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        debateResult?.let { res ->
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberCyan, RoundedCornerShape(12.dp)).padding(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(res, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.5.sp)
                    if (!isRunning) {
                        OutlinedButton(onClick = { copyReport(context, "War Room Brief", res) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Copy Consensus", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlanetaryGlobeDialog(viewModel: AsiViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    var selectedRegion by remember { mutableStateOf("South Asia / India") }
    var altitudeKm by remember { mutableFloatStateOf(550f) }
    var aiBrief by remember { mutableStateOf<String?>(null) }
    var isRunning by remember { mutableStateOf(false) }

    // Real Kepler orbital mechanics: v = sqrt(GM / r), T = 2*pi*sqrt(r^3 / GM)
    val earthRadiusKm = 6371.0
    val gmKm3PerS2 = 398600.4418
    val orbitalR = earthRadiusKm + altitudeKm.toDouble()
    val velocityKmS = sqrt(gmKm3PerS2 / orbitalR)
    val periodMinutes = (2.0 * PI * sqrt(orbitalR.pow(3) / gmKm3PerS2)) / 60.0

    val pulse by rememberInfiniteTransition(label = "globePulse").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing)),
        label = "deg"
    )
    CommandModalShell(
        title = "3D PLANETARY ORBIT CALCULATOR & AI",
        subtitle = "Kepler Orbital Physics + Geospatial Risk Brief",
        icon = Icons.Default.Public,
        accent = CyberCyan,
        onDismiss = onDismiss
    ) {
        DailyQuotaCompactStrip(
            status = quotaState.vipAiLabs,
            tier = quotaState.tier,
            onUpgradeClick = {
                onDismiss()
                viewModel.toggleSubscriptionDialog(true)
            }
        )
        Box(
            modifier = Modifier.fillMaxWidth().height(145.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF030B14)).border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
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
            listOf("South Asia / India", "Indo-Pacific", "Himalayan Polar", "Equatorial GEO").forEach { reg ->
                FilterChip(selected = selectedRegion == reg, onClick = { selectedRegion = reg }, label = { Text(reg, fontSize = 11.sp) })
            }
        }
        Text("Orbital Altitude: ${altitudeKm.toInt()} km", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Slider(value = altitudeKm, onValueChange = { altitudeKm = it }, valueRange = 400f..35786f)

        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).padding(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("LIVE KEPLER ORBITAL MECHANICS ($selectedRegion)", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(String.format(Locale.US, "• Orbital Velocity: %.2f km/s", velocityKmS), color = CyberGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(String.format(Locale.US, "• Orbital Period: %.1f minutes (%.2f hrs)", periodMinutes, periodMinutes / 60.0), color = Color.White, fontSize = 12.sp)
                Text(String.format(Locale.US, "• Geocentric Radius: %.0f km", orbitalR), color = CyberCyan, fontSize = 11.5.sp)
            }
        }

        Button(
            onClick = {
                if (isRunning) return@Button
                val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                if (!quota.allowed) {
                    aiBrief = "⚠️ ${quota.message}"
                    return@Button
                }
                CyberSoundEngine.playQuantumPulse(context)
                isRunning = true
                aiBrief = "Generating regional climate & orbital brief via 03 AI..."
                scope.launch {
                    try {
                        GeminiMultiTaskEngine.streamText(
                            systemInstruction = "You are an Orbital Mechanics & Earth Observation AI. Provide an atmospheric drag, radiation belt, and regional ground-pass brief for the chosen altitude and Earth region.",
                            prompt = "Region: $selectedRegion\nOrbit Altitude: ${altitudeKm.toInt()} km\nComputed Velocity: ${String.format(Locale.US, "%.2f", velocityKmS)} km/s",
                            preferFastLite = true,
                            maxTokens = 1400
                        ).collect { aiBrief = it }
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        aiBrief = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
                    } catch (t: Throwable) {
                        aiBrief = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
                    } finally {
                        isRunning = false
                    }
                }
            },
            enabled = !isRunning,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
        ) {
            Text(if (isRunning) "ANALYZING ORBIT..." else "RUN AI ATMOSPHERIC & ORBIT BRIEF", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }

        aiBrief?.let { brief ->
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberCyan, RoundedCornerShape(12.dp)).padding(12.dp)) {
                Text(brief, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
fun NeuralBciDialog(viewModel: AsiViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    var band by remember { mutableStateOf("40Hz Gamma Peak") }
    var focusSecondsLeft by remember { mutableIntStateOf(0) }
    var isTimerRunning by remember { mutableStateOf(false) }
    var focusGoal by remember { mutableStateOf("") }

    LaunchedEffect(isTimerRunning, focusSecondsLeft) {
        if (isTimerRunning && focusSecondsLeft > 0) {
            delay(1000L)
            focusSecondsLeft -= 1
            if (focusSecondsLeft == 0) {
                isTimerRunning = false
                CyberSoundEngine.playQuantumPulse(context)
                Toast.makeText(context, "Focus session complete!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val phase by rememberInfiniteTransition(label = "eeg").animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "wave"
    )
    CommandModalShell(
        title = "NEURAL FOCUS & AUDIO LAB",
        subtitle = "Frequency Tone Synth • Focus Timer • AI Intent Dispatch",
        icon = Icons.Default.Psychology,
        accent = CyberPurple,
        onDismiss = onDismiss
    ) {
        DailyQuotaCompactStrip(
            status = quotaState.chatAndVoice,
            tier = quotaState.tier,
            onUpgradeClick = {
                onDismiss()
                viewModel.toggleSubscriptionDialog(true)
            }
        )
        Box(Modifier.fillMaxWidth().height(85.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF040D18)).border(1.dp, CyberPurple.copy(alpha = 0.6f), RoundedCornerShape(12.dp))) {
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
            listOf("40Hz Gamma Peak", "432Hz Alpha Calm", "528Hz Deep Flow").forEach { b ->
                FilterChip(selected = band == b, onClick = {
                    band = b
                    val hz = if (b.startsWith("40")) 160.0 else if (b.startsWith("432")) 432.0 else 528.0
                    viewModel.soundSynthesizer.playFrequency(hz, 450)
                    CyberSoundEngine.vibrate(context, 25)
                }, label = { Text(b, fontSize = 11.sp) })
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = {
                    if (isTimerRunning) isTimerRunning = false
                    else {
                        if (focusSecondsLeft <= 0) focusSecondsLeft = 180
                        isTimerRunning = true
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                val mins = focusSecondsLeft / 60
                val secs = focusSecondsLeft % 60
                Text(
                    if (isTimerRunning) String.format(Locale.US, "Pause %02d:%02d", mins, secs)
                    else "Start 3m Focus Timer",
                    fontSize = 11.5.sp
                )
            }
            OutlinedButton(
                onClick = {
                    isTimerRunning = false
                    focusSecondsLeft = 0
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Reset", fontSize = 11.5.sp)
            }
        }

        OutlinedTextField(
            value = focusGoal,
            onValueChange = { focusGoal = it },
            label = { Text("Enter Idea or Prompt to Send to 03 AI", fontSize = 11.sp) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )

        Button(
            onClick = {
                onDismiss()
                if (focusGoal.isNotBlank()) {
                    viewModel.launchBotWithPreset(focusGoal, autoSend = true)
                } else {
                    viewModel.setTab(NavigationTab.ASI_BOT)
                }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
        ) {
            Text(if (focusGoal.isNotBlank()) "DISPATCH TO 03 AI BOT →" else "OPEN 03 ASI BOT →", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SupremacyMatrixDialog(viewModel: AsiViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    var qkdKey by remember { mutableStateOf("") }
    var benchmarkResult by remember { mutableStateOf<String?>(null) }
    var isBenchmarking by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        qkdKey = bytes.joinToString("") { "%02X".format(it) }
    }
    CommandModalShell(
        title = "CRYPTOGRAPHIC KEYGEN & LIVE LATENCY BENCHMARK",
        subtitle = "CSPRNG Session Key + Real Firebase AI Latency Check",
        icon = Icons.Default.Memory,
        accent = CyberCyan,
        onDismiss = onDismiss
    ) {
        DailyQuotaCompactStrip(
            status = quotaState.vipAiLabs,
            tier = quotaState.tier,
            onUpgradeClick = {
                onDismiss()
                viewModel.toggleSubscriptionDialog(true)
            }
        )
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).padding(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("SECURE RANDOM 128-BIT SESSION KEY:", color = CyberYellow, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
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
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Rotate Key", fontSize = 11.5.sp) }
            OutlinedButton(
                onClick = { copyReport(context, "Session Key", qkdKey) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Copy Key", fontSize = 11.5.sp) }
        }

        Button(
            onClick = {
                if (isBenchmarking) return@Button
                val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                if (!quota.allowed) {
                    benchmarkResult = "⚠️ ${quota.message}"
                    return@Button
                }
                isBenchmarking = true
                benchmarkResult = "Measuring live Firebase AI round-trip latency..."
                scope.launch {
                    try {
                        val (ms, reply) = GeminiMultiTaskEngine.benchmarkInferenceLatency()
                        benchmarkResult = "✅ Measured Round-Trip Latency: ${ms}ms\nResponse: $reply"
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        benchmarkResult = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
                    } catch (t: Throwable) {
                        benchmarkResult = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
                    } finally {
                        isBenchmarking = false
                    }
                }
            },
            enabled = !isBenchmarking,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
        ) {
            Text(if (isBenchmarking) "BENCHMARKING..." else "RUN LIVE AI LATENCY BENCHMARK", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }

        benchmarkResult?.let { res ->
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberCyan, RoundedCornerShape(12.dp)).padding(12.dp)) {
                Text(res, color = Color.White, fontSize = 11.5.sp)
            }
        }

        Button(
            onClick = { onDismiss(); viewModel.setTab(NavigationTab.ASI_MATRIX) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyberPurple, contentColor = Color.White)
        ) { Text("OPEN 03 ASI MATRIX TAB →", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
    }
}
