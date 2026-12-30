package com.example.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.components.mastertools.*
import com.example.data.FactoryData
import com.example.data.HubOptionsCatalog
import com.example.data.MasterToolAccessPolicy
import com.example.data.MasterToolPricingSpec
import com.example.data.PaymentProof
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab
import com.example.viewmodel.PaymentViewModel

private data class MasterToolBarItem(
    val id: String,
    val title: String,
    val borderColor: Color,
    val fillColor: Color,
    val primaryIcon: ImageVector,
    val secondaryIcon: ImageVector?,
    val iconTint: Color
)

private data class TopCapabilityShortcut(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val pricingToolId: String? = null,
    val action: () -> Unit
)

@Composable
fun MasterToolsScreen(
    viewModel: AsiViewModel,
    paymentViewModel: PaymentViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var pageIndex by remember { mutableStateOf(0) } // 0 = Main 03 Master Tools Infographic, 1 = 25+ Features Directory
    androidx.activity.compose.BackHandler(enabled = pageIndex == 1) {
        pageIndex = 0
    }
    var showMediaGenDialog by remember { mutableStateOf(false) }
    var mediaGenInitialPrompt by remember { mutableStateOf("") }
    var mediaGenInitialTab by remember { mutableStateOf(0) }
    var showEditorChooserDialog by remember { mutableStateOf(false) }
    var showPromptGenDialog by remember { mutableStateOf(false) }
    var showAssistantHubDialog by remember { mutableStateOf(false) }
    var showGraphicDesignDialog by remember { mutableStateOf(false) }
    var showAiCodingDialog by remember { mutableStateOf(false) }

    val currentTier by viewModel.currentSubscriptionTier.collectAsState()
    val unlockedProToolKeys by paymentViewModel.unlockedProToolKeys.collectAsState()
    val activeTrialToolIds by viewModel.activeTrialToolIds.collectAsState()
    val isFounder = paymentViewModel.isVerifiedFounder
    var pendingUnlockSpec by remember { mutableStateOf<MasterToolPricingSpec?>(null) }
    var pendingUnlockedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun isToolUnlockedNow(toolId: String): Boolean =
        MasterToolAccessPolicy.isToolUnlocked(
            toolId = toolId,
            currentTier = currentTier,
            unlockedProToolKeys = unlockedProToolKeys,
            isVerifiedFounder = isFounder
        ) || (toolId in activeTrialToolIds)

    val toolBars = remember {
        listOf(
            MasterToolBarItem(
                id = "ai_video_image_gen",
                title = "03 Ai Video + Ai Image Generator",
                borderColor = Color(0xFF3B82F6),
                fillColor = Color(0xCC1E3A5F),
                primaryIcon = Icons.Default.Movie,
                secondaryIcon = Icons.Default.Image,
                iconTint = Color(0xFF38BDF8)
            ),
            MasterToolBarItem(
                id = "cinematic_photo_video_editor",
                title = "Cinematic Photo + Video Editor",
                borderColor = Color(0xFF16A34A),
                fillColor = Color(0xCC144732),
                primaryIcon = Icons.Default.PhotoCamera,
                secondaryIcon = Icons.Default.TheaterComedy,
                iconTint = Color(0xFF4ADE80)
            ),
            MasterToolBarItem(
                id = "ai_prompt_generator",
                title = "03 Ai Prompt Generator",
                borderColor = Color(0xFF00E5FF),
                fillColor = Color(0xCC0D4B63),
                primaryIcon = Icons.Default.Psychology,
                secondaryIcon = Icons.Default.ChatBubbleOutline,
                iconTint = Color(0xFF22D3EE)
            ),
            MasterToolBarItem(
                id = "smart_ai_assistant",
                title = "03 Smart Ai Assistant",
                borderColor = Color(0xFFDC2626),
                fillColor = Color(0xCC5C1922),
                primaryIcon = Icons.Default.SupportAgent,
                secondaryIcon = null,
                iconTint = Color(0xFFFCA5A5)
            ),
            MasterToolBarItem(
                id = "ai_graphic_design",
                title = "03 Ai Graphic Design",
                borderColor = Color(0xFFF59E0B),
                fillColor = Color(0xCC5E4014),
                primaryIcon = Icons.Default.Palette,
                secondaryIcon = Icons.Default.Straighten,
                iconTint = Color(0xFFFACC15)
            ),
            MasterToolBarItem(
                id = "ai_coding",
                title = "03 Ai Coding",
                borderColor = Color(0xFF8B5CF6),
                fillColor = Color(0xCC3B1E66),
                primaryIcon = Icons.Default.Code,
                secondaryIcon = null,
                iconTint = Color(0xFFC4B5FD)
            )
        )
    }

    fun openToolDirect(id: String) {
        when (id) {
            "ai_video_image_gen" -> {
                mediaGenInitialTab = 0
                mediaGenInitialPrompt = ""
                showMediaGenDialog = true
            }
            "cinematic_photo_video_editor" -> showEditorChooserDialog = true
            "ai_prompt_generator" -> showPromptGenDialog = true
            "smart_ai_assistant" -> showAssistantHubDialog = true
            "ai_graphic_design" -> showGraphicDesignDialog = true
            "ai_coding" -> showAiCodingDialog = true
        }
    }

    fun requestProtectedAction(toolId: String, onAllowed: () -> Unit) {
        CyberSoundEngine.playQuantumPulse(context)
        val spec = MasterToolAccessPolicy.specForTool(toolId)
        if (spec == null || isToolUnlockedNow(toolId)) {
            onAllowed()
        } else {
            pendingUnlockSpec = spec
            pendingUnlockedAction = {
                onAllowed()
            }
        }
    }

    fun launchToolById(id: String) {
        if (id == MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN) {
            CyberSoundEngine.playQuantumPulse(context)
            openToolDirect(id)
        } else {
            requestProtectedAction(id) { openToolDirect(id) }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "master_tools_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF142436))
            .testTag("master_tools_screen")
    ) {
        // Full HD Metallic Circuit Board Tech Wallpaper (Page 1)
        Image(
            painter = painterResource(id = R.drawable.img_master_tools_bg),
            contentDescription = "03 Master Tools Full HD Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Balanced clarity veil so Full HD metallic circuits pop while foreground labels stay ultra legible
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x1804101E),
                            Color(0x2804101E),
                            Color(0x42030B16)
                        )
                    )
                )
        )

        // Subtle live cyan energy shimmer nodes over the Full HD wallpaper
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val glowColor = Color(0xFF00E5FF).copy(alpha = 0.24f * pulseAlpha)
            drawCircle(color = glowColor, radius = 6f, center = Offset(w * 0.24f, h * 0.20f))
            drawCircle(color = glowColor, radius = 7f, center = Offset(w * 0.72f, h * 0.24f))
            drawCircle(color = glowColor, radius = 6f, center = Offset(w * 0.26f, h * 0.68f))
            drawCircle(color = glowColor, radius = 7f, center = Offset(w * 0.78f, h * 0.78f))
        }

        AnimatedContent(
            targetState = pageIndex,
            label = "master_tools_page"
        ) { currentPage ->
            if (currentPage == 0) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    val isWideLayout = maxWidth >= 600.dp

                    if (isWideLayout) {
                        // Exact 2-Column Landscape Match of Infographic
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            MasterToolsTitleBadge()

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left Column: Glowing 0.3 Orb + 03 Ai + 25+ Features
                                Column(
                                    modifier = Modifier.weight(0.36f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    MasterCore03Orb(
                                        pulseAlpha = pulseAlpha,
                                        onClick = { launchToolById("smart_ai_assistant") }
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "03 Ai",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 2f), 6f))
                                    )
                                    Text("⌄\n⌄\n⌄", color = Color(0xFF00E5FF), fontSize = 13.sp, lineHeight = 9.sp, fontWeight = FontWeight.ExtraBold)
                                    Spacer(Modifier.height(4.dp))
                                    TopFeaturesTriggerChip(onClick = { pageIndex = 1 })
                                }

                                // Middle Energy Beam + 03 Ai Arrow
                                Box(
                                    modifier = Modifier
                                        .weight(0.14f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EnergyBeamConnector(pulseAlpha = pulseAlpha)
                                }

                                // Right Column: 6 Stacked Tool Bars
                                Column(
                                    modifier = Modifier
                                        .weight(0.50f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    toolBars.forEach { bar ->
                                        val isFreeAiPhotoBar = bar.id == MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN
                                        val spec = if (isFreeAiPhotoBar) null else MasterToolAccessPolicy.specForTool(bar.id)
                                        val isUnlocked = isToolUnlockedNow(bar.id)
                                        MasterToolGlowingBar(
                                            item = bar,
                                            priceBadge = spec?.badgeText,
                                            isLocked = spec != null && !isUnlocked,
                                            isProUnlocked = spec != null && isUnlocked,
                                            freeStatusText = if (isFreeAiPhotoBar) {
                                                if (isUnlocked) "FREE AI PHOTO (DAILY LIMIT) • PRO VIDEO UNLOCKED"
                                                else "FREE AI PHOTO (DAILY LIMIT) • PRO VIDEO"
                                            } else {
                                                "FREE • LIVE"
                                            },
                                            showDashedLead = true,
                                            onClick = { launchToolById(bar.id) }
                                        )
                                    }
                                }
                            }

                            MasterToolsFooterRow(onNextClick = { pageIndex = 1 })
                        }
                    } else {
                        // Mobile Portrait Responsive Layout preserving every single element clearly
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MasterToolsTitleBadge()
                                EnergyArrowBadge(
                                    pulseAlpha = pulseAlpha,
                                    onClick = { launchToolById("smart_ai_assistant") }
                                )
                            }

                            // Hero Core 0.3 Hub Card + Energy Flow
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0x66061A2E))
                                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MasterCore03Orb(
                                    pulseAlpha = pulseAlpha,
                                    compact = true,
                                    onClick = { launchToolById("smart_ai_assistant") }
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "03 Ai",
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 2f), 6f))
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = ">>>",
                                            color = Color(0xFF00E5FF),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    Text(
                                        text = "Tap any tool bar below — Offline Editors + Cloud AI",
                                        color = Color(0xFFE0F2FE),
                                        fontSize = 11.sp
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    TopFeaturesTriggerChip(onClick = { pageIndex = 1 })
                                }
                            }

                            // 6 Exact Glowing Tool Bars connected by dashed cyan spine
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                toolBars.forEach { bar ->
                                    val isFreeAiPhotoBar = bar.id == MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN
                                    val spec = if (isFreeAiPhotoBar) null else MasterToolAccessPolicy.specForTool(bar.id)
                                    val isUnlocked = isToolUnlockedNow(bar.id)
                                    MasterToolGlowingBar(
                                        item = bar,
                                        priceBadge = spec?.badgeText,
                                        isLocked = spec != null && !isUnlocked,
                                        isProUnlocked = spec != null && isUnlocked,
                                        freeStatusText = if (isFreeAiPhotoBar) {
                                            if (isUnlocked) "FREE AI PHOTO (DAILY LIMIT) • PRO VIDEO UNLOCKED"
                                            else "FREE AI PHOTO (DAILY LIMIT) • PRO VIDEO"
                                        } else {
                                            "FREE • LIVE"
                                        },
                                        showDashedLead = true,
                                        onClick = { launchToolById(bar.id) }
                                    )
                                }
                            }

                            MasterToolsFooterRow(onNextClick = {
                                CyberSoundEngine.playTactileChime(context)
                                pageIndex = 1
                            })
                        }
                    }
                }
            } else {
                // Page 2 ("Next"): 25+ Top Features & Capabilities Interactive Matrix
                MasterToolsCapabilitiesPage2(
                    viewModel = viewModel,
                    isToolUnlocked = { toolId -> isToolUnlockedNow(toolId) },
                    onProtectedAction = { toolId, action -> requestProtectedAction(toolId, action) },
                    onBack = { pageIndex = 0 },
                    onOpenToolId = { launchToolById(it) },
                    onOpenVideoScenes = {
                        requestProtectedAction(MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN) {
                            mediaGenInitialTab = 1
                            mediaGenInitialPrompt = ""
                            showMediaGenDialog = true
                        }
                    }
                )
            }
        }
    }

    // Active Tool Dialogs
    if (showMediaGenDialog) {
        MasterAiMediaGeneratorDialog(
            viewModel = viewModel,
            initialPrompt = mediaGenInitialPrompt,
            initialTab = mediaGenInitialTab,
            isVideoTabUnlocked = isToolUnlockedNow(MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN),
            onRequestUnlockVideo = {
                showMediaGenDialog = false
                requestProtectedAction(MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN) {
                    mediaGenInitialTab = 1
                    showMediaGenDialog = true
                }
            },
            onDismiss = {
                viewModel.clearSessionTrial(MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN)
                showMediaGenDialog = false
            }
        )
    }
    if (showEditorChooserDialog) {
        MasterMediaEditorChooserDialog(
            viewModel = viewModel,
            onDismiss = {
                viewModel.clearSessionTrial(MasterToolAccessPolicy.TOOL_ID_CINEMATIC_EDITOR)
                showEditorChooserDialog = false
            }
        )
    }
    if (showPromptGenDialog) {
        MasterPromptGeneratorDialog(
            viewModel = viewModel,
            onSendToMediaGenerator = { promptText ->
                showPromptGenDialog = false
                mediaGenInitialTab = 0
                mediaGenInitialPrompt = promptText
                showMediaGenDialog = true
            },
            onDismiss = { showPromptGenDialog = false }
        )
    }
    if (showAssistantHubDialog) {
        MasterSmartAssistantHubDialog(
            viewModel = viewModel,
            onDismiss = { showAssistantHubDialog = false }
        )
    }
    if (showGraphicDesignDialog) {
        MasterGraphicDesignStudioDialog(
            viewModel = viewModel,
            onDismiss = {
                viewModel.clearSessionTrial(MasterToolAccessPolicy.TOOL_ID_GRAPHIC_DESIGN)
                showGraphicDesignDialog = false
            }
        )
    }
    if (showAiCodingDialog) {
        MasterAiCodingStudioDialog(
            viewModel = viewModel,
            onDismiss = {
                viewModel.clearSessionTrial(MasterToolAccessPolicy.TOOL_ID_AI_CODING)
                showAiCodingDialog = false
            }
        )
    }

    pendingUnlockSpec?.let { spec ->
        MasterToolUnlockDialog(
            spec = spec,
            viewModel = viewModel,
            paymentViewModel = paymentViewModel,
            onUnlockedAndOpenTool = {
                val callback = pendingUnlockedAction
                pendingUnlockSpec = null
                pendingUnlockedAction = null
                callback?.invoke()
            },
            onDismiss = {
                pendingUnlockSpec = null
                pendingUnlockedAction = null
            }
        )
    }
}

