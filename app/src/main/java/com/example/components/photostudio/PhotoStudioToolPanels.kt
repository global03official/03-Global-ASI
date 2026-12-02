package com.example.components.photostudio

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberPink
import com.example.util.CyberSoundEngine
import java.util.UUID

@Composable
fun PhotoStudioActiveToolPanel(
    tool: PhotoStudioTool,
    proState: ProEditorState,
    onUpdateState: (ProEditorState) -> Unit,
    onPickOverlayPhoto: () -> Unit,
    onApplyMagicRemove: () -> Unit,
    activeDrawColor: Int,
    activeDrawSize: Float,
    activeDrawNeon: Boolean,
    onChangeDrawConfig: (Int, Float, Boolean) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0C10))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (tool) {
            PhotoStudioTool.CROP -> {
                val ratios = listOf("Free", "1:1", "4:3", "3:4", "4:5", "16:9", "9:16")
                ChipRow(ratios, proState.cropRatio) { onUpdateState(proState.copy(cropRatio = it)) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ActionPill("Rotate 90°", Icons.AutoMirrored.Filled.RotateRight) {
                        onUpdateState(proState.copy(rotationDeg = (proState.rotationDeg + 90) % 360))
                    }
                    ActionPill("Flip H", Icons.Default.Flip) {
                        onUpdateState(proState.copy(flipH = !proState.flipH))
                    }
                    ActionPill("Flip V", Icons.Default.SwapVert) {
                        onUpdateState(proState.copy(flipV = !proState.flipV))
                    }
                    ActionPill("Reset", Icons.Default.Refresh) {
                        onUpdateState(proState.copy(cropRatio = "Free", rotationDeg = 0, flipH = false, flipV = false, straightenDeg = 0f))
                    }
                }
                ToolSlider("Straighten", proState.straightenDeg, -25f..25f, "${proState.straightenDeg.toInt()}°") {
                    onUpdateState(proState.copy(straightenDeg = it))
                }
            }

            PhotoStudioTool.TOON_TAP -> {
                val styles = listOf("None", "3D Cartoon", "Anime Ink", "Comic Pop", "Oil Paint", "Cyber Toon")
                ChipRow(styles, proState.toonStyle) { onUpdateState(proState.copy(toonStyle = it)) }
                ToolSlider("AI Toon Mix", proState.toonIntensity, 0f..1f, "${(proState.toonIntensity * 100).toInt()}%") {
                    onUpdateState(proState.copy(toonIntensity = it))
                }
            }

            PhotoStudioTool.BEAUTIFY -> {
                ToolSlider("Smooth Skin", proState.beautySmooth, 0f..1f, "${(proState.beautySmooth * 100).toInt()}%") {
                    onUpdateState(proState.copy(beautySmooth = it))
                }
                ToolSlider("Brighten Face", proState.beautyBrighten, 0f..1f, "${(proState.beautyBrighten * 100).toInt()}%") {
                    onUpdateState(proState.copy(beautyBrighten = it))
                }
                ToolSlider("Warm Glow", proState.beautyGlow, 0f..1f, "${(proState.beautyGlow * 100).toInt()}%") {
                    onUpdateState(proState.copy(beautyGlow = it))
                }
                ToolSlider("Eye & Detail Pop", proState.beautyEyePop, 0f..1f, "${(proState.beautyEyePop * 100).toInt()}%") {
                    onUpdateState(proState.copy(beautyEyePop = it))
                }
            }

            PhotoStudioTool.REMOVE -> {
                Text(
                    text = "Brush over any unwanted object on the photo, then tap Magic Erase",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp
                )
                ToolSlider("Brush Size", proState.removeBrushNorm, 0.02f..0.10f, "${(proState.removeBrushNorm * 1000).toInt()}px") {
                    onUpdateState(proState.copy(removeBrushNorm = it))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (proState.removeStrokes.isNotEmpty()) {
                                onUpdateState(proState.copy(removeStrokes = proState.removeStrokes.dropLast(1)))
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Undo Stroke", color = Color.White, fontSize = 11.5.sp)
                    }
                    OutlinedButton(
                        onClick = { onUpdateState(proState.copy(removeStrokes = emptyList(), removeAppliedBmp = null)) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Restore Original", color = Color(0xFF94A3B8), fontSize = 11.5.sp)
                    }
                    Button(
                        onClick = {
                            CyberSoundEngine.playQuantumPulse(context)
                            onApplyMagicRemove()
                        },
                        enabled = proState.removeStrokes.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Magic Erase", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                }
            }

            PhotoStudioTool.ADD -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPickOverlayPhoto,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Overlay Photo", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    if (proState.overlay.bitmap != null) {
                        OutlinedButton(
                            onClick = { onUpdateState(proState.copy(overlay = OverlayLayerState())) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Remove Overlay", color = CyberPink, fontSize = 11.5.sp)
                        }
                    }
                }
                if (proState.overlay.bitmap != null) {
                    val modes = listOf("Normal", "Screen", "Multiply", "Overlay")
                    ChipRow(modes, proState.overlay.blendMode) {
                        onUpdateState(proState.copy(overlay = proState.overlay.copy(blendMode = it)))
                    }
                    ToolSlider("Opacity", proState.overlay.opacity, 0.1f..1f, "${(proState.overlay.opacity * 100).toInt()}%") {
                        onUpdateState(proState.copy(overlay = proState.overlay.copy(opacity = it)))
                    }
                    ToolSlider("Size", proState.overlay.scale, 0.2f..1.2f, "${(proState.overlay.scale * 100).toInt()}%") {
                        onUpdateState(proState.copy(overlay = proState.overlay.copy(scale = it)))
                    }
                }
            }

            PhotoStudioTool.FRAME -> {
                val styles = listOf("None", "Polaroid", "Classic", "Dark", "Neon", "Gold", "Film")
                ChipRow(styles, proState.frameStyle) { onUpdateState(proState.copy(frameStyle = it)) }
                if (proState.frameStyle != "None") {
                    ToolSlider("Thickness", proState.frameThickness, 0.1f..1f, "${(proState.frameThickness * 100).toInt()}%") {
                        onUpdateState(proState.copy(frameThickness = it))
                    }
                    ColorSwatchesRow(proState.frameColorArgb) {
                        onUpdateState(proState.copy(frameColorArgb = it))
                    }
                }
            }

            PhotoStudioTool.FIT -> {
                val ratios = listOf("Original", "1:1", "4:5", "9:16", "16:9", "3:4")
                ChipRow(ratios, proState.fitRatio) { onUpdateState(proState.copy(fitRatio = it)) }
                if (proState.fitRatio != "Original") {
                    val bgs = listOf("Blur", "Color", "Gradient")
                    ChipRow(bgs, proState.fitBgType) { onUpdateState(proState.copy(fitBgType = it)) }
                    if (proState.fitBgType == "Color") {
                        ColorSwatchesRow(proState.fitBgColorArgb) {
                            onUpdateState(proState.copy(fitBgColorArgb = it))
                        }
                    }
                }
            }

            PhotoStudioTool.TEMPLATES -> {
                var caption by remember(proState.templateCaption) { mutableStateOf(proState.templateCaption) }
                val templates = listOf("None", "Magazine", "Cyber03", "Travel", "Minimal")
                ChipRow(templates, proState.templateId) { onUpdateState(proState.copy(templateId = it)) }
                if (proState.templateId != "None") {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = {
                            caption = it
                            onUpdateState(proState.copy(templateCaption = it))
                        },
                        label = { Text("Template Caption", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = Color(0xFF1E293B),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            }

            PhotoStudioTool.TEXT -> {
                var textDraft by remember { mutableStateOf("") }
                var selectedColor by remember { mutableStateOf(AndroidColor.WHITE) }
                var selectedStyle by remember { mutableStateOf("Sans") }
                var withBgPill by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = textDraft,
                        onValueChange = { textDraft = it },
                        placeholder = { Text("Type text (drag on photo)...", color = Color(0xFF64748B), fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = Color(0xFF1F2937),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    Button(
                        onClick = {
                            if (textDraft.isNotBlank()) {
                                CyberSoundEngine.playTactileChime(context)
                                val item = TextLayerItem(
                                    id = UUID.randomUUID().toString(),
                                    text = textDraft,
                                    xNorm = 0.5f,
                                    yNorm = 0.48f,
                                    colorArgb = selectedColor,
                                    bgArgb = if (withBgPill) 0xCC091322.toInt() else null,
                                    styleType = selectedStyle
                                )
                                onUpdateState(proState.copy(textLayers = proState.textLayers + item))
                                textDraft = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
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
                    ChipRow(listOf("Sans", "Serif", "Mono", "Neon"), selectedStyle) { selectedStyle = it }
                    ActionPill(if (withBgPill) "Pill ON" else "Pill OFF", Icons.Default.Label) {
                        withBgPill = !withBgPill
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ColorSwatchesRow(selectedColor) { selectedColor = it }
                    }
                    if (proState.textLayers.isNotEmpty()) {
                        ActionPill("Clear Text", Icons.Default.Delete) {
                            onUpdateState(proState.copy(textLayers = emptyList()))
                        }
                    }
                }
            }

            PhotoStudioTool.STICKER -> {
                val stickers = listOf("👑", "⚡", "🔥", "🇮🇳", "✨", "💎", "🚀", "😎", "❤️", "🌟", "🎯", "💯", "🦋", "🌈", "🎬", "🛡️")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    stickers.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF131926))
                                .border(1.dp, Color(0xFF232C3D), RoundedCornerShape(10.dp))
                                .clickable {
                                    CyberSoundEngine.playTactileChime(context)
                                    val st = StickerLayerItem(
                                        id = UUID.randomUUID().toString(),
                                        emoji = emoji,
                                        xNorm = 0.5f,
                                        yNorm = 0.5f
                                    )
                                    onUpdateState(proState.copy(stickerLayers = proState.stickerLayers + st))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 22.sp)
                        }
                    }
                }
                if (proState.stickerLayers.isNotEmpty()) {
                    val last = proState.stickerLayers.last()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            ToolSlider("Last Sticker Size", last.scale, 0.5f..2.4f, "${(last.scale * 100).toInt()}%") { s ->
                                val updated = proState.stickerLayers.dropLast(1) + last.copy(scale = s)
                                onUpdateState(proState.copy(stickerLayers = updated))
                            }
                        }
                        ActionPill("Clear", Icons.Default.Delete) {
                            onUpdateState(proState.copy(stickerLayers = emptyList()))
                        }
                    }
                }
            }

            PhotoStudioTool.BLUR -> {
                val modes = listOf("None", "Radial", "Linear", "Full")
                ChipRow(modes, proState.blurMode) { onUpdateState(proState.copy(blurMode = it)) }
                if (proState.blurMode != "None") {
                    ToolSlider("Blur Strength", proState.blurIntensity, 0.05f..1f, "${(proState.blurIntensity * 100).toInt()}%") {
                        onUpdateState(proState.copy(blurIntensity = it))
                    }
                    if (proState.blurMode != "Full") {
                        ToolSlider("Focus Radius", proState.blurRadius, 0.15f..0.85f, "${(proState.blurRadius * 100).toInt()}%") {
                            onUpdateState(proState.copy(blurRadius = it))
                        }
                    }
                }
            }

            PhotoStudioTool.DRAW -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChipRow(listOf("Pen", "Neon"), if (activeDrawNeon) "Neon" else "Pen") {
                        onChangeDrawConfig(activeDrawColor, activeDrawSize, it == "Neon")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ActionPill("Undo", Icons.AutoMirrored.Filled.Undo) {
                            if (proState.drawStrokes.isNotEmpty()) {
                                onUpdateState(proState.copy(drawStrokes = proState.drawStrokes.dropLast(1)))
                            }
                        }
                        ActionPill("Clear", Icons.Default.Delete) {
                            onUpdateState(proState.copy(drawStrokes = emptyList()))
                        }
                    }
                }
                ToolSlider("Brush Width", activeDrawSize, 0.005f..0.045f, "${(activeDrawSize * 1000).toInt()}px") {
                    onChangeDrawConfig(activeDrawColor, it, activeDrawNeon)
                }
                ColorSwatchesRow(activeDrawColor) {
                    onChangeDrawConfig(it, activeDrawSize, activeDrawNeon)
                }
            }

            PhotoStudioTool.ENHANCER -> {
                val presets = listOf("None", "4K Super-Res", "HDR Pro", "Denoise", "Ultra Sharp")
                ChipRow(presets, proState.enhancePreset) { onUpdateState(proState.copy(enhancePreset = it)) }
                if (proState.enhancePreset != "None") {
                    ToolSlider("AI Strength", proState.enhanceStrength, 0.1f..1f, "${(proState.enhanceStrength * 100).toInt()}%") {
                        onUpdateState(proState.copy(enhanceStrength = it))
                    }
                }
            }

            PhotoStudioTool.CUTOUT -> {
                val modes = listOf("None", "Auto Subject", "Sky Cutout")
                ChipRow(modes, proState.cutoutMode) { onUpdateState(proState.copy(cutoutMode = it)) }
                if (proState.cutoutMode != "None") {
                    val bgs = listOf("Transparent", "White", "Cyber", "Sunset")
                    ChipRow(bgs, proState.cutoutBgType) { onUpdateState(proState.copy(cutoutBgType = it)) }
                    ToolSlider("Edge Tolerance", proState.cutoutTolerance, 0.05f..0.95f, "${(proState.cutoutTolerance * 100).toInt()}%") {
                        onUpdateState(proState.copy(cutoutTolerance = it))
                    }
                }
            }

            PhotoStudioTool.BODY -> {
                ToolSlider("Slim Waist", proState.bodySlim, -0.5f..1f, "${(proState.bodySlim * 100).toInt()}%") {
                    onUpdateState(proState.copy(bodySlim = it))
                }
                ToolSlider("Height Proportion", proState.bodyHeight, -0.5f..1f, "${(proState.bodyHeight * 100).toInt()}%") {
                    onUpdateState(proState.copy(bodyHeight = it))
                }
                ToolSlider("Shoulder Balance", proState.bodyShoulder, -0.5f..1f, "${(proState.bodyShoulder * 100).toInt()}%") {
                    onUpdateState(proState.copy(bodyShoulder = it))
                }
            }

            PhotoStudioTool.EFFECT -> {
                val effects = listOf("None", "Light Leak", "Neon Prism", "Bokeh Orbs", "VHS", "Lens Flare", "Mirror")
                ChipRow(effects, proState.fxType) { onUpdateState(proState.copy(fxType = it)) }
                if (proState.fxType != "None" && proState.fxType != "Mirror") {
                    ToolSlider("FX Intensity", proState.fxIntensity, 0.1f..1f, "${(proState.fxIntensity * 100).toInt()}%") {
                        onUpdateState(proState.copy(fxIntensity = it))
                    }
                }
            }

            PhotoStudioTool.FILTER, PhotoStudioTool.ADJUST -> Unit
        }
    }
}

