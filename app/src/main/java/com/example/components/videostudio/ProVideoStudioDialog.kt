package com.example.components.videostudio

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.os.SystemClock
import com.example.util.CyberSoundEngine
import com.example.util.VideoStudioEngine
import com.example.viewmodel.AsiViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ProVideoStudioDialog(
    viewModel: AsiViewModel,
    initialTool: VideoStudioTool? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initialPendingClip = remember { viewModel.consumePendingVideoClip() }
    var project by remember {
        mutableStateOf(
            VideoProjectState(clips = listOfNotNull(initialPendingClip))
        )
    }
    var undoStack by remember { mutableStateOf<List<VideoProjectState>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<VideoProjectState>>(emptyList()) }

    var activeTool by remember { mutableStateOf<VideoStudioTool?>(initialTool) }
    var filterAdjustSubTab by remember { mutableStateOf("FILTER") }
    var snapshotBeforeSheet by remember { mutableStateOf<VideoProjectState?>(if (initialTool != null) project else null) }

    var activeClipIndex by remember { mutableIntStateOf(0) }
    var currentPlayheadMs by remember { mutableLongStateOf(0L) }
    var seekRevision by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var isCompareOriginal by remember { mutableStateOf(false) }
    var isFullscreenPreview by remember { mutableStateOf(false) }

    BackHandler(enabled = isFullscreenPreview || activeTool != null) {
        if (isFullscreenPreview) {
            isFullscreenPreview = false
        } else if (activeTool == VideoStudioTool.FILTER) {
            snapshotBeforeSheet?.let { project = it }
            activeTool = null
            isCompareOriginal = false
        } else {
            activeTool = null
        }
    }

    var previewFrame by remember { mutableStateOf<Bitmap?>(null) }
    var previewCanvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    // Modals for Add Clip (+), Transition selector, Help (?), and Save Export
    var showAddClipSheet by remember { mutableStateOf(false) }
    var editingTransitionClipIdx by remember { mutableStateOf<Int?>(null) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showExportModal by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var isImportingMedia by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }

    fun commitProject(newState: VideoProjectState, recordUndo: Boolean = true) {
        if (recordUndo && newState != project) {
            undoStack = (undoStack + project).takeLast(20)
            redoStack = emptyList()
        }
        project = newState
        if (activeClipIndex >= newState.clips.size) {
            activeClipIndex = (newState.clips.size - 1).coerceAtLeast(0)
        }
        val maxDur = newState.totalDurationMs
        if (currentPlayheadMs > maxDur) currentPlayheadMs = maxDur
    }

    fun performUndo() {
        val prev = undoStack.lastOrNull() ?: return
        redoStack = (redoStack + project).takeLast(20)
        undoStack = undoStack.dropLast(1)
        project = prev
        CyberSoundEngine.playTactileChime(context)
    }

    fun performRedo() {
        val next = redoStack.lastOrNull() ?: return
        undoStack = (undoStack + project).takeLast(20)
        redoStack = redoStack.dropLast(1)
        project = next
        CyberSoundEngine.playTactileChime(context)
    }

    // Audio playback sync for Active Clip Video Audio + Music + Voiceovers during Play
    val audioPlayers = remember { mutableStateListOf<MediaPlayer>() }
    DisposableEffect(Unit) {
        onDispose {
            audioPlayers.forEach { runCatching { it.stop(); it.release() } }
            audioPlayers.clear()
        }
    }

    LaunchedEffect(
        isPlaying,
        activeClipIndex,
        seekRevision,
        project.clips,
        project.musicTracks,
        project.voiceovers,
        project.masterVolume
    ) {
        audioPlayers.forEach { runCatching { it.stop(); it.release() } }
        audioPlayers.clear()
        if (isPlaying) {
            val active = project.clips.getOrNull(activeClipIndex)
            val clipStartOnTimeline = project.clips.take(activeClipIndex).sumOf { it.effectiveDurationMs }
            val localOffset = (currentPlayheadMs - clipStartOnTimeline).coerceAtLeast(0L)
            if (active?.uri != null && !active.isMuted && active.volume > 0.01f) {
                runCatching {
                    val clipMp = MediaPlayer().apply {
                        setOnErrorListener { _, _, _ -> true }
                        if (active.uri.scheme == "file" && !active.uri.path.isNullOrBlank()) {
                            setDataSource(active.uri.path!!)
                        } else {
                            setDataSource(context, active.uri)
                        }
                        val v = (active.volume * project.masterVolume).coerceIn(0f, 1f)
                        setVolume(v, v)
                        isLooping = true
                        prepare()
                        val seekTarget = (active.trimStartMs + (localOffset * active.speed).toLong()).toInt().coerceAtLeast(0)
                        if (seekTarget > 0) seekTo(seekTarget)
                        start()
                    }
                    audioPlayers.add(clipMp)
                }
            }
            val allAudio = project.musicTracks + project.voiceovers
            allAudio.forEach { tr ->
                runCatching {
                    val mp = MediaPlayer().apply {
                        setOnErrorListener { _, _, _ -> true }
                        when {
                            tr.uri != null && tr.uri.scheme == "file" && !tr.uri.path.isNullOrBlank() -> setDataSource(tr.uri.path!!)
                            tr.uri != null -> setDataSource(context, tr.uri)
                            tr.filePath != null -> setDataSource(tr.filePath)
                            else -> return@apply
                        }
                        val vol = (tr.volume * project.masterVolume).coerceIn(0f, 1f)
                        setVolume(vol, vol)
                        isLooping = tr in project.musicTracks
                        prepare()
                        val audioOffset = (currentPlayheadMs - tr.startMs).coerceAtLeast(0L).toInt()
                        if (audioOffset > 0 && duration > 0) {
                            seekTo(audioOffset % duration)
                        }
                        start()
                    }
                    audioPlayers.add(mp)
                }
            }
        }
    }

    val latestProject by rememberUpdatedState(project)
    val latestPlayheadMs by rememberUpdatedState(currentPlayheadMs)
    val latestCompareOriginal by rememberUpdatedState(isCompareOriginal)

    // Smooth wall-clock playback loop
    LaunchedEffect(isPlaying, project.totalDurationMs, project.clips) {
        var lastTickRealtime = SystemClock.elapsedRealtime()
        while (isActive && isPlaying) {
            delay(45L)
            val now = SystemClock.elapsedRealtime()
            val deltaMs = (now - lastTickRealtime).coerceIn(16L, 250L)
            lastTickRealtime = now
            val next = currentPlayheadMs + deltaMs
            currentPlayheadMs = if (next >= project.totalDurationMs) 0L else next
            var acc = 0L
            for (i in project.clips.indices) {
                val d = project.clips[i].effectiveDurationMs
                if (currentPlayheadMs < acc + d || i == project.clips.lastIndex) {
                    if (activeClipIndex != i) activeClipIndex = i
                    break
                }
                acc += d
            }
        }
    }

    // Non-cancelling real-time frame renderer while playing (prevents 50ms tick cancellation)
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastBucketMs = -1L
        var lastProjRef: VideoProjectState? = null
        var lastCompare: Boolean? = null
        while (isActive && isPlaying) {
            val proj = latestProject
            val cmp = latestCompareOriginal
            val bucketMs = (latestPlayheadMs / 80L) * 80L
            if (bucketMs != lastBucketMs || proj !== lastProjRef || cmp != lastCompare) {
                val rendered = withContext(Dispatchers.Default) {
                    VideoStudioEngine.renderFrameAtTimelineMs(
                        context = context,
                        project = proj,
                        timelineMs = bucketMs,
                        targetW = 480,
                        targetH = 680,
                        bypassFiltersAndAdjust = cmp,
                        exactVideoFrames = false
                    )
                }
                previewFrame = rendered
                lastBucketMs = bucketMs
                lastProjRef = proj
                lastCompare = cmp
            }
            delay(25L)
        }
    }

    // Exact crisp frame renderer when paused, scrubbing, or editing tools
    LaunchedEffect(currentPlayheadMs, project, isCompareOriginal, isPlaying, seekRevision) {
        if (isPlaying) return@LaunchedEffect
        val bucketMs = (currentPlayheadMs / 20L) * 20L
        val rendered = withContext(Dispatchers.Default) {
            VideoStudioEngine.renderFrameAtTimelineMs(
                context = context,
                project = project,
                timelineMs = bucketMs,
                targetW = 540,
                targetH = 780,
                bypassFiltersAndAdjust = isCompareOriginal,
                exactVideoFrames = true
            )
        }
        previewFrame = rendered
    }

    fun loadDemoClipIntoTimeline() {
        val demo = VideoStudioEngine.buildDemoClip("Welcome3D", 10_000L)
        val updatedClips = project.clips + demo
        commitProject(project.copy(clips = updatedClips), true)
        activeClipIndex = updatedClips.lastIndex
        Toast.makeText(context, "Added 3D Demo Clip (10s) to timeline!", Toast.LENGTH_SHORT).show()
    }

    // Media Pickers (Zero-permission Photo Picker + OpenDocument for Audio)
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isImportingMedia = true
                try {
                    val clip = VideoStudioEngine.loadClipFromVideoUri(context, uri)
                    if (clip != null) {
                        val updatedClips = project.clips + clip
                        commitProject(project.copy(clips = updatedClips), true)
                        activeClipIndex = updatedClips.lastIndex
                        Toast.makeText(context, "Added video clip to timeline!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Could not decode this video format. Try MP4.", Toast.LENGTH_SHORT).show()
                    }
                } finally {
                    isImportingMedia = false
                }
            }
        }
    }

    val photoClipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isImportingMedia = true
                try {
                    val clip = VideoStudioEngine.loadClipFromPhotoUri(context, uri)
                    if (clip != null) {
                        val updatedClips = project.clips + clip
                        commitProject(project.copy(clips = updatedClips), true)
                        activeClipIndex = updatedClips.lastIndex
                        Toast.makeText(context, "Added 5s photo clip to timeline!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Could not load selected photo.", Toast.LENGTH_SHORT).show()
                    }
                } finally {
                    isImportingMedia = false
                }
            }
        }
    }

    val pipImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val bmp = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val src = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(src) { d, _, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE }
                    } else {
                        @Suppress("DEPRECATION")
                        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                    }
                }.getOrNull()
                if (bmp != null) {
                    val scale = minOf(480f / maxOf(bmp.width, 1), 480f / maxOf(bmp.height, 1), 1f)
                    val scaled = Bitmap.createScaledBitmap(bmp, maxOf(16, (bmp.width * scale).toInt()), maxOf(16, (bmp.height * scale).toInt()), true)
                    withContext(Dispatchers.Main) {
                        commitProject(
                            project.copy(pipLayer = VideoPipLayer(UUID.randomUUID().toString(), scaled)),
                            true
                        )
                    }
                }
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast('/')?.take(18) ?: "Audio Track"
            val track = VideoAudioTrack(id = UUID.randomUUID().toString(), title = name, uri = uri)
            commitProject(project.copy(musicTracks = project.musicTracks + track), true)
            Toast.makeText(context, "Audio added: $name", Toast.LENGTH_SHORT).show()
        }
    }

    fun openTool(tool: VideoStudioTool) {
        CyberSoundEngine.playTactileChime(context)
        if (tool == VideoStudioTool.FILTER) {
            snapshotBeforeSheet = project
            filterAdjustSubTab = "FILTER"
        }
        activeTool = tool
    }

    val activeClip = project.clips.getOrNull(activeClipIndex)

    Dialog(
        onDismissRequest = {
            isPlaying = false
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("pro_video_studio_dialog")
        ) {
            // TOP BAR (Matching Screenshots 1, 2, 4: Back arrow, ? Help, and bright Orange SAVE button)
            if (!isFullscreenPreview && activeTool != VideoStudioTool.FILTER) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF3F4F6))
                                .clickable {
                                    isPlaying = false
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color(0xFF4B5563), modifier = Modifier.size(20.dp))
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE5E7EB))
                                .clickable { showHelpDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.QuestionMark, "Guide", tint = Color(0xFF4B5563), modifier = Modifier.size(18.dp))
                        }
                    }

                    Button(
                        onClick = {
                            isPlaying = false
                            val hasEditsWithoutClip = project.filterId != "original" ||
                                project.videoEffect != "None" ||
                                project.templateId != "None" ||
                                project.textLayers.isNotEmpty() ||
                                project.stickerLayers.isNotEmpty() ||
                                project.captions.isNotEmpty() ||
                                project.pipLayer != null ||
                                project.enhancePreset != "None"
                            if (project.clips.isEmpty() && !hasEditsWithoutClip) {
                                Toast.makeText(context, "Select a video, photo, or 3D Demo Clip first", Toast.LENGTH_SHORT).show()
                                showAddClipSheet = true
                            } else {
                                showExportModal = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VideoStudioAccent, contentColor = Color.White),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp).testTag("video_save_button")
                    ) {
                        Text("SAVE", fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 0.5.sp)
                    }
                }
            }

            // CENTER VIDEO PREVIEW STAGE
            val hasVisualEditsOrTool = project.clips.isNotEmpty() ||
                activeTool != null ||
                project.filterId != "original" ||
                project.videoEffect != "None" ||
                project.templateId != "None" ||
                project.textLayers.isNotEmpty() ||
                project.stickerLayers.isNotEmpty() ||
                project.captions.isNotEmpty() ||
                project.pipLayer != null ||
                project.bgRatio != "Original" ||
                project.enhancePreset != "None"

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFFF9FAFB))
                    .onSizeChanged { previewCanvasSize = it },
                contentAlignment = Alignment.Center
            ) {
                if (!hasVisualEditsOrTool) {
                    Welcome03ThreeDStage(
                        onSelectVideo = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        onSelectPhoto = {
                            photoClipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onLoadDemoClip = { loadDemoClipIntoTimeline() }
                    )
                } else {
                    previewFrame?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Video Frame Preview",
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(project.textLayers.size, project.stickerLayers.size, project.pipLayer) {
                                    detectDragGestures { change, dragAmount ->
                                        val pip = project.pipLayer
                                        if (pip != null && activeTool == VideoStudioTool.PIP) {
                                            change.consume()
                                            val nx = (pip.xNorm + dragAmount.x / previewCanvasSize.width.coerceAtLeast(1)).coerceIn(0.1f, 0.9f)
                                            val ny = (pip.yNorm + dragAmount.y / previewCanvasSize.height.coerceAtLeast(1)).coerceIn(0.1f, 0.9f)
                                            project = project.copy(pipLayer = pip.copy(xNorm = nx, yNorm = ny))
                                        } else if (project.textLayers.isNotEmpty() && activeTool == VideoStudioTool.TEXT) {
                                            change.consume()
                                            val last = project.textLayers.last()
                                            val nx = (last.xNorm + dragAmount.x / previewCanvasSize.width.coerceAtLeast(1)).coerceIn(0.1f, 0.9f)
                                            val ny = (last.yNorm + dragAmount.y / previewCanvasSize.height.coerceAtLeast(1)).coerceIn(0.1f, 0.9f)
                                            project = project.copy(textLayers = project.textLayers.dropLast(1) + last.copy(xNorm = nx, yNorm = ny))
                                        } else if (project.stickerLayers.isNotEmpty() && activeTool == VideoStudioTool.STICKER) {
                                            change.consume()
                                            val last = project.stickerLayers.last()
                                            val nx = (last.xNorm + dragAmount.x / previewCanvasSize.width.coerceAtLeast(1)).coerceIn(0.1f, 0.9f)
                                            val ny = (last.yNorm + dragAmount.y / previewCanvasSize.height.coerceAtLeast(1)).coerceIn(0.1f, 0.9f)
                                            project = project.copy(stickerLayers = project.stickerLayers.dropLast(1) + last.copy(xNorm = nx, yNorm = ny))
                                        }
                                    }
                                },
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                if (isImportingMedia) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = VideoStudioAccent)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Decoding Media from Gallery...",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Fullscreen exit & playback controls
                if (isFullscreenPreview) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .clickable { isFullscreenPreview = false }
                            .padding(8.dp)
                    ) {
                        Icon(Icons.Default.FullscreenExit, "Exit Fullscreen", tint = Color.White)
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(14.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.Black.copy(alpha = 0.68f))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp).clickable { isPlaying = !isPlaying }
                        )
                        Text(
                            text = "${formatMs(currentPlayheadMs)} / ${formatMs(project.totalDurationMs)}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Split Compare Icon & Status Badge on preview when Filter/Adjust sheet is open (Screenshots 3, 5-15)
                if (activeTool == VideoStudioTool.FILTER) {
                    if (isCompareOriginal) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.72f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("ORIGINAL", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(38.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isCompareOriginal) VideoStudioAccent else Color(0x996B7280))
                            .clickable { isCompareOriginal = !isCompareOriginal },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Compare, "Compare Original", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (!isFullscreenPreview) {
                // TRANSPORT CONTROLS ROW: [Undo] [Redo]   [|<]  [>]   [Fullscreen] (Screenshots 1-4)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (undoStack.isNotEmpty()) Color(0xFF1F2937) else Color(0xFFD1D5DB),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(22.dp)
                                .clickable(enabled = undoStack.isNotEmpty()) { performUndo() }
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = if (redoStack.isNotEmpty()) Color(0xFF1F2937) else Color(0xFFD1D5DB),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(22.dp)
                                .clickable(enabled = redoStack.isNotEmpty()) { performRedo() }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Jump Start",
                            tint = Color(0xFF111827),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
                                .clickable {
                                    currentPlayheadMs = 0L
                                    activeClipIndex = 0
                                    seekRevision++
                                }
                        )
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color(0xFF111827),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clickable { isPlaying = !isPlaying }
                                .testTag("video_play_pause_button")
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = "Fullscreen Preview",
                        tint = Color(0xFF1F2937),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(22.dp)
                            .clickable { isFullscreenPreview = true }
                    )
                }

                HorizontalDivider(color = Color(0xFFF3F4F6))

                // BOTTOM PANEL AREA
                val currentTool = activeTool
                if (currentTool == VideoStudioTool.FILTER) {
                    VideoStudioFilterAdjustSheet(
                        sampleFrameBitmap = previewFrame,
                        project = project,
                        initialSubTab = filterAdjustSubTab,
                        onSelectSubTab = { filterAdjustSubTab = it },
                        onUpdateProject = { commitProject(it, false) },
                        onCancel = {
                            snapshotBeforeSheet?.let { project = it }
                            activeTool = null
                            isCompareOriginal = false
                        },
                        onConfirm = {
                            snapshotBeforeSheet?.let { prev ->
                                if (prev != project) undoStack = (undoStack + prev).takeLast(20)
                            }
                            activeTool = null
                            isCompareOriginal = false
                        }
                    )
                } else if (currentTool != null) {
                    VideoStudioActiveToolPanel(
                        tool = currentTool,
                        project = project,
                        activeClipIndex = activeClipIndex,
                        currentPlayheadMs = currentPlayheadMs,
                        onUpdateProject = { updated, record -> commitProject(updated, record) },
                        onUpdateClip = { idx, updatedClip, record ->
                            val newList = project.clips.toMutableList()
                            if (idx in newList.indices) newList[idx] = updatedClip
                            commitProject(project.copy(clips = newList), record)
                        },
                        onSplitClipAtPlayhead = {
                            val clip = activeClip ?: return@VideoStudioActiveToolPanel
                            if (clip.effectiveDurationMs < 1200L) {
                                Toast.makeText(context, "Clip too short to split", Toast.LENGTH_SHORT).show()
                            } else {
                                val clipStartOnTimeline = project.clips.take(activeClipIndex).sumOf { it.effectiveDurationMs }
                                val localTimelineOffset = currentPlayheadMs - clipStartOnTimeline
                                val rawSplit = if (localTimelineOffset in 500L..(clip.effectiveDurationMs - 500L)) {
                                    val frac = localTimelineOffset.toFloat() / clip.effectiveDurationMs.toFloat()
                                    clip.trimStartMs + ((clip.trimEndMs - clip.trimStartMs) * frac).toLong()
                                } else {
                                    (clip.trimStartMs + clip.trimEndMs) / 2L
                                }
                                val safeSplit = rawSplit.coerceIn(clip.trimStartMs + 500L, clip.trimEndMs - 500L)
                                val first = clip.copy(id = UUID.randomUUID().toString(), trimEndMs = safeSplit)
                                val second = clip.copy(id = UUID.randomUUID().toString(), trimStartMs = safeSplit)
                                val updated = project.clips.toMutableList()
                                updated.removeAt(activeClipIndex)
                                updated.add(activeClipIndex, first)
                                updated.add(activeClipIndex + 1, second)
                                commitProject(project.copy(clips = updated), true)
                                Toast.makeText(context, "Clip split into 2 segments!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onDeleteActiveClip = {
                            if (project.clips.isNotEmpty() && activeClipIndex in project.clips.indices) {
                                isPlaying = false
                                val updated = project.clips.toMutableList().apply { removeAt(activeClipIndex) }
                                activeClipIndex = if (updated.isEmpty()) 0 else activeClipIndex.coerceAtMost(updated.lastIndex)
                                commitProject(project.copy(clips = updated), true)
                            }
                        },
                        onDeleteAllClips = {
                            if (project.clips.isNotEmpty()) {
                                isPlaying = false
                                activeClipIndex = 0
                                currentPlayheadMs = 0L
                                commitProject(project.copy(clips = emptyList()), true)
                            }
                        },
                        onDuplicateActiveClip = {
                            val clip = activeClip ?: return@VideoStudioActiveToolPanel
                            val copy = clip.copy(id = UUID.randomUUID().toString())
                            val updated = project.clips.toMutableList().apply { add(activeClipIndex + 1, copy) }
                            commitProject(project.copy(clips = updated), true)
                        },
                        onMoveActiveClip = { delta ->
                            val target = activeClipIndex + delta
                            if (target in project.clips.indices) {
                                val updated = project.clips.toMutableList()
                                val item = updated.removeAt(activeClipIndex)
                                updated.add(target, item)
                                activeClipIndex = target
                                commitProject(project.copy(clips = updated), true)
                            }
                        },
                        onSeekToMs = { ms ->
                            isPlaying = false
                            currentPlayheadMs = ms.coerceIn(0L, project.totalDurationMs)
                            seekRevision++
                        },
                        onPickPipImage = {
                            pipImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickAudioFile = {
                            audioPicker.launch(arrayOf("audio/*"))
                        },
                        onPickVideoFromGallery = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        onLoadDemoClip = { loadDemoClipIntoTimeline() },
                        onCloseTool = { activeTool = null }
                    )
                } else {
                    // MAIN 19-TOOL STRIP (including DELETE tool)
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(vertical = 10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        items(VideoStudioTool.entries) { tool ->
                            val isDeleteTool = tool == VideoStudioTool.DELETE
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { openTool(tool) }
                                    .padding(horizontal = 2.dp)
                                    .testTag("video_tool_${tool.id}")
                            ) {
                                Box {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = tool.label,
                                        tint = if (isDeleteTool) Color(0xFFDC2626) else VideoStudioAccent,
                                        modifier = Modifier.size(25.dp)
                                    )
                                    if (tool == VideoStudioTool.MUSIC) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFBBF24))
                                                .align(Alignment.TopEnd)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = tool.label,
                                    color = if (isDeleteTool) Color(0xFFB91C1C) else Color(0xFF9A3412),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // BOTTOM MULTI-CLIP TIMELINE (Matching Screenshots 1, 2, 4)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                            // Timeline Scrub Slider synced to Playhead
                        Slider(
                            value = currentPlayheadMs.toFloat(),
                            onValueChange = {
                                isPlaying = false
                                currentPlayheadMs = it.toLong()
                                seekRevision++
                            },
                            valueRange = 0f..project.totalDurationMs.coerceAtLeast(1000L).toFloat(),
                            modifier = Modifier.fillMaxWidth().height(22.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = VideoStudioAccent,
                                activeTrackColor = VideoStudioAccent,
                                inactiveTrackColor = Color(0xFFE5E7EB)
                            )
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Orange '+' Add Clip Circle Button
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(VideoStudioAccent)
                                    .clickable { showAddClipSheet = true }
                                    .testTag("video_add_clip_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, "Add Clip", tint = Color.White, modifier = Modifier.size(26.dp))
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Unmute / Mute Clip Audio toggle matching Screenshot 1
                            val isMuted = activeClip?.isMuted ?: false
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(66.dp)
                                    .clickable {
                                        activeClip?.let { cl ->
                                            val updated = project.clips.toMutableList()
                                            updated[activeClipIndex] = cl.copy(isMuted = !cl.isMuted)
                                            commitProject(project.copy(clips = updated), true)
                                        }
                                    }
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Mute Clip Audio",
                                    tint = VideoStudioAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isMuted) "Unmute clip\naudio" else "Mute clip\naudio",
                                    color = Color(0xFFB45309),
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Vertical orange playhead indicator line (matching Screenshots 1, 2, 4)
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(58.dp)
                                    .background(VideoStudioAccent)
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            // Horizontal Filmstrip with Transition Buttons between clips
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                var runningStartMs = 0L
                                project.clips.forEachIndexed { idx, clip ->
                                    val clipStart = runningStartMs
                                    val clipDur = clip.effectiveDurationMs
                                    runningStartMs += clipDur
                                    val isSel = idx == activeClipIndex
                                    val playFrac = if (currentPlayheadMs in clipStart..(clipStart + clipDur)) {
                                        ((currentPlayheadMs - clipStart).toFloat() / clipDur.coerceAtLeast(1L)).coerceIn(0f, 1f)
                                    } else null
                                    val thumbsToShow = clip.thumbnails.take(4)
                                    val clipBoxWidthDp = (34 * thumbsToShow.size.coerceAtLeast(1)).dp

                                    Box(
                                        modifier = Modifier
                                            .width(clipBoxWidthDp)
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(
                                                width = if (isSel) 2.5.dp else 1.dp,
                                                color = if (isSel) VideoStudioAccent else Color(0xFFD1D5DB),
                                                shape = RoundedCornerShape(6.dp)
                                            )
                                            .clickable {
                                                activeClipIndex = idx
                                                isPlaying = false
                                                currentPlayheadMs = clipStart
                                                seekRevision++
                                            }
                                    ) {
                                        Row {
                                            thumbsToShow.forEach { tb ->
                                                Image(
                                                    bitmap = tb.asImageBitmap(),
                                                    contentDescription = clip.title,
                                                    modifier = Modifier
                                                        .width(34.dp)
                                                        .height(54.dp),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                        }
                                        if (playFrac != null) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(start = clipBoxWidthDp * playFrac)
                                                    .width(2.5.dp)
                                                    .fillMaxHeight()
                                                    .background(VideoStudioAccent)
                                            )
                                        }
                                        if (clip.isMuted) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                                                contentDescription = "Muted",
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(3.dp)
                                                    .size(14.dp)
                                            )
                                        }
                                    }

                                    // Transition node between clips
                                    if (idx < project.clips.lastIndex) {
                                        Box(
                                            modifier = Modifier
                                                .padding(horizontal = 4.dp)
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFFF3F4F6))
                                                .border(1.dp, Color(0xFFD1D5DB), RoundedCornerShape(6.dp))
                                                .clickable { editingTransitionClipIdx = idx },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SwapHoriz,
                                                contentDescription = "Transition",
                                                tint = Color(0xFF4B5563),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Timecode Footer (0:00.0 ... Total 0:15.0)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatMs(currentPlayheadMs),
                                color = Color(0xFF4B5563),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Total ${formatMs(project.totalDurationMs)}",
                                color = Color(0xFF4B5563),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }

    // Add Clip (+) Modal Dialog — Direct Gallery Selection
    if (showAddClipSheet) {
        AlertDialog(
            onDismissRequest = { showAddClipSheet = false },
            title = { Text("Select Media from Gallery", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a video or photo from your phone Gallery to edit on the timeline:",
                        fontSize = 12.sp,
                        color = Color(0xFF4B5563)
                    )
                    Button(
                        onClick = {
                            showAddClipSheet = false
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VideoStudioAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.VideoLibrary, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Select Video from Gallery")
                    }
                    OutlinedButton(
                        onClick = {
                            showAddClipSheet = false
                            photoClipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Image, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Select Photo as 5s Animated Clip")
                    }
                    OutlinedButton(
                        onClick = {
                            showAddClipSheet = false
                            loadDemoClipIntoTimeline()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AutoAwesome, null, tint = VideoStudioAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Load 3D Hologram Demo Clip (10s)", color = VideoStudioAccent, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddClipSheet = false }) { Text("Close") }
            }
        )
    }

    // Clip Transition Selector Dialog
    editingTransitionClipIdx?.let { clipIdx ->
        val clip = project.clips.getOrNull(clipIdx)
        if (clip != null) {
            AlertDialog(
                onDismissRequest = { editingTransitionClipIdx = null },
                title = { Text("Select Clip Transition", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("None", "Dissolve", "Slide", "Zoom", "Glitch", "Wipe").forEach { tr ->
                            val isSel = clip.transitionAfter == tr
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) VideoStudioAccent.copy(alpha = 0.12f) else Color.Transparent)
                                    .clickable {
                                        val updated = project.clips.toMutableList()
                                        updated[clipIdx] = clip.copy(transitionAfter = tr)
                                        commitProject(project.copy(clips = updated), true)
                                        editingTransitionClipIdx = null
                                    }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(tr, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
                                if (isSel) Icon(Icons.Default.Check, null, tint = VideoStudioAccent)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { editingTransitionClipIdx = null }) { Text("Done") }
                }
            )
        }
    }

    // Export MP4 Dialog
    if (showExportModal) {
        var exportRes by remember { mutableStateOf("720p HD") }
        AlertDialog(
            onDismissRequest = { if (!isExporting) showExportModal = false },
            title = { Text("Export 03 Studio Video", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Exports real H.264 MP4 video with all filters, adjustments, transitions, effects, text, stickers & captions to Movies/03GlobalASI.",
                        fontSize = 12.sp,
                        color = Color(0xFF4B5563)
                    )
                    if (!isExporting) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("720p HD", "1080p HD").forEach { resOpt ->
                                val sel = exportRes == resOpt
                                FilterChip(
                                    selected = sel,
                                    onClick = { exportRes = resOpt },
                                    label = { Text(resOpt) }
                                )
                            }
                        }
                    } else {
                        LinearProgressIndicator(
                            progress = { exportProgress },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = VideoStudioAccent
                        )
                        Text(
                            text = "Encoding MP4: ${(exportProgress * 100).toInt()}%",
                            fontWeight = FontWeight.Bold,
                            color = VideoStudioAccent,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isExporting = true
                        exportProgress = 0f
                        scope.launch {
                            val (w, h) = VideoStudioEngine.resolveExportDimensions(project.bgRatio, exportRes == "1080p HD")
                            val uriStr = VideoStudioEngine.exportProjectToMp4(
                                context = context,
                                project = project,
                                width = w,
                                height = h,
                                fps = 24,
                                onProgress = { exportProgress = it }
                            )
                            isExporting = false
                            showExportModal = false
                            if (uriStr != null) {
                                CyberSoundEngine.playQuantumPulse(context)
                                Toast.makeText(context, "✅ Real MP4 Video Saved to Gallery!", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, "Export failed on this codec", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = !isExporting,
                    colors = ButtonDefaults.buttonColors(containerColor = VideoStudioAccent)
                ) {
                    Text(if (isExporting) "Rendering..." else "Export MP4")
                }
            },
            dismissButton = {
                if (!isExporting) {
                    TextButton(onClick = { showExportModal = false }) { Text("Cancel") }
                }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("03 Pro Video Studio Guide", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "• Tap the 3D WELCOME TO 03 screen or (+) to select real videos or photos from Gallery.\n" +
                    "• Tap any of the 19 tools (TRIM, DELETE, MUSIC, FILTER, EFFECT, TEXT, STICKER, PIP, TEMPLATE, SPEED, ENHANCE, CAPTIONS, BG, AI TRIM, RECORD, VOLUME, ROTATE, FLIP, CROP).\n" +
                    "• Use DELETE to remove selected clips, layers, or tracks anytime (Undo supported).\n" +
                    "• Tap SAVE to encode a real H.264 MP4 directly to your Gallery.",
                    fontSize = 12.5.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("Got It") }
            }
        )
    }
}

@Composable
private fun Welcome03ThreeDStage(
    onSelectVideo: () -> Unit,
    onSelectPhoto: () -> Unit,
    onLoadDemoClip: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "welcome_3d_stage")
    val tiltY by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt_y"
    )
    val tiltX by infiniteTransition.animateFloat(
        initialValue = 4f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt_x"
    )
    val gridPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grid_phase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF030712), Color(0xFF0A1628), Color(0xFF130B24))
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(Color(0xFF00E5FF), VideoStudioAccent, Color(0xFFA855F7))),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { onSelectVideo() }
            .testTag("video_welcome_3d_stage"),
        contentAlignment = Alignment.Center
    ) {
        // 3D Vanishing-point floor grid + orbiting holographic rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val hy = size.height * 0.58f
            val gridColor = Color(0xFF00E5FF).copy(alpha = 0.22f)
            for (i in -6..6) {
                drawLine(
                    color = gridColor,
                    start = Offset(cx + i * size.width * 0.05f, hy),
                    end = Offset(cx + i * size.width * 0.36f, size.height),
                    strokeWidth = 1.5f
                )
            }
            for (r in 1..7) {
                val f = ((r / 7f + gridPhase) % 1f)
                val y = hy + (size.height - hy) * (f * f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f
                )
            }

            // Ambient 3D halo
            val centerY = size.height * 0.40f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x5500E5FF),
                        Color(0x28FF5722),
                        Color.Transparent
                    ),
                    center = Offset(cx, centerY),
                    radius = size.minDimension * 0.48f
                ),
                center = Offset(cx, centerY),
                radius = size.minDimension * 0.48f
            )

            // Orbiting 3D rings
            val rx = size.minDimension * 0.36f
            val ry = rx * 0.34f
            val angleRad = gridPhase * Math.PI * 2.0
            val dotX = cx + (rx * cos(angleRad)).toFloat()
            val dotY = centerY + (ry * sin(angleRad)).toFloat()
            drawOval(
                color = Color(0x8800E5FF),
                topLeft = Offset(cx - rx, centerY - ry),
                size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                style = Stroke(width = 2.5f)
            )
            drawCircle(
                color = Color(0xFFFF5722),
                radius = 5.dp.toPx(),
                center = Offset(dotX, dotY)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            // 3D Perspective Extruded "WELCOME TO 03" Block
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    rotationY = tiltY
                    rotationX = tiltX
                    cameraDistance = 12f * density
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    // 3D depth back layers
                    Text(
                        text = "WELCOME TO",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 4.sp,
                        color = Color(0xFF0C4A6E),
                        modifier = Modifier.offset(x = 3.dp, y = 3.dp)
                    )
                    Text(
                        text = "WELCOME TO",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 4.sp,
                        style = TextStyle(
                            brush = Brush.linearGradient(listOf(Color(0xFF67E8F9), Color.White, Color(0xFFFDBA74))),
                            shadow = Shadow(color = Color(0xAA00E5FF), offset = Offset(0f, 3f), blurRadius = 12f)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Box(contentAlignment = Alignment.Center) {
                    // Multi-step 3D extrusion depth for "03"
                    Text(
                        text = "03",
                        fontSize = 74.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF082F49),
                        modifier = Modifier.offset(x = 6.dp, y = 6.dp)
                    )
                    Text(
                        text = "03",
                        fontSize = 74.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF9A3412),
                        modifier = Modifier.offset(x = 3.dp, y = 3.dp)
                    )
                    Text(
                        text = "03",
                        fontSize = 74.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF00E5FF), Color.White, VideoStudioAccent)
                            ),
                            shadow = Shadow(color = Color(0xCC00E5FF), offset = Offset(0f, 4f), blurRadius = 20f)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onSelectVideo,
                colors = ButtonDefaults.buttonColors(containerColor = VideoStudioAccent, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier.testTag("welcome_select_video_button")
            ) {
                Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Select Video from Gallery",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0F172A).copy(alpha = 0.88f))
                        .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(10.dp))
                        .clickable { onSelectPhoto() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "+ Photo Clip (5s)",
                        color = Color(0xFFBAE6FD),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1A120B).copy(alpha = 0.92f))
                        .border(1.dp, VideoStudioAccent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .clickable { onLoadDemoClip() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("welcome_demo_clip_button")
                ) {
                    Text(
                        text = "✨ 3D Demo Clip",
                        color = Color(0xFFFED7AA),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
