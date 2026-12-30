package com.example.components.mastertools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.GeminiMultiTaskEngine
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.util.MasterPromptResult
import com.example.util.PhotoEnhancerEngine
import com.example.util.VideoStoryboardResult
import com.example.util.VideoStoryboardScene
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab
import com.google.firebase.ai.type.Schema
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

private val storyboardSchema: Schema by lazy {
    Schema.obj(
        mapOf(
            "title" to Schema.string("Short crisp video title"),
            "bpmNote" to Schema.string("Music mood & pacing note e.g. 120 BPM Electronic"),
            "scene1Time" to Schema.string("e.g. 0:00-0:04"),
            "scene1Title" to Schema.string("Hook scene title"),
            "scene1Visual" to Schema.string("Camera framing and lighting direction"),
            "scene1Vo" to Schema.string("Spoken voiceover line for scene 1"),
            "scene2Time" to Schema.string("e.g. 0:04-0:20"),
            "scene2Title" to Schema.string("Core story scene title"),
            "scene2Visual" to Schema.string("Visual action direction"),
            "scene2Vo" to Schema.string("Spoken voiceover script for scene 2"),
            "scene3Time" to Schema.string("e.g. 0:20-0:30"),
            "scene3Title" to Schema.string("CTA climax scene title"),
            "scene3Visual" to Schema.string("Closing visual direction"),
            "scene3Vo" to Schema.string("Closing CTA voiceover line"),
            "hashtags" to Schema.string("6 relevant hashtags separated by spaces")
        )
    )
}

