package com.example

import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.components.*
import com.example.components.mastertools.MasterToolUnlockDialog
import com.example.components.photostudio.ProPhotoStudioDialog
import com.example.components.videostudio.ProVideoStudioDialog
import com.example.data.MasterToolAccessPolicy
import com.example.screens.*
import com.example.ui.theme.*
import com.example.util.BiometricSecurityGuard
import com.example.util.CyberSoundEngine
import com.example.util.findHostActivity
import com.example.util.rememberSensitiveVaultAuthenticator
import com.example.viewmodel.AdViewModel
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab
import com.example.viewmodel.PaymentViewModel

@Composable
fun MainApp(
    viewModel: AsiViewModel,
    adViewModel: AdViewModel,
    paymentViewModel: PaymentViewModel
) {
    val context = LocalContext.current
    val showAdExchange by adViewModel.showAdExchangeDialog.collectAsState()
    val showOwnerPayoutHub by paymentViewModel.showOwnerPayoutHubDialog.collectAsState()
    val currentTab by viewModel.currentTab.collectAsState()
    val isStealthActive by viewModel.isStealthCamouflageActive.collectAsState()
    val showTelemetry by viewModel.showTelemetryDialog.collectAsState()
    val showOptionsHub by viewModel.showOptionsHubDialog.collectAsState()
    val showVisionDialog by viewModel.showNeuralVisionDialog.collectAsState()
    val showMissionDialog by viewModel.showMissionDispatcherDialog.collectAsState()
    val activeStudioModal by viewModel.activeStudioModal.collectAsState()
    val showPhotoEditor by viewModel.showPhotoEditorDialog.collectAsState()
    val initialPhotoTool by viewModel.initialPhotoTool.collectAsState()
    val showVideoEditor by viewModel.showVideoEditorDialog.collectAsState()
    val initialVideoTool by viewModel.initialVideoTool.collectAsState()
    val showOmniscientOrb by viewModel.showOmniscientOrbDialog.collectAsState()
    val showCeoDialog by viewModel.showCeoDialog.collectAsState()
    val showSubscriptionDialog by viewModel.showSubscriptionDialog.collectAsState()
    val showFounderCertificate by viewModel.showFounderCertificateDialog.collectAsState()
    val showLiveMarketTerminal by viewModel.showLiveMarketTerminalDialog.collectAsState()
    val showSavedDeliverables by viewModel.showSavedDeliverablesDialog.collectAsState()
    val showSatelliteDialog by viewModel.showSatelliteDialog.collectAsState()
    val showNeuralBciDialog by viewModel.showNeuralBciDialog.collectAsState()
    val showWarRoomDialog by viewModel.showWarRoomDialog.collectAsState()
    val showSoundSynthesizerDialog by viewModel.showSoundSynthesizerDialog.collectAsState()
    val showGlobeDialog by viewModel.showGlobeDialog.collectAsState()
    val showSupremacyMatrixDialog by viewModel.showSupremacyMatrixDialog.collectAsState()
    val showBiometricVaultDialog by viewModel.showBiometricVaultDialog.collectAsState()
    val showSecurityAuditDialog by viewModel.showSecurityAuditDialog.collectAsState()
    val showEmergencySosDialog by viewModel.showEmergencySosDialog.collectAsState()
    val isQuickOrbActive by viewModel.isQuickOrbActive.collectAsState()
    val isBiometricVaultLockEnabled by viewModel.isBiometricVaultLockEnabled.collectAsState()
    val isScreenShieldEnabled by viewModel.isScreenShieldEnabled.collectAsState()

    val vaultAuthenticator = rememberSensitiveVaultAuthenticator()
    val sensitiveStudioVaultIds = remember { setOf("password_breach_vault", "encrypted_secret_vault") }
    val isSensitiveSurfaceActive = (showOwnerPayoutHub && paymentViewModel.isVerifiedFounder) ||
        showCeoDialog ||
        showBiometricVaultDialog ||
        showSecurityAuditDialog ||
        (activeStudioModal?.id in sensitiveStudioVaultIds)

    val hostActivity = remember(context) { context.findHostActivity() }
    DisposableEffect(hostActivity, isScreenShieldEnabled, isSensitiveSurfaceActive) {
        val window = hostActivity?.window
        if (window != null && isScreenShieldEnabled && isSensitiveSurfaceActive) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPlayBilling()
                paymentViewModel.refreshSubscriptionValidity()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (isStealthActive) {
        StealthCamouflageView(
            onUnlock = { viewModel.toggleStealthCamouflage(false) }
        )
        return
    }

    val hideTopBar = currentTab == NavigationTab.SETTINGS || currentTab == NavigationTab.VOICE_03_AI || currentTab == NavigationTab.MASTER_TOOLS
    val hideBottomBar = currentTab == NavigationTab.SETTINGS

    Scaffold(
        containerColor = CyberBackground,
        topBar = {
            if (!hideTopBar) {
                // Shared Top Bar for Factories, Studios, ASI Matrix, 03 ASI Bot
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .background(CyberBackground)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        // [0.3] HD Brand Logo
                        Image(
                            painter = painterResource(id = R.drawable.logo_03_global_asi),
                            contentDescription = "03 Global ASI Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .border(
                                    1.2.dp,
                                    Brush.linearGradient(listOf(CyberCyan, CyberPink, CyberGreen)),
                                    RoundedCornerShape(11.dp)
                                )
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.padding(end = 6.dp)) {
                            Text(
                                text = "03 Global ASI 🇮🇳",
                                color = Color.White,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Founder, Co-Founder & CEO: Pankaj Barman",
                                color = Color(0xFF38BDF8),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Top Right Actions: Single-line Founder Badge [👑 48 P] + Stealth + Mic + Settings Gear
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF059669))
                                .clickable {
                                    CyberSoundEngine.playQuantumPulse(context)
                                    viewModel.toggleFounderCertificateDialog(true)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("founder_badge_pill"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text("👑", fontSize = 10.5.sp)
                                Text(
                                    text = "48 P",
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Ghost Stealth Disguise Button
                        IconButton(
                            onClick = {
                                CyberSoundEngine.playTactileChime(context)
                                viewModel.toggleStealthCamouflage(true)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = "Ghost Stealth Mode",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Mic Button with Rainbow Border
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .border(
                                    1.5.dp,
                                    Brush.sweepGradient(listOf(CyberPink, CyberYellow, CyberGreen, CyberCyan, CyberPink)),
                                    CircleShape
                                )
                                .background(Color(0xFF091F33))
                                .clickable {
                                    CyberSoundEngine.playQuantumPulse(context)
                                    viewModel.setTab(NavigationTab.VOICE_03_AI)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice 03 AI",
                                tint = CyberCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Settings Gear Icon
                        IconButton(
                            onClick = {
                                CyberSoundEngine.playTactileChime(context)
                                viewModel.setTab(NavigationTab.SETTINGS)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!hideBottomBar) {
                // 5 Bottom Navigation Items matching all screenshots
                NavigationBar(
                    containerColor = Color(0xFF050E18),
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        .border(1.dp, Color(0xFF0F243A), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        .testTag("main_bottom_nav_bar")
                ) {
                    val tabs = listOf(
                        Triple(NavigationTab.FACTORIES, "Factories", Icons.Default.GridView),
                        Triple(NavigationTab.STUDIOS, "Studios", Icons.Default.Movie),
                        Triple(NavigationTab.MASTER_TOOLS, "03 Master Tools", Icons.Default.AutoFixHigh),
                        Triple(NavigationTab.ASI_MATRIX, "ASI Matrix", Icons.Default.Hub),
                        Triple(NavigationTab.ASI_BOT, "03 ASI Bot", Icons.Default.AutoAwesome),
                        Triple(NavigationTab.VOICE_03_AI, "03 AI", Icons.Default.Mic)
                    )

                    tabs.forEach { (tab, label, icon) ->
                        val isSelected = currentTab == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                CyberSoundEngine.playTactileChime(context)
                                viewModel.setTab(tab)
                            },
                            icon = {
                                if (tab == NavigationTab.VOICE_03_AI) {
                                    // Special glowing circular rainbow icon for 03 AI
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .border(
                                                1.5.dp,
                                                Brush.sweepGradient(listOf(CyberPink, CyberYellow, CyberGreen, CyberCyan, CyberPink)),
                                                CircleShape
                                            )
                                            .background(if (isSelected) Color(0xFF0A3252) else Color(0xFF07243B)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.GraphicEq else Icons.Default.Mic,
                                            contentDescription = label,
                                            tint = if (isSelected) CyberCyan else Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else if (tab == NavigationTab.MASTER_TOOLS) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(
                                                1.5.dp,
                                                Brush.linearGradient(listOf(Color(0xFFEF4444), CyberCyan)),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .background(if (isSelected) Color(0xFF3F121D) else Color(0xFF141D2B)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (isSelected) Color(0xFFFCA5A5) else Color(0xFFE2E8F0),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) CyberCyan else Color(0xFF64748B),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = label,
                                    color = when {
                                        isSelected && tab == NavigationTab.MASTER_TOOLS -> Color(0xFFFCA5A5)
                                        isSelected -> CyberCyan
                                        else -> Color(0xFF64748B)
                                    },
                                    fontSize = 8.5.sp,
                                    lineHeight = 9.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = if (tab == NavigationTab.MASTER_TOOLS) Color(0xFF31101C) else Color(0xFF082740)
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (currentTab) {
                NavigationTab.FACTORIES -> FactoriesScreen(
                    viewModel = viewModel,
                    adViewModel = adViewModel,
                    paymentViewModel = paymentViewModel
                )
                NavigationTab.STUDIOS -> StudiosScreen(viewModel = viewModel, paymentViewModel = paymentViewModel)
                NavigationTab.MASTER_TOOLS -> MasterToolsScreen(viewModel = viewModel, paymentViewModel = paymentViewModel)
                NavigationTab.ASI_MATRIX -> ASIMatrixScreen(viewModel = viewModel)
                NavigationTab.ASI_BOT -> ASIBotScreen(viewModel = viewModel)
                NavigationTab.VOICE_03_AI -> Voice03AIScreen(viewModel = viewModel, onBack = { viewModel.navigateBack() })
                NavigationTab.SETTINGS -> SettingsScreen(viewModel = viewModel, paymentViewModel = paymentViewModel)
                NavigationTab.AI_AGENT -> AiAgentWorkspaceScreen(viewModel = viewModel, paymentViewModel = paymentViewModel)
            }

            // Floating Omniscient Orb FAB [0.3] in bottom right (Screenshots 4, 6 & 03 AI)
            if (!hideBottomBar && isQuickOrbActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 16.dp, end = 16.dp)
                        .size(54.dp)
                        .clip(CircleShape)
                        .border(
                            2.5.dp,
                            Brush.sweepGradient(listOf(CyberPink, CyberYellow, CyberGreen, CyberCyan, CyberPink)),
                            CircleShape
                        )
                        .background(Color(0xFF050811))
                        .clickable {
                            CyberSoundEngine.playQuantumPulse(context)
                            viewModel.toggleOmniscientOrbDialog(true)
                        }
                        .testTag("floating_omniscient_orb_fab"),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_03_global_asi),
                        contentDescription = "03 Omniscient Orb",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }
    }

    // Omniscient Orb Dialog (Screenshot 5)
    if (showOmniscientOrb) {
        OmniscientOrbDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.toggleOmniscientOrbDialog(false) }
        )
    }

    // CEO Retina Vault Dialog (Protected by Biometric / Device PIN Gate + FLAG_SECURE)
    if (showCeoDialog) {
        ProtectedSensitiveVaultHost(
            vaultKey = "ceo_retina_vault",
            title = "03 CEO Retina Vault",
            subtitle = "Verify fingerprint or device PIN to open CEO vault",
            lockEnabled = isBiometricVaultLockEnabled,
            authenticator = vaultAuthenticator,
            onCancel = { viewModel.toggleCeoDialog(false) }
        ) {
            CeoRetinaVaultDialog(
                viewModel = viewModel,
                onDismiss = { viewModel.toggleCeoDialog(false) }
            )
        }
    }

    // Sovereign VIP Pass Subscription Dialog
    if (showSubscriptionDialog) {
        SovereignSubscriptionDialog(
            viewModel = viewModel,
            paymentViewModel = paymentViewModel,
            onDismiss = { viewModel.toggleSubscriptionDialog(false) }
        )
    }

    // Direct Owner UPI Payout & Proof Hub Dialog (Verified Founder Only + Biometric Gate)
    if (showOwnerPayoutHub && paymentViewModel.isVerifiedFounder) {
        ProtectedSensitiveVaultHost(
            vaultKey = "owner_payout_hub",
            title = "CEO Bank UPI & Proof Approvals",
            subtitle = "Verify fingerprint or device PIN to access bank payout controls",
            lockEnabled = isBiometricVaultLockEnabled,
            authenticator = vaultAuthenticator,
            onCancel = { paymentViewModel.closeOwnerPayoutHub() }
        ) {
            OwnerPayoutHubDialog(
                paymentViewModel = paymentViewModel,
                onDismiss = { paymentViewModel.closeOwnerPayoutHub() }
            )
        }
    }

    // Telemetry Dialog (Screenshot 15)
    if (showTelemetry) {
        SystemTelemetryDialog(
            onDismiss = { viewModel.toggleTelemetryDialog(false) }
        )
    }

    // 108 Options Hub Dialog
    if (showOptionsHub) {
        OptionsHubDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.toggleOptionsHubDialog(false) }
        )
    }

    // Neural Vision HUD Scanner Dialog
    if (showVisionDialog) {
        NeuralVisionDialog(
            onDismiss = { viewModel.toggleNeuralVisionDialog(false) }
        )
    }

    // Mission Dispatcher Dialog
    if (showMissionDialog) {
        AutonomousMissionDispatcherDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.toggleMissionDispatcherDialog(false) }
        )
    }

    // Founder Certificate & Equity Ledger Dialog
    if (showFounderCertificate) {
        FounderCertificateDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.toggleFounderCertificateDialog(false) }
        )
    }

    // Live Market Terminal Dialog
    if (showLiveMarketTerminal) {
        LiveMarketTerminalDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.toggleLiveMarketTerminalDialog(false) }
        )
    }

    // Saved Deliverables & Export Vault Dialog
    if (showSavedDeliverables) {
        SavedDeliverablesDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.toggleSavedDeliverablesDialog(false) }
        )
    }

    if (showSatelliteDialog) {
        SatelliteConstellationDialog(onDismiss = { viewModel.toggleSatelliteDialog(false) })
    }

    if (showNeuralBciDialog) {
        NeuralBciDialog(viewModel = viewModel, onDismiss = { viewModel.toggleNeuralBciDialog(false) })
    }

    if (showWarRoomDialog) {
        WarRoomDialog(onDismiss = { viewModel.toggleWarRoomDialog(false) })
    }

    if (showSoundSynthesizerDialog) {
        SoundSynthesizerDialog(viewModel = viewModel, onDismiss = { viewModel.toggleSoundSynthesizerDialog(false) })
    }

    if (showGlobeDialog) {
        PlanetaryGlobeDialog(onDismiss = { viewModel.toggleGlobeDialog(false) })
    }

    if (showSupremacyMatrixDialog) {
        SupremacyMatrixDialog(viewModel = viewModel, onDismiss = { viewModel.toggleSupremacyMatrixDialog(false) })
    }

    if (showBiometricVaultDialog) {
        ProtectedSensitiveVaultHost(
            vaultKey = "biometric_vault",
            title = "03 Biometric Sovereign Vault",
            subtitle = "Verify fingerprint or device PIN to unlock vault",
            lockEnabled = isBiometricVaultLockEnabled,
            authenticator = vaultAuthenticator,
            onCancel = { viewModel.toggleBiometricVaultDialog(false) }
        ) {
            CeoRetinaVaultDialog(viewModel = viewModel, onDismiss = { viewModel.toggleBiometricVaultDialog(false) })
        }
    }

    if (showSecurityAuditDialog) {
        SovereignShieldAuditDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.toggleSecurityAuditDialog(false) }
        )
    }

    if (showEmergencySosDialog) {
        EmergencySosBeaconDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.toggleEmergencySosDialog(false) }
        )
    }

    // 03 AdExchange Paid Sponsored Ads Dialog
    if (showAdExchange) {
        AdExchangeDialog(
            asiViewModel = viewModel,
            adViewModel = adViewModel,
            paymentViewModel = paymentViewModel,
            onDismiss = { adViewModel.closeAdExchange() }
        )
    }

    val currentVipTier by viewModel.currentSubscriptionTier.collectAsState()
    val unlockedProTools by paymentViewModel.unlockedProToolKeys.collectAsState()
    val isFounderUser = paymentViewModel.isVerifiedFounder

    // Studio Modals (Photo / Video / Generic) — Globally Protected by VIP Policy (no Orb/Hub bypass)
    if (showPhotoEditor || activeStudioModal?.id == "photo_studio") {
        val photoAllowed = MasterToolAccessPolicy.isToolUnlocked("photo_studio", currentVipTier, unlockedProTools, isFounderUser)
        if (photoAllowed) {
            ProPhotoStudioDialog(
                viewModel = viewModel,
                initialTool = initialPhotoTool,
                onDismiss = {
                    viewModel.togglePhotoEditorDialog(false)
                    viewModel.closeStudioModal()
                }
            )
        } else {
            MasterToolAccessPolicy.specForTool("photo_studio")?.let { spec ->
                MasterToolUnlockDialog(
                    spec = spec,
                    viewModel = viewModel,
                    paymentViewModel = paymentViewModel,
                    onUnlockedAndOpenTool = { /* Auto-recomposes into ProPhotoStudioDialog once unlocked */ },
                    onDismiss = {
                        viewModel.togglePhotoEditorDialog(false)
                        viewModel.closeStudioModal()
                    }
                )
            }
        }
    } else if (showVideoEditor || activeStudioModal?.id == "video_studio") {
        val videoAllowed = MasterToolAccessPolicy.isToolUnlocked("video_studio", currentVipTier, unlockedProTools, isFounderUser)
        if (videoAllowed) {
            ProVideoStudioDialog(
                viewModel = viewModel,
                initialTool = initialVideoTool,
                onDismiss = {
                    viewModel.toggleVideoEditorDialog(false)
                    viewModel.closeStudioModal()
                }
            )
        } else {
            MasterToolAccessPolicy.specForTool("video_studio")?.let { spec ->
                MasterToolUnlockDialog(
                    spec = spec,
                    viewModel = viewModel,
                    paymentViewModel = paymentViewModel,
                    onUnlockedAndOpenTool = { /* Auto-recomposes into ProVideoStudioDialog once unlocked */ },
                    onDismiss = {
                        viewModel.toggleVideoEditorDialog(false)
                        viewModel.closeStudioModal()
                    }
                )
            }
        }
    } else if (activeStudioModal != null) {
        val modalFactory = activeStudioModal!!
        val modalAllowed = MasterToolAccessPolicy.isToolUnlocked(modalFactory.id, currentVipTier, unlockedProTools, isFounderUser)
        if (modalAllowed) {
            if (modalFactory.id in sensitiveStudioVaultIds) {
                ProtectedSensitiveVaultHost(
                    vaultKey = modalFactory.id,
                    title = modalFactory.title,
                    subtitle = "Verify fingerprint or device PIN to access secret vault",
                    lockEnabled = isBiometricVaultLockEnabled,
                    authenticator = vaultAuthenticator,
                    onCancel = { viewModel.closeStudioModal() }
                ) {
                    GenericStudioModal(
                        factory = modalFactory,
                        viewModel = viewModel,
                        onDismiss = { viewModel.closeStudioModal() }
                    )
                }
            } else {
                GenericStudioModal(
                    factory = modalFactory,
                    viewModel = viewModel,
                    onDismiss = { viewModel.closeStudioModal() }
                )
            }
        } else {
            MasterToolAccessPolicy.specForTool(modalFactory.id)?.let { spec ->
                MasterToolUnlockDialog(
                    spec = spec,
                    viewModel = viewModel,
                    paymentViewModel = paymentViewModel,
                    onUnlockedAndOpenTool = { /* Auto-recomposes into GenericStudioModal once unlocked */ },
                    onDismiss = { viewModel.closeStudioModal() }
                )
            }
        }
    }
}

