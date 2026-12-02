package com.example.components.photostudio

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberPink
import com.example.util.CyberSoundEngine
import com.example.util.PhotoAdjustments
import com.example.util.PhotoEnhancerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PhotoStudioFilterAdjustSheet(
    sourceBitmap: Bitmap?,
    adjustments: PhotoAdjustments,
    initialSubTab: String, // "Filter" or "Adjust"
    likedFilterIds: Set<String>,
    onToggleLikeFilter: (String) -> Unit,
    onUpdateAdjustments: (PhotoAdjustments) -> Unit,
    onSelectSubTab: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf("Hot") }
    var selectedAdjustTool by remember { mutableStateOf(AdjustSubTool.BRIGHTNESS) }

    // Create tiny thumbnail source for fast live filter previews
    val thumbBase = remember(sourceBitmap) {
        sourceBitmap?.let { Bitmap.createScaledBitmap(it, 96, 96, true) }
    }

    val filteredList = remember(selectedCategory, likedFilterIds) {
        if (selectedCategory == "Like") {
            PhotoFilterCatalog.allFilters.filter { it.id in likedFilterIds }
        } else {
            PhotoFilterCatalog.allFilters.filter { it.category == selectedCategory }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0C10))
            .padding(top = 6.dp, bottom = 8.dp)
    ) {
        if (initialSubTab == "Filter") {
            // Intensity slider when a filter is active
            if (adjustments.filterId != "none") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Intensity",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        modifier = Modifier.width(60.dp)
                    )
                    Slider(
                        value = adjustments.filterIntensity,
                        onValueChange = { onUpdateAdjustments(adjustments.copy(filterIntensity = it)) },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFFE11D48),
                            inactiveTrackColor = Color(0xFF262A34)
                        )
                    )
                    Text(
                        text = "${(adjustments.filterIntensity * 100).toInt()}%",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(38.dp)
                    )
                }
            }

            // Category Strip matching screenshots: 🚫 | ★ Like | Hot | HDR | Clean Hue | Spooky | Vintage | CCD ...
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // None button
                Icon(
                    imageVector = Icons.Default.Block,
                    contentDescription = "No Filter",
                    tint = if (adjustments.filterId == "none") Color.White else Color(0xFF64748B),
                    modifier = Modifier
                        .size(22.dp)
                        .clickable {
                            CyberSoundEngine.playTactileChime(context)
                            onUpdateAdjustments(adjustments.copy(filterId = "none"))
                        }
                )

                PhotoFilterCatalog.categories.forEach { cat ->
                    val isSel = selectedCategory == cat
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable {
                                CyberSoundEngine.playTactileChime(context)
                                selectedCategory = cat
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        if (cat == "Like") {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Likes",
                                tint = if (isSel) Color(0xFFFBBF24) else Color(0xFF94A3B8),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = cat,
                            color = if (isSel) Color.White else Color(0xFF8B95A5),
                            fontSize = 13.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Filter Thumbnails Row (with real live preview + Favorite Heart)
            if (filteredList.isEmpty() && selectedCategory == "Like") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(94.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tap the ★ on any filter to Add to Likes",
                        color = Color(0xFF64748B),
                        fontSize = 12.sp
                    )
                }
            } else {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(98.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredList, key = { it.id }) { filter ->
                        val isActive = adjustments.filterId == filter.id
                        val isLiked = filter.id in likedFilterIds
                        val previewBmp by produceState<Bitmap?>(initialValue = thumbBase, filter.id, thumbBase) {
                            value = withContext(Dispatchers.Default) {
                                thumbBase?.let {
                                    PhotoEnhancerEngine.processBitmap(
                                        it,
                                        PhotoAdjustments(filterId = filter.id, filterIntensity = 1f)
                                    )
                                }
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(66.dp)
                                .clickable {
                                    CyberSoundEngine.playTactileChime(context)
                                    onUpdateAdjustments(adjustments.copy(filterId = filter.id))
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        width = if (isActive) 2.dp else 1.dp,
                                        color = if (isActive) Color(0xFFE11D48) else Color(0xFF1F242D),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .background(Color(0xFF161922))
                            ) {
                                previewBmp?.let { bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = filter.name,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                // Top right star/like toggle
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .clickable {
                                            onToggleLikeFilter(filter.id)
                                            Toast.makeText(
                                                context,
                                                if (isLiked) "Removed from Likes" else "Add to Likes",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Like",
                                        tint = if (isLiked) Color(0xFFE11D48) else Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = filter.name,
                                color = if (isActive) Color.White else Color(0xFF9CA3AF),
                                fontSize = 10.5.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            // ADJUST TAB (Screenshots 4, 5, 6, 7)
            Column(modifier = Modifier.fillMaxWidth()) {
                // Active Adjust Control Area (HSL / Curve / Slider)
                when (selectedAdjustTool) {
                    AdjustSubTool.HSL -> {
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
                                val isCh = adjustments.hslChannel == idx
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(
                                            if (isCh) 2.5.dp else 0.dp,
                                            Color.White,
                                            CircleShape
                                        )
                                        .clickable { onUpdateAdjustments(adjustments.copy(hslChannel = idx)) }
                                )
                            }
                        }
                        MiniAdjustSlider("Hue", adjustments.hslHue, -1f..1f) {
                            onUpdateAdjustments(adjustments.copy(hslHue = it))
                        }
                        MiniAdjustSlider("Saturation", adjustments.hslSat, -1f..1f) {
                            onUpdateAdjustments(adjustments.copy(hslSat = it))
                        }
                        MiniAdjustSlider("Lightness", adjustments.hslLight, -1f..1f) {
                            onUpdateAdjustments(adjustments.copy(hslLight = it))
                        }
                    }
                    AdjustSubTool.CURVE -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val chs = listOf("RGB" to Color.White, "R" to Color.Red, "G" to Color.Green, "B" to Color(0xFF38BDF8))
                                chs.forEachIndexed { idx, (label, col) ->
                                    val isSel = adjustments.curveChannel == idx
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) col.copy(alpha = 0.25f) else Color(0xFF151922))
                                            .border(1.dp, if (isSel) col else Color(0xFF282E3A), RoundedCornerShape(8.dp))
                                            .clickable { onUpdateAdjustments(adjustments.copy(curveChannel = idx)) }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(label, color = col, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            // Visual Live Tone Curve Graph
                            Canvas(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF12161E))
                            ) {
                                drawLine(Color(0xFF2B3240), Offset(0f, size.height), Offset(size.width, 0f), strokeWidth = 1f)
                                val p0 = Offset(0f, size.height * (1f - (0f + adjustments.curveShadow * 0.35f).coerceIn(0f, 1f)))
                                val p1 = Offset(size.width * 0.5f, size.height * (1f - (0.5f + adjustments.curveMid * 0.35f).coerceIn(0f, 1f)))
                                val p2 = Offset(size.width, size.height * (1f - (1f + adjustments.curveHighlight * 0.35f).coerceIn(0f, 1f)))
                                val path = Path().apply {
                                    moveTo(p0.x, p0.y)
                                    quadraticTo(p1.x, p1.y, p2.x, p2.y)
                                }
                                val lineColor = when (adjustments.curveChannel) {
                                    1 -> Color.Red
                                    2 -> Color.Green
                                    3 -> Color(0xFF38BDF8)
                                    else -> Color.White
                                }
                                drawPath(path, lineColor, style = Stroke(width = 2.5f))
                            }
                        }
                        MiniAdjustSlider("Shadows", adjustments.curveShadow, -1f..1f) {
                            onUpdateAdjustments(adjustments.copy(curveShadow = it))
                        }
                        MiniAdjustSlider("Midtones", adjustments.curveMid, -1f..1f) {
                            onUpdateAdjustments(adjustments.copy(curveMid = it))
                        }
                        MiniAdjustSlider("Highlights", adjustments.curveHighlight, -1f..1f) {
                            onUpdateAdjustments(adjustments.copy(curveHighlight = it))
                        }
                    }
                    else -> {
                        val currentVal = getAdjustValue(adjustments, selectedAdjustTool)
                        MiniAdjustSlider(
                            label = selectedAdjustTool.label,
                            value = currentVal,
                            range = selectedAdjustTool.min..selectedAdjustTool.max
                        ) { newVal ->
                            onUpdateAdjustments(setAdjustValue(adjustments, selectedAdjustTool, newVal))
                        }
                    }
                }

                // 17 Adjust Icons Strip matching Screenshots 4-7
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(AdjustSubTool.entries) { tool ->
                        val isSel = selectedAdjustTool == tool
                        val isModified = kotlin.math.abs(getAdjustValue(adjustments, tool)) > 0.01f
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    CyberSoundEngine.playTactileChime(context)
                                    selectedAdjustTool = tool
                                    if (tool == AdjustSubTool.AUTO_ADJUST && adjustments.autoAdjust < 0.1f) {
                                        onUpdateAdjustments(adjustments.copy(autoAdjust = 0.75f))
                                    }
                                }
                                .padding(horizontal = 4.dp)
                        ) {
                            Box {
                                Icon(
                                    imageVector = tool.icon,
                                    contentDescription = tool.label,
                                    tint = if (isSel) Color.White else if (isModified) CyberCyan else Color(0xFF9CA3AF),
                                    modifier = Modifier.size(24.dp)
                                )
                                if (isModified) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE11D48))
                                            .align(Alignment.TopEnd)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = tool.label,
                                color = if (isSel) Color.White else Color(0xFF9CA3AF),
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Bottom Filter / Adjust Tabs with Red Underline (matching Screenshots 4-27)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf("Filter", "Adjust").forEach { tab ->
                val isSel = initialSubTab == tab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable {
                            CyberSoundEngine.playTactileChime(context)
                            onSelectSubTab(tab)
                        }
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = tab,
                        color = if (isSel) Color.White else Color(0xFF6B7280),
                        fontSize = 14.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isSel) Color(0xFFE11D48) else Color.Transparent)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniAdjustSlider(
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
            color = Color(0xFF94A3B8),
            fontSize = 11.sp,
            modifier = Modifier.width(68.dp),
            maxLines = 1
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = CyberCyan,
                inactiveTrackColor = Color(0xFF222733)
            )
        )
        Text(
            text = "${(value * 100).toInt()}",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(34.dp)
        )
    }
}

