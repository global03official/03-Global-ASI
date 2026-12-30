package com.example.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.HumanVoiceLanguageMapper
import com.example.ai.HumanVoicePersona
import com.example.data.FactoryData
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCardBg
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberPink
import com.example.ui.theme.CyberRed
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class OrbitNodeSpec(
    val baseAngleDeg: Double,
    val radiusFraction: Float,
    val color: Color
)

@Composable
fun Voice03AIScreen(
    viewModel: AsiViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val is03AiActive by viewModel.is03AiActive.collectAsState()
    val isMuted by viewModel.isMuted.collectAsState()
    val userQuestion by viewModel.userSpokenQuestion.collectAsState()
    val aiAnswer by viewModel.aiVoiceOutput.collectAsState()
    val voiceInput by viewModel.voiceInputText.collectAsState()
    val isListening by viewModel.isListeningVoice.collectAsState()
    val isLiveSessionActive by viewModel.isLiveVoiceSessionActive.collectAsState()
    val isVoiceThinking by viewModel.isVoiceThinking.collectAsState()
    val voiceError by viewModel.voiceError.collectAsState()
    val selectedVoicePersona by viewModel.selectedVoicePersona.collectAsState()
    val isSpeaking by viewModel.voiceAssistant.isSpeaking.collectAsState()
    val selectedLang by viewModel.selectedLanguage.collectAsState()
    val quotaState by viewModel.dailyQuotaState.collectAsState()

    var permissionDeniedNotice by remember { mutableStateOf(false) }

    val speechLocale = HumanVoiceLanguageMapper.bcp47For(selectedLang)

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNotice = false
            viewModel.startLiveHumanConversation()
        } else {
            permissionDeniedNotice = true
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText =
                result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                viewModel.setVoiceInputText(spokenText)
                viewModel.submitVoiceInput()
            }
        }
    }

    val launchDictation: () -> Unit = {
        CyberSoundEngine.playQuantumPulse(context)
        if (!is03AiActive) {
            viewModel.toggle03AiActive(true)
        }
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocale)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Boliye, 03 AI insaan ki tarah sun raha hai...")
            }
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            viewModel.triggerVoiceTap()
        }
    }

    val onLiveHumanVoiceToggle: () -> Unit = {
        CyberSoundEngine.playQuantumPulse(context)
        if (isLiveSessionActive) {
            viewModel.stopLiveHumanConversation()
        } else {
            val hasRecordAudio = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasRecordAudio) {
                permissionDeniedNotice = false
                viewModel.startLiveHumanConversation()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "voice03Orb")
    val ringScale by infiniteTransition.animateFloat(
        initialValue = 0.985f,
        targetValue = if (isSpeaking || isListening || isLiveSessionActive) 1.05f else 1.012f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isSpeaking || isListening || isLiveSessionActive) 650 else 2000,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ringScale"
    )

    val particleAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isSpeaking || isListening) 4500 else 12000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "particleAngle"
    )

    val spectrumAnim by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spectrumAnim"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF040914))
            .imePadding()
    ) {
        // Custom 03 AI Header Bar matching screenshot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0D1A2C))
                    .clickable { onBack() }
                    .testTag("voice_back_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "03 AI",
                    color = Color.White,
                    fontSize = 18.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (is03AiActive) CyberCyan else CyberRed)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isLiveSessionActive -> "LIVE HUMAN VOICE ON"
                            is03AiActive -> "HUMAN AI VOICE READY"
                            else -> "STANDBY MODE"
                        },
                        color = when {
                            isLiveSessionActive -> CyberGreen
                            is03AiActive -> Color(0xFF38BDF8)
                            else -> Color(0xFFF87171)
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0B2239))
                    .clickable {
                        CyberSoundEngine.playTactileChime(context)
                        viewModel.toggleMute()
                    }
                    .testTag("voice_mute_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeMute else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    tint = if (isMuted) CyberRed else CyberCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                com.example.components.DailyQuotaCompactStrip(
                    status = quotaState.chatAndVoice,
                    tier = quotaState.tier,
                    onUpgradeClick = { viewModel.toggleSubscriptionDialog(true) }
                )
            }
            // OFF / ON Capsule Switch (matching screenshot proportions & glowing cyan active half)
            item {
                Box(
                    modifier = Modifier
                        .widthIn(max = 310.dp)
                        .fillMaxWidth(0.84f)
                        .clip(RoundedCornerShape(28.dp))
                        .border(1.2.dp, Color(0xFF173552), RoundedCornerShape(28.dp))
                        .background(Color(0xFF0A1322))
                        .padding(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (!is03AiActive) Color(0xFF28121B) else Color.Transparent)
                                .clickable {
                                    CyberSoundEngine.playTactileChime(context)
                                    viewModel.toggle03AiActive(false)
                                    if (isLiveSessionActive) {
                                        onLiveHumanVoiceToggle()
                                    }
                                }
                                .testTag("voice_toggle_off"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEF4444))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "OFF",
                                    color = if (!is03AiActive) Color(0xFFF87171) else Color(0xFF94A3B8),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (is03AiActive) CyberCyan else Color.Transparent)
                                .clickable {
                                    CyberSoundEngine.playQuantumPulse(context)
                                    viewModel.toggle03AiActive(true)
                                    if (!isLiveSessionActive) {
                                        onLiveHumanVoiceToggle()
                                    }
                                }
                                .testTag("voice_toggle_on"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (is03AiActive) Color.Black else Color(0xFF64748B))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "ON",
                                    color = if (is03AiActive) Color.Black else Color(0xFF94A3B8),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // Multi-Lingual Clean Rounded Chips matching screenshot: Hindi | Bengali | Assamese | English | Tamil ...
            item {
                val languages = listOf(
                    "Hindi",
                    "Bengali",
                    "Assamese",
                    "English",
                    "Tamil",
                    "Telugu",
                    "Marathi",
                    "Gujarati",
                    "Kannada"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    languages.forEach { lang ->
                        val isSel = selectedLang == lang
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) Color(0xFF0E2942) else Color(0xFF091524))
                                .border(
                                    width = if (isSel) 1.5.dp else 1.dp,
                                    color = if (isSel) CyberCyan else Color(0xFF1A2D45),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    CyberSoundEngine.playTactileChime(context)
                                    viewModel.setLanguage(lang)
                                }
                                .padding(horizontal = 15.dp, vertical = 8.dp)
                                .testTag("voice_lang_${lang.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lang,
                                color = if (isSel) CyberCyan else Color(0xFFD1D5DB),
                                fontSize = 13.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Human Voice Persona Selector (Natural Male & Female Human Voices)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HumanVoicePersona.entries.forEach { persona ->
                        val selected = selectedVoicePersona == persona
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(0xFF1A1436) else Color(0xFF091322))
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) CyberPink else Color(0xFF1A2D45),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { viewModel.setVoicePersona(persona) }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("voice_persona_${persona.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = if (selected) CyberPink else Color(0xFF94A3B8),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${persona.displayName} • ${persona.styleLabel}",
                                    color = if (selected) Color.White else Color(0xFFCBD5E1),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Concentric Orbital Rainbow Ring Logo with 6 Glowing Orbital Nodes (exact screenshot centerpiece)
            item {
                Box(
                    modifier = Modifier
                        .size(258.dp)
                        .scale(ringScale)
                        .clickable { onLiveHumanVoiceToggle() }
                        .testTag("center_voice_ring"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val minDim = size.minDimension

                        // Soft ambient outer glow
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF00F0FF).copy(alpha = if (is03AiActive) 0.14f else 0.04f),
                                    Color(0xFF8B5CF6).copy(alpha = 0.06f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = minDim * 0.50f
                            ),
                            radius = minDim * 0.50f,
                            center = center
                        )

                        // Ring 1 (Outer): Sunset Gold -> Pink -> Purple -> Cyan -> Emerald -> Orange
                        val outerRadius = minDim * 0.455f
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFEC4899),
                                    Color(0xFFF97316),
                                    Color(0xFFFBBF24),
                                    Color(0xFF22C55E),
                                    Color(0xFF00F0FF),
                                    Color(0xFF8B5CF6),
                                    Color(0xFFEC4899)
                                ),
                                center = center
                            ),
                            radius = outerRadius,
                            center = center,
                            style = Stroke(width = 3.2.dp.toPx())
                        )

                        // Ring 2 (Middle): Cyan -> Teal -> Emerald -> Sky -> Cyan
                        val midRadius = minDim * 0.405f
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFF00F0FF),
                                    Color(0xFF38BDF8),
                                    Color(0xFF10B981),
                                    Color(0xFF22C55E),
                                    Color(0xFF06B6D4),
                                    Color(0xFF00F0FF)
                                ),
                                center = center
                            ),
                            radius = midRadius,
                            center = center,
                            style = Stroke(width = 2.6.dp.toPx())
                        )

                        // Ring 3 (Inner): Emerald -> Cyan -> Violet -> Amber -> Emerald
                        val innerRadius = minDim * 0.355f
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFF22C55E),
                                    Color(0xFF00F0FF),
                                    Color(0xFF6366F1),
                                    Color(0xFFEC4899),
                                    Color(0xFFFBBF24),
                                    Color(0xFF22C55E)
                                ),
                                center = center
                            ),
                            radius = innerRadius,
                            center = center,
                            style = Stroke(width = 2.4.dp.toPx())
                        )

                        // 6 Orbital Nodes with glowing halo rings
                        val nodes = listOf(
                            OrbitNodeSpec(272.0, 0.455f, Color(0xFFFBBF24)),
                            OrbitNodeSpec(212.0, 0.430f, Color(0xFF00F0FF)),
                            OrbitNodeSpec(350.0, 0.455f, Color(0xFFEC4899)),
                            OrbitNodeSpec(42.0, 0.405f, Color(0xFF8B5CF6)),
                            OrbitNodeSpec(98.0, 0.455f, Color(0xFF22C55E)),
                            OrbitNodeSpec(158.0, 0.455f, Color(0xFF38BDF8))
                        )

                        val rotationOffset = if (is03AiActive) particleAngle.toDouble() * 0.25 else 0.0
                        nodes.forEach { node ->
                            val rad = ((node.baseAngleDeg + rotationOffset) * PI) / 180.0
                            val r = minDim * node.radiusFraction
                            val nx = center.x + (r * cos(rad)).toFloat()
                            val ny = center.y + (r * sin(rad)).toFloat()
                            val nOffset = Offset(nx, ny)

                            // Outer translucent halo circle
                            drawCircle(
                                color = node.color.copy(alpha = 0.22f),
                                radius = 11.dp.toPx(),
                                center = nOffset
                            )
                            drawCircle(
                                color = node.color.copy(alpha = 0.55f),
                                radius = 11.dp.toPx(),
                                center = nOffset,
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                            // Solid inner glowing dot
                            drawCircle(
                                color = node.color,
                                radius = 4.2.dp.toPx(),
                                center = nOffset
                            )
                        }
                    }

                    // Inner Solid Dark Sphere with "03" & mic "03 AI"
                    Box(
                        modifier = Modifier
                            .size(146.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFF172235), Color(0xFF0B1220))
                                )
                            )
                            .border(1.dp, Color(0xFF1E293B), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "03",
                                color = Color.White,
                                fontSize = 44.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "03 AI",
                                    color = CyberCyan,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Colorful Equalizer Waveform Dots/Bars matching screenshot
            item {
                val baseHeights = listOf(
                    0.18f, 0.22f, 0.16f, 0.30f, 0.22f, 0.42f, 0.65f, 0.85f, 0.55f,
                    0.95f,
                    0.58f, 0.82f, 0.60f, 0.38f, 0.22f, 0.30f, 0.16f, 0.22f, 0.16f
                )
                val barColors = listOf(
                    Color(0xFFF97316),
                    Color(0xFFFBBF24),
                    Color(0xFFEF4444),
                    Color(0xFF00F0FF),
                    Color(0xFFF97316),
                    Color(0xFFFB923C),
                    Color(0xFFFBBF24),
                    Color(0xFFEF4444),
                    Color(0xFF00F0FF),
                    Color(0xFFF97316),
                    Color(0xFF38BDF8),
                    Color(0xFFFBBF24),
                    Color(0xFFF43F5E),
                    Color(0xFF00F0FF),
                    Color(0xFFF97316),
                    Color(0xFFFBBF24),
                    Color(0xFFEF4444),
                    Color(0xFF00F0FF),
                    Color(0xFFF97316)
                )

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth(0.74f)
                        .height(22.dp)
                ) {
                    val count = baseHeights.size
                    val step = size.width / count
                    val barW = 3.2.dp.toPx()
                    val activeScale = if (isSpeaking || isListening) {
                        0.6f + spectrumAnim * 0.65f
                    } else if (is03AiActive) {
                        0.75f + (spectrumAnim * 0.25f)
                    } else {
                        0.35f
                    }

                    for (i in 0 until count) {
                        val phaseBoost = if ((i % 2 == 0) == (spectrumAnim > 0.6f)) 1.0f else 0.78f
                        val h = (size.height * baseHeights[i] * activeScale * phaseBoost)
                            .coerceIn(3.5.dp.toPx(), size.height)
                        val x = step * i + (step - barW) / 2f
                        val y = (size.height - h) / 2f
                        drawRoundRect(
                            color = barColors[i],
                            topLeft = Offset(x, y),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = when {
                        isLiveSessionActive -> "🔴 Live Human Voice ON (${selectedVoicePersona.displayName}) • Khul kar boliye..."
                        isVoiceThinking -> "⚡ 03 AI fast jawab taiyaar kar raha hai..."
                        isSpeaking -> "🗣️ ${selectedVoicePersona.displayName} bol raha hai..."
                        !is03AiActive -> "03 AI paused • Tap ON ya Speak dabayein"
                        else -> "Tap round logo or Speak for Live Human Voice"
                    },
                    color = if (isLiveSessionActive) CyberGreen else CyberCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (permissionDeniedNotice || voiceError != null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF2B1218))
                            .border(1.dp, CyberRed.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("voice_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = voiceError
                                    ?: "Microphone permission chahiye taaki 03 AI aapki awaaz sun sake. Niche likh kar bhi baat kar sakte hain.",
                                color = Color(0xFFFCA5A5),
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    permissionDeniedNotice = false
                                    viewModel.clearVoiceError()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss error",
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Tactical Action Pills matching screenshot: Orbit Uplink | Neural BCI | War Room
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TacticalActionPill(
                        emoji = "🛰️",
                        label = "Orbit Uplink",
                        bgColor = Color(0xFF0C223B),
                        borderColor = Color(0xFF1D4E89),
                        testTag = "pill_orbit_uplink",
                        onClick = {
                            CyberSoundEngine.playQuantumPulse(context)
                            val f = FactoryData.allFactories.firstOrNull { it.id == "satellite_defense_grid" }
                            if (f != null) viewModel.openStudioModal(f)
                        }
                    )
                    TacticalActionPill(
                        emoji = "🧠",
                        label = "Neural BCI",
                        bgColor = Color(0xFF27134A),
                        borderColor = Color(0xFF7C3AED),
                        testTag = "pill_neural_bci",
                        onClick = {
                            CyberSoundEngine.playQuantumPulse(context)
                            viewModel.toggleBciMode(true)
                            val f = FactoryData.allFactories.firstOrNull { it.id == "quantum_bci_mind_uplink" }
                            if (f != null) viewModel.openStudioModal(f)
                        }
                    )
                    TacticalActionPill(
                        emoji = "🛡️",
                        label = "War Room",
                        bgColor = Color(0xFF33111B),
                        borderColor = Color(0xFFB91C1C),
                        testTag = "pill_war_room",
                        onClick = {
                            CyberSoundEngine.playQuantumPulse(context)
                            val f = FactoryData.allFactories.firstOrNull { it.id == "gods_eye_threat_matrix" }
                            if (f != null) viewModel.openStudioModal(f)
                        }
                    )
                    TacticalActionPill(
                        emoji = "🌐",
                        label = "3D Globe",
                        bgColor = Color(0xFF0A242D),
                        borderColor = Color(0xFF0891B2),
                        testTag = "pill_3d_globe",
                        onClick = {
                            CyberSoundEngine.playQuantumPulse(context)
                            val f = FactoryData.allFactories.firstOrNull { it.id == "climate_geoengineering_radar" }
                            if (f != null) viewModel.openStudioModal(f)
                        }
                    )
                }
            }

            // Big Bright Cyan Primary CTA Pill Button: Live Human Voice Conversation
            item {
                Button(
                    onClick = { onLiveHumanVoiceToggle() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("tap_to_speak_button"),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLiveSessionActive) Color(0xFFEF4444) else CyberCyan,
                        contentColor = if (isLiveSessionActive) Color.White else Color.Black
                    )
                ) {
                    if (isVoiceThinking && !isLiveSessionActive) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.Black,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (isLiveSessionActive) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isLiveSessionActive) "Stop Live Voice" else "Speak",
                            tint = if (isLiveSessionActive) Color.White else Color.Black,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isLiveSessionActive) {
                            "Stop Live Call (03 AI sun raha hai)"
                        } else {
                            "Tap to Talk Live (बोलिए - Insaan Jaisi Awaaz)"
                        },
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Text Input Box with Mic / Send Action
            item {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = voiceInput,
                    onValueChange = { viewModel.setVoiceInputText(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_screen_input"),
                    placeholder = {
                        Text(
                            text = "Kuch bhi likhein ya mic se boliye — 03 AI bolega...",
                            color = Color(0xFF5A728D),
                            fontSize = 13.5.sp
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (voiceInput.isNotBlank()) viewModel.submitVoiceInput() else launchDictation()
                        }) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0F2D48)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (voiceInput.isNotBlank()) Icons.AutoMirrored.Filled.Send else Icons.Default.Mic,
                                    contentDescription = if (voiceInput.isNotBlank()) "Send" else "Voice",
                                    tint = CyberCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = Color(0xFF132A44),
                        focusedContainerColor = Color(0xFF091422),
                        unfocusedContainerColor = Color(0xFF091422),
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary
                    ),
                    singleLine = true
                )
            }

            // Card 1: Aapne Kaha (User Question)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFF132A44), RoundedCornerShape(14.dp))
                        .background(CyberCardBg)
                        .padding(16.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Question",
                                tint = CyberCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Aapne Kaha (User Question):",
                                color = Color(0xFF38BDF8),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = userQuestion,
                            color = CyberTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Card 2: 03 AI Ka Bol Kar Jawab (Voice Output)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                listOf(CyberPink, CyberCyan)
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .background(Color(0xFF091524))
                        .padding(16.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "Speaker",
                                    tint = CyberCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "03 AI Ka Bol Kar Jawab (Voice Output):",
                                    color = Color(0xFF38BDF8),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                com.example.components.ReportAiContentButton(
                                    sourceScreen = "Voice 03 AI",
                                    contentExcerpt = aiAnswer,
                                    compactIconOnly = true
                                )
                                IconButton(
                                    onClick = { viewModel.playCurrentVoiceReply() }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Play",
                                        tint = CyberCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = aiAnswer,
                            color = CyberTextPrimary,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // Section: Tap to Ask 03 (Quick Starters)
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Tap to Ask 03 (Quick Starters):",
                        color = CyberTextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            items(FactoryData.quickStarters) { question ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF132A44), RoundedCornerShape(12.dp))
                        .background(CyberCardBg)
                        .clickable { viewModel.askVoiceQuestion(question) }
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "🗣️ ", fontSize = 14.sp)
                            Text(
                                text = question,
                                color = CyberTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Audio",
                            tint = CyberCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TacticalActionPill(
    emoji: String,
    label: String,
    bgColor: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = emoji, fontSize = 13.sp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
