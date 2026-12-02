package com.example.components.videostudio

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.CyberSoundEngine
import com.example.util.PhotoAdjustments
import com.example.util.VideoStudioEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun VideoStudioFilterAdjustSheet(
    sampleFrameBitmap: Bitmap?,
    project: VideoProjectState,
    initialSubTab: String, // "FILTER" or "ADJUST"
    onSelectSubTab: (String) -> Unit,
    onUpdateProject: (VideoProjectState) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val context = LocalContext.current
    var selectedAdjustTool by remember { mutableStateOf(VideoAdjustSubTool.LIGHTNESS) }

    val thumbBase = remember(sampleFrameBitmap) {
        sampleFrameBitmap?.let { Bitmap.createScaledBitmap(it, 96, 120, true) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(top = 6.dp, bottom = 10.dp)
    ) {
        // Header Row: [X]    FILTER  |  ADJUST    [✓] (matches Screenshots 3, 5-15)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color(0xFF52525B))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("FILTER", "ADJUST").forEach { tab ->
                    val isSel = initialSubTab == tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable {
                                CyberSoundEngine.playTactileChime(context)
                                onSelectSubTab(tab)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = tab,
                            color = if (isSel) Color(0xFFE65100) else Color(0xFF9E9E9E),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (isSel) VideoStudioAccent else Color.Transparent)
                        )
                    }
                }
            }

            IconButton(onClick = onConfirm, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Check, contentDescription = "Apply", tint = VideoStudioAccent)
            }
        }

        if (initialSubTab == "FILTER") {
            // Filter Intensity Slider when a filter is active
            if (project.filterId != "original") {
                OrangeAdjustSlider(
                    label = "Filter",
                    value = project.filterIntensity,
                    range = 0f..1f
                ) {
                    onUpdateProject(project.copy(filterIntensity = it))
                }
            }

            // All 50+ Video Filters with colored bottom tag bars matching Screenshots 5-12 & 15
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(VideoFilterCatalog.allFilters, key = { it.spec.id }) { entry ->
                    val isSel = project.filterId == entry.spec.id
                    val previewBmp by produceState<Bitmap?>(initialValue = thumbBase, entry.spec.id, thumbBase) {
                        value = withContext(Dispatchers.Default) {
                            thumbBase?.let {
                                VideoStudioEngine.applyVideoFilterAndAdjust(
                                    source = it,
                                    filterSpec = entry.spec,
                                    filterIntensity = 1f,
                                    adj = PhotoAdjustments()
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(
                                width = if (isSel) 2.5.dp else 1.dp,
                                color = if (isSel) VideoStudioAccent else Color(0xFFE5E7EB),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable {
                                CyberSoundEngine.playTactileChime(context)
                                onUpdateProject(project.copy(filterId = entry.spec.id))
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .background(Color(0xFF111827))
                        ) {
                            previewBmp?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = entry.spec.name,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSel) VideoStudioAccent else Color(entry.tagColor))
                                .padding(vertical = 3.dp, horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = entry.spec.name,
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            // ADJUST TAB (Screenshots 3, 13, 14)
            when (selectedAdjustTool) {
                VideoAdjustSubTool.HSL -> {
                    val channelColors = listOf(
                        Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFEAB308), Color(0xFF22C55E),
                        Color(0xFF06B6D4), Color(0xFF3B82F6), Color(0xFF8B5CF6), Color(0xFFEC4899)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        channelColors.forEachIndexed { idx, col ->
                            val isCh = project.adjustments.hslChannel == idx
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(if (isCh) 2.5.dp else 0.dp, Color.Black, CircleShape)
                                    .clickable {
                                        onUpdateProject(
                                            project.copy(adjustments = project.adjustments.copy(hslChannel = idx))
                                        )
                                    }
                            )
                        }
                    }
                    OrangeAdjustSlider("Hue", project.adjustments.hslHue, -1f..1f) {
                        onUpdateProject(project.copy(adjustments = project.adjustments.copy(hslHue = it)))
                    }
                    OrangeAdjustSlider("Sat", project.adjustments.hslSat, -1f..1f) {
                        onUpdateProject(project.copy(adjustments = project.adjustments.copy(hslSat = it)))
                    }
                    OrangeAdjustSlider("Light", project.adjustments.hslLight, -1f..1f) {
                        onUpdateProject(project.copy(adjustments = project.adjustments.copy(hslLight = it)))
                    }
                }

                VideoAdjustSubTool.CURVE -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val chs = listOf("RGB" to Color.Black, "R" to Color.Red, "G" to Color(0xFF16A34A), "B" to Color(0xFF2563EB))
                            chs.forEachIndexed { idx, (lbl, col) ->
                                val isSel = project.adjustments.curveChannel == idx
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) col.copy(alpha = 0.14f) else Color(0xFFF3F4F6))
                                        .border(1.dp, if (isSel) col else Color(0xFFD1D5DB), RoundedCornerShape(8.dp))
                                        .clickable {
                                            onUpdateProject(project.copy(adjustments = project.adjustments.copy(curveChannel = idx)))
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(lbl, color = col, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Canvas(
                            modifier = Modifier
                                .width(115.dp)
                                .height(42.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFF3F4F6))
                        ) {
                            drawLine(Color(0xFFD1D5DB), Offset(0f, size.height), Offset(size.width, 0f), strokeWidth = 1.5f)
                            val p0 = Offset(0f, size.height * (1f - (0f + project.adjustments.curveShadow * 0.35f).coerceIn(0f, 1f)))
                            val p1 = Offset(size.width * 0.5f, size.height * (1f - (0.5f + project.adjustments.curveMid * 0.35f).coerceIn(0f, 1f)))
                            val p2 = Offset(size.width, size.height * (1f - (1f + project.adjustments.curveHighlight * 0.35f).coerceIn(0f, 1f)))
                            val path = Path().apply {
                                moveTo(p0.x, p0.y)
                                quadraticTo(p1.x, p1.y, p2.x, p2.y)
                            }
                            val lineCol = when (project.adjustments.curveChannel) {
                                1 -> Color.Red
                                2 -> Color(0xFF16A34A)
                                3 -> Color(0xFF2563EB)
                                else -> VideoStudioAccent
                            }
                            drawPath(path, lineCol, style = Stroke(width = 3f))
                        }
                    }
                    OrangeAdjustSlider("Shadows", project.adjustments.curveShadow, -1f..1f) {
                        onUpdateProject(project.copy(adjustments = project.adjustments.copy(curveShadow = it)))
                    }
                    OrangeAdjustSlider("Midtones", project.adjustments.curveMid, -1f..1f) {
                        onUpdateProject(project.copy(adjustments = project.adjustments.copy(curveMid = it)))
                    }
                    OrangeAdjustSlider("Highs", project.adjustments.curveHighlight, -1f..1f) {
                        onUpdateProject(project.copy(adjustments = project.adjustments.copy(curveHighlight = it)))
                    }
                }

                VideoAdjustSubTool.COLOR -> {
                    OrangeAdjustSlider("Color Hue", project.colorOverlayHue, 0f..1f) {
                        onUpdateProject(project.copy(colorOverlayHue = it))
                    }
                    OrangeAdjustSlider("Strength", project.colorOverlayAmount, 0f..1f) {
                        onUpdateProject(project.copy(colorOverlayAmount = it))
                    }
                }

                else -> {
                    val currentVal = getVideoAdjustValue(project, selectedAdjustTool)
                    OrangeAdjustSlider(
                        label = selectedAdjustTool.label.lowercase().replaceFirstChar { it.uppercase() },
                        value = currentVal,
                        range = selectedAdjustTool.min..selectedAdjustTool.max
                    ) { v ->
                        onUpdateProject(setVideoAdjustValue(project, selectedAdjustTool, v))
                    }
                }
            }

            // All 16 Adjust Tools Horizontal Strip matching Screenshots 3, 13, 14
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(VideoAdjustSubTool.entries) { tool ->
                    val isSel = selectedAdjustTool == tool
                    val isEdited = kotlin.math.abs(getVideoAdjustValue(project, tool)) > 0.01f
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable {
                                CyberSoundEngine.playTactileChime(context)
                                selectedAdjustTool = tool
                                if (tool == VideoAdjustSubTool.AUTO && project.adjustments.autoAdjust < 0.1f) {
                                    onUpdateProject(project.copy(adjustments = project.adjustments.copy(autoAdjust = 0.75f)))
                                }
                            }
                            .padding(horizontal = 4.dp)
                    ) {
                        Box {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = tool.label,
                                tint = if (isSel) VideoStudioAccent else Color(0xFF6B7280),
                                modifier = Modifier.size(26.dp)
                            )
                            if (isEdited) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(VideoStudioAccent)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = tool.label,
                            color = if (isSel) VideoStudioAccent else Color(0xFF6B7280),
                            fontSize = 10.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrangeAdjustSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFF6B7280),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(62.dp),
            maxLines = 1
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
            text = "${(value * 100).toInt()}",
            color = Color(0xFF1F2937),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(34.dp)
        )
    }
}

