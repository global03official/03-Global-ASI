package com.example.components.videostudio

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.util.CyberSoundEngine
import com.example.util.VideoStudioEngine
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun VideoStudioActiveToolPanel(
    tool: VideoStudioTool,
    project: VideoProjectState,
    activeClipIndex: Int,
    currentPlayheadMs: Long,
    onUpdateProject: (VideoProjectState, Boolean) -> Unit, // second arg = push undo snapshot
    onUpdateClip: (Int, VideoClipItem, Boolean) -> Unit,
    onSplitClipAtPlayhead: () -> Unit,
    onDeleteActiveClip: () -> Unit,
    onDeleteAllClips: () -> Unit = {},
    onDuplicateActiveClip: () -> Unit,
    onMoveActiveClip: (Int) -> Unit = {},
    onSeekToMs: (Long) -> Unit = {},
    onPickPipImage: () -> Unit,
    onPickAudioFile: () -> Unit,
    onPickVideoFromGallery: () -> Unit = {},
    onLoadDemoClip: () -> Unit = {},
    onCloseTool: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clip = project.clips.getOrNull(activeClipIndex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sub-header with tool title + Close Checkmark
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = tool.label,
                    tint = if (tool == VideoStudioTool.DELETE) Color(0xFFDC2626) else VideoStudioAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(tool.label, color = Color(0xFF111827), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onCloseTool, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = VideoStudioAccent)
            }
        }

        when (tool) {
            VideoStudioTool.TRIM -> {
                if (clip == null) {
                    EmptyClipGalleryPrompt(
                        onPickVideoFromGallery = onPickVideoFromGallery,
                        onLoadDemoClip = onLoadDemoClip
                    )
                } else {
                    val dur = clip.rawDurationMs.coerceAtLeast(1000L).toFloat()
                    Text(
                        text = "Trim Clip: ${formatMs(clip.trimStartMs)} — ${formatMs(clip.trimEndMs)} (Out: ${formatMs(clip.effectiveDurationMs)})",
                        color = Color(0xFF4B5563),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    RangeSlider(
                        value = clip.trimStartMs.toFloat()..clip.trimEndMs.toFloat(),
                        onValueChange = { range ->
                            val s = range.start.toLong().coerceIn(0L, clip.rawDurationMs - 500L)
                            val e = range.endInclusive.toLong().coerceIn(s + 500L, clip.rawDurationMs)
                            onUpdateClip(activeClipIndex, clip.copy(trimStartMs = s, trimEndMs = e), false)
                        },
                        valueRange = 0f..dur,
                        colors = SliderDefaults.colors(
                            thumbColor = VideoStudioAccent,
                            activeTrackColor = VideoStudioAccent,
                            inactiveTrackColor = Color(0xFFE5E7EB)
                        )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LightActionPill("Split", Icons.Default.CallSplit) {
                            onSplitClipAtPlayhead()
                        }
                        LightActionPill("Set Start", Icons.Default.FirstPage) {
                            val clipStartOnTimeline = project.clips.take(activeClipIndex).sumOf { it.effectiveDurationMs }
                            val localOffset = (currentPlayheadMs - clipStartOnTimeline).coerceAtLeast(0L)
                            val newStart = (clip.trimStartMs + (localOffset * clip.speed).toLong()).coerceIn(0L, clip.trimEndMs - 500L)
                            onUpdateClip(activeClipIndex, clip.copy(trimStartMs = newStart), true)
                        }
                        LightActionPill("Set End", Icons.Default.LastPage) {
                            val clipStartOnTimeline = project.clips.take(activeClipIndex).sumOf { it.effectiveDurationMs }
                            val localOffset = (currentPlayheadMs - clipStartOnTimeline).coerceAtLeast(500L)
                            val newEnd = (clip.trimStartMs + (localOffset * clip.speed).toLong()).coerceIn(clip.trimStartMs + 500L, clip.rawDurationMs)
                            onUpdateClip(activeClipIndex, clip.copy(trimEndMs = newEnd), true)
                        }
                        LightActionPill("Duplicate", Icons.Default.ContentCopy) {
                            onDuplicateActiveClip()
                        }
                        LightActionPill(if (clip.isReversed) "Forward" else "Reverse", Icons.Default.FastRewind) {
                            onUpdateClip(activeClipIndex, clip.copy(isReversed = !clip.isReversed), true)
                        }
                        if (project.clips.size > 1) {
                            if (activeClipIndex > 0) {
                                LightActionPill("Move ◀", Icons.Default.ChevronLeft) {
                                    onMoveActiveClip(-1)
                                }
                            }
                            if (activeClipIndex < project.clips.lastIndex) {
                                LightActionPill("Move ▶", Icons.Default.ChevronRight) {
                                    onMoveActiveClip(1)
                                }
                            }
                        }
                        LightActionPill("Delete", Icons.Default.Delete, tint = Color(0xFFDC2626)) {
                            onDeleteActiveClip()
                        }
                    }
                }
            }

            VideoStudioTool.DELETE -> {
                val hasAnyEditableContent = project.clips.isNotEmpty() ||
                    project.textLayers.isNotEmpty() ||
                    project.stickerLayers.isNotEmpty() ||
                    project.captions.isNotEmpty() ||
                    project.pipLayer != null ||
                    project.musicTracks.isNotEmpty() ||
                    project.voiceovers.isNotEmpty()

                if (!hasAnyEditableContent) {
                    Text(
                        text = "Timeline is clean (WELCOME TO 03 stage active). Pick a video from Gallery to start editing.",
                        color = Color(0xFF4B5563),
                        fontSize = 11.5.sp
                    )
                    Button(
                        onClick = onPickVideoFromGallery,
                        colors = ButtonDefaults.buttonColors(containerColor = VideoStudioAccent, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Select Video from Gallery", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(
                        text = if (clip != null) {
                            "Selected Clip #${activeClipIndex + 1}: ${clip.title} • Tap below to delete clip, layers, or tracks (Undo supported)."
                        } else {
                            "Tap below to delete overlays, captions, or audio tracks (Undo supported)."
                        },
                        color = Color(0xFF4B5563),
                        fontSize = 11.sp
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (clip != null) {
                            Button(
                                onClick = {
                                    CyberSoundEngine.playTactileChime(context)
                                    onDeleteActiveClip()
                                    Toast.makeText(context, "Clip deleted", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Clip", modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete Selected Clip", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (project.clips.size > 1) {
                            LightActionPill("Delete All Clips (${project.clips.size})", Icons.Default.DeleteSweep, tint = Color(0xFFDC2626)) {
                                CyberSoundEngine.playTactileChime(context)
                                onDeleteAllClips()
                                Toast.makeText(context, "All clips removed", Toast.LENGTH_SHORT).show()
                            }
                        }
                        if (project.textLayers.isNotEmpty()) {
                            LightActionPill("Delete Text (${project.textLayers.size})", Icons.Default.Title, tint = Color(0xFFDC2626)) {
                                onUpdateProject(project.copy(textLayers = project.textLayers.dropLast(1)), true)
                            }
                        }
                        if (project.stickerLayers.isNotEmpty()) {
                            LightActionPill("Delete Sticker (${project.stickerLayers.size})", Icons.Default.SentimentSatisfiedAlt, tint = Color(0xFFDC2626)) {
                                onUpdateProject(project.copy(stickerLayers = project.stickerLayers.dropLast(1)), true)
                            }
                        }
                        if (project.pipLayer != null) {
                            LightActionPill("Remove PiP", Icons.Default.PictureInPictureAlt, tint = Color(0xFFDC2626)) {
                                onUpdateProject(project.copy(pipLayer = null), true)
                            }
                        }
                        if (project.captions.isNotEmpty()) {
                            LightActionPill("Clear Captions", Icons.Default.ClosedCaption, tint = Color(0xFFDC2626)) {
                                onUpdateProject(project.copy(captions = emptyList()), true)
                            }
                        }
                        if (project.musicTracks.isNotEmpty()) {
                            LightActionPill("Delete Music", Icons.Default.MusicOff, tint = Color(0xFFDC2626)) {
                                onUpdateProject(project.copy(musicTracks = emptyList()), true)
                            }
                        }
                        if (project.voiceovers.isNotEmpty()) {
                            LightActionPill("Delete Voiceover", Icons.Default.MicOff, tint = Color(0xFFDC2626)) {
                                onUpdateProject(project.copy(voiceovers = emptyList()), true)
                            }
                        }
                    }
                }
            }

            VideoStudioTool.MUSIC -> {
                val studioBeats = listOf("Cyber Synth", "Lo-Fi Chill", "Epic Cinema", "Trap Pulse")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPickAudioFile,
                        colors = ButtonDefaults.buttonColors(containerColor = VideoStudioAccent, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.AudioFile, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Phone Music", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    studioBeats.forEach { beatName ->
                        LightActionPill("+ $beatName", Icons.Default.MusicNote) {
                            scope.launch {
                                val path = VideoStudioEngine.generateStudioTrackWav(context, beatName)
                                val track = VideoAudioTrack(
                                    id = UUID.randomUUID().toString(),
                                    title = beatName,
                                    filePath = path,
                                    volume = 0.75f
                                )
                                onUpdateProject(project.copy(musicTracks = project.musicTracks + track), true)
                                Toast.makeText(context, "Added studio track: $beatName", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                if (project.musicTracks.isNotEmpty()) {
                    val activeTrack = project.musicTracks.last()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Track: ${activeTrack.title} (${project.musicTracks.size} active)",
                            color = Color(0xFF1F2937),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (activeTrack.fadeIn) VideoStudioAccent else Color(0xFFF3F4F6))
                                    .clickable {
                                        val updated = project.musicTracks.dropLast(1) + activeTrack.copy(fadeIn = !activeTrack.fadeIn)
                                        onUpdateProject(project.copy(musicTracks = updated), true)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("Fade In", color = if (activeTrack.fadeIn) Color.White else Color(0xFF374151), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (activeTrack.fadeOut) VideoStudioAccent else Color(0xFFF3F4F6))
                                    .clickable {
                                        val updated = project.musicTracks.dropLast(1) + activeTrack.copy(fadeOut = !activeTrack.fadeOut)
                                        onUpdateProject(project.copy(musicTracks = updated), true)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("Fade Out", color = if (activeTrack.fadeOut) Color.White else Color(0xFF374151), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "Remove",
                                color = Color(0xFFDC2626),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable {
                                    onUpdateProject(project.copy(musicTracks = project.musicTracks.dropLast(1)), true)
                                }
                            )
                        }
                    }
                    OrangeToolSlider("Music Vol", activeTrack.volume, 0f..1f, "${(activeTrack.volume * 100).toInt()}%") { v ->
                        val updated = project.musicTracks.dropLast(1) + activeTrack.copy(volume = v)
                        onUpdateProject(project.copy(musicTracks = updated), false)
                    }
                } else {
                    Text("Tap a studio beat or Phone Music to add soundtrack", color = Color(0xFF6B7280), fontSize = 11.sp)
                }
            }

            VideoStudioTool.EFFECT -> {
                val effects = listOf("None", "Glitch", "RGB Split", "VHS", "Zoom Pulse", "Shake", "Mirror", "Cinema Bars", "Sparkle", "Neon Edge")
                OrangeChipRow(effects, project.videoEffect) {
                    onUpdateProject(project.copy(videoEffect = it), true)
                }
                if (project.videoEffect != "None" && project.videoEffect != "Mirror") {
                    OrangeToolSlider("Intensity", project.videoEffectIntensity, 0.1f..1f, "${(project.videoEffectIntensity * 100).toInt()}%") {
                        onUpdateProject(project.copy(videoEffectIntensity = it), false)
                    }
                }
            }

            VideoStudioTool.TEXT -> {
                var draft by remember { mutableStateOf("") }
                var selectedColor by remember { mutableStateOf(AndroidColor.WHITE) }
                var selectedStyle by remember { mutableStateOf("Sans") }
                var usePill by remember { mutableStateOf(true) }
                var timedOnly by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Add title on video...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (draft.isNotBlank()) {
                                val start = if (timedOnly) currentPlayheadMs else 0L
                                val end = if (timedOnly) (currentPlayheadMs + 3000L) else (project.totalDurationMs + 60000L)
                                val item = VideoTextLayer(
                                    id = UUID.randomUUID().toString(),
                                    text = draft,
                                    colorArgb = selectedColor,
                                    bgArgb = if (usePill) 0xCC000000.toInt() else null,
                                    styleType = selectedStyle,
                                    startMs = start,
                                    endMs = end
                                )
                                onUpdateProject(project.copy(textLayers = project.textLayers + item), true)
                                draft = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VideoStudioAccent, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Add", fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        OrangeChipRow(listOf("Sans", "Serif", "Mono"), selectedStyle) { selectedStyle = it }
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (timedOnly) VideoStudioAccent else Color(0xFFF3F4F6))
                            .border(1.dp, if (timedOnly) VideoStudioAccent else Color(0xFFE5E7EB), RoundedCornerShape(14.dp))
                            .clickable { timedOnly = !timedOnly }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(if (timedOnly) "3s Clip" else "Full Vid", color = if (timedOnly) Color.White else Color(0xFF1F2937), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (usePill) VideoStudioAccent else Color(0xFFF3F4F6))
                            .border(1.dp, if (usePill) VideoStudioAccent else Color(0xFFE5E7EB), RoundedCornerShape(14.dp))
                            .clickable { usePill = !usePill }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text("BG Pill", color = if (usePill) Color.White else Color(0xFF1F2937), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        LightColorSwatches(selectedColor) { selectedColor = it }
                    }
                    if (project.textLayers.isNotEmpty()) {
                        LightActionPill("Undo Text", Icons.Default.Backspace) {
                            onUpdateProject(project.copy(textLayers = project.textLayers.dropLast(1)), true)
                        }
                        Spacer(Modifier.width(6.dp))
                        LightActionPill("Clear", Icons.Default.Delete, tint = Color(0xFFDC2626)) {
                            onUpdateProject(project.copy(textLayers = emptyList()), true)
                        }
                    }
                }
                if (project.textLayers.isNotEmpty()) {
                    val lastText = project.textLayers.last()
                    OrangeToolSlider("Text Size", lastText.fontSizeSp, 14f..48f, "${lastText.fontSizeSp.toInt()}sp") { sz ->
                        val updated = project.textLayers.dropLast(1) + lastText.copy(fontSizeSp = sz)
                        onUpdateProject(project.copy(textLayers = updated), false)
                    }
                }
            }

            VideoStudioTool.STICKER -> {
                val stickers = listOf("🔥", "⚡", "👑", "🇮🇳", "❤️", "😂", "🚀", "✨", "💎", "🎬", "👍", "🎯", "💥", "🔔")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    stickers.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFF3F4F6))
                                .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(10.dp))
                                .clickable {
                                    CyberSoundEngine.playTactileChime(context)
                                    val st = VideoStickerLayer(
                                        id = UUID.randomUUID().toString(),
                                        emoji = emoji,
                                        startMs = 0L,
                                        endMs = project.totalDurationMs + 60000L
                                    )
                                    onUpdateProject(project.copy(stickerLayers = project.stickerLayers + st), true)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 21.sp)
                        }
                    }
                }
                if (project.stickerLayers.isNotEmpty()) {
                    val last = project.stickerLayers.last()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            OrangeToolSlider("Size", last.scale, 0.5f..2.2f, "${(last.scale * 100).toInt()}%") { s ->
                                val updated = project.stickerLayers.dropLast(1) + last.copy(scale = s)
                                onUpdateProject(project.copy(stickerLayers = updated), false)
                            }
                        }
                        LightActionPill("Clear", Icons.Default.Delete, tint = Color(0xFFDC2626)) {
                            onUpdateProject(project.copy(stickerLayers = emptyList()), true)
                        }
                    }
                }
            }

            VideoStudioTool.PIP -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPickPipImage,
                        colors = ButtonDefaults.buttonColors(containerColor = VideoStudioAccent, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PictureInPictureAlt, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choose PiP Media", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    if (project.pipLayer != null) {
                        LightActionPill("Remove PiP", Icons.Default.Delete, tint = Color(0xFFDC2626)) {
                            onUpdateProject(project.copy(pipLayer = null), true)
                        }
                    }
                }
                project.pipLayer?.let { pip ->
                    OrangeChipRow(listOf("Rect", "Rounded", "Circle"), pip.shape) { shape ->
                        onUpdateProject(project.copy(pipLayer = pip.copy(shape = shape)), true)
                    }
                    OrangeToolSlider("PiP Size", pip.scale, 0.18f..0.75f, "${(pip.scale * 100).toInt()}%") { s ->
                        onUpdateProject(project.copy(pipLayer = pip.copy(scale = s)), false)
                    }
                    OrangeToolSlider("Opacity", pip.opacity, 0.2f..1f, "${(pip.opacity * 100).toInt()}%") { o ->
                        onUpdateProject(project.copy(pipLayer = pip.copy(opacity = o)), false)
                    }
                }
            }

            VideoStudioTool.TEMPLATE -> {
                val templates = listOf("None", "03 Reel Intro", "Tech Review", "Cyber Vlog", "Cinematic")
                OrangeChipRow(templates, project.templateId) {
                    onUpdateProject(project.copy(templateId = it), true)
                }
                if (project.templateId != "None") {
                    var caption by remember(project.templateCaption) { mutableStateOf(project.templateCaption) }
                    OutlinedTextField(
                        value = caption,
                        onValueChange = {
                            caption = it
                            onUpdateProject(project.copy(templateCaption = it), false)
                        },
                        label = { Text("Template Title", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            VideoStudioTool.SPEED -> {
                if (clip == null) {
                    EmptyClipGalleryPrompt(
                        onPickVideoFromGallery = onPickVideoFromGallery,
                        onLoadDemoClip = onLoadDemoClip
                    )
                } else {
                    val presets = listOf(0.25f to "0.25x", 0.5f to "0.5x", 1.0f to "1x", 1.5f to "1.5x", 2.0f to "2x", 4.0f to "4x")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (spd, lbl) ->
                            val isSel = kotlin.math.abs(clip.speed - spd) < 0.05f
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSel) VideoStudioAccent else Color(0xFFF3F4F6))
                                    .clickable { onUpdateClip(activeClipIndex, clip.copy(speed = spd), true) }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(lbl, color = if (isSel) Color.White else Color(0xFF1F2937), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    OrangeToolSlider("Speed", clip.speed, 0.25f..4f, String.format("%.2fx", clip.speed)) { spd ->
                        onUpdateClip(activeClipIndex, clip.copy(speed = spd), false)
                    }
                }
            }

            VideoStudioTool.ENHANCE -> {
                val presets = listOf("None", "4K Super-Res", "HDR Pro", "Denoise", "Stabilize")
                OrangeChipRow(presets, project.enhancePreset) {
                    onUpdateProject(project.copy(enhancePreset = it), true)
                }
                if (project.enhancePreset != "None") {
                    OrangeToolSlider("HD+ Power", project.enhanceStrength, 0.1f..1f, "${(project.enhanceStrength * 100).toInt()}%") {
                        onUpdateProject(project.copy(enhanceStrength = it), false)
                    }
                }
            }

            VideoStudioTool.CAPTIONS -> {
                var captionDraft by remember { mutableStateOf("") }
                var capColor by remember { mutableStateOf(AndroidColor.YELLOW) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            CyberSoundEngine.playQuantumPulse(context)
                            val dur = project.totalDurationMs.coerceAtLeast(3000L)
                            val autoCaps = listOf(
                                VideoCaptionItem(UUID.randomUUID().toString(), "03 Global ASI Engine", 0L, dur / 3, capColor),
                                VideoCaptionItem(UUID.randomUUID().toString(), "Ultra 4K Pro Video Studio", dur / 3, (dur * 2) / 3, capColor),
                                VideoCaptionItem(UUID.randomUUID().toString(), "Subscribe & Share Now ⚡", (dur * 2) / 3, dur, capColor)
                            )
                            onUpdateProject(project.copy(captions = autoCaps), true)
                            Toast.makeText(context, "Auto-synced captions generated!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VideoStudioAccent, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Auto Captions", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    if (project.captions.isNotEmpty()) {
                        LightActionPill("Clear", Icons.Default.Delete, tint = Color(0xFFDC2626)) {
                            onUpdateProject(project.copy(captions = emptyList()), true)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = captionDraft,
                        onValueChange = { captionDraft = it },
                        placeholder = { Text("Caption at ${formatMs(currentPlayheadMs)}...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (captionDraft.isNotBlank()) {
                                val item = VideoCaptionItem(
                                    id = UUID.randomUUID().toString(),
                                    text = captionDraft,
                                    startMs = currentPlayheadMs,
                                    endMs = currentPlayheadMs + 3000L,
                                    colorArgb = capColor
                                )
                                onUpdateProject(project.copy(captions = project.captions + item), true)
                                captionDraft = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111827), contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Add", fontWeight = FontWeight.Bold)
                    }
                }
                LightColorSwatches(capColor) { capColor = it }
                if (project.captions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        project.captions.forEach { cap ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF3F4F6))
                                    .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(10.dp))
                                    .clickable { onSeekToMs(cap.startMs) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${formatMs(cap.startMs)} ${cap.text.take(14)}",
                                    color = Color(0xFF1F2937),
                                    fontSize = 10.5.sp
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove caption",
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable {
                                            onUpdateProject(project.copy(captions = project.captions.filterNot { it.id == cap.id }), true)
                                        }
                                )
                            }
                        }
                    }
                }
            }

            VideoStudioTool.BG -> {
                OrangeChipRow(listOf("Original", "9:16", "1:1", "4:5", "16:9", "3:4"), project.bgRatio) {
                    onUpdateProject(project.copy(bgRatio = it), true)
                }
                if (project.bgRatio != "Original") {
                    OrangeChipRow(listOf("Blur", "Color", "Gradient"), project.bgMode) {
                        onUpdateProject(project.copy(bgMode = it), true)
                    }
                    if (project.bgMode == "Color") {
                        LightColorSwatches(project.bgColorArgb) {
                            onUpdateProject(project.copy(bgColorArgb = it), true)
                        }
                    }
                }
            }

            VideoStudioTool.AI_TRIM -> {
                if (clip == null) {
                    EmptyClipGalleryPrompt(
                        onPickVideoFromGallery = onPickVideoFromGallery,
                        onLoadDemoClip = onLoadDemoClip
                    )
                } else {
                    var isAnalyzing by remember { mutableStateOf(false) }
                    Text(
                        text = "AI Smart Trim scans motion deltas & static pauses across your clip and auto-cuts dead sections.",
                        color = Color(0xFF4B5563),
                        fontSize = 11.sp
                    )
                    Button(
                        onClick = {
                            isAnalyzing = true
                            scope.launch {
                                val (s, e) = VideoStudioEngine.runAiSmartTrim(context, clip)
                                isAnalyzing = false
                                onUpdateClip(activeClipIndex, clip.copy(trimStartMs = s, trimEndMs = e), true)
                                Toast.makeText(
                                    context,
                                    "AI Trim applied: ${formatMs(s)} -> ${formatMs(e)}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        enabled = !isAnalyzing,
                        colors = ButtonDefaults.buttonColors(containerColor = VideoStudioAccent, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isAnalyzing) "Analyzing Motion & Pauses..." else "Run AI Smart Trim Now",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            VideoStudioTool.RECORD -> {
                val recorder = remember { VideoStudioEngine.MicWavRecorder() }
                var isRecording by remember { mutableStateOf(false) }
                var micLevel by remember { mutableFloatStateOf(0f) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        isRecording = true
                        scope.launch {
                            val startAt = currentPlayheadMs
                            val path = recorder.recordToWav(context) { micLevel = it }
                            isRecording = false
                            if (path != null) {
                                val vo = VideoAudioTrack(
                                    id = UUID.randomUUID().toString(),
                                    title = "Voiceover @ ${formatMs(startAt)}",
                                    filePath = path,
                                    startMs = startAt
                                )
                                onUpdateProject(project.copy(voiceovers = project.voiceovers + vo), true)
                                Toast.makeText(context, "Voiceover saved to timeline!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        Toast.makeText(context, "Microphone permission required to record voiceover", Toast.LENGTH_SHORT).show()
                    }
                }

                // Live Audio Waveform Level Meter
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF3F4F6))
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (isRecording) micLevel.coerceIn(0.05f, 1f) else 0f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(VideoStudioAccent)
                    )
                    Text(
                        text = if (isRecording) "Recording Live Audio... Tap Stop" else "Mic Ready (${project.voiceovers.size} voiceovers recorded)",
                        color = Color(0xFF374151),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (isRecording) {
                                recorder.stop()
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    isRecording = true
                                    scope.launch {
                                        val startAt = currentPlayheadMs
                                        val path = recorder.recordToWav(context) { micLevel = it }
                                        isRecording = false
                                        if (path != null) {
                                            val vo = VideoAudioTrack(
                                                id = UUID.randomUUID().toString(),
                                                title = "Voiceover @ ${formatMs(startAt)}",
                                                filePath = path,
                                                startMs = startAt
                                            )
                                            onUpdateProject(project.copy(voiceovers = project.voiceovers + vo), true)
                                            Toast.makeText(context, "Voiceover added!", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } else {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) Color(0xFFDC2626) else VideoStudioAccent,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRecording) "Stop Recording" else "Start Mic Record", fontWeight = FontWeight.Bold)
                    }
                    if (project.voiceovers.isNotEmpty() && !isRecording) {
                        LightActionPill("Clear VOs", Icons.Default.Delete, tint = Color(0xFFDC2626)) {
                            onUpdateProject(project.copy(voiceovers = emptyList()), true)
                        }
                    }
                }
            }

            VideoStudioTool.VOLUME -> {
                if (clip != null) {
                    OrangeToolSlider("Clip Audio", if (clip.isMuted) 0f else clip.volume, 0f..2f, "${if (clip.isMuted) 0 else (clip.volume * 100).toInt()}%") { v ->
                        onUpdateClip(activeClipIndex, clip.copy(volume = v, isMuted = v < 0.01f), false)
                    }
                }
                OrangeToolSlider("Master Vol", project.masterVolume, 0f..2f, "${(project.masterVolume * 100).toInt()}%") { v ->
                    onUpdateProject(project.copy(masterVolume = v), false)
                }
            }

            VideoStudioTool.ROTATE -> {
                if (clip == null) {
                    EmptyClipGalleryPrompt(
                        onPickVideoFromGallery = onPickVideoFromGallery,
                        onLoadDemoClip = onLoadDemoClip
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        LightActionPill("Rotate -90°", Icons.AutoMirrored.Filled.RotateLeft) {
                            onUpdateClip(activeClipIndex, clip.copy(rotationDeg = (clip.rotationDeg + 270) % 360), true)
                        }
                        LightActionPill("Rotate +90°", Icons.AutoMirrored.Filled.RotateRight) {
                            onUpdateClip(activeClipIndex, clip.copy(rotationDeg = (clip.rotationDeg + 90) % 360), true)
                        }
                        LightActionPill("Reset 0°", Icons.Default.Refresh) {
                            onUpdateClip(activeClipIndex, clip.copy(rotationDeg = 0), true)
                        }
                    }
                }
            }

            VideoStudioTool.FLIP -> {
                if (clip == null) {
                    EmptyClipGalleryPrompt(
                        onPickVideoFromGallery = onPickVideoFromGallery,
                        onLoadDemoClip = onLoadDemoClip
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        LightActionPill(if (clip.flipH) "Flip H: ON" else "Flip Horizontal", Icons.Default.Flip) {
                            onUpdateClip(activeClipIndex, clip.copy(flipH = !clip.flipH), true)
                        }
                        LightActionPill(if (clip.flipV) "Flip V: ON" else "Flip Vertical", Icons.Default.SwapVert) {
                            onUpdateClip(activeClipIndex, clip.copy(flipV = !clip.flipV), true)
                        }
                    }
                }
            }

            VideoStudioTool.CROP -> {
                if (clip == null) {
                    EmptyClipGalleryPrompt(
                        onPickVideoFromGallery = onPickVideoFromGallery,
                        onLoadDemoClip = onLoadDemoClip
                    )
                } else {
                    OrangeChipRow(listOf("Original", "1:1", "4:5", "9:16", "16:9", "3:4"), clip.cropRatio) { ratio ->
                        onUpdateClip(activeClipIndex, clip.copy(cropRatio = ratio), true)
                    }
                }
            }

            VideoStudioTool.FILTER -> Unit
        }
    }
}

@Composable
private fun EmptyClipGalleryPrompt(
    onPickVideoFromGallery: () -> Unit,
    onLoadDemoClip: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Select a video from Gallery or load the 3D Demo Clip to edit right away.",
            color = Color(0xFF4B5563),
            fontSize = 11.5.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPickVideoFromGallery,
                colors = ButtonDefaults.buttonColors(containerColor = VideoStudioAccent, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Gallery Video", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onLoadDemoClip,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(0.95f)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = VideoStudioAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("3D Demo Clip", color = VideoStudioAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun OrangeChipRow(
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { label ->
            val isSel = label == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSel) VideoStudioAccent else Color(0xFFF3F4F6))
                    .border(1.dp, if (isSel) VideoStudioAccent else Color(0xFFE5E7EB), RoundedCornerShape(14.dp))
                    .clickable {
                        CyberSoundEngine.playTactileChime(context)
                        onSelect(label)
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = label,
                    color = if (isSel) Color.White else Color(0xFF1F2937),
                    fontSize = 11.5.sp,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun OrangeToolSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFF4B5563),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(74.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = VideoStudioAccent,
                activeTrackColor = VideoStudioAccent,
                inactiveTrackColor = Color(0xFFE5E7EB)
            )
        )
        Text(
            text = valueLabel,
            color = Color(0xFF111827),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(44.dp)
        )
    }
}

@Composable
private fun LightColorSwatches(
    selectedColorArgb: Int,
    onSelect: (Int) -> Unit
) {
    val swatches = listOf(
        AndroidColor.WHITE,
        AndroidColor.BLACK,
        0xFFFF5722.toInt(),
        0xFF00E5FF.toInt(),
        0xFFFBBF24.toInt(),
        0xFF22C55E.toInt(),
        0xFF8B5CF6.toInt(),
        0xFFEC4899.toInt()
    )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        swatches.forEach { argb ->
            val isSel = argb == selectedColorArgb
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(if (isSel) 2.5.dp else 1.dp, if (isSel) VideoStudioAccent else Color(0xFFD1D5DB), CircleShape)
                    .clickable { onSelect(argb) }
            )
        }
    }
}

@Composable
private fun LightActionPill(
    label: String,
    icon: ImageVector,
    tint: Color = Color(0xFF1F2937),
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF3F4F6))
            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text = label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

fun formatMs(ms: Long): String {
    val totalTenths = (ms.coerceAtLeast(0L) / 100L)
    val mins = (totalTenths / 600L)
    val secs = ((totalTenths % 600L) / 10L)
    val tenths = (totalTenths % 10L)
    return String.format("%d:%02d.%d", mins, secs, tenths)
}