@Composable
private fun ChipRow(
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
                    .background(if (isSel) Color(0xFFE11D48) else Color(0xFF151922))
                    .border(1.dp, if (isSel) Color(0xFFE11D48) else Color(0xFF262C38), RoundedCornerShape(14.dp))
                    .clickable {
                        CyberSoundEngine.playTactileChime(context)
                        onSelect(label)
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun ToolSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFF94A3B8),
            fontSize = 11.sp,
            modifier = Modifier.width(86.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = CyberCyan,
                inactiveTrackColor = Color(0xFF222733)
            )
        )
        Text(
            text = valueLabel,
            color = CyberCyan,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(42.dp)
        )
    }
}

@Composable
private fun ColorSwatchesRow(
    selectedColorArgb: Int,
    onSelectColor: (Int) -> Unit
) {
    val swatches = listOf(
        AndroidColor.WHITE,
        AndroidColor.BLACK,
        0xFF00E5FF.toInt(),
        0xFFE11D48.toInt(),
        0xFFFBBF24.toInt(),
        0xFF10B981.toInt(),
        0xFF8B5CF6.toInt(),
        0xFFFF6B6B.toInt()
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
                    .border(if (isSel) 2.5.dp else 1.dp, if (isSel) CyberCyan else Color(0xFF334155), CircleShape)
                    .clickable { onSelectColor(argb) }
            )
        }
    }
}

@Composable
private fun ActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF151922))
            .border(1.dp, Color(0xFF282E3D), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
