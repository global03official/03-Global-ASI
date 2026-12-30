package com.example.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.mastertools.MasterToolUnlockDialog
import com.example.data.FactoryCategory
import com.example.data.FactoryData
import com.example.data.FactoryItem
import com.example.data.MasterToolAccessPolicy
import com.example.data.MasterToolPricingSpec
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab
import com.example.viewmodel.PaymentViewModel

@Composable
fun StudiosScreen(
    viewModel: AsiViewModel,
    paymentViewModel: PaymentViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val factories by viewModel.factories.collectAsState()
    val pinnedFactoryIds by viewModel.pinnedFactoryIds.collectAsState()
    val currentTier by viewModel.currentSubscriptionTier.collectAsState()
    val unlockedProToolKeys by paymentViewModel.unlockedProToolKeys.collectAsState()
    val isFounder = paymentViewModel.isVerifiedFounder
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var isAudited by remember { mutableStateOf(true) }
    var pendingUnlockSpec by remember { mutableStateOf<MasterToolPricingSpec?>(null) }
    var pendingUnlockedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun launchWithVipCheck(toolId: String, onAllowed: () -> Unit) {
        CyberSoundEngine.playQuantumPulse(context)
        val spec = MasterToolAccessPolicy.specForTool(toolId)
        val unlocked = MasterToolAccessPolicy.isToolUnlocked(toolId, currentTier, unlockedProToolKeys, isFounder)
        if (spec == null || unlocked) {
            onAllowed()
        } else {
            pendingUnlockSpec = spec
            pendingUnlockedAction = onAllowed
        }
    }

    val filteredFactories = remember(factories, selectedCategory, searchQuery) {
        factories.filter { item ->
            val matchesCat = when (selectedCategory) {
                "All" -> true
                "Photo & Video" -> item.categoryTag == "Photo & Video"
                "Super Intelligence" -> item.categoryTag == "Super Intelligence"
                "Quantum & Security" -> item.categoryTag == "Quantum & Security"
                "Space & Defense" -> item.categoryTag == "Space & Defense"
                else -> true
            }
            val matchesSearch = if (searchQuery.isBlank()) true else {
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.description.contains(searchQuery, ignoreCase = true) ||
                item.badgeText.contains(searchQuery, ignoreCase = true)
            }
            matchesCat && matchesSearch
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 03 CINEMATIC VIDEO STUDIO Hero Card (Screenshot 6)
        item {
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, Color(0xFFF59E0B), RoundedCornerShape(18.dp))
                    .background(Color(0xFF13130D))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF2E240C)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Movie,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "03 CINEMATIC\nVIDEO STUDIO",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 18.sp
                            )
                        }

                        val videoUnlocked = MasterToolAccessPolicy.isToolUnlocked("video_studio", currentTier, unlockedProToolKeys, isFounder)
                        Button(
                            onClick = {
                                launchWithVipCheck("video_studio") {
                                    viewModel.toggleVideoEditorDialog(true)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFBBF24),
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (videoUnlocked) "Open Tools →" else "👑 ₹299 Unlock",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Pro multi-track video timeline, 4K LUTs, trim & speed ramp",
                        color = Color(0xFFFDE68A),
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Search Box
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF091626))
                    .border(1.dp, Color(0xFF132B44), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = CyberCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search all ${factories.size} factories, studios & AI tools...",
                                color = Color(0xFF64748B),
                                fontSize = 12.5.sp
                            )
                        }
                        androidx.compose.foundation.text.BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = Color.White,
                                fontSize = 12.5.sp
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = Color.White,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }
        }

        // Category Filter Pills (All | Photo & Video | Super Intelligence | Space & Defense)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val cats = listOf(
                    "All" to Icons.Default.Apps,
                    "Photo & Video" to Icons.Default.Movie,
                    "Super Intelligence" to Icons.Default.Psychology,
                    "Quantum & Security" to Icons.Default.Security,
                    "Space & Defense" to Icons.Default.SatelliteAlt
                )
                cats.forEach { (cat, catIcon) ->
                    val isSel = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSel) CyberCyan else Color(0xFF0B1B2D))
                            .border(1.dp, if (isSel) CyberCyan else Color(0xFF152A40), RoundedCornerShape(20.dp))
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = catIcon,
                                contentDescription = cat,
                                tint = if (isSel) Color.Black else CyberCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = cat,
                                color = if (isSel) Color.Black else Color.White,
                                fontSize = 12.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // 3 Studio Shortcut Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val isPhotoUnlocked = MasterToolAccessPolicy.isToolUnlocked("photo_studio", currentTier, unlockedProToolKeys, isFounder)
                val isVideoUnlocked = MasterToolAccessPolicy.isToolUnlocked("video_studio", currentTier, unlockedProToolKeys, isFounder)
                // Photo Studio
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, Color(0xFF0284C7), RoundedCornerShape(14.dp))
                        .background(Color(0xFF081829))
                        .clickable {
                            launchWithVipCheck("photo_studio") {
                                val photoItem = FactoryData.allFactories.firstOrNull { it.id == "photo_studio" }
                                if (photoItem != null) viewModel.openStudioModal(photoItem)
                            }
                        }
                        .padding(12.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0D2C48)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.PhotoCamera, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "Photo\nStudio", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isPhotoUnlocked) "18 Tools\n+17 Adjust\n& Export" else "👑 Creator Pro\n₹299",
                            color = if (isPhotoUnlocked) CyberCyan else Color(0xFFFACC15),
                            fontSize = 10.5.sp,
                            fontWeight = if (isPhotoUnlocked) FontWeight.Normal else FontWeight.Bold,
                            lineHeight = 13.sp
                        )
                    }
                }

                // Video Studio
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, Color(0xFF4F46E5), RoundedCornerShape(14.dp))
                        .background(Color(0xFF0E132B))
                        .clickable {
                            launchWithVipCheck("video_studio") {
                                val videoItem = FactoryData.allFactories.firstOrNull { it.id == "video_studio" }
                                if (videoItem != null) viewModel.openStudioModal(videoItem)
                            }
                        }
                        .padding(12.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E1E4D)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Movie, contentDescription = "Video Studio", tint = Color(0xFFA78BFA), modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "Video\nStudio", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isVideoUnlocked) "19 Tools\n+16 Adjust\n4K Render" else "👑 Creator Pro\n₹299",
                            color = if (isVideoUnlocked) Color(0xFFA78BFA) else Color(0xFFFACC15),
                            fontSize = 10.5.sp,
                            fontWeight = if (isVideoUnlocked) FontWeight.Normal else FontWeight.Bold,
                            lineHeight = 13.sp
                        )
                    }
                }

                // 03 AI (Full Display Speaking AI)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            1.5.dp,
                            Brush.sweepGradient(listOf(CyberPink, CyberYellow, CyberGreen, CyberCyan, CyberPink)),
                            RoundedCornerShape(14.dp)
                        )
                        .background(Color(0xFF121422))
                        .clickable { viewModel.setTab(NavigationTab.VOICE_03_AI) }
                        .padding(12.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, CyberCyan, CircleShape)
                                .background(Color(0xFF09283E)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.GraphicEq, contentDescription = "03 AI Voice", tint = CyberCyan, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "03 AI\nVoice", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Multi-Lang\nSpeaking\nAssistant", color = CyberCyan, fontSize = 10.5.sp, lineHeight = 13.sp)
                    }
                }
            }
        }

        // Section Title: ALL PRODUCTION FACTORIES (21)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "👑 ", fontSize = 14.sp)
                    Text(
                        text = "ALL PRODUCTION FACTORIES (${factories.size})",
                        color = Color(0xFFFBBF24),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
                Text(
                    text = "STATUS:\nONLINE",
                    color = CyberGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Audit Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.5.dp, CyberCyan, RoundedCornerShape(14.dp))
                    .background(Color(0xFF071B2D))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CyberCyan.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FlashOn,
                                contentDescription = null,
                                tint = CyberCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "CHECK & AUDIT ALL FACTORIES",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tap to verify all ${factories.size} factories & zero-latency pipelines",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            CyberSoundEngine.playQuantumPulse(context)
                            val report = viewModel.runCatalogSelfAudit()
                            isAudited = report.allPassed
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (isAudited) "Audited 100%" else "Scan All →",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Factory Cards List
        items(filteredFactories) { item ->
            val spec = MasterToolAccessPolicy.specForTool(item.id)
            val isLocked = spec != null && !MasterToolAccessPolicy.isToolUnlocked(item.id, currentTier, unlockedProToolKeys, isFounder)
            FactoryCardItem(
                item = item,
                isPinned = item.id in pinnedFactoryIds,
                proBadge = spec?.badgeText,
                isProLocked = isLocked,
                onTogglePin = { viewModel.togglePinFactory(item.id) },
                onLaunch = {
                    launchWithVipCheck(item.id) { viewModel.openStudioModal(item) }
                }
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FactoryCardItem(
    item: FactoryItem,
    isPinned: Boolean = false,
    proBadge: String? = null,
    isProLocked: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    onLaunch: () -> Unit
) {
    val (icon, accentColor) = remember(item.iconType) {
        when (item.iconType) {
            "photo" -> Icons.Default.PhotoCamera to Color(0xFF38BDF8)
            "video" -> Icons.Default.Movie to Color(0xFFA78BFA)
            "voice" -> Icons.Default.GraphicEq to Color(0xFFF472B6)
            "doc" -> Icons.Default.Description to Color(0xFF22D3EE)
            "speech" -> Icons.Default.RecordVoiceOver to Color(0xFF38BDF8)
            "quantum" -> Icons.Default.Memory to Color(0xFFC084FC)
            "robot" -> Icons.Default.SmartToy to Color(0xFF2DD4BF)
            "heart" -> Icons.Default.Biotech to Color(0xFF34D399)
            "shield" -> Icons.Default.Security to Color(0xFFFB7185)
            "chart" -> Icons.Default.CandlestickChart to Color(0xFF10B981)
            "globe" -> Icons.Default.Public to Color(0xFF38BDF8)
            "people" -> Icons.Default.Groups to Color(0xFFFBBF24)
            "code" -> Icons.Default.DeveloperMode to Color(0xFF22D3EE)
            "graph" -> Icons.Default.AccountTree to Color(0xFF818CF8)
            "check_shield" -> Icons.Default.VerifiedUser to Color(0xFF34D399)
            "swarm" -> Icons.Default.Hub to CyberCyan
            "trend" -> Icons.Default.Timeline to Color(0xFFFBBF24)
            "fingerprint" -> Icons.Default.Fingerprint to Color(0xFF60A5FA)
            "brackets" -> Icons.Default.Terminal to Color(0xFF22D3EE)
            "satellite" -> Icons.Default.SatelliteAlt to Color(0xFF34D399)
            "reels" -> Icons.Default.VideoLibrary to Color(0xFFF472B6)
            "qr" -> Icons.Default.QrCode2 to Color(0xFF22D3EE)
            "scanner" -> Icons.Default.DocumentScanner to Color(0xFF38BDF8)
            "translate" -> Icons.Default.Translate to Color(0xFFFBBF24)
            "business" -> Icons.Default.Storefront to Color(0xFF10B981)
            "school" -> Icons.Default.School to Color(0xFF60A5FA)
            "agri" -> Icons.Default.Grass to Color(0xFF34D399)
            "wellness" -> Icons.Default.SelfImprovement to Color(0xFFA78BFA)
            "mail" -> Icons.Default.EditNote to Color(0xFF38BDF8)
            "scam_shield" -> Icons.Default.Security to Color(0xFFFB7185)
            "key" -> Icons.Default.VpnKey to Color(0xFFF59E0B)
            "vault" -> Icons.Default.Lock to Color(0xFF22D3EE)
            "pdf" -> Icons.Default.PictureAsPdf to Color(0xFFF43F5E)
            "emi" -> Icons.Default.Calculate to Color(0xFF10B981)
            else -> Icons.Default.AutoAwesome to CyberCyan
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Color(0xFF132C47), RoundedCornerShape(14.dp))
            .background(Color(0xFF081728))
            .clickable { onLaunch() }
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.14f))
                            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = item.title,
                            tint = accentColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = item.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (onTogglePin != null) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pin_factory_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (isPinned) "Unpin ${item.title}" else "Pin ${item.title}",
                            tint = if (isPinned) Color(0xFFFBBF24) else Color(0xFF64748B),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.categoryTag,
                    color = CyberCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, Color(0xFF0284C7), RoundedCornerShape(6.dp))
                        .background(Color(0xFF082238))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = item.badgeText,
                        color = CyberCyan,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = item.description,
                color = Color(0xFF94A3B8),
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (proBadge != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isProLocked) Icons.Default.Lock else Icons.Default.Verified,
                            contentDescription = if (isProLocked) "VIP Locked" else "Pro Active",
                            tint = if (isProLocked) Color(0xFFFACC15) else CyberGreen,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isProLocked) proBadge else "PRO UNLOCKED",
                            color = if (isProLocked) Color(0xFFFDE68A) else CyberGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(CyberGreen)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "FREE • OPERATIONAL",
                            color = CyberGreen,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.clickable { onLaunch() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isProLocked) "Unlock Pro" else "Launch Studio",
                        color = if (isProLocked) Color(0xFFFACC15) else CyberCyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (isProLocked) Icons.Default.WorkspacePremium else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = if (isProLocked) Color(0xFFFACC15) else CyberCyan,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