private fun getAdjustValue(adj: PhotoAdjustments, tool: AdjustSubTool): Float = when (tool) {
    AdjustSubTool.PARTIAL -> adj.partial
    AdjustSubTool.BRIGHTNESS -> adj.brightness
    AdjustSubTool.CONTRAST -> adj.contrast
    AdjustSubTool.AUTO_ADJUST -> adj.autoAdjust
    AdjustSubTool.HSL -> adj.hslSat
    AdjustSubTool.SHARPEN -> adj.sharpness
    AdjustSubTool.ENHANCE -> adj.enhance
    AdjustSubTool.SATURATION -> adj.saturation
    AdjustSubTool.WARMTH -> adj.warmth
    AdjustSubTool.SHADOW -> adj.shadow
    AdjustSubTool.HIGHLIGHT -> adj.highlight
    AdjustSubTool.VIGNETTE -> adj.vignette
    AdjustSubTool.CURVE -> adj.curveMid
    AdjustSubTool.HUE -> adj.hue
    AdjustSubTool.GRAIN -> adj.grain
    AdjustSubTool.FADE -> adj.fade
    AdjustSubTool.TINT -> adj.tint
}

private fun setAdjustValue(adj: PhotoAdjustments, tool: AdjustSubTool, v: Float): PhotoAdjustments = when (tool) {
    AdjustSubTool.PARTIAL -> adj.copy(partial = v)
    AdjustSubTool.BRIGHTNESS -> adj.copy(brightness = v)
    AdjustSubTool.CONTRAST -> adj.copy(contrast = v)
    AdjustSubTool.AUTO_ADJUST -> adj.copy(autoAdjust = v)
    AdjustSubTool.HSL -> adj.copy(hslSat = v)
    AdjustSubTool.SHARPEN -> adj.copy(sharpness = v)
    AdjustSubTool.ENHANCE -> adj.copy(enhance = v)
    AdjustSubTool.SATURATION -> adj.copy(saturation = v)
    AdjustSubTool.WARMTH -> adj.copy(warmth = v)
    AdjustSubTool.SHADOW -> adj.copy(shadow = v)
    AdjustSubTool.HIGHLIGHT -> adj.copy(highlight = v)
    AdjustSubTool.VIGNETTE -> adj.copy(vignette = v)
    AdjustSubTool.CURVE -> adj.copy(curveMid = v)
    AdjustSubTool.HUE -> adj.copy(hue = v)
    AdjustSubTool.GRAIN -> adj.copy(grain = v)
    AdjustSubTool.FADE -> adj.copy(fade = v)
    AdjustSubTool.TINT -> adj.copy(tint = v)
}