@Composable
private fun ProtectedSensitiveVaultHost(
    vaultKey: String,
    title: String,
    subtitle: String,
    lockEnabled: Boolean,
    authenticator: com.example.util.SensitiveVaultAuthenticator,
    onCancel: () -> Unit,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val requiresLock = remember(context, lockEnabled) {
        lockEnabled && BiometricSecurityGuard.isDeviceLockConfigured(context)
    }
    var unlocked by remember(vaultKey, requiresLock) { mutableStateOf(!requiresLock) }
    var authError by remember(vaultKey) { mutableStateOf<String?>(null) }

    LaunchedEffect(vaultKey, requiresLock) {
        if (requiresLock && !unlocked) {
            authError = null
            authenticator.authenticate(
                title = title,
                subtitle = subtitle,
                onSuccess = { unlocked = true },
                onFailure = { err -> authError = err }
            )
        }
    }

    if (unlocked) {
        content()
    } else {
        Dialog(
            onDismissRequest = onCancel,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.90f))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.5.dp, CyberCyan, RoundedCornerShape(20.dp))
                        .testTag("sensitive_vault_biometric_gate"),
                    color = Color(0xFF071322)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(CyberCyan.copy(alpha = 0.14f))
                                .border(1.5.dp, CyberCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = "Biometric Verification Required",
                                tint = CyberCyan,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = subtitle,
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        if (!authError.isNullOrBlank()) {
                            Text(
                                text = authError!!,
                                color = Color(0xFFFCA5A5),
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                        Button(
                            onClick = {
                                authError = null
                                authenticator.authenticate(
                                    title = title,
                                    subtitle = subtitle,
                                    onSuccess = { unlocked = true },
                                    onFailure = { err -> authError = err }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("vault_unlock_retry_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Verify Fingerprint / Device PIN", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancel", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogWrapper(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CyberBackground)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    content()
                }
            }
        }
    }
}