private val masterPromptSchema: Schema by lazy {
    Schema.obj(
        mapOf(
            "masterPrompt" to Schema.string("Complete production-ready mega prompt tailored to topic, style, and category"),
            "negativePrompt" to Schema.string("Comma-separated negative constraints / elements to avoid"),
            "executionParams" to Schema.string("Concise parameter summary e.g. Category | Style | Lighting | Precision")
        )
    )
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

@Composable
fun MasterAiMediaGeneratorDialog(
    viewModel: AsiViewModel,
    initialPrompt: String = "",
    initialTab: Int = 0,
    isVideoTabUnlocked: Boolean = true,
    onRequestUnlockVideo: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    var activeTab by remember(initialTab) { mutableStateOf(initialTab.coerceIn(0, 1)) } // 0 = AI Image, 1 = AI Video

    // AI Image state (Real Nano Banana 2.1 Firebase AI Logic)
    var imagePrompt by remember { mutableStateOf(initialPrompt.ifBlank { "Futuristic Cyber City Sunset over Neon Ocean" }) }
    var imageStyle by remember { mutableStateOf("Cyberpunk 03") }
    var aspectRatio by remember { mutableStateOf("1:1") }
    var imageGenState by remember { mutableStateOf<ImageGenUiState>(ImageGenUiState.Idle) }

    // AI Video state (Real Gemini Structured Storyboard)
    var videoPrompt by remember { mutableStateOf(initialPrompt.ifBlank { "AI Tools Se 10x Fast Content Creation" }) }
    var videoFormat by remember { mutableStateOf("Reels / Shorts (9:16)") }
    var videoDuration by remember { mutableStateOf(30) }
    var videoLang by remember { mutableStateOf("Hinglish") }
    var isGeneratingVideo by remember { mutableStateOf(false) }
    var videoError by remember { mutableStateOf<String?>(null) }
    var storyboard by remember { mutableStateOf<VideoStoryboardResult?>(null) }

    fun triggerImageGeneration() {
        val cleanPrompt = imagePrompt.trim()
        if (cleanPrompt.isEmpty()) {
            Toast.makeText(context, "Enter an image prompt first", Toast.LENGTH_SHORT).show()
            return
        }
        val quota = viewModel.tryConsumeAiQuota(com.example.data.DailyQuotaBucket.IMAGE_GEN)
        if (!quota.allowed) {
            imageGenState = ImageGenUiState.Error(quota.message)
            return
        }
        CyberSoundEngine.playQuantumPulse(context)
        scope.launch {
            imageGenState = ImageGenUiState.Loading
            try {
                val bmp = GeminiMultiTaskEngine.generateImage(
                    prompt = cleanPrompt,
                    style = imageStyle,
                    aspectRatioLabel = aspectRatio
                )
                imageGenState = ImageGenUiState.Success(bmp)
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                imageGenState = ImageGenUiState.Error(GeminiMultiTaskEngine.formatReadableError(e))
            } catch (t: Throwable) {
                imageGenState = ImageGenUiState.Error(GeminiMultiTaskEngine.formatReadableError(t))
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(12.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.5.dp, Brush.linearGradient(listOf(Color(0xFF3B82F6), CyberCyan)), RoundedCornerShape(22.dp))
                .testTag("master_ai_media_generator_dialog"),
            color = Color(0xFF061322)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.MovieCreation, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("03 AI Video + AI Image Generator", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Powered by Firebase AI Logic & Nano Banana 2.1", color = CyberCyan, fontSize = 10.5.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_media_gen_dialog")) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Mode Switcher
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("AI Image Generator" to Icons.Default.Image, "AI Video Storyboard" to Icons.Default.VideoCall).forEachIndexed { idx, (label, icon) ->
                        val selected = activeTab == idx
                        Button(
                            onClick = { activeTab = idx },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("media_gen_tab_$idx"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) CyberCyan else Color(0xFF0D2137),
                                contentColor = if (selected) Color.Black else Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                com.example.components.DailyQuotaCompactStrip(
                    status = if (activeTab == 0) quotaState.imageGen else quotaState.vipAiLabs,
                    tier = quotaState.tier,
                    onUpgradeClick = {
                        onDismiss()
                        viewModel.toggleSubscriptionDialog(true)
                    }
                )

                Spacer(Modifier.height(8.dp))

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeTab == 0) {
                        OutlinedTextField(
                            value = imagePrompt,
                            onValueChange = { imagePrompt = it },
                            label = { Text("Describe Your AI Image") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("ai_image_prompt_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = CyberBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Cyber City 03", "Mountain Sunset", "Space Galaxy", "Ocean Waves", "Gold Quantum Emblem").forEach { preset ->
                                FilterChip(
                                    selected = imagePrompt.contains(preset, ignoreCase = true),
                                    onClick = { imagePrompt = preset },
                                    label = { Text(preset, fontSize = 11.sp) }
                                )
                            }
                        }

                        Text("Art Style", color = CyberTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Cyberpunk 03", "Cinematic Gold", "Anime Neon", "Abstract Quantum", "Photorealistic Studio").forEach { st ->
                                FilterChip(
                                    selected = imageStyle == st,
                                    onClick = { imageStyle = st },
                                    label = { Text(st, fontSize = 11.sp) }
                                )
                            }
                        }

                        Text("Aspect Ratio", color = CyberTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("1:1", "16:9", "9:16", "4:5").forEach { ratio ->
                                FilterChip(
                                    selected = aspectRatio == ratio,
                                    onClick = { aspectRatio = ratio },
                                    label = { Text(ratio, fontSize = 11.sp) }
                                )
                            }
                        }

                        Button(
                            onClick = { triggerImageGeneration() },
                            enabled = imageGenState !is ImageGenUiState.Loading,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_ai_image_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (imageGenState is ImageGenUiState.Loading) {
                                CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("GENERATING VIA NANO BANANA (30-60s)...", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("GENERATE HD AI IMAGE", fontWeight = FontWeight.Bold)
                            }
                        }

                        when (val state = imageGenState) {
                            is ImageGenUiState.Idle -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF0A1B2E))
                                        .border(1.dp, CyberBorder, RoundedCornerShape(14.dp))
                                        .padding(18.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "Tap GENERATE HD AI IMAGE above to synthesize bespoke artwork via Nano Banana 2.1.",
                                        color = CyberTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            is ImageGenUiState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF0A1D33))
                                        .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        CircularProgressIndicator(color = CyberCyan)
                                        Text("Synthesizing real AI image on Firebase AI Logic...", color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }
                            is ImageGenUiState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF2A0D16))
                                        .border(1.dp, CyberRed, RoundedCornerShape(14.dp))
                                        .padding(14.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Image Generation Failed", color = CyberRed, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        Text(state.message, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.sp)
                                        OutlinedButton(onClick = { triggerImageGeneration() }) {
                                            Text("Retry Synthesis", color = Color.White, fontSize = 11.5.sp)
                                        }
                                    }
                                }
                            }
                            is ImageGenUiState.Success -> {
                                val bmp = state.bitmap
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 210.dp, max = 320.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.Black)
                                        .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Generated AI Artwork",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch(Dispatchers.IO) {
                                                val saved = PhotoEnhancerEngine.saveBitmapToGallery(context, bmp, "03_AI_Art")
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(
                                                        context,
                                                        if (saved != null) "Saved to Gallery (Pictures/03GlobalASI)!" else "Save failed",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_ai_image_gallery_button")
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save PNG", fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = {
                                            onDismiss()
                                            viewModel.openPhotoEditorWithBitmap(bmp)
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("edit_ai_image_studio_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberGreen, contentColor = Color.Black)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Edit in Studio", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                com.example.components.ReportAiContentButton(
                                    sourceScreen = "AI Image Generator",
                                    contentExcerpt = "Prompt: $imagePrompt • Style: $imageStyle",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else if (!isVideoTabUnlocked && onRequestUnlockVideo != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0A1D33))
                                .border(1.2.dp, Color(0xFFFACC15).copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                                .padding(18.dp)
                                .testTag("video_storyboard_unlock_card")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Pro Video Storyboard Locked",
                                    tint = Color(0xFFFACC15),
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "AI Video Storyboard Pro",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "AI Image Generator is FREE (4/day). Try up to 4 Free Tests of AI Video Storyboards, or unlock Creator Pro Pass (₹499) / Sovereign VIP for 8 AI Images/day.",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                                Button(
                                    onClick = { onRequestUnlockVideo() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("unlock_video_storyboard_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFACC15),
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Try Free Test / Unlock AI Video (₹499)", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = videoPrompt,
                            onValueChange = { videoPrompt = it },
                            label = { Text("Video Topic / Story Idea") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("ai_video_prompt_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = CyberBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Reels / Shorts (9:16)", "YouTube (16:9)", "Square Promo (1:1)").forEach { fmt ->
                                FilterChip(selected = videoFormat == fmt, onClick = { videoFormat = fmt }, label = { Text(fmt, fontSize = 11.sp) })
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 30, 60).forEach { sec ->
                                FilterChip(selected = videoDuration == sec, onClick = { videoDuration = sec }, label = { Text("${sec}s", fontSize = 11.sp) })
                            }
                            listOf("Hinglish", "Hindi", "English").forEach { lang ->
                                FilterChip(selected = videoLang == lang, onClick = { videoLang = lang }, label = { Text(lang, fontSize = 11.sp) })
                            }
                        }

                        Button(
                            onClick = {
                                val topic = videoPrompt.trim()
                                if (topic.isEmpty()) {
                                    Toast.makeText(context, "Enter a video topic first", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val quota = viewModel.tryConsumeAiQuota(com.example.data.DailyQuotaBucket.VIP_AI_LABS)
                                if (!quota.allowed) {
                                    videoError = quota.message
                                    return@Button
                                }
                                CyberSoundEngine.playQuantumPulse(context)
                                scope.launch {
                                    isGeneratingVideo = true
                                    videoError = null
                                    try {
                                        val jsonStr = GeminiMultiTaskEngine.generateStructuredJson(
                                            systemInstruction = "You are a Viral Video Director & Scriptwriter. Build a tight 3-scene timed storyboard with strong 3-second hook, clear visual camera directions, and natural voiceover in the requested language.",
                                            prompt = "Topic: $topic\nFormat: $videoFormat\nDuration: ${videoDuration}s\nVoiceover Language: $videoLang",
                                            responseSchema = storyboardSchema,
                                            maxTokens = 2048
                                        )
                                        val j = JSONObject(jsonStr)
                                        storyboard = VideoStoryboardResult(
                                            title = j.optString("title", topic),
                                            format = videoFormat,
                                            durationLabel = "${videoDuration}s",
                                            bpmNote = j.optString("bpmNote", "Dynamic Pacing"),
                                            scenes = listOf(
                                                VideoStoryboardScene(
                                                    j.optString("scene1Time", "0:00-0:05"),
                                                    j.optString("scene1Title", "Opening Hook"),
                                                    j.optString("scene1Visual", "Dynamic close-up"),
                                                    j.optString("scene1Vo", "")
                                                ),
                                                VideoStoryboardScene(
                                                    j.optString("scene2Time", "0:05-0:22"),
                                                    j.optString("scene2Title", "Value Breakdown"),
                                                    j.optString("scene2Visual", "B-roll & screen motion"),
                                                    j.optString("scene2Vo", "")
                                                ),
                                                VideoStoryboardScene(
                                                    j.optString("scene3Time", "0:22-${videoDuration}s"),
                                                    j.optString("scene3Title", "Closing CTA"),
                                                    j.optString("scene3Visual", "Bold end card"),
                                                    j.optString("scene3Vo", "")
                                                )
                                            ),
                                            hashtags = j.optString("hashtags", "#03GlobalASI #Reels #AI")
                                        )
                                    } catch (e: CancellationException) {
                                        if (e !is TimeoutCancellationException) throw e
                                        videoError = GeminiMultiTaskEngine.formatReadableError(e)
                                    } catch (t: Throwable) {
                                        videoError = GeminiMultiTaskEngine.formatReadableError(t)
                                    } finally {
                                        isGeneratingVideo = false
                                    }
                                }
                            },
                            enabled = !isGeneratingVideo,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_ai_video_storyboard_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6), contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isGeneratingVideo) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("WRITING LIVE STORYBOARD...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.VideoCameraBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("GENERATE AI VIDEO SCRIPT & SCENES", fontWeight = FontWeight.Bold)
                            }
                        }

                        videoError?.let { err ->
                            Text("⚠️ $err", color = CyberRed, fontSize = 11.5.sp)
                        }

                        storyboard?.let { sb ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF0A1D33))
                                    .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${sb.title} • ${sb.format} • ${sb.durationLabel} • ${sb.bpmNote}", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    sb.scenes.forEach { scene ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF061322))
                                                .padding(10.dp)
                                        ) {
                                            Text("[${scene.timeRange}] ${scene.title}", color = CyberYellow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text("Visual: ${scene.visualDirection}", color = CyberTextSecondary, fontSize = 11.sp)
                                            Text("Voiceover: \"${scene.voiceover}\"", color = Color.White, fontSize = 11.5.sp)
                                        }
                                    }
                                    Text(sb.hashtags, color = CyberGreen, fontSize = 11.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val allText = buildString {
                                                    appendLine("${sb.title} (${sb.durationLabel})")
                                                    sb.scenes.forEach { appendLine("[${it.timeRange}] ${it.title}: ${it.voiceover}") }
                                                    append(sb.hashtags)
                                                }
                                                copyToClipboard(context, "Video Script", allText)
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("Copy Script", fontSize = 12.sp)
                                        }
                                        Button(
                                            onClick = {
                                                onDismiss()
                                                viewModel.toggleVideoEditorDialog(true)
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("launch_video_studio_from_gen"),
                                            colors = ButtonDefaults.buttonColors(containerColor = CyberYellow, contentColor = Color.Black)
                                        ) {
                                            Text("Open Video Editor", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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

@Composable
fun MasterPromptGeneratorDialog(
    viewModel: AsiViewModel,
    onSendToMediaGenerator: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    var category by remember { mutableStateOf("AI Image") }
    var topic by remember { mutableStateOf("Royal Futuristic 03 Hologram Studio") }
    var style by remember { mutableStateOf("8K Photorealistic") }
    var detailed by remember { mutableStateOf(true) }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<MasterPromptResult?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(12.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.5.dp, CyberCyan, RoundedCornerShape(22.dp))
                .testTag("master_prompt_generator_dialog"),
            color = Color(0xFF061322)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Psychology, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("03 AI Prompt Generator", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Gemini Prompt Architect • Video, Image, Code & Ads", color = CyberCyan, fontSize = 10.5.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_prompt_gen_dialog")) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(8.dp))

                com.example.components.DailyQuotaCompactStrip(
                    status = quotaState.vipAiLabs,
                    tier = quotaState.tier,
                    onUpgradeClick = {
                        onDismiss()
                        viewModel.toggleSubscriptionDialog(true)
                    }
                )

                Spacer(Modifier.height(8.dp))

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Prompt Category", color = CyberTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("AI Image", "AI Video", "Reels / Script", "App & Coding", "Business & Ads").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat, fontSize = 11.sp) })
                        }
                    }

                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Enter Your Idea or Topic") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("prompt_gen_topic_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("8K Photorealistic", "Cyberpunk Neon", "Viral Hinglish", "Clean Production", "Cinematic Gold").forEach { st ->
                            FilterChip(selected = style == st, onClick = { style = st }, label = { Text(st, fontSize = 11.sp) })
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Pro Mega-Prompt Mode", color = Color.White, fontSize = 13.sp)
                        Switch(checked = detailed, onCheckedChange = { detailed = it })
                    }

                    Button(
                        onClick = {
                            val cleanTopic = topic.trim()
                            if (cleanTopic.isEmpty()) {
                                Toast.makeText(context, "Enter a topic first", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val quota = viewModel.tryConsumeAiQuota(com.example.data.DailyQuotaBucket.VIP_AI_LABS)
                            if (!quota.allowed) {
                                errorMsg = quota.message
                                return@Button
                            }
                            CyberSoundEngine.playQuantumPulse(context)
                            scope.launch {
                                isGenerating = true
                                errorMsg = null
                                try {
                                    val jsonStr = GeminiMultiTaskEngine.generateStructuredJson(
                                        systemInstruction = "You are a Senior Prompt Engineer. Craft an optimized, rich mega-prompt and matching negative prompt tailored precisely to the requested category, style, and detail level.",
                                        prompt = "Category: $category\nTopic: $cleanTopic\nStyle: $style\nDetail Level: ${if (detailed) "Deep Cinematic Mega-Prompt" else "Concise Direct Prompt"}",
                                        responseSchema = masterPromptSchema,
                                        maxTokens = 1536
                                    )
                                    val j = JSONObject(jsonStr)
                                    result = MasterPromptResult(
                                        masterPrompt = j.optString("masterPrompt").ifBlank { cleanTopic },
                                        negativePrompt = j.optString("negativePrompt", "blur, watermark, distortion, low detail"),
                                        executionParams = j.optString("executionParams", "$category • $style")
                                    )
                                } catch (e: CancellationException) {
                                    if (e !is TimeoutCancellationException) throw e
                                    errorMsg = GeminiMultiTaskEngine.formatReadableError(e)
                                } catch (t: Throwable) {
                                    errorMsg = GeminiMultiTaskEngine.formatReadableError(t)
                                } finally {
                                    isGenerating = false
                                }
                            }
                        },
                        enabled = !isGenerating,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("build_master_prompt_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("ENGINEERS SYNTHESIZING...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("GENERATE MASTER PROMPT", fontWeight = FontWeight.Bold)
                        }
                    }

                    errorMsg?.let { err ->
                        Text("⚠️ $err", color = CyberRed, fontSize = 11.5.sp)
                    }

                    result?.let { res ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0A1F36))
                                .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(res.executionParams, color = CyberGreen, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            Text("MASTER PROMPT:", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(res.masterPrompt, color = Color.White, fontSize = 12.5.sp, lineHeight = 18.sp)
                            Text("AVOID / NEGATIVE PROMPT:", color = Color(0xFFF87171), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(res.negativePrompt, color = CyberTextSecondary, fontSize = 11.sp)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { copyToClipboard(context, "Master Prompt", res.masterPrompt) },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Copy Prompt", fontSize = 12.sp)
                                }
                                Button(
                                    onClick = {
                                        if (category == "AI Image" || category == "AI Video") {
                                            onSendToMediaGenerator(res.masterPrompt)
                                        } else {
                                            onDismiss()
                                            viewModel.launchBotWithPreset(res.masterPrompt, autoSend = true)
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("use_generated_prompt_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberGreen, contentColor = Color.Black)
                                ) {
                                    Text(if (category == "AI Image" || category == "AI Video") "Create Now →" else "Run in Bot →", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
