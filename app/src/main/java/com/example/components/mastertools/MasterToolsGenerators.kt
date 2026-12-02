package com.example.components.mastertools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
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
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.util.MasterPromptResult
import com.example.util.MasterToolsEngine
import com.example.util.PhotoEnhancerEngine
import com.example.util.VideoStoryboardResult
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

@Composable
fun MasterAiMediaGeneratorDialog(
    viewModel: AsiViewModel,
    initialPrompt: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(0) } // 0 = AI Image, 1 = AI Video

    // AI Image state
    var imagePrompt by remember { mutableStateOf(initialPrompt.ifBlank { "Futuristic Cyber City 03 Sunset over Ocean" }) }
    var imageStyle by remember { mutableStateOf("Cyberpunk 03") }
    var aspectRatio by remember { mutableStateOf("1:1") }
    var generatedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRenderingImg by remember { mutableStateOf(false) }

    // AI Video state
    var videoPrompt by remember { mutableStateOf(initialPrompt.ifBlank { "03 Master Tools Se 10x Fast Content Creation" }) }
    var videoFormat by remember { mutableStateOf("Reels / Shorts (9:16)") }
    var videoDuration by remember { mutableStateOf(30) }
    var videoLang by remember { mutableStateOf("Hinglish") }
    var storyboard by remember { mutableStateOf<VideoStoryboardResult?>(null) }

    LaunchedEffect(Unit) {
        if (generatedBitmap == null) {
            isRenderingImg = true
            generatedBitmap = withContext(Dispatchers.Default) {
                MasterToolsEngine.synthesizeAiArtworkBitmap(imagePrompt, imageStyle, aspectRatio)
            }
            isRenderingImg = false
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
                            Text("100% On-Device Synthesis • ₹0 Cloud Cost", color = CyberGreen, fontSize = 10.5.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_media_gen_dialog")) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Mode Switcher
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("AI Image Generator" to Icons.Default.Image, "AI Video Generator" to Icons.Default.VideoCall).forEachIndexed { idx, (label, icon) ->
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

                Spacer(Modifier.height(12.dp))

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
                            listOf("Cyber City 03", "Mountain Sunset", "Space Galaxy", "Ocean Waves", "Gold Quantum Logo").forEach { preset ->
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
                            listOf("Cyberpunk 03", "Cinematic Gold", "Anime Neon", "Abstract Quantum", "Sunset Realism").forEach { st ->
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
                            onClick = {
                                CyberSoundEngine.playQuantumPulse(context)
                                scope.launch {
                                    isRenderingImg = true
                                    generatedBitmap = withContext(Dispatchers.Default) {
                                        MasterToolsEngine.synthesizeAiArtworkBitmap(imagePrompt, imageStyle, aspectRatio)
                                    }
                                    isRenderingImg = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_ai_image_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isRenderingImg) "SYNTHESIZING HD ART..." else "GENERATE HD AI IMAGE", fontWeight = FontWeight.Bold)
                        }

                        generatedBitmap?.let { bmp ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 200.dp, max = 300.dp)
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
                                CyberSoundEngine.playQuantumPulse(context)
                                storyboard = MasterToolsEngine.generateAiVideoStoryboard(videoPrompt, videoFormat, videoDuration, videoLang)
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_ai_video_storyboard_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6), contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.VideoCameraBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("GENERATE AI VIDEO SCRIPT & SCENES", fontWeight = FontWeight.Bold)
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
                                    Text("${sb.format} • ${sb.durationLabel} • ${sb.bpmNote}", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
    var category by remember { mutableStateOf("AI Image") }
    var topic by remember { mutableStateOf("Royal Futuristic 03 Hologram Studio") }
    var style by remember { mutableStateOf("8K Photorealistic") }
    var detailed by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<MasterPromptResult?>(null) }

    LaunchedEffect(Unit) {
        result = MasterToolsEngine.generateMasterPrompt(category, topic, style, detailed)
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
                            Text("Pro Prompt Architect • Video, Image, Code & Ads", color = CyberCyan, fontSize = 10.5.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_prompt_gen_dialog")) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(10.dp))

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
                            CyberSoundEngine.playQuantumPulse(context)
                            result = MasterToolsEngine.generateMasterPrompt(category, topic, style, detailed)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("build_master_prompt_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("GENERATE MASTER PROMPT", fontWeight = FontWeight.Bold)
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
                                            viewModel.sendMessage(res.masterPrompt)
                                            viewModel.setTab(NavigationTab.ASI_BOT)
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