private fun getVideoAdjustValue(project: VideoProjectState, tool: VideoAdjustSubTool): Float {
    val adj = project.adjustments
    return when (tool) {
        VideoAdjustSubTool.AUTO -> adj.autoAdjust
        VideoAdjustSubTool.LIGHTNESS -> adj.brightness
        VideoAdjustSubTool.CONTRAST -> adj.contrast
        VideoAdjustSubTool.WARMTH -> adj.warmth
        VideoAdjustSubTool.TINT -> adj.tint
        VideoAdjustSubTool.SATURATION -> adj.saturation
        VideoAdjustSubTool.CURVE -> adj.curveMid
        VideoAdjustSubTool.HSL -> adj.hslSat
        VideoAdjustSubTool.FADE -> adj.fade
        VideoAdjustSubTool.HIGHLIGHT -> adj.highlight
        VideoAdjustSubTool.SHADOW -> adj.shadow
        VideoAdjustSubTool.COLOR -> project.colorOverlayAmount
        VideoAdjustSubTool.HUE -> adj.hue
        VideoAdjustSubTool.VIGNETTE -> adj.vignette
        VideoAdjustSubTool.SHARPEN -> adj.sharpness
        VideoAdjustSubTool.GRAIN -> adj.grain
    }
}

private fun setVideoAdjustValue(project: VideoProjectState, tool: VideoAdjustSubTool, v: Float): VideoProjectState {
    val adj = project.adjustments
    return when (tool) {
        VideoAdjustSubTool.AUTO -> project.copy(adjustments = adj.copy(autoAdjust = v))
        VideoAdjustSubTool.LIGHTNESS -> project.copy(adjustments = adj.copy(brightness = v))
        VideoAdjustSubTool.CONTRAST -> project.copy(adjustments = adj.copy(contrast = v))
        VideoAdjustSubTool.WARMTH -> project.copy(adjustments = adj.copy(warmth = v))
        VideoAdjustSubTool.TINT -> project.copy(adjustments = adj.copy(tint = v))
        VideoAdjustSubTool.SATURATION -> project.copy(adjustments = adj.copy(saturation = v))
        VideoAdjustSubTool.CURVE -> project.copy(adjustments = adj.copy(curveMid = v))
        VideoAdjustSubTool.HSL -> project.copy(adjustments = adj.copy(hslSat = v))
        VideoAdjustSubTool.FADE -> project.copy(adjustments = adj.copy(fade = v))
        VideoAdjustSubTool.HIGHLIGHT -> project.copy(adjustments = adj.copy(highlight = v))
        VideoAdjustSubTool.SHADOW -> project.copy(adjustments = adj.copy(shadow = v))
        VideoAdjustSubTool.COLOR -> project.copy(colorOverlayAmount = v)
        VideoAdjustSubTool.HUE -> project.copy(adjustments = adj.copy(hue = v))
        VideoAdjustSubTool.VIGNETTE -> project.copy(adjustments = adj.copy(vignette = v))
        VideoAdjustSubTool.SHARPEN -> project.copy(adjustments = adj.copy(sharpness = v))
        VideoAdjustSubTool.GRAIN -> project.copy(adjustments = adj.copy(grain = v))
    }
}
