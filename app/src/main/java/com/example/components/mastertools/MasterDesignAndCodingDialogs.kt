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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import com.example.data.FactoryData
import com.example.engine.AiAgentEngine
import com.example.ui.theme.*
import com.example.util.AiCodeResult
import com.example.util.CyberSoundEngine
import com.example.util.MasterToolsEngine
import com.example.util.PhotoEnhancerEngine
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab
import com.google.firebase.ai.type.Schema
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val designCopySchema: Schema by lazy {
    Schema.obj(
        mapOf(
            "headline" to Schema.string("Short punchy high-CTR headline max 6 words"),
            "subheadline" to Schema.string("Supporting offer or value line max 10 words"),
            "brandTag" to Schema.string("Short 2-3 word badge text")
        )
    )
}

private val codingSchema: Schema by lazy {
    Schema.obj(
        mapOf(
            "fileName" to Schema.string("Clean filename with appropriate extension e.g. FeatureCard.kt, script.py, query.sql"),
            "code" to Schema.string("Complete clean production-ready source code implementing the requirement"),
            "check1" to Schema.string("First engineering verification point"),
            "check2" to Schema.string("Second engineering verification point"),
            "check3" to Schema.string("Third engineering verification point")
        )
    )
}

private fun copyCodeText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

@Composable
fun MasterMediaEditorChooserDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .border(1.5.dp, Color(0xFF16A34A), RoundedCornerShape(22.dp))
                .testTag("master_media_editor_chooser_dialog"),
            color = Color(0xFF061524)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Cinematic Photo + Video Editor", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Text("Choose an editor suite (100% full tools):", color = CyberTextSecondary, fontSize = 12.sp)

                Button(
                    onClick = {
                        CyberSoundEngine.playQuantumPulse(context)
                        onDismiss()
                        viewModel.togglePhotoEditorDialog(true)
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("launch_cinematic_photo_editor"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Open Pro Photo Editor (18 Tools + Filters)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Button(
                    onClick = {
                        CyberSoundEngine.playQuantumPulse(context)
                        onDismiss()
                        viewModel.toggleVideoEditorDialog(true)
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("launch_cinematic_video_editor"),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberYellow, contentColor = Color.Black),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Movie, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Open Cinematic Video Studio (Timeline & LUTs)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = {
                        CyberSoundEngine.playTactileChime(context)
                        onDismiss()
                        FactoryData.allFactories.find { it.id == "creator_viral_factory" }?.let {
                            viewModel.openStudioModal(it)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = CyberCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Viral Reels & Shorts Script Kit", color = CyberCyan, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MasterSmartAssistantHubDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    var quickQuestion by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .border(1.5.dp, Color(0xFFEF4444), RoundedCornerShape(22.dp))
                .testTag("master_smart_assistant_hub_dialog"),
            color = Color(0xFF061524)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, tint = Color(0xFFF87171), modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("03 Smart AI Assistant", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                com.example.components.DailyQuotaCompactStrip(
                    status = quotaState.chatAndVoice,
                    tier = quotaState.tier,
                    onUpgradeClick = {
                        onDismiss()
                        viewModel.toggleSubscriptionDialog(true)
                    }
                )

                OutlinedTextField(
                    value = quickQuestion,
                    onValueChange = { quickQuestion = it },
                    label = { Text("Ask Anything Instantly") },
                    placeholder = { Text("e.g. YouTube Shorts viral kaise karein?") },
                    modifier = Modifier.fillMaxWidth().testTag("smart_assistant_quick_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFEF4444),
                        unfocusedBorderColor = CyberBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Button(
                    onClick = {
                        CyberSoundEngine.playQuantumPulse(context)
                        if (quickQuestion.isNotBlank()) {
                            viewModel.sendMessage(quickQuestion)
                        }
                        onDismiss()
                        viewModel.setTab(NavigationTab.ASI_BOT)
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_smart_ai_chat_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.SmartToy, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (quickQuestion.isBlank()) "Open 03 ASI Smart Chat" else "Ask & Open 03 ASI Chat", fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            viewModel.setTab(NavigationTab.VOICE_03_AI)
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Voice AI", color = Color.White, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            viewModel.setTab(NavigationTab.AI_AGENT)
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Workspaces, contentDescription = null, tint = CyberYellow, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI Agent", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun MasterGraphicDesignStudioDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quotaState by viewModel.dailyQuotaState.collectAsState()

    var templateType by remember { mutableStateOf("YouTube Thumbnail") }
    var headline by remember { mutableStateOf("03 GLOBAL ASI POWERHOUSE") }
    var subheadline by remember { mutableStateOf("Smart AI Creator & Business Tools") }
    var brandTag by remember { mutableStateOf("03 GLOBAL ASI") }
    var paletteName by remember { mutableStateOf("Crimson Red & Gold") }
    var showShapes by remember { mutableStateOf(true) }
    var isAiWritingCopy by remember { mutableStateOf(false) }
    var designBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(templateType, headline, subheadline, brandTag, paletteName, showShapes) {
        designBitmap = withContext(Dispatchers.Default) {
            MasterToolsEngine.renderGraphicDesignBitmap(templateType, headline, subheadline, brandTag, paletteName, showShapes)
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
                .border(1.5.dp, Color(0xFFF59E0B), RoundedCornerShape(22.dp))
                .testTag("master_graphic_design_dialog"),
            color = Color(0xFF061322)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = CyberYellow, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("03 AI Graphic Design Studio", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Thumbnails, Posters, Logos & AI Copywriter", color = CyberYellow, fontSize = 10.5.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_graphic_design_dialog")) {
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    designBitmap?.let { bmp ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 170.dp, max = 230.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black)
                                .border(1.dp, CyberYellow.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Graphic Design Preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("YouTube Thumbnail", "Instagram Post", "Business Poster", "Logo & Brand Card", "Promo Offer Banner").forEach { tpl ->
                            FilterChip(selected = templateType == tpl, onClick = { templateType = tpl }, label = { Text(tpl, fontSize = 11.sp) })
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Crimson Red & Gold", "Cyber Cyan & Navy", "Emerald & Dark", "Royal Purple", "Clean Studio").forEach { pal ->
                            FilterChip(selected = paletteName == pal, onClick = { paletteName = pal }, label = { Text(pal, fontSize = 11.sp) })
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val quota = viewModel.tryConsumeAiQuota(com.example.data.DailyQuotaBucket.VIP_AI_LABS)
                            if (!quota.allowed) {
                                Toast.makeText(context, quota.message, Toast.LENGTH_LONG).show()
                                return@OutlinedButton
                            }
                            CyberSoundEngine.playQuantumPulse(context)
                            scope.launch {
                                isAiWritingCopy = true
                                try {
                                    val jsonStr = GeminiMultiTaskEngine.generateStructuredJson(
                                        systemInstruction = "You are a Senior Brand Copywriter. Write punchy high-CTR graphic banner copy tailored to the template type and seed topic.",
                                        prompt = "Template: $templateType\nSeed Headline: $headline\nSeed Offer: $subheadline",
                                        responseSchema = designCopySchema,
                                        maxTokens = 512
                                    )
                                    val j = JSONObject(jsonStr)
                                    headline = j.optString("headline").ifBlank { headline }
                                    subheadline = j.optString("subheadline").ifBlank { subheadline }
                                    brandTag = j.optString("brandTag").ifBlank { brandTag }
                                } catch (e: CancellationException) {
                                    if (e !is TimeoutCancellationException) throw e
                                    Toast.makeText(context, GeminiMultiTaskEngine.formatReadableError(e), Toast.LENGTH_LONG).show()
                                } catch (t: Throwable) {
                                    Toast.makeText(context, GeminiMultiTaskEngine.formatReadableError(t), Toast.LENGTH_LONG).show()
                                } finally {
                                    isAiWritingCopy = false
                                }
                            }
                        },
                        enabled = !isAiWritingCopy,
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("ai_design_copywriter_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan)
                    ) {
                        if (isAiWritingCopy) {
                            CircularProgressIndicator(color = CyberCyan, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("AI Writing Punchy Headlines...", fontSize = 12.sp)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("✨ AI Copywriter: Upgrade Headline & Offer", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedTextField(
                        value = headline,
                        onValueChange = { headline = it },
                        label = { Text("Main Headline") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("graphic_headline_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberYellow, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )

                    OutlinedTextField(
                        value = subheadline,
                        onValueChange = { subheadline = it },
                        label = { Text("Subheadline / Offer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberYellow, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = brandTag,
                            onValueChange = { brandTag = it },
                            label = { Text("Badge") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberYellow, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Shapes", color = CyberTextSecondary, fontSize = 10.sp)
                            Switch(checked = showShapes, onCheckedChange = { showShapes = it })
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val bmp = designBitmap ?: return@OutlinedButton
                                scope.launch(Dispatchers.IO) {
                                    val saved = PhotoEnhancerEngine.saveBitmapToGallery(context, bmp, "03_Graphic")
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, if (saved != null) "Design Saved to Gallery!" else "Save failed", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("save_graphic_design_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Design", fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                val bmp = designBitmap ?: return@Button
                                onDismiss()
                                viewModel.openPhotoEditorWithBitmap(bmp)
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("edit_graphic_in_photo_studio"),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberYellow, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit in Studio", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MasterAiCodingStudioDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    var language by remember { mutableStateOf("Kotlin (Compose)") }
    var requirement by remember { mutableStateOf("Interactive Feature Card with Action Button") }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var codeResult by remember { mutableStateOf<AiCodeResult?>(null) }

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
                .border(1.5.dp, Color(0xFF8B5CF6), RoundedCornerShape(22.dp))
                .testTag("master_ai_coding_dialog"),
            color = Color(0xFF061322)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Code, contentDescription = null, tint = Color(0xFFA78BFA), modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("03 AI Coding Studio", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Gemini Production Code Builder & Exporter", color = Color(0xFFC4B5FD), fontSize = 10.5.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_ai_coding_dialog")) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(8.dp))

                com.example.components.DailyQuotaCompactStrip(
                    status = quotaState.agentAndCode,
                    tier = quotaState.tier,
                    onUpgradeClick = {
                        onDismiss()
                        viewModel.toggleSubscriptionDialog(true)
                    }
                )

                Spacer(Modifier.height(8.dp))

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Kotlin (Compose)", "Python", "HTML / CSS / JS", "JavaScript (Node)", "SQL").forEach { lang ->
                            FilterChip(selected = language == lang, onClick = { language = lang }, label = { Text(lang, fontSize = 11.sp) })
                        }
                    }

                    OutlinedTextField(
                        value = requirement,
                        onValueChange = { requirement = it },
                        label = { Text("What Code Do You Want to Build?") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("ai_coding_requirement_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF8B5CF6), unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )

                    Button(
                        onClick = {
                            val req = requirement.trim()
                            if (req.isEmpty()) {
                                Toast.makeText(context, "Describe the code requirement first", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val quota = viewModel.tryConsumeAiQuota(com.example.data.DailyQuotaBucket.AGENT_AND_CODE)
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
                                        systemInstruction = "You are a Principal Software Engineer. Write clean, idiomatic, runnable production source code in the exact language requested with zero placeholders.",
                                        prompt = "Target Language: $language\nRequirement: $req",
                                        responseSchema = codingSchema,
                                        maxTokens = 4096
                                    )
                                    val j = JSONObject(jsonStr)
                                    codeResult = AiCodeResult(
                                        language = language,
                                        fileName = j.optString("fileName").ifBlank { "Solution.txt" },
                                        code = j.optString("code").ifBlank { "// Empty response" },
                                        checklist = listOf(
                                            j.optString("check1", "Syntactically complete"),
                                            j.optString("check2", "Zero stub placeholders"),
                                            j.optString("check3", "Ready for export")
                                        ).filter { it.isNotBlank() }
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
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_ai_code_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED), contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("WRITING CLEAN CODE...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("GENERATE CLEAN CODE", fontWeight = FontWeight.Bold)
                        }
                    }

                    errorMsg?.let { err ->
                        Text("⚠️ $err", color = CyberRed, fontSize = 11.5.sp)
                    }

                    codeResult?.let { res ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF030B14))
                                .border(1.dp, Color(0xFF7C3AED).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(res.fileName, color = CyberCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text(res.language, color = Color(0xFFC4B5FD), fontSize = 10.5.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0A1424))
                                    .horizontalScroll(rememberScrollState())
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = res.code,
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 11.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 16.sp
                                )
                            }
                            res.checklist.forEach { item ->
                                Text("✓ $item", color = CyberGreen, fontSize = 11.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { copyCodeText(context, res.fileName, res.code) },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy", fontSize = 11.5.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
                                            val del = AgentDeliverable(
                                                id = "code_${System.currentTimeMillis()}",
                                                title = res.fileName,
                                                fileName = res.fileName,
                                                fileExtension = res.fileName.substringAfterLast('.', "txt"),
                                                contentType = "text/plain",
                                                rawContent = res.code,
                                                summary = "Generated ${res.language} code",
                                                metrics = mapOf("Language" to res.language),
                                                timestamp = now
                                            )
                                            val ok = AiAgentEngine.saveDeliverableToDevice(context, del)
                                            Toast.makeText(context, if (ok) "✅ Saved ${res.fileName} to Downloads!" else "Save failed", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Save File", fontSize = 11.5.sp)
                                }
                                Button(
                                    onClick = {
                                        onDismiss()
                                        viewModel.setAgentGoalInput("Build ${res.language}: $requirement")
                                        viewModel.setTab(NavigationTab.AI_AGENT)
                                    },
                                    modifier = Modifier.weight(1.1f).height(48.dp).testTag("open_ai_agent_from_coding"),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
                                ) {
                                    Text("Agent IDE →", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