@Composable
private fun MasterToolsTitleBadge() {
    Box(
        modifier = Modifier
            .shadow(8.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1)))
            )
            .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = "GLOBAL 03",
            color = Color(0xFF0F172A).copy(alpha = 0.14f),
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp
        )
        Text(
            text = "03 Master Tools",
            color = Color(0xFFDC2626),
            fontSize = 20.sp,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(
                shadow = Shadow(color = Color.White, offset = Offset(1.5f, 1.5f), blurRadius = 3f)
            )
        )
    }
}

@Composable
private fun MasterCore03Orb(
    pulseAlpha: Float,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val outerSize = if (compact) 84.dp else 118.dp
    val boxSize = if (compact) 52.dp else 72.dp
    val fontSp = if (compact) 19.sp else 26.sp

    Box(
        modifier = Modifier
            .size(outerSize)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("master_tools_core_orb"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(0xFF00E5FF).copy(alpha = 0.85f * pulseAlpha),
                        Color(0xFF2563EB).copy(alpha = 0.45f),
                        Color.Transparent
                    )
                )
            )
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.9f),
                radius = size.minDimension * 0.42f,
                style = Stroke(width = 4f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.65f * pulseAlpha),
                radius = size.minDimension * 0.47f,
                style = Stroke(width = 2f)
            )
        }

        Box(
            modifier = Modifier
                .size(boxSize)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF020617))
                .border(
                    width = 2.5.dp,
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF00E5FF), Color(0xFFA855F7), Color(0xFFFACC15), Color(0xFF22C55E))
                    ),
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("0", color = Color(0xFF00E5FF), fontSize = fontSp, fontWeight = FontWeight.Black)
                Text("•", color = Color(0xFFFACC15), fontSize = fontSp, fontWeight = FontWeight.Black)
                Text("3", color = Color(0xFFFACC15), fontSize = fontSp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun EnergyBeamConnector(pulseAlpha: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val midY = size.height / 2f
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF00E5FF).copy(alpha = 0.25f), Color(0xFF00E5FF).copy(alpha = pulseAlpha))
            ),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 8f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun EnergyArrowBadge(
    pulseAlpha: Float,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 24.dp, bottomEnd = 24.dp))
            .background(
                Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF00E5FF).copy(alpha = 0.85f * pulseAlpha + 0.15f)))
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 24.dp, bottomEnd = 24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("03 Ai", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "03 Ai", tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun TopFeaturesTriggerChip(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC06182B))
            .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("master_tools_25_plus_button"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "25 + Top Features & Capabilities",
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MasterToolGlowingBar(
    item: MasterToolBarItem,
    priceBadge: String?,
    isLocked: Boolean,
    isProUnlocked: Boolean,
    freeStatusText: String = "FREE • LIVE",
    showDashedLead: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .testTag("master_tool_bar_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDashedLead) {
            Canvas(
                modifier = Modifier
                    .width(24.dp)
                    .height(24.dp)
            ) {
                val cy = size.height / 2f
                drawLine(
                    color = Color(0xFF00E5FF),
                    start = Offset(2f, 2f),
                    end = Offset(2f, size.height - 2f),
                    strokeWidth = 3f
                )
                drawLine(
                    color = Color(0xFF00E5FF),
                    start = Offset(4f, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                )
            }
        }

        // Main Colored Glowing Pill
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .shadow(6.dp, RoundedCornerShape(10.dp), ambientColor = item.borderColor, spotColor = item.borderColor)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(item.fillColor, item.borderColor.copy(alpha = 0.35f))
                    )
                )
                .border(1.5.dp, item.borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 1.5f), 4f))
                )
                if (priceBadge != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.Verified,
                            contentDescription = if (isLocked) "VIP Locked" else "Unlocked",
                            tint = if (isLocked) Color(0xFFFACC15) else CyberGreen,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isLocked) priceBadge else "UNLOCKED • PRO ACTIVE",
                            color = if (isLocked) Color(0xFFFDE68A) else CyberGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = freeStatusText,
                        color = Color(0xFF86EFAC),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.width(6.dp))

        // Right-hand Icon Badge Card (matching the photo's silver icon boxes)
        Box(
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFFF1F5F9), Color(0xFFCBD5E1)))
                )
                .border(1.2.dp, item.borderColor.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = item.primaryIcon,
                    contentDescription = item.title,
                    tint = Color(0xFF0F172A),
                    modifier = Modifier.size(20.dp)
                )
                if (item.secondaryIcon != null) {
                    Icon(
                        imageVector = item.secondaryIcon,
                        contentDescription = null,
                        tint = item.borderColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MasterToolsFooterRow(onNextClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xAA041526))
                .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Text(
                text = "A.I.O : (ALL - IN - ONE) Ai Content Creation Powerhouse.",
                color = Color(0xFF38BDF8),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1.5f), 4f))
            )
        }

        Spacer(Modifier.width(10.dp))

        Button(
            onClick = onNextClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF061A2E),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = Modifier
                .defaultMinSize(minWidth = 76.dp, minHeight = 48.dp)
                .border(1.5.dp, Color(0xFF00E5FF), RoundedCornerShape(12.dp))
                .testTag("master_tools_next_button")
        ) {
            Text("Next", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun MasterToolsCapabilitiesPage2(
    viewModel: AsiViewModel,
    isToolUnlocked: (String) -> Boolean,
    onProtectedAction: (String, () -> Unit) -> Unit,
    onBack: () -> Unit,
    onOpenToolId: (String) -> Unit,
    onOpenVideoScenes: () -> Unit
) {
    val context = LocalContext.current
    fun openFactory(id: String) {
        CyberSoundEngine.playTactileChime(context)
        FactoryData.allFactories.find { it.id == id }?.let { viewModel.openStudioModal(it) }
    }

    val currentOpenToolId by rememberUpdatedState(onOpenToolId)
    val currentProtectedAction by rememberUpdatedState(onProtectedAction)
    val currentOpenVideoScenes by rememberUpdatedState(onOpenVideoScenes)

    val capabilities = remember {
        listOf(
            TopCapabilityShortcut("1", "AI Image Art", "Free Daily Limit • HD Art", Icons.Default.Image, Color(0xFF3B82F6), null) { currentOpenToolId("ai_video_image_gen") },
            TopCapabilityShortcut("2", "AI Video Scenes", "Script + Timeline", Icons.Default.MovieCreation, Color(0xFF38BDF8), MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN) { currentOpenVideoScenes() },
            TopCapabilityShortcut("3", "Pro Photo Editor", "18 Pro Edit Tools", Icons.Default.PhotoCamera, Color(0xFF16A34A), MasterToolAccessPolicy.TOOL_ID_CINEMATIC_EDITOR) {
                currentProtectedAction(MasterToolAccessPolicy.TOOL_ID_CINEMATIC_EDITOR) { viewModel.togglePhotoEditorDialog(true) }
            },
            TopCapabilityShortcut("4", "Pro Video Studio", "LUTs & Speed Ramp", Icons.Default.Movie, Color(0xFFF59E0B), MasterToolAccessPolicy.TOOL_ID_CINEMATIC_EDITOR) {
                currentProtectedAction(MasterToolAccessPolicy.TOOL_ID_CINEMATIC_EDITOR) { viewModel.toggleVideoEditorDialog(true) }
            },
            TopCapabilityShortcut("5", "Prompt Architect", "Video/Image/Code", Icons.Default.Psychology, Color(0xFF00E5FF)) { currentOpenToolId("ai_prompt_generator") },
            TopCapabilityShortcut("6", "Smart AI Chat", "Instant Answers", Icons.Default.SupportAgent, Color(0xFFEF4444)) { viewModel.setTab(NavigationTab.ASI_BOT) },
            TopCapabilityShortcut("7", "Voice 03 AI", "Hands-free Voice", Icons.Default.Mic, Color(0xFFEC4899)) { viewModel.setTab(NavigationTab.VOICE_03_AI) },
            TopCapabilityShortcut("8", "Graphic Design", "Thumbnails & Posters", Icons.Default.Palette, Color(0xFFFACC15), MasterToolAccessPolicy.TOOL_ID_GRAPHIC_DESIGN) { currentOpenToolId("ai_graphic_design") },
            TopCapabilityShortcut("9", "03 AI Coding", "Kotlin/Python/HTML", Icons.Default.Code, Color(0xFF8B5CF6), MasterToolAccessPolicy.TOOL_ID_AI_CODING) { currentOpenToolId("ai_coding") },
            TopCapabilityShortcut("10", "AI Work Agent", "Autonomous Tasks", Icons.Default.Workspaces, Color(0xFF06B6D4)) { viewModel.setTab(NavigationTab.AI_AGENT) },
            TopCapabilityShortcut("11", "Reels Viral Kit", "Hooks & Hashtags", Icons.Default.VideoLibrary, Color(0xFFF97316), "creator_viral_factory") {
                currentProtectedAction("creator_viral_factory") { openFactory("creator_viral_factory") }
            },
            TopCapabilityShortcut("12", "UPI & QR Maker", "Bharat QR + Compress", Icons.Default.QrCode2, Color(0xFF22C55E)) { openFactory("qr_utility_studio") },
            TopCapabilityShortcut("13", "Photo to PDF", "Merge & Export PDF", Icons.Default.PictureAsPdf, Color(0xFFE11D48)) { openFactory("photo_to_pdf_factory") },
            TopCapabilityShortcut("14", "Doc OCR Scanner", "Scan Notes & Bills", Icons.Default.DocumentScanner, Color(0xFF38BDF8)) { openFactory("smart_doc_scanner") },
            TopCapabilityShortcut("15", "8+ Lang Translator", "Hindi/Bengali/Tamil", Icons.Default.Translate, Color(0xFFA855F7)) { openFactory("bharat_translator_factory") },
            TopCapabilityShortcut("16", "MSME & GST Hub", "Billing & Profit", Icons.Default.Storefront, Color(0xFF10B981), "startup_msme_launchpad") {
                currentProtectedAction("startup_msme_launchpad") { openFactory("startup_msme_launchpad") }
            },
            TopCapabilityShortcut("17", "EMI & Khata Book", "Loan & Ledger", Icons.Default.Calculate, Color(0xFFF59E0B)) { openFactory("emi_khata_factory") },
            TopCapabilityShortcut("18", "UPI Scam Shield", "Detect Fraud Links", Icons.Default.Security, Color(0xFFEF4444)) { openFactory("upi_link_scam_shield") },
            TopCapabilityShortcut("19", "Password Vault", "Generate Strong Keys", Icons.Default.VpnKey, Color(0xFF0EA5E9), "password_breach_vault") {
                currentProtectedAction("password_breach_vault") { openFactory("password_breach_vault") }
            },
            TopCapabilityShortcut("20", "AES Secret Vault", "Encrypt Local Notes", Icons.Default.Lock, Color(0xFF6366F1), "encrypted_secret_vault") {
                currentProtectedAction("encrypted_secret_vault") { openFactory("encrypted_secret_vault") }
            },
            TopCapabilityShortcut("21", "Resume & Email", "Pro Job Writer", Icons.Default.EditNote, Color(0xFF14B8A6), "email_resume_copilot") {
                currentProtectedAction("email_resume_copilot") { openFactory("email_resume_copilot") }
            },
            TopCapabilityShortcut("22", "Student Tutor", "Mock Quiz & Notes", Icons.Default.School, Color(0xFF8B5CF6)) { openFactory("student_exam_tutor") },
            TopCapabilityShortcut("23", "Kisan Mandi AI", "Crop & Weather Tips", Icons.Default.Grass, Color(0xFF22C55E)) { openFactory("bharat_agri_kisan") },
            TopCapabilityShortcut("24", "Health & Yoga Lab", "BMI & Hydration", Icons.Default.SelfImprovement, Color(0xFFEC4899)) { openFactory("health_wellness_lab") },
            TopCapabilityShortcut("25", "${HubOptionsCatalog.allOptions.size} Options Hub", "All App Capabilities", Icons.Default.Hub, Color(0xFF00E5FF)) { viewModel.toggleOptionsHubDialog(true) }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030B16))
            .testTag("master_tools_capabilities_page2")
    ) {
        // Full HD Sapphire & Obsidian Cyber Neural Matrix Background (Page 2 / Next)
        Image(
            painter = painterResource(id = R.drawable.img_master_next_bg),
            contentDescription = "Next Features Full HD Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Subtle dark depth scrim so Full HD fiber-optic neural core shines while text & cards stay sharp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x52030B16),
                            Color(0x2E041224),
                            Color(0x5C020812)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xA6051426))
                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("master_tools_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CyberCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Back", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "25+ Top Features & Capabilities",
                        color = Color.White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1.5f), 4f))
                    )
                    Text("03 Master Tools • Offline Editors + Cloud AI", color = CyberGreen, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(capabilities, key = { it.id }) { cap ->
                    val spec = cap.pricingToolId?.let { MasterToolAccessPolicy.specForTool(it) }
                    val isLocked = spec != null && !isToolUnlocked(spec.toolId)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 90.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xB807182C))
                            .border(1.2.dp, cap.accent.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                            .clickable { cap.action() }
                            .padding(12.dp)
                            .testTag("master_cap_${cap.id}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(cap.icon, contentDescription = cap.title, tint = cap.accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = cap.title,
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (spec != null) {
                                    Icon(
                                        imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.Verified,
                                        contentDescription = if (isLocked) "Pro Locked" else "Pro Unlocked",
                                        tint = if (isLocked) Color(0xFFFACC15) else CyberGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(cap.subtitle, color = Color(0xFFCBD5E1), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (spec != null) {
                                Text(
                                    text = if (isLocked) "👑 ${spec.tierLabel} • ₹${spec.priceInr}" else "✓ PRO UNLOCKED",
                                    color = if (isLocked) Color(0xFFFACC15) else CyberGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
