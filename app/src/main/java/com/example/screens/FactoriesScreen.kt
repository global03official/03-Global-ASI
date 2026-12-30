package com.example.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.components.MasterSuiteSponsoredAdsSlot
import com.example.components.mastertools.MasterToolUnlockDialog
import com.example.data.FactoryData
import com.example.data.FactoryItem
import com.example.data.HubOptionsCatalog
import com.example.data.MasterToolAccessPolicy
import com.example.data.MasterToolPricingSpec
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AdViewModel
import com.example.viewmodel.AsiEngineMode
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab
import com.example.viewmodel.PaymentViewModel

@Composable
fun FactoriesScreen(
    viewModel: AsiViewModel,
    adViewModel: AdViewModel,
    paymentViewModel: PaymentViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val factories by viewModel.factories.collectAsState()
    val pinnedFactoryIds by viewModel.pinnedFactoryIds.collectAsState()
    val engineMode by viewModel.engineMode.collectAsState()
    val isBciActive by viewModel.isBciModeActive.collectAsState()
    val activeAdsState by adViewModel.activeAdsState.collectAsState()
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
        // Ticker Bar (Screenshot 4)
        item {
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF061524))
                    .border(1.dp, Color(0xFF0F304B), RoundedCornerShape(12.dp))
                    .clickable {
                        CyberSoundEngine.playQuantumPulse(context)
                        viewModel.toggleLiveMarketTerminalDialog(true)
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⚡ LIVE CRYPTO • USD/INR • ARB TERMINAL",
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "TERMINAL ↗",
                        color = CyberGreen,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Top 2 Pills (03 SOVEREIGN ASI | 108 OPTIONS ACTIVE) (Screenshot 4)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left Pill: 03 SOVEREIGN TELEMETRY
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.5.dp, Color(0xFFD97706), RoundedCornerShape(20.dp))
                        .background(Color(0xFF141A14))
                        .clickable { viewModel.toggleTelemetryDialog(true) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = "System Telemetry",
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "03 SOVEREIGN ASI",
                            color = Color(0xFFFBBF24),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                // Right Pill: 114 OPTIONS HUB
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.5.dp, CyberCyan, RoundedCornerShape(20.dp))
                        .background(Color(0xFF071A24))
                        .clickable {
                            CyberSoundEngine.playQuantumPulse(context)
                            viewModel.toggleOptionsHubDialog(true)
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(CyberGreen)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${HubOptionsCatalog.allOptions.size} OPTIONS HUB",
                            color = CyberCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }

        // 3 Engine Mode Cards: 03 Flash | 03 DeepThink | 03 Sovereign Prime
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(AsiEngineMode.FLASH, Pair("03 Flash", "0.4ms Speed"), Icons.Default.Bolt),
                    Triple(AsiEngineMode.DEEPTHINK, Pair("03 DeepThink", "100x Logic"), Icons.Default.Psychology),
                    Triple(AsiEngineMode.PRIME, Pair("Sovereign Prime", "Swarm Active"), Icons.Default.Hub)
                ).forEach { (mode, labels, modeIcon) ->
                    val (title, sub) = labels
                    val isSelected = engineMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(78.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color(0xFF092842) else Color(0xFF081726))
                            .border(
                                1.5.dp,
                                if (isSelected) CyberCyan else Color(0xFF0F324F),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                CyberSoundEngine.playTactileChime(context)
                                viewModel.setEngineMode(mode)
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = title,
                                tint = if (isSelected) CyberCyan else Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = title,
                                color = if (isSelected) CyberCyan else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = sub,
                                color = if (isSelected) Color(0xFF38BDF8) else Color(0xFF64748B),
                                fontSize = 9.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Gold VIP Pass Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, Color(0xFFD97706), RoundedCornerShape(16.dp))
                    .background(Color(0xFF13151D))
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
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF2B200B))
                                .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = "Sovereign VIP",
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "UNLOCK ALL ${factories.size} SOVEREIGN FACTORIES",
                                color = Color(0xFFFBBF24),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 15.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Quantum QPU, Bio-Genome, Space Defense, Satellites & Deep Reasoners",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Button(
                            onClick = {
                                CyberSoundEngine.playQuantumPulse(context)
                                viewModel.toggleSubscriptionDialog(true)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFD97706),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("factories_vip_pass_button")
                        ) {
                            Text(
                                text = "VIP PASS",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                        }
                        if (paymentViewModel.isVerifiedFounder) {
                            OutlinedButton(
                                onClick = {
                                    CyberSoundEngine.playQuantumPulse(context)
                                    paymentViewModel.openOwnerPayoutHub()
                                },
                                border = androidx.compose.foundation.BorderStroke(1.dp, CyberGreen),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("factories_direct_upi_deposit_button")
                            ) {
                                Text(
                                    text = "PAY / DEPOSIT UPI",
                                    color = CyberGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // BCI Thought-to-Action Mode Card (Screenshot 4)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0xFF0F3252), RoundedCornerShape(14.dp))
                    .background(Color(0xFF071829))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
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
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF0E2944)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = "BCI Thought-to-Action",
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "BCI Thought-to-Action Mode",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Gamma Wave Synchronized: 40Hz",
                                color = Color(0xFF38BDF8),
                                fontSize = 11.sp
                            )
                        }
                    }
                    Switch(
                        checked = isBciActive,
                        onCheckedChange = {
                            viewModel.toggleBciMode(it)
                            if (it) {
                                CyberSoundEngine.playQuantumPulse(context)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF0284C7),
                            uncheckedThumbColor = Color(0xFF94A3B8),
                            uncheckedTrackColor = Color(0xFF1E293B)
                        )
                    )
                }
            }
        }

        // Hero Master Suite Card (Screenshot 1)
        item {
            val totalFactoriesCount = factories.size
            val totalOptionsCount = HubOptionsCatalog.allOptions.size
            val vipFactoriesCount = remember(factories) {
                factories.count { MasterToolAccessPolicy.specForTool(it.id) != null }
            }
            val freeFactoriesCount = (totalFactoriesCount - vipFactoriesCount).coerceAtLeast(0)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(CyberCyan, Color(0xFF38BDF8), CyberGreen)),
                        RoundedCornerShape(18.dp)
                    )
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF0A1D33), Color(0xFF06111F))
                        )
                    )
                    .padding(16.dp)
                    .testTag("master_suite_hero_card")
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
                            Image(
                                painter = painterResource(id = R.drawable.logo_03_global_asi),
                                contentDescription = "03 Global ASI Official Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        1.5.dp,
                                        Brush.linearGradient(listOf(CyberCyan, Color(0xFFFBBF24))),
                                        RoundedCornerShape(12.dp)
                                    )
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = "03 Global ASI Master Suite",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Founder, Co-Founder & CEO: Pankaj Barman 🇮🇳",
                                    color = Color(0xFF38BDF8),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(CyberGreen.copy(alpha = 0.16f))
                                .border(1.dp, CyberGreen.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(CyberGreen)
                                )
                                Text(
                                    text = "LIVE",
                                    color = CyberGreen,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Live App Ecosystem Breakdown: Exact Factories, Active Options & AI/Studio Engines
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Tile 1: Total Factories
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 76.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color(0xFF0A223A))
                                .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(13.dp))
                                .clickable {
                                    CyberSoundEngine.playTactileChime(context)
                                    selectedCategory = "All"
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("hero_stat_factories"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$totalFactoriesCount",
                                    color = CyberCyan,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Factories",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$freeFactoriesCount Free • $vipFactoriesCount VIP",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Tile 2: Total Options Hub
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 76.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color(0xFF072622))
                                .border(1.dp, CyberGreen.copy(alpha = 0.55f), RoundedCornerShape(13.dp))
                                .clickable {
                                    CyberSoundEngine.playQuantumPulse(context)
                                    viewModel.toggleOptionsHubDialog(true)
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("hero_stat_options"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$totalOptionsCount",
                                    color = CyberGreen,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Options",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Tap to Open ↗",
                                    color = CyberGreen,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Tile 3: AI & Studio Tools
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 76.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color(0xFF1F1909))
                                .border(1.dp, Color(0xFFFBBF24).copy(alpha = 0.5f), RoundedCornerShape(13.dp))
                                .clickable {
                                    CyberSoundEngine.playTactileChime(context)
                                    viewModel.toggleTelemetryDialog(true)
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("hero_stat_engines"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "60",
                                    color = Color(0xFFFBBF24),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "AI Engines",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "76 Studio Tools",
                                    color = Color(0xFFFDE68A),
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Interactive Capability Pills (Photo Studio FREE, Video Studio FREE, Audio Tools, Options Hub)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF09253B))
                                .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .clickable {
                                    CyberSoundEngine.playQuantumPulse(context)
                                    viewModel.togglePhotoEditorDialog(true)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "📸 31 Photo Tools • FREE",
                                color = CyberCyan,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1F162C))
                                .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .clickable {
                                    CyberSoundEngine.playQuantumPulse(context)
                                    viewModel.toggleVideoEditorDialog(true)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "🎬 30 Video Tools • FREE",
                                color = Color(0xFFD8B4FE),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A2622))
                                .border(1.dp, CyberGreen.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .clickable {
                                    CyberSoundEngine.playQuantumPulse(context)
                                    viewModel.toggleSoundSynthesizerDialog(true)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "🎧 15 Audio Tools • LIVE",
                                color = CyberGreen,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            CyberSoundEngine.playTactileChime(context)
                            viewModel.setTab(NavigationTab.ASI_BOT)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_asi_bot_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = Color.Black
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Open 03 ASI Bot (Ask Anything)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Live Sponsored Ads Network inside 03 Global ASI Master Suite Card
                    MasterSuiteSponsoredAdsSlot(
                        adsState = activeAdsState,
                        onAdDisplayed = { ad -> adViewModel.recordImpressionOnce(ad.id) },
                        onAdClicked = { ad ->
                            adViewModel.recordClick(ad.id)
                            val rawUrl = ad.actionUrl.trim()
                            if (rawUrl.isNotBlank()) {
                                val normalizedUri = when {
                                    rawUrl.startsWith("http://", ignoreCase = true) ||
                                        rawUrl.startsWith("https://", ignoreCase = true) ||
                                        rawUrl.startsWith("tel:", ignoreCase = true) -> rawUrl
                                    rawUrl.all { it.isDigit() || it == '+' || it == '-' || it == ' ' } -> "tel:$rawUrl"
                                    else -> "https://$rawUrl"
                                }
                                val parsedUri = Uri.parse(normalizedUri)
                                val scheme = parsedUri.scheme?.lowercase()
                                if (scheme == "http" || scheme == "https" || scheme == "tel") {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, parsedUri))
                                    }.onFailure {
                                        Toast.makeText(context, "Contact: $rawUrl", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    Toast.makeText(context, "Unsupported link format", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, "${ad.advertiserName}: ${ad.headline}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onOpenAdExchange = { cat ->
                            CyberSoundEngine.playQuantumPulse(context)
                            adViewModel.openAdExchange(cat)
                        }
                    )
                }
            }
        }

        // Search Box (Screenshot 1)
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

        // 3 Studio Shortcut Cards (Screenshot 1)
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

        // Pinned Quick Launch Strip (Favorites)
        item {
            val pinnedItems = remember(factories, pinnedFactoryIds) {
                factories.filter { it.id in pinnedFactoryIds }
            }
            if (pinnedItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⭐ PINNED QUICK LAUNCH (${pinnedItems.size})",
                            color = Color(0xFFFBBF24),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "Tap ★ on any tool to pin",
                            color = Color(0xFF64748B),
                            fontSize = 10.sp
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pinnedItems.forEach { pinned ->
                            val pinnedLocked = !MasterToolAccessPolicy.isToolUnlocked(pinned.id, currentTier, unlockedProToolKeys, isFounder)
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0B1F34))
                                    .border(1.dp, Color(0xFFFBBF24).copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        launchWithVipCheck(pinned.id) {
                                            viewModel.openStudioModal(pinned)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("pinned_quick_${pinned.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (pinnedLocked) Icons.Default.Lock else Icons.Default.Star,
                                        contentDescription = if (pinnedLocked) "VIP Locked" else "Pinned",
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = pinned.title.removePrefix("03 "),
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section Title: ALL PRODUCTION FACTORIES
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
                    text = "STATUS: ONLINE",
                    color = CyberGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Audit Banner Card (Screenshot 4)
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
