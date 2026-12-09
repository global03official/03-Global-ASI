package com.example.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.data.DailyQuotaBucket
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NeuralVisionDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quotaState by viewModel.dailyQuotaState.collectAsState()

    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedMode by remember { mutableIntStateOf(0) } // 0=Object/Circuit, 1=AI/Deepfake Forensic, 2=OCR Text
    var isScanning by remember { mutableStateOf(false) }
    var analysisResult by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }.getOrNull()
                }
                if (bmp != null) {
                    selectedBitmap = bmp
                    analysisResult = null
                    isError = false
                } else {
                    Toast.makeText(context, "Could not decode image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            selectedBitmap = bmp
            analysisResult = null
            isError = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "scanLine")
    val scanPulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1300), repeatMode = RepeatMode.Reverse),
        label = "scanPulse"
    )

    fun runVisionAnalysis(modeIndex: Int) {
        val bmp = selectedBitmap
        if (bmp == null) {
            Toast.makeText(context, "Select a photo or snap via Camera first", Toast.LENGTH_SHORT).show()
            return
        }
        val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
        if (!quota.allowed) {
            isError = true
            analysisResult = quota.message
            return
        }
        selectedMode = modeIndex
        CyberSoundEngine.playQuantumPulse(context)
        isScanning = true
        isError = false
        analysisResult = "Analyzing image with 03 Multimodal Vision AI..."

        val (sysInstruction, promptText) = when (modeIndex) {
            1 -> "You are TruthLens Forensic Image Analyst inside 03 Global ASI. Inspect visual artifacts carefully without overclaiming certainty." to
                "Examine this image for signs of AI generation, deepfake manipulation, blending seams, lighting/shadow inconsistencies, distorted text/hands, or signs of genuine optical photography. Give a structured verdict and specific visual observations."
            2 -> "You are an exact OCR & Document Reader inside 03 Global ASI. Extract all readable text faithfully." to
                "Extract all text, numbers, dates, amounts, URLs, and key bullet points visible in this image cleanly."
            else -> "You are an Industrial & Technical Computer Vision Expert inside 03 Global ASI." to
                "Identify all primary objects, hardware/circuits/components, labels, materials, or visible defects/issues in this image with clear technical notes."
        }

        scope.launch {
            try {
                GeminiMultiTaskEngine.analyzeImageStream(
                    bitmap = bmp,
                    systemInstruction = sysInstruction,
                    prompt = promptText
                ).collect { text ->
                    analysisResult = text
                }
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                isError = true
                analysisResult = GeminiMultiTaskEngine.formatReadableError(e)
            } catch (t: Throwable) {
                isError = true
                analysisResult = GeminiMultiTaskEngine.formatReadableError(t)
            } finally {
                isScanning = false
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
                .background(Color.Black)
                .testTag("neural_vision_dialog"),
            color = Color(0xFF040912)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(CyberGreen.copy(alpha = scanPulse))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "03 NEURAL VISION & TRUTHLENS AI",
                                color = CyberCyan,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Real Multimodal Vision • OCR • AI Forensic Check",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = CyberTextPrimary)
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

                // Image Preview / Picker Viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            1.5.dp,
                            Brush.linearGradient(listOf(CyberCyan, CyberPink)),
                            RoundedCornerShape(16.dp)
                        )
                        .background(Color(0xFF071320)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = selectedBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Selected Image for AI Vision",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "Select image",
                                tint = CyberCyan,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "NO IMAGE LOADED",
                                color = CyberCyan,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Pick a photo from Gallery or Camera below to analyze",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // Gallery & Camera Pickers (Zero storage permission)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            galleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vision_pick_gallery")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { cameraPreviewLauncher.launch(null) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vision_snap_camera")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera Snap", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Analysis Mode Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedMode == 0,
                        onClick = { runVisionAnalysis(0) },
                        label = { Text("Object/Tech", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedMode == 1,
                        onClick = { runVisionAnalysis(1) },
                        label = { Text("Deepfake Audit", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedMode == 2,
                        onClick = { runVisionAnalysis(2) },
                        label = { Text("OCR Reader", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = { runVisionAnalysis(selectedMode) },
                    enabled = !isScanning,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("vision_analyze_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ANALYZING IMAGE WITH 03 AI...", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("RUN LIVE AI VISION ANALYSIS", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                analysisResult?.let { res ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF071B2E))
                            .border(1.dp, if (isError) CyberRed else CyberGreen, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isError) "VISION ERROR" else "03 MULTIMODAL VISION OUTPUT",
                                color = if (isError) CyberRed else CyberGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = res,
                                color = Color.White,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                            if (!isScanning && !isError) {
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("03 Vision Result", res))
                                        Toast.makeText(context, "Vision report copied!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Copy Result", fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
