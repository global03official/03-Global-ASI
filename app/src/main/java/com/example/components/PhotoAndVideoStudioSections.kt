package com.example.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import android.content.Context
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.widget.Toast
import com.example.components.videostudio.VideoClipItem
import com.example.components.videostudio.VideoProjectState
import com.example.components.videostudio.VideoStudioTool
import com.example.util.AiPreset
import com.example.util.PhotoAdjustments
import com.example.util.PhotoEnhancerEngine
import com.example.util.VideoStudioEngine
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCardBg
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberPink
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.viewmodel.AsiViewModel
import kotlin.math.cos
import kotlin.math.sin

/**
 * 03 Ultra Photo Studio & 4K Neural Enhancer Component
 * Placed directly below 03 AI Voice Widget
 */
@Composable
fun PhotoStudioSection(
    viewModel: AsiViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeMode by remember { mutableStateOf("ENHANCE") } // "ENHANCE" or "GENERATE"

    // Photo Enhancer local state
    var originalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var enhancedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var adjustments by remember { mutableStateOf(PhotoAdjustments(preset = AiPreset.SUPER_RES_4K)) }
    var isProcessingEnhancement by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var isHoldingOriginal by remember { mutableStateOf(false) }

    // AI Generation states from ViewModel
    val photoPrompt by viewModel.photoPrompt.collectAsState()
    val photoStyle by viewModel.photoStyle.collectAsState()
    val isGenerating by viewModel.isPhotoGenerating.collectAsState()
    val photoProgress by viewModel.photoProgress.collectAsState()
    val photoStatusText by viewModel.photoStatusText.collectAsState()
    val generatedPhotoBitmap by viewModel.generatedPhotoBitmap.collectAsState()
    val dailyQuotaState by viewModel.dailyQuotaState.collectAsState()

    // Initialize default sample photo
    LaunchedEffect(Unit) {
        withContext(Dispatchers.Default) {
            val initialBmp = PhotoEnhancerEngine.createSunsetSampleBitmap()
            val proc = PhotoEnhancerEngine.processBitmap(initialBmp, adjustments)
            withContext(Dispatchers.Main) {
                originalBitmap = initialBmp
                enhancedBitmap = proc
            }
        }
    }

    fun applyAdjustments(newAdj: PhotoAdjustments) {
        val orig = originalBitmap ?: return
        adjustments = newAdj
        isProcessingEnhancement = true
        scope.launch(Dispatchers.Default) {
            val res = PhotoEnhancerEngine.processBitmap(orig, newAdj)
            withContext(Dispatchers.Main) {
                enhancedBitmap = res
                isProcessingEnhancement = false
            }
        }
    }

    // Photo Picker launcher (zero-permission)
    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    val loaded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val src = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            decoder.isMutableRequired = true
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                    }

                    if (loaded != null) {
                        val maxDim = 1920
                        val scale = if (loaded.width > maxDim || loaded.height > maxDim) {
                            val ratio = loaded.width.toFloat() / loaded.height.toFloat()
                            if (ratio > 1) maxDim.toFloat() / loaded.width else maxDim.toFloat() / loaded.height
                        } else 1f
                        val scaled = if (scale < 1f) {
                            Bitmap.createScaledBitmap(loaded, (loaded.width * scale).toInt(), (loaded.height * scale).toInt(), true)
                        } else loaded

                        withContext(Dispatchers.Main) {
                            originalBitmap = scaled
                            val newAdj = PhotoAdjustments(preset = AiPreset.SUPER_RES_4K)
                            applyAdjustments(newAdj)
                            Toast.makeText(context, "Normal photo loaded! Enhancing to 4K...", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Could not load image", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val styles = listOf("Photorealistic 8K", "Cinematic Cyberpunk", "Holographic Avatar", "Space Sci-Fi")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(CyberCyan, CyberPink)),
                shape = RoundedCornerShape(18.dp)
            )
            .background(Color(0xFF071220))
            .padding(16.dp)
            .testTag("photo_studio_section")
    ) {
        Column {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0F2E4A)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.HighQuality,
                            contentDescription = "Photo Studio",
                            tint = CyberCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "03 ULTRA PHOTO STUDIO",
                            color = CyberTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "Normal-to-4K AI Enhancer • HDR • Unsharp Mask",
                            color = Color(0xFF38BDF8),
                            fontSize = 11.sp
                        )
                    }
                }

                // Fullscreen Editor Launcher Button
                Button(
                    onClick = { viewModel.togglePhotoEditorDialog(true) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0F3252),
                        contentColor = CyberCyan
                    ),
                    modifier = Modifier.testTag("open_fullscreen_editor_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = "Full Editor",
                        tint = CyberCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Pro Studio", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mode Selector Tabs (Enhance vs Generate)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A1828))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (activeMode == "ENHANCE") CyberCyan else Color.Transparent)
                        .clickable { activeMode = "ENHANCE" }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.HighQuality,
                            contentDescription = "Enhance",
                            tint = if (activeMode == "ENHANCE") Color.Black else CyberCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "4K Photo Enhancer & Tools",
                            color = if (activeMode == "ENHANCE") Color.Black else Color(0xFF93C5FD),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(0.9f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (activeMode == "GENERATE") CyberCyan else Color.Transparent)
                        .clickable { activeMode = "GENERATE" }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Generate",
                            tint = if (activeMode == "GENERATE") Color.Black else CyberCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Text-to-Photo AI",
                            color = if (activeMode == "GENERATE") Color.Black else Color(0xFF93C5FD),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (activeMode == "ENHANCE") {
                // PHOTO ENHANCER & EDIT TOOLS SECTION

                // Input Source Action Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            pickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier.testTag("inline_pick_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = "Pick Normal Photo",
                            tint = Color.Black,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Choose Normal Photo", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }

                    // Sample Portrait
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(10.dp))
                            .background(Color(0xFF091A2C))
                            .clickable {
                                val bmp = PhotoEnhancerEngine.createPortraitSampleBitmap()
                                originalBitmap = bmp
                                applyAdjustments(adjustments)
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Sample: Portrait", color = Color(0xFF93C5FD), fontSize = 11.sp)
                    }

                    // Sample Sunset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(10.dp))
                            .background(Color(0xFF091A2C))
                            .clickable {
                                val bmp = PhotoEnhancerEngine.createSunsetSampleBitmap()
                                originalBitmap = bmp
                                applyAdjustments(adjustments)
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Sample: Sunset", color = Color(0xFF93C5FD), fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // One-Tap Quick AI Presets Row
                Text(
                    text = "ONE-TAP AI QUALITY ENHANCER:",
                    color = Color(0xFF38BDF8),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val presets = listOf(
                        AiPreset.SUPER_RES_4K to "4K Super-Res",
                        AiPreset.HDR_VIVID to "HDR Vivid",
                        AiPreset.PORTRAIT_PRO to "Portrait Glow",
                        AiPreset.CYBER_MATRIX to "Cyber Neon",
                        AiPreset.DENOISE_CLEAN to "Clean Denoise",
                        AiPreset.NONE to "Original"
                    )

                    presets.forEach { (preset, label) ->
                        val isSelected = adjustments.preset == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) CyberCyan else Color(0xFF152D47),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .background(if (isSelected) Color(0xFF0E3355) else Color(0xFF0A1828))
                                .clickable {
                                    applyAdjustments(adjustments.copy(preset = preset))
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) CyberCyan else CyberTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Photo Preview with Hold-to-Compare
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFF152E4A), RoundedCornerShape(14.dp))
                        .background(Color(0xFF040A14)),
                    contentAlignment = Alignment.Center
                ) {
                    val displayBmp = if (isHoldingOriginal) originalBitmap else enhancedBitmap
                    if (displayBmp != null) {
                        Image(
                            bitmap = displayBmp.asImageBitmap(),
                            contentDescription = "Photo Preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        CircularProgressIndicator(color = CyberCyan)
                    }

                    // Top Left Indicator Tag
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isHoldingOriginal) "NORMAL (ORIGINAL)" else "4K AI ENHANCED",
                            color = if (isHoldingOriginal) Color(0xFF94A3B8) else CyberCyan,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Bottom Row: Hold-To-Compare & Save
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isHoldingOriginal) CyberPink else Color(0xFF0E253A))
                                .clickable { isHoldingOriginal = !isHoldingOriginal }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = "Compare",
                                    tint = if (isHoldingOriginal) Color.Black else CyberCyan,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isHoldingOriginal) "Original" else "View Original",
                                    color = if (isHoldingOriginal) Color.Black else CyberCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Save 4K Button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberCyan)
                                .clickable {
                                    val bmp = enhancedBitmap ?: return@clickable
                                    isSaving = true
                                    scope.launch(Dispatchers.IO) {
                                        val uri = PhotoEnhancerEngine.saveBitmapToGallery(context, bmp, "03_ASI_Photo")
                                        withContext(Dispatchers.Main) {
                                            isSaving = false
                                            if (uri != null) {
                                                Toast.makeText(context, "Saved 4K Photo to Gallery!", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Save 4K",
                                    tint = Color.Black,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isSaving) "Saving..." else "Save 4K",
                                    color = Color.Black,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Fine-Tuning Sliders
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF060E18))
                        .border(1.dp, Color(0xFF132A42), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Clarity & Sharpness Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Clarity & AI Sharpness", color = CyberTextSecondary, fontSize = 11.sp)
                        Text(text = "+${(adjustments.sharpness * 100).toInt()}%", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = adjustments.sharpness,
                        onValueChange = { applyAdjustments(adjustments.copy(sharpness = it)) },
                        valueRange = 0f..2f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyberCyan,
                            activeTrackColor = CyberCyan,
                            inactiveTrackColor = Color(0xFF14273E)
                        )
                    )

                    // Dynamic Range & Contrast Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Contrast & HDR Dynamic Range", color = CyberTextSecondary, fontSize = 11.sp)
                        Text(text = "${(adjustments.contrast * 100).toInt()}%", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = adjustments.contrast.coerceIn(-1f, 1f),
                        onValueChange = { applyAdjustments(adjustments.copy(contrast = it)) },
                        valueRange = -1f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyberCyan,
                            activeTrackColor = CyberCyan,
                            inactiveTrackColor = Color(0xFF14273E)
                        )
                    )
                }
            } else {
                // AI TEXT-TO-PHOTO GENERATOR SECTION
                com.example.components.DailyQuotaCompactStrip(
                    status = dailyQuotaState.imageGen,
                    tier = dailyQuotaState.tier,
                    onUpgradeClick = { viewModel.toggleSubscriptionDialog(true) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    styles.forEach { style ->
                        val isSelected = photoStyle == style
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) CyberCyan else Color(0xFF142B44),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .background(if (isSelected) Color(0xFF0C3050) else Color(0xFF0A1828))
                                .clickable { viewModel.setPhotoStyle(style) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = style,
                                color = if (isSelected) CyberCyan else CyberTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = photoPrompt,
                    onValueChange = { viewModel.setPhotoPrompt(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("photo_prompt_input"),
                    placeholder = {
                        Text(
                            text = "Describe image to generate...",
                            color = Color(0xFF5A728D),
                            fontSize = 13.sp
                        )
                    },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = Color(0xFF142A42),
                        focusedContainerColor = Color(0xFF060F1A),
                        unfocusedContainerColor = Color(0xFF060F1A),
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { viewModel.generatePhoto() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("generate_photo_button"),
                    enabled = !isGenerating,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyan,
                        contentColor = Color.Black
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Generate",
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGenerating) "Generating 8K Render..." else "Generate 8K Photo",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isGenerating) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { photoProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = CyberPink,
                        trackColor = Color(0xFF0E253A)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 175.dp, max = 260.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFF142B44), RoundedCornerShape(14.dp))
                        .background(Color(0xFF050D18)),
                    contentAlignment = Alignment.Center
                ) {
                    val genBmp = generatedPhotoBitmap
                    if (genBmp != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        ) {
                            Image(
                                bitmap = genBmp.asImageBitmap(),
                                contentDescription = "Generated AI Photo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(175.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = photoStatusText,
                                color = CyberGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch(Dispatchers.IO) {
                                            val uri = PhotoEnhancerEngine.saveBitmapToGallery(context, genBmp, "03_ASI_AI_Photo")
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(context, if (uri != null) "✅ Saved to Gallery" else "Save failed", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Save PNG", fontSize = 11.sp)
                                }
                                Button(
                                    onClick = { viewModel.openPhotoEditorWithBitmap(genBmp) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
                                ) {
                                    Text("Edit in Studio", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.logo_03_global_asi),
                                contentDescription = "03 Global ASI Logo",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = photoStatusText,
                                color = Color(0xFF38BDF8),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Nano Banana 2.1 AI Synthesis • Real Cloud Render",
                                color = CyberTextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 03 Cinematic Video Studio & 4K Timeline Editor Component
 * Placed directly below 03 AI Voice Widget
 */
@Composable
fun VideoStudioSection(
    viewModel: AsiViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeVideoMode by remember { mutableStateOf("EDIT") } // "EDIT" or "GENERATE"

    // Video Editing local state backed by real VideoStudioEngine
    var selectedClipTitle by remember { mutableStateOf("WELCOME TO 03") }
    var activeSampleType by remember { mutableStateOf("Welcome3D") }
    var activeUriClip by remember { mutableStateOf<VideoClipItem?>(null) }
    var previewFrameBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var currentPlayheadSec by remember { mutableFloatStateOf(0f) }
    var totalDurationSec by remember { mutableFloatStateOf(15.0f) }
    var isPlaying by remember { mutableStateOf(true) }
    var trimStartSec by remember { mutableFloatStateOf(0f) }
    var trimEndSec by remember { mutableFloatStateOf(15.0f) }
    var selectedLut by remember { mutableStateOf("4K Neural HDR") }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var isSaving by remember { mutableStateOf(false) }
    var isLoadingVideo by remember { mutableStateOf(false) }

    val mappedFilterId = when (selectedLut) {
        "Cyber Neon" -> "style_01"
        "Sci-Fi Matrix" -> "style_03"
        "35mm Film" -> "film_01"
        "Director Noir" -> "dark"
        else -> "bright_02"
    }

    val inlineProject = remember(activeUriClip, activeSampleType, trimStartSec, trimEndSec, mappedFilterId, playbackSpeed) {
        val rawClipDur = activeUriClip?.rawDurationMs ?: (trimEndSec * 1000L).toLong().coerceAtLeast(3000L)
        val safeStart = (trimStartSec * 1000L).toLong().coerceIn(0L, (rawClipDur - 500L).coerceAtLeast(0L))
        val safeEnd = (trimEndSec * 1000L).toLong().coerceIn((safeStart + 500L).coerceAtMost(rawClipDur), rawClipDur)
        val clip = activeUriClip?.copy(
            trimStartMs = safeStart,
            trimEndMs = safeEnd,
            speed = playbackSpeed
        ) ?: VideoClipItem(
            id = "inline_clip",
            title = selectedClipTitle,
            sampleType = activeSampleType,
            rawDurationMs = rawClipDur,
            trimStartMs = safeStart,
            trimEndMs = safeEnd,
            speed = playbackSpeed
        )
        VideoProjectState(
            clips = listOf(clip),
            filterId = mappedFilterId,
            filterIntensity = 0.85f
        )
    }

    fun syncActiveClipToViewModel() {
        val current = activeUriClip
        if (current != null) {
            val safeStart = (trimStartSec * 1000L).toLong().coerceIn(0L, (current.rawDurationMs - 500L).coerceAtLeast(0L))
            val safeEnd = (trimEndSec * 1000L).toLong().coerceIn((safeStart + 500L).coerceAtMost(current.rawDurationMs), current.rawDurationMs)
            viewModel.setPendingVideoClip(
                current.copy(
                    trimStartMs = safeStart,
                    trimEndMs = safeEnd,
                    speed = playbackSpeed
                )
            )
        } else {
            viewModel.setPendingVideoClip(null)
        }
    }

    val latestInlineProject by rememberUpdatedState(inlineProject)
    val latestInlinePlayheadSec by rememberUpdatedState(currentPlayheadSec)

    // Wall-clock playback loop
    LaunchedEffect(isPlaying, playbackSpeed, trimStartSec, trimEndSec) {
        var lastRealtime = SystemClock.elapsedRealtime()
        while (isActive && isPlaying) {
            delay(45L)
            val now = SystemClock.elapsedRealtime()
            val dtSec = ((now - lastRealtime).coerceIn(16L, 250L) / 1000f) * playbackSpeed
            lastRealtime = now
            var nextSec = currentPlayheadSec + dtSec
            if (nextSec > trimEndSec) {
                nextSec = trimStartSec
            }
            currentPlayheadSec = nextSec
        }
    }

    // Non-cancelling real-time frame renderer while playing
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastBucketMs = -1L
        var lastProjRef: VideoProjectState? = null
        while (isActive && isPlaying) {
            val proj = latestInlineProject
            val bucketMs = (((latestInlinePlayheadSec * 1000L).toLong()) / 90L) * 90L
            if (bucketMs != lastBucketMs || proj !== lastProjRef) {
                previewFrameBitmap = withContext(Dispatchers.Default) {
                    VideoStudioEngine.renderFrameAtTimelineMs(
                        context = context,
                        project = proj,
                        timelineMs = bucketMs,
                        targetW = 480,
                        targetH = 270,
                        exactVideoFrames = false
                    )
                }
                lastBucketMs = bucketMs
                lastProjRef = proj
            }
            delay(25L)
        }
    }

    // Exact frame renderer when paused or scrubbing
    LaunchedEffect(currentPlayheadSec, inlineProject, isPlaying) {
        if (isPlaying) return@LaunchedEffect
        val bucketMs = ((currentPlayheadSec * 1000L).toLong() / 40L) * 40L
        previewFrameBitmap = withContext(Dispatchers.Default) {
            VideoStudioEngine.renderFrameAtTimelineMs(
                context = context,
                project = inlineProject,
                timelineMs = bucketMs,
                targetW = 480,
                targetH = 270,
                exactVideoFrames = true
            )
        }
    }

    // Video Picker launcher (zero-permission)
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isLoadingVideo = true
                try {
                    val loaded = VideoStudioEngine.loadClipFromVideoUri(context, uri)
                    if (loaded != null) {
                        activeUriClip = loaded
                        selectedClipTitle = loaded.title
                        totalDurationSec = (loaded.rawDurationMs / 1000f).coerceAtLeast(2f)
                        trimStartSec = 0f
                        trimEndSec = totalDurationSec
                        currentPlayheadSec = 0f
                        viewModel.setPendingVideoClip(loaded)
                        Toast.makeText(context, "Loaded real video: ${loaded.title}", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Could not decode this video. Try an MP4 video.", Toast.LENGTH_SHORT).show()
                    }
                } finally {
                    isLoadingVideo = false
                }
            }
        }
    }

    // AI Generation states from ViewModel
    val videoPrompt by viewModel.videoPrompt.collectAsState()
    val videoStyle by viewModel.videoStyle.collectAsState()
    val isGenerating by viewModel.isVideoGenerating.collectAsState()
    val videoProgress by viewModel.videoProgress.collectAsState()
    val videoStatusText by viewModel.videoStatusText.collectAsState()
    val videoScriptPreview by viewModel.videoScriptPreview.collectAsState()

    val styles = listOf(
        "Drone Flyover 4K",
        "Hypersonic Space Flight",
        "Cyber City Neon Walk",
        "Microscopic Quantum"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(Color(0xFFFBBF24), CyberCyan)),
                shape = RoundedCornerShape(18.dp)
            )
            .background(Color(0xFF091422))
            .padding(16.dp)
            .testTag("video_studio_section")
    ) {
        Column {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF2E240F)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Movie,
                            contentDescription = "Video Studio",
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "03 CINEMATIC VIDEO STUDIO",
                            color = CyberTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "4K 60FPS Timeline Editor • Color LUTs • Speed Ramp",
                            color = Color(0xFFFBBF24),
                            fontSize = 11.sp
                        )
                    }
                }

                // Fullscreen Video Studio Launcher Button
                Button(
                    onClick = {
                        syncActiveClipToViewModel()
                        viewModel.toggleVideoEditorDialog(true)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2E240F),
                        contentColor = Color(0xFFFBBF24)
                    ),
                    modifier = Modifier.testTag("open_fullscreen_video_editor_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = "Pro Studio",
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Pro Studio", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mode Selector Tabs (Edit vs Generate)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF081525))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (activeVideoMode == "EDIT") Color(0xFFFBBF24) else Color.Transparent)
                        .clickable { activeVideoMode = "EDIT" }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Movie,
                            contentDescription = "Editor",
                            tint = if (activeVideoMode == "EDIT") Color.Black else Color(0xFFFBBF24),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "4K Video Editor & Timeline",
                            color = if (activeVideoMode == "EDIT") Color.Black else Color(0xFFFCD34D),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(0.9f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (activeVideoMode == "GENERATE") Color(0xFFFBBF24) else Color.Transparent)
                        .clickable { activeVideoMode = "GENERATE" }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = "Generate",
                            tint = if (activeVideoMode == "GENERATE") Color.Black else Color(0xFFFBBF24),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Text-to-Video AI",
                            color = if (activeVideoMode == "GENERATE") Color.Black else Color(0xFFFCD34D),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (activeVideoMode == "EDIT") {
                // 4K VIDEO EDITING TOOLS

                // Source Input Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFBBF24),
                            contentColor = Color.Black
                        ),
                        modifier = Modifier.testTag("inline_pick_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = "Select Video from Gallery",
                            tint = Color.Black,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Select Video from Gallery", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }

                    if (activeUriClip != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFFDC2626), RoundedCornerShape(10.dp))
                                .background(Color(0xFF2B0F14))
                                .clickable {
                                    activeUriClip = null
                                    viewModel.setPendingVideoClip(null)
                                    activeSampleType = "Welcome3D"
                                    selectedClipTitle = "WELCOME TO 03"
                                    totalDurationSec = 15.0f
                                    trimStartSec = 0f
                                    trimEndSec = 15.0f
                                    currentPlayheadSec = 0f
                                    Toast.makeText(context, "Video deleted from timeline", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("inline_delete_video_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Video",
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Delete Video", color = Color(0xFFFCA5A5), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 19-Tool Pro Video Studio Quick Launcher Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VideoStudioTool.entries.forEach { vTool ->
                        val isDeleteTool = vTool == VideoStudioTool.DELETE
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDeleteTool) Color(0xFF240F14) else Color(0xFF16130B))
                                .border(1.dp, if (isDeleteTool) Color(0xFF7F1D1D) else Color(0xFF3A2D12), RoundedCornerShape(10.dp))
                                .clickable {
                                    syncActiveClipToViewModel()
                                    viewModel.openVideoEditorWithTool(vTool)
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = vTool.icon,
                                contentDescription = vTool.label,
                                tint = if (isDeleteTool) Color(0xFFF87171) else Color(0xFFFF7043),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = vTool.label,
                                color = if (isDeleteTool) Color(0xFFFCA5A5) else Color(0xFFFDE68A),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Real-time Mini Video Monitor
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFF33260A), RoundedCornerShape(14.dp))
                        .background(Color(0xFF040A12)),
                    contentAlignment = Alignment.Center
                ) {
                    previewFrameBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Live Video Preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    if (isLoadingVideo || isSaving) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = Color(0xFFFBBF24),
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isLoadingVideo) "Loading Gallery Video..." else "Encoding Real MP4...",
                                    color = Color(0xFFFBBF24),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Top Left Video Info HUD
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.8f))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "4K 60FPS • LUT: ${selectedLut.uppercase()}",
                            color = Color(0xFFFBBF24),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Top Right Timecode
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.8f))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = String.format("%02d:%05.2f / %02d:%05.2f",
                                (currentPlayheadSec / 60).toInt(),
                                currentPlayheadSec % 60,
                                (totalDurationSec / 60).toInt(),
                                totalDurationSec % 60
                            ),
                            color = CyberGreen,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Bottom Row: Play/Pause and Real MP4 Export
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Play/Pause button
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFBBF24))
                                .clickable { isPlaying = !isPlaying },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Real H.264 MP4 Export Button
                        Button(
                            onClick = {
                                isSaving = true
                                isPlaying = false
                                scope.launch {
                                    val saved = VideoStudioEngine.exportProjectToMp4(
                                        context = context,
                                        project = inlineProject,
                                        width = 720,
                                        height = 1280,
                                        fps = 24,
                                        onProgress = {}
                                    )
                                    isSaving = false
                                    if (saved != null) {
                                        Toast.makeText(context, "✅ Real MP4 Video Saved to Gallery!", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Could not encode MP4 on device codec", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF28200F),
                                contentColor = Color(0xFFFBBF24)
                            ),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = "Export", tint = Color(0xFFFBBF24), modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = if (isSaving) "Encoding MP4..." else "Export 4K MP4", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Timeline Scrubber Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF091422))
                        .border(1.dp, Color(0xFF1B314B), RoundedCornerShape(8.dp))
                        .pointerInput(totalDurationSec) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                                currentPlayheadSec = frac * totalDurationSec
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val playheadX = (currentPlayheadSec / totalDurationSec) * size.width
                        drawLine(
                            color = Color(0xFFFBBF24),
                            start = Offset(playheadX, 0f),
                            end = Offset(playheadX, size.height),
                            strokeWidth = 2.dp.toPx()
                        )
                        drawCircle(color = Color(0xFFFBBF24), radius = 4.dp.toPx(), center = Offset(playheadX, size.height / 2f))
                    }
                    Text(
                        text = "⟵ Drag to scrub timeline ⟶",
                        color = Color(0xFF5A728D),
                        fontSize = 9.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // One-Tap 4K Cinematic Color Grading Presets
                Text(
                    text = "CINEMATIC 4K COLOR GRADING (LUTS):",
                    color = Color(0xFFFBBF24),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val luts = listOf("4K Neural HDR", "Cyber Neon", "Sci-Fi Matrix", "35mm Film", "Director Noir")
                    luts.forEach { lut ->
                        val isSelected = selectedLut == lut
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) Color(0xFFFBBF24) else Color(0xFF1E3A5F),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .background(if (isSelected) Color(0xFF28200F) else Color(0xFF091626))
                                .clickable { selectedLut = lut }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = lut,
                                color = if (isSelected) Color(0xFFFBBF24) else CyberTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Speed Ramp & Duration Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF060E18))
                        .border(1.dp, Color(0xFF132A42), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Speed, contentDescription = "Speed", tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Speed Ramp:", color = CyberTextSecondary, fontSize = 11.sp)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.5f to "0.5x", 1.0f to "1.0x", 2.0f to "2.0x").forEach { (spd, label) ->
                            val isSelected = playbackSpeed == spd
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Color(0xFFFBBF24) else Color(0xFF122336))
                                    .clickable { playbackSpeed = spd }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) Color.Black else CyberCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                // AI TEXT-TO-VIDEO GENERATOR SECTION
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    styles.forEach { style ->
                        val isSelected = videoStyle == style
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) Color(0xFFFBBF24) else Color(0xFF142B44),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .background(if (isSelected) Color(0xFF2F240C) else Color(0xFF0A1828))
                                .clickable { viewModel.setVideoStyle(style) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = style,
                                color = if (isSelected) Color(0xFFFBBF24) else CyberTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = videoPrompt,
                    onValueChange = { viewModel.setVideoPrompt(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_prompt_input"),
                    placeholder = {
                        Text(
                            text = "Describe video scene to generate...",
                            color = Color(0xFF5A728D),
                            fontSize = 13.sp
                        )
                    },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFBBF24),
                        unfocusedBorderColor = Color(0xFF142A42),
                        focusedContainerColor = Color(0xFF060F1A),
                        unfocusedContainerColor = Color(0xFF060F1A),
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { viewModel.generateVideo() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("render_video_button"),
                    enabled = !isGenerating,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFBBF24),
                        contentColor = Color.Black
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Render",
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGenerating) "Rendering 4K 60FPS Video..." else "Render 4K Cinematic Video",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isGenerating) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { videoProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = Color(0xFFFBBF24),
                        trackColor = Color(0xFF28200F)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 150.dp, max = 260.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFF28200F), RoundedCornerShape(14.dp))
                        .background(Color(0xFF050D18))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val script = videoScriptPreview
                    if (!script.isNullOrBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(videoStatusText, color = CyberGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 140.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(script, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        cm.setPrimaryClip(android.content.ClipData.newPlainText("Video Script", script))
                                        Toast.makeText(context, "Storyboard copied!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Copy Script", fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        syncActiveClipToViewModel()
                                        viewModel.toggleVideoEditorDialog(true)
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color.Black)
                                ) {
                                    Text("Open Video Editor", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF241C0A))
                                    .border(1.5.dp, Color(0xFFFBBF24), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Movie,
                                    contentDescription = "Storyboard",
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = videoStatusText,
                                color = Color(0xFFFBBF24),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Gemini Film Director Storyboard & Shot Planner",
                                color = CyberTextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive 3D Sovereign Geospatial Globe Component
 */
@Composable
fun SovereignGlobeSection(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "globe_rotation")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.2.dp, CyberCyan, RoundedCornerShape(18.dp))
            .background(Color(0xFF071322))
            .padding(16.dp)
            .testTag("sovereign_globe_section")
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0D253D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = "Globe",
                            tint = CyberCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "3D SOVEREIGN GEOSPATIAL GLOBE",
                            color = CyberTextPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Real-Time Orbital Tracking • 18 ISRO Satellites",
                            color = Color(0xFF38BDF8),
                            fontSize = 11.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0F2C46))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "12ms PING",
                        color = CyberGreen,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Animated Rotating 3D Vector Cyber Globe Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF040A12)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(170.dp)) {
                    val radius = size.minDimension / 2.2f
                    val center = Offset(size.width / 2, size.height / 2)

                    // Outer halo ring
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(CyberCyan.copy(alpha = 0.25f), Color.Transparent),
                            center = center,
                            radius = radius * 1.4f
                        ),
                        radius = radius * 1.3f,
                        center = center
                    )

                    // Globe boundary
                    drawCircle(
                        color = CyberCyan.copy(alpha = 0.6f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // Latitude lines
                    for (i in -2..2) {
                        val latRadius = radius * cos(Math.toRadians(i * 28.0)).toFloat()
                        val yOffset = radius * sin(Math.toRadians(i * 28.0)).toFloat()
                        drawOval(
                            color = CyberCyan.copy(alpha = 0.3f),
                            topLeft = Offset(center.x - latRadius, center.y + yOffset - (latRadius * 0.25f)),
                            size = androidx.compose.ui.geometry.Size(latRadius * 2, latRadius * 0.5f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    // Rotating Longitude meridian ellipses
                    for (deg in 0 until 180 step 45) {
                        val rad = Math.toRadians((deg + rotationAngle).toDouble())
                        val widthFactor = absCos(rad)
                        drawOval(
                            color = Color(0xFF38BDF8).copy(alpha = 0.35f),
                            topLeft = Offset(center.x - (radius * widthFactor), center.y - radius),
                            size = androidx.compose.ui.geometry.Size(radius * 2 * widthFactor, radius * 2),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }

                    // Active Node Blinking Points (Mumbai, Delhi, Tokyo, London, New York)
                    val nodes = listOf(
                        Triple("Mumbai (03 Core)", 0.2f, -0.1f),
                        Triple("Delhi (ISRO)", 0.15f, -0.3f),
                        Triple("Tokyo (East)", 0.65f, -0.15f),
                        Triple("London (West)", -0.4f, -0.4f),
                        Triple("New York", -0.7f, -0.2f)
                    )

                    nodes.forEach { (name, xFactor, yFactor) ->
                        val nodeOffset = Offset(
                            center.x + (radius * xFactor),
                            center.y + (radius * yFactor)
                        )
                        drawCircle(
                            color = CyberGreen,
                            radius = 4.dp.toPx(),
                            center = nodeOffset
                        )
                        drawCircle(
                            color = CyberGreen.copy(alpha = 0.35f),
                            radius = 8.dp.toPx(),
                            center = nodeOffset
                        )
                    }
                }

                // Top Left Overlay: Nodes List
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(text = "● MUMBAI CORE: 0.4ms", color = CyberGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(text = "● DELHI SATELLITE: 0.8ms", color = CyberCyan, fontSize = 9.sp)
                    Text(text = "● TOKYO MATRIX: 18ms", color = CyberTextSecondary, fontSize = 9.sp)
                }

                // Bottom Right Overlay: Status
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF091F33))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "GLOBAL MATRIX: SYNCHRONIZED",
                        color = CyberCyan,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun absCos(angleRad: Double): Float {
    val c = cos(angleRad).toFloat()
    return kotlin.math.max(kotlin.math.abs(c), 0.08f)
}

/**
 * Live Python & Quantum Code Sandbox Terminal Component
 */
@Composable
fun CodeTerminalSection(
    viewModel: AsiViewModel,
    modifier: Modifier = Modifier
) {
    val terminalCode by viewModel.terminalCode.collectAsState()
    val terminalOutput by viewModel.terminalOutput.collectAsState()
    val isRunning by viewModel.isTerminalRunning.collectAsState()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.2.dp, Color(0xFF16324F), RoundedCornerShape(18.dp))
            .background(Color(0xFF050E1A))
            .padding(16.dp)
            .testTag("code_terminal_section")
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0E2742)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = "Code",
                            tint = CyberCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "LIVE QUANTUM / PYTHON TERMINAL",
                            color = CyberTextPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Silicon Sandboxing • 0.14ms Execution",
                            color = Color(0xFF38BDF8),
                            fontSize = 11.sp
                        )
                    }
                }

                Button(
                    onClick = { viewModel.runTerminalCode() },
                    modifier = Modifier.height(36.dp),
                    enabled = !isRunning,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberGreen,
                        contentColor = Color.Black
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Run",
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isRunning) "Running..." else "Run Code",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Code Editor Box
            OutlinedTextField(
                value = terminalCode,
                onValueChange = { viewModel.setTerminalCode(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("terminal_code_input"),
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    color = Color(0xFF7DD3FC)
                ),
                maxLines = 6,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = Color(0xFF142B44),
                    focusedContainerColor = Color(0xFF03070E),
                    unfocusedContainerColor = Color(0xFF03070E)
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Console Output Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF03070D))
                    .border(1.dp, Color(0xFF102338), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "CONSOLE TERMINAL OUTPUT",
                            color = CyberGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "QPU STATUS: ONLINE",
                            color = CyberCyan,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = terminalOutput,
                        color = Color(0xFFE2E8F0),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
