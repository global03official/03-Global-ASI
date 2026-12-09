package com.example.components.photostudio

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberPink
import com.example.util.CyberSoundEngine
import com.example.util.PhotoAdjustments
import com.example.util.PhotoEnhancerEngine
import com.example.viewmodel.AsiViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun ProPhotoStudioDialog(
    viewModel: AsiViewModel,
    initialTool: PhotoStudioTool? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Master source & processed bitmap
    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var processedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showOriginal by remember { mutableStateOf(false) }
    var sampleMode by remember { mutableStateOf("Sunset") }

    // Editor state
    var activeTool by remember { mutableStateOf<PhotoStudioTool?>(initialTool) }
    var filterAdjustSubTab by remember { mutableStateOf(if (initialTool == PhotoStudioTool.ADJUST) "Adjust" else "Filter") }
    var adjustments by remember { mutableStateOf(PhotoAdjustments()) }
    var proState by remember { mutableStateOf(ProEditorState()) }
    var likedFilterIds by remember { mutableStateOf(setOf("hdr_1", "warm", "lomo")) }

    // Backup snapshots when entering a tool (for 'X' Cancel vs '✓' Confirm)
    var snapshotAdjustments by remember { mutableStateOf<PhotoAdjustments?>(if (initialTool != null) PhotoAdjustments() else null) }
    var snapshotProState by remember { mutableStateOf<ProEditorState?>(if (initialTool != null) ProEditorState() else null) }

    // Draw & Remove live touch stroke state
    var drawColorArgb by remember { mutableStateOf(0xFF00E5FF.toInt()) }
    var drawSizeNorm by remember { mutableStateOf(0.015f) }
    var drawNeon by remember { mutableStateOf(false) }
    var liveStrokePoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    // Initialize custom generated bitmap or high-res sample photo
    LaunchedEffect(sampleMode) {
        val pendingCustom = viewModel.consumePendingCustomPhotoBitmap()
        if (pendingCustom != null) {
            sourceBitmap = pendingCustom
            proState = proState.copy(removeAppliedBmp = null, removeStrokes = emptyList())
        } else {
            withContext(Dispatchers.Default) {
                val bmp = if (sampleMode == "Sunset") {
                    PhotoEnhancerEngine.createSunsetSampleBitmap()
                } else {
                    PhotoEnhancerEngine.createPortraitSampleBitmap()
                }
                withContext(Dispatchers.Main) {
                    if (sourceBitmap == null || sampleMode.isNotEmpty()) {
                        sourceBitmap = bmp
                        proState = proState.copy(removeAppliedBmp = null, removeStrokes = emptyList())
                    }
                }
            }
        }
    }

    // Real-time pipeline processing
    LaunchedEffect(sourceBitmap, adjustments, proState) {
        val src = sourceBitmap ?: return@LaunchedEffect
        isProcessing = true
        val res = withContext(Dispatchers.Default) {
            PhotoEnhancerEngine.processFullPipeline(
                source = src,
                adjustments = adjustments,
                proState = proState,
                bakeOverlaysOnResult = false
            )
        }
        processedBitmap = res
        isProcessing = false
    }

    // Photo Picker (Main photo)
    val mainPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val decoded = decodeUriToScaledBitmap(context, uri, 1280)
                if (decoded != null) {
                    withContext(Dispatchers.Main) {
                        sourceBitmap = decoded
                        proState = ProEditorState()
                        adjustments = PhotoAdjustments()
                        Toast.makeText(context, "Photo loaded into 03 Pro Studio!", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // Photo Picker (Overlay Add tool)
    val overlayPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val decoded = decodeUriToScaledBitmap(context, uri, 800)
                if (decoded != null) {
                    withContext(Dispatchers.Main) {
                        proState = proState.copy(
                            overlay = proState.overlay.copy(bitmap = decoded)
                        )
                    }
                }
            }
        }
    }

    fun openTool(tool: PhotoStudioTool) {
        CyberSoundEngine.playTactileChime(context)
        snapshotAdjustments = adjustments
        snapshotProState = proState
        if (tool == PhotoStudioTool.FILTER) filterAdjustSubTab = "Filter"
        if (tool == PhotoStudioTool.ADJUST) filterAdjustSubTab = "Adjust"
        activeTool = tool
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050608))
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("pro_photo_studio_dialog")
        ) {
            BackHandler(enabled = activeTool != null) {
                snapshotAdjustments?.let { adjustments = it }
                snapshotProState?.let { proState = it }
                activeTool = null
            }
            // TOP BAR
            if (activeTool == null) {
                // Main Toolbar Top Bar: [<] [Gallery] [Sunset/Portrait]  ...  [👁] [Save]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1A1D24))
                                .clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Close", tint = Color.White, modifier = Modifier.size(20.dp))
                        }

                        // Pick from Gallery button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF152232))
                                .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .clickable {
                                    mainPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AddPhotoAlternate, "Pick Photo", tint = CyberCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Gallery", color = CyberCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Switch Sample Sunset/Portrait
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1A1D24))
                                .clickable {
                                    sampleMode = if (sampleMode == "Sunset") "Portrait" else "Sunset"
                                }
                                .padding(horizontal = 9.dp, vertical = 7.dp)
                        ) {
                            Text(sampleMode, color = Color(0xFFCBD5E1), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Compare Original Toggle
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (showOriginal) CyberPink else Color(0xFF1A1D24))
                                .clickable { showOriginal = !showOriginal },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Visibility,
                                "Compare Original",
                                tint = if (showOriginal) Color.Black else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // White Save Pill (matching screenshots 1-3)
                        Button(
                            onClick = {
                                val src = sourceBitmap ?: return@Button
                                isSaving = true
                                scope.launch(Dispatchers.Default) {
                                    val finalBmp = PhotoEnhancerEngine.processFullPipeline(
                                        source = src,
                                        adjustments = adjustments,
                                        proState = proState,
                                        bakeOverlaysOnResult = true
                                    )
                                    val savedPath = PhotoEnhancerEngine.saveBitmapToGallery(context, finalBmp, "03_ProStudio")
                                    withContext(Dispatchers.Main) {
                                        isSaving = false
                                        CyberSoundEngine.playQuantumPulse(context)
                                        Toast.makeText(
                                            context,
                                            if (savedPath != null) "✅ Saved HD Photo to Gallery!" else "Save failed",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            enabled = !isSaving,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp).testTag("pro_photo_save_button")
                        ) {
                            Text(
                                text = if (isSaving) "Saving..." else "Save",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.Black
                            )
                        }
                    }
                }
            } else {
                // Tool Sub-mode Top Bar: [X] (Cancel)  ...  Tool Label  ...  [✓] (Apply)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF2B2E36))
                            .clickable {
                                // Revert edits made during this tool session
                                snapshotAdjustments?.let { adjustments = it }
                                snapshotProState?.let { proState = it }
                                activeTool = null
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, "Cancel", tint = Color.White, modifier = Modifier.size(20.dp))
                    }

                    Text(
                        text = if (activeTool == PhotoStudioTool.FILTER || activeTool == PhotoStudioTool.ADJUST) {
                            filterAdjustSubTab
                        } else {
                            activeTool?.label ?: ""
                        },
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF3E434E))
                            .clickable {
                                CyberSoundEngine.playTactileChime(context)
                                activeTool = null
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Check, "Confirm", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // CENTER PHOTO CANVAS + INTERACTIVE OVERLAYS
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF050608)),
                contentAlignment = Alignment.Center
            ) {
                val displayBmp = if (showOriginal) sourceBitmap else (processedBitmap ?: sourceBitmap)
                if (displayBmp != null) {
                    val isDrawTool = activeTool == PhotoStudioTool.DRAW
                    val isRemoveTool = activeTool == PhotoStudioTool.REMOVE
                    val bw = displayBmp.width.coerceAtLeast(1).toFloat()
                    val bh = displayBmp.height.coerceAtLeast(1).toFloat()
                    val maxWPx = constraints.maxWidth.coerceAtLeast(1).toFloat()
                    val maxHPx = constraints.maxHeight.coerceAtLeast(1).toFloat()
                    val fitScale = minOf(maxWPx / bw, maxHPx / bh)
                    val fitW = with(density) { (bw * fitScale).toDp() }
                    val fitH = with(density) { (bh * fitScale).toDp() }

                    Box(
                        modifier = Modifier
                            .size(fitW, fitH)
                            .onSizeChanged { canvasSize = it }
                            .then(
                                if (isDrawTool || isRemoveTool) {
                                    Modifier.pointerInput(activeTool, drawColorArgb, drawSizeNorm, drawNeon, proState) {
                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                val nx = (offset.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                val ny = (offset.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                liveStrokePoints = listOf(nx to ny)
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val nx = (change.position.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                val ny = (change.position.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                liveStrokePoints = liveStrokePoints + (nx to ny)
                                            },
                                            onDragEnd = {
                                                if (liveStrokePoints.size >= 2) {
                                                    if (isDrawTool) {
                                                        val stroke = DrawStroke(
                                                            points = liveStrokePoints,
                                                            colorArgb = drawColorArgb,
                                                            strokeWidthNorm = drawSizeNorm,
                                                            isNeon = drawNeon
                                                        )
                                                        proState = proState.copy(drawStrokes = proState.drawStrokes + stroke)
                                                    } else if (isRemoveTool) {
                                                        proState = proState.copy(removeStrokes = proState.removeStrokes + listOf(liveStrokePoints))
                                                    }
                                                }
                                                liveStrokePoints = emptyList()
                                            }
                                        )
                                    }
                                } else Modifier
                            )
                    ) {
                        Image(
                            bitmap = displayBmp.asImageBitmap(),
                            contentDescription = "Photo Canvas",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds
                        )

                        // Live Freehand Draw Strokes + Magic Remove Mask Overlay
                        if (!showOriginal && (proState.drawStrokes.isNotEmpty() || proState.removeStrokes.isNotEmpty() || liveStrokePoints.isNotEmpty())) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val minDim = minOf(w, h)

                                // Existing Draw Strokes
                                proState.drawStrokes.forEach { st ->
                                    if (st.points.size >= 2) {
                                        val path = Path().apply {
                                            moveTo(st.points[0].first * w, st.points[0].second * h)
                                            for (i in 1 until st.points.size) {
                                                lineTo(st.points[i].first * w, st.points[i].second * h)
                                            }
                                        }
                                        drawPath(
                                            path = path,
                                            color = Color(st.colorArgb),
                                            style = Stroke(
                                                width = (minDim * st.strokeWidthNorm).coerceAtLeast(4f),
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                    }
                                }

                                // Existing Magic Remove Mask Strokes
                                if (activeTool == PhotoStudioTool.REMOVE) {
                                    proState.removeStrokes.forEach { pts ->
                                        if (pts.size >= 2) {
                                            val path = Path().apply {
                                                moveTo(pts[0].first * w, pts[0].second * h)
                                                for (i in 1 until pts.size) {
                                                    lineTo(pts[i].first * w, pts[i].second * h)
                                                }
                                            }
                                            drawPath(
                                                path = path,
                                                color = Color(0x88EF4444),
                                                style = Stroke(
                                                    width = (minDim * proState.removeBrushNorm * 2f).coerceAtLeast(14f),
                                                    cap = StrokeCap.Round,
                                                    join = StrokeJoin.Round
                                                )
                                            )
                                        }
                                    }
                                }

                                // Active in-progress finger stroke
                                if (liveStrokePoints.size >= 2) {
                                    val path = Path().apply {
                                        moveTo(liveStrokePoints[0].first * w, liveStrokePoints[0].second * h)
                                        for (i in 1 until liveStrokePoints.size) {
                                            lineTo(liveStrokePoints[i].first * w, liveStrokePoints[i].second * h)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = if (activeTool == PhotoStudioTool.REMOVE) Color(0x99EF4444) else Color(drawColorArgb),
                                        style = Stroke(
                                            width = if (activeTool == PhotoStudioTool.REMOVE) (minDim * proState.removeBrushNorm * 2f) else (minDim * drawSizeNorm),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }

                        // Draggable Stickers
                        if (!showOriginal) {
                            proState.stickerLayers.forEach { st ->
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (st.xNorm * canvasSize.width - 40).roundToInt(),
                                                (st.yNorm * canvasSize.height - 40).roundToInt()
                                            )
                                        }
                                        .pointerInput(st.id) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                val nx = (st.xNorm + dragAmount.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                                val ny = (st.yNorm + dragAmount.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                                proState = proState.copy(
                                                    stickerLayers = proState.stickerLayers.map {
                                                        if (it.id == st.id) it.copy(xNorm = nx, yNorm = ny) else it
                                                    }
                                                )
                                            }
                                        }
                                ) {
                                    Text(text = st.emoji, fontSize = (36f * st.scale).sp)
                                }
                            }

                            // Draggable Text Layers
                            proState.textLayers.forEach { txt ->
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (txt.xNorm * canvasSize.width - 100).roundToInt(),
                                                (txt.yNorm * canvasSize.height - 30).roundToInt()
                                            )
                                        }
                                        .then(
                                            if (txt.bgArgb != null) {
                                                Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(txt.bgArgb))
                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                            } else Modifier
                                        )
                                        .pointerInput(txt.id) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                val nx = (txt.xNorm + dragAmount.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                                val ny = (txt.yNorm + dragAmount.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                                proState = proState.copy(
                                                    textLayers = proState.textLayers.map {
                                                        if (it.id == txt.id) it.copy(xNorm = nx, yNorm = ny) else it
                                                    }
                                                )
                                            }
                                        }
                                ) {
                                    Text(
                                        text = txt.text,
                                        color = Color(txt.colorArgb),
                                        fontSize = txt.fontSizeSp.sp,
                                        fontWeight = if (txt.isBold) FontWeight.Bold else FontWeight.Normal,
                                        fontFamily = when (txt.styleType) {
                                            "Serif" -> FontFamily.Serif
                                            "Mono" -> FontFamily.Monospace
                                            else -> FontFamily.SansSerif
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    CircularProgressIndicator(color = CyberCyan)
                }

                // Original Comparison Pill Overlay
                if (showOriginal) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text("ORIGINAL PHOTO", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (isProcessing) {
                    CircularProgressIndicator(
                        color = CyberCyan,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(20.dp),
                        strokeWidth = 2.dp
                    )
                }
            }

            // BOTTOM TOOL SHEET / 18-TOOL BAR
            if (activeTool == null) {
                // Exact 18 Tools Horizontal Strip matching Screenshots 1, 2, 3
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A0C10))
                        .padding(vertical = 14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    items(PhotoStudioTool.entries) { tool ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { openTool(tool) }
                                .padding(horizontal = 4.dp)
                                .testTag("photo_tool_${tool.id}")
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = tool.label,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = tool.label,
                                color = Color(0xFFE5E7EB),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            } else if (activeTool == PhotoStudioTool.FILTER || activeTool == PhotoStudioTool.ADJUST) {
                PhotoStudioFilterAdjustSheet(
                    sourceBitmap = sourceBitmap,
                    adjustments = adjustments,
                    initialSubTab = filterAdjustSubTab,
                    likedFilterIds = likedFilterIds,
                    onToggleLikeFilter = { id ->
                        likedFilterIds = if (id in likedFilterIds) likedFilterIds - id else likedFilterIds + id
                    },
                    onUpdateAdjustments = { adjustments = it },
                    onSelectSubTab = { tab ->
                        filterAdjustSubTab = tab
                        activeTool = if (tab == "Filter") PhotoStudioTool.FILTER else PhotoStudioTool.ADJUST
                    }
                )
            } else {
                activeTool?.let { currentTool ->
                    PhotoStudioActiveToolPanel(
                        tool = currentTool,
                        proState = proState,
                        onUpdateState = { proState = it },
                        onPickOverlayPhoto = {
                            overlayPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onApplyMagicRemove = {
                            val base = proState.removeAppliedBmp ?: sourceBitmap ?: return@PhotoStudioActiveToolPanel
                            scope.launch(Dispatchers.Default) {
                                val inpainted = PhotoEnhancerEngine.applyInpaintRemove(
                                    base,
                                    proState.removeStrokes,
                                    proState.removeBrushNorm
                                )
                                withContext(Dispatchers.Main) {
                                    proState = proState.copy(removeAppliedBmp = inpainted, removeStrokes = emptyList())
                                    Toast.makeText(context, "Object removed cleanly!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        activeDrawColor = drawColorArgb,
                        activeDrawSize = drawSizeNorm,
                        activeDrawNeon = drawNeon,
                        onChangeDrawConfig = { c, s, n ->
                            drawColorArgb = c
                            drawSizeNorm = s
                            drawNeon = n
                        }
                    )
                }
            }
        }
    }
}

private fun decodeUriToScaledBitmap(context: android.content.Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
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
        val ratio = loaded.width.toFloat() / maxOf(1, loaded.height).toFloat()
        if (loaded.width <= maxDim && loaded.height <= maxDim) {
            loaded
        } else {
            val targetW = if (ratio >= 1f) maxDim else (maxDim * ratio).toInt()
            val targetH = if (ratio >= 1f) (maxDim / ratio).toInt() else maxDim
            Bitmap.createScaledBitmap(loaded, targetW.coerceAtLeast(1), targetH.coerceAtLeast(1), true)
        }
    } catch (e: Exception) {
        null
    }
}
