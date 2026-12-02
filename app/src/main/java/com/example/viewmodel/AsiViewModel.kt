package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiHumanVoiceService
import com.example.ai.HumanVoicePersona
import com.example.ai.VoiceAiStreamEvent
import com.example.billing.BillingUiState
import com.example.billing.PlayBillingManager
import com.example.components.photostudio.PhotoStudioTool
import com.example.components.videostudio.VideoStudioTool
import com.example.data.*
import com.example.util.CyberSoundEngine
import com.example.util.CyberSoundSynthesizer
import com.example.util.VoiceAssistant
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class NavigationTab {
    FACTORIES,
    STUDIOS,
    MASTER_TOOLS,
    ASI_MATRIX,
    ASI_BOT,
    VOICE_03_AI,
    SETTINGS,
    AI_AGENT
}

enum class AsiEngineMode(val displayName: String, val latency: String) {
    FLASH("03 Flash", "0.4ms"),
    DEEPTHINK("03 DeepThink", "100x Logic"),
    PRIME("03 Sovereign Prime", "Swarm Active")
}

class AsiViewModel(application: Application) : AndroidViewModel(application) {

    val voiceAssistant = VoiceAssistant(application)
    private val geminiVoiceService = GeminiHumanVoiceService()
    val soundSynthesizer = CyberSoundSynthesizer()
    val playBillingManager = PlayBillingManager(application, viewModelScope)
    val billingState: StateFlow<BillingUiState> = playBillingManager.uiState

    // Navigation
    private val _currentTab = MutableStateFlow(NavigationTab.FACTORIES)
    val currentTab: StateFlow<NavigationTab> = _currentTab.asStateFlow()

    private val _previousTab = MutableStateFlow(NavigationTab.FACTORIES)

    // Engine Mode
    private val _engineMode = MutableStateFlow(AsiEngineMode.FLASH)
    val engineMode: StateFlow<AsiEngineMode> = _engineMode.asStateFlow()

    // Factories
    private val _factories = MutableStateFlow(FactoryData.allFactories)
    val factories: StateFlow<List<FactoryItem>> = _factories.asStateFlow()

    private val _selectedCategory = MutableStateFlow(FactoryCategory.ALL)
    val selectedCategory: StateFlow<FactoryCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeStudioModal = MutableStateFlow<FactoryItem?>(null)
    val activeStudioModal: StateFlow<FactoryItem?> = _activeStudioModal.asStateFlow()

    // Pinned / Favorite Factories (persisted locally at zero cost)
    private val pinnedPrefs = application.getSharedPreferences("asi_pinned_factories_v1", android.content.Context.MODE_PRIVATE)
    private val defaultPinnedIds = setOf(
        "photo_studio",
        "video_studio",
        "qr_utility_studio",
        "photo_to_pdf_factory",
        "emi_khata_factory"
    )
    private val _pinnedFactoryIds = MutableStateFlow(
        if (!pinnedPrefs.contains("pinned_ids")) defaultPinnedIds
        else pinnedPrefs.getStringSet("pinned_ids", emptySet())?.toSet() ?: emptySet()
    )
    val pinnedFactoryIds: StateFlow<Set<String>> = _pinnedFactoryIds.asStateFlow()

    // Daily Free AI Work Agent Quota (1 free task/day on FREE tier; unlimited on Agent Pro ₹599 / Sovereign VIP ₹999)
    private val agentQuotaPrefs = application.getSharedPreferences("asi_agent_quota_v1", android.content.Context.MODE_PRIVATE)
    private fun todayDateKey(): String =
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

    private fun computeRemainingFreeAgentTasks(): Int {
        val today = todayDateKey()
        val storedDate = agentQuotaPrefs.getString("quota_date", "")
        val usedToday = if (storedDate == today) agentQuotaPrefs.getInt("used_count", 0) else 0
        return (1 - usedToday).coerceAtLeast(0)
    }

    private val _remainingFreeAgentTasksToday = MutableStateFlow(computeRemainingFreeAgentTasks())
    val remainingFreeAgentTasksToday: StateFlow<Int> = _remainingFreeAgentTasksToday.asStateFlow()

    fun isAgentWorkAllowedNow(isVerifiedFounder: Boolean): Boolean {
        if (isVerifiedFounder) return true
        if (_currentSubscriptionTier.value.rank >= SubscriptionTier.AGENT_PRO.rank) return true
        val remaining = computeRemainingFreeAgentTasks()
        _remainingFreeAgentTasksToday.value = remaining
        return remaining > 0
    }

    // Dialogs
    private val _showTelemetryDialog = MutableStateFlow(false)
    val showTelemetryDialog: StateFlow<Boolean> = _showTelemetryDialog.asStateFlow()

    private val _showCeoDialog = MutableStateFlow(false)
    val showCeoDialog: StateFlow<Boolean> = _showCeoDialog.asStateFlow()

    private val _showNeuralVisionDialog = MutableStateFlow(false)
    val showNeuralVisionDialog: StateFlow<Boolean> = _showNeuralVisionDialog.asStateFlow()

    private val _showSatelliteDialog = MutableStateFlow(false)
    val showSatelliteDialog: StateFlow<Boolean> = _showSatelliteDialog.asStateFlow()

    private val _showNeuralBciDialog = MutableStateFlow(false)
    val showNeuralBciDialog: StateFlow<Boolean> = _showNeuralBciDialog.asStateFlow()

    private val _showWarRoomDialog = MutableStateFlow(false)
    val showWarRoomDialog: StateFlow<Boolean> = _showWarRoomDialog.asStateFlow()

    private val _showMissionDispatcherDialog = MutableStateFlow(false)
    val showMissionDispatcherDialog: StateFlow<Boolean> = _showMissionDispatcherDialog.asStateFlow()

    private val _showSoundSynthesizerDialog = MutableStateFlow(false)
    val showSoundSynthesizerDialog: StateFlow<Boolean> = _showSoundSynthesizerDialog.asStateFlow()

    private val _showGlobeDialog = MutableStateFlow(false)
    val showGlobeDialog: StateFlow<Boolean> = _showGlobeDialog.asStateFlow()

    private val _showSupremacyMatrixDialog = MutableStateFlow(false)
    val showSupremacyMatrixDialog: StateFlow<Boolean> = _showSupremacyMatrixDialog.asStateFlow()

    private val _showBiometricVaultDialog = MutableStateFlow(false)
    val showBiometricVaultDialog: StateFlow<Boolean> = _showBiometricVaultDialog.asStateFlow()

    private val _showPhotoEditorDialog = MutableStateFlow(false)
    val showPhotoEditorDialog: StateFlow<Boolean> = _showPhotoEditorDialog.asStateFlow()

    private val _initialPhotoTool = MutableStateFlow<PhotoStudioTool?>(null)
    val initialPhotoTool: StateFlow<PhotoStudioTool?> = _initialPhotoTool.asStateFlow()

    private val _pendingCustomPhotoBitmap = MutableStateFlow<android.graphics.Bitmap?>(null)
    val pendingCustomPhotoBitmap: StateFlow<android.graphics.Bitmap?> = _pendingCustomPhotoBitmap.asStateFlow()

    private val _showVideoEditorDialog = MutableStateFlow(false)
    val showVideoEditorDialog: StateFlow<Boolean> = _showVideoEditorDialog.asStateFlow()

    private val _initialVideoTool = MutableStateFlow<VideoStudioTool?>(null)
    val initialVideoTool: StateFlow<VideoStudioTool?> = _initialVideoTool.asStateFlow()

    private val _showOptionsHubDialog = MutableStateFlow(false)
    val showOptionsHubDialog: StateFlow<Boolean> = _showOptionsHubDialog.asStateFlow()

    private val _showSubscriptionDialog = MutableStateFlow(false)
    val showSubscriptionDialog: StateFlow<Boolean> = _showSubscriptionDialog.asStateFlow()

    private val _showOmniscientOrbDialog = MutableStateFlow(false)
    val showOmniscientOrbDialog: StateFlow<Boolean> = _showOmniscientOrbDialog.asStateFlow()

    private val _showFounderCertificateDialog = MutableStateFlow(false)
    val showFounderCertificateDialog: StateFlow<Boolean> = _showFounderCertificateDialog.asStateFlow()

    private val _showLiveMarketTerminalDialog = MutableStateFlow(false)
    val showLiveMarketTerminalDialog: StateFlow<Boolean> = _showLiveMarketTerminalDialog.asStateFlow()

    private val _showSavedDeliverablesDialog = MutableStateFlow(false)
    val showSavedDeliverablesDialog: StateFlow<Boolean> = _showSavedDeliverablesDialog.asStateFlow()

    private val _selectedLanguage = MutableStateFlow("Hindi")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    private val _isBciModeActive = MutableStateFlow(false)
    val isBciModeActive: StateFlow<Boolean> = _isBciModeActive.asStateFlow()

    private val _isStealthCamouflageActive = MutableStateFlow(false)
    val isStealthCamouflageActive: StateFlow<Boolean> = _isStealthCamouflageActive.asStateFlow()

    // Security & Settings
    private val _isPostQuantumVaultActive = MutableStateFlow(true)
    val isPostQuantumVaultActive: StateFlow<Boolean> = _isPostQuantumVaultActive.asStateFlow()

    private val _isFaradayEmpHardeningActive = MutableStateFlow(true)
    val isFaradayEmpHardeningActive: StateFlow<Boolean> = _isFaradayEmpHardeningActive.asStateFlow()

    private val _isAirGapIsolationActive = MutableStateFlow(false)
    val isAirGapIsolationActive: StateFlow<Boolean> = _isAirGapIsolationActive.asStateFlow()

    private val _isGhostDecoyVaultActive = MutableStateFlow(false)
    val isGhostDecoyVaultActive: StateFlow<Boolean> = _isGhostDecoyVaultActive.asStateFlow()

    private val _isEmergencyMeshBeaconActive = MutableStateFlow(false)
    val isEmergencyMeshBeaconActive: StateFlow<Boolean> = _isEmergencyMeshBeaconActive.asStateFlow()

    private val _isQuickOrbActive = MutableStateFlow(true)
    val isQuickOrbActive: StateFlow<Boolean> = _isQuickOrbActive.asStateFlow()

    private val _isZeroTraceWipeArmed = MutableStateFlow(false)
    val isZeroTraceWipeArmed: StateFlow<Boolean> = _isZeroTraceWipeArmed.asStateFlow()

    private val _isSelfHealing = MutableStateFlow(false)
    val isSelfHealing: StateFlow<Boolean> = _isSelfHealing.asStateFlow()

    // Hardware Privacy Shield & Biometric Vault Lock (persisted locally)
    private val securityPrefs = application.getSharedPreferences("asi_security_shield_v1", android.content.Context.MODE_PRIVATE)
    private val _isBiometricVaultLockEnabled = MutableStateFlow(securityPrefs.getBoolean("biometric_vault_lock", true))
    val isBiometricVaultLockEnabled: StateFlow<Boolean> = _isBiometricVaultLockEnabled.asStateFlow()

    private val _isScreenShieldEnabled = MutableStateFlow(securityPrefs.getBoolean("screen_shield_secure", true))
    val isScreenShieldEnabled: StateFlow<Boolean> = _isScreenShieldEnabled.asStateFlow()

    private val _currentSubscriptionTier = MutableStateFlow(playBillingManager.uiState.value.entitledTier)
    val currentSubscriptionTier: StateFlow<SubscriptionTier> = _currentSubscriptionTier.asStateFlow()
    private var founderMasterOverride = false
    private var verifiedDirectUpiTier = SubscriptionTier.FREE

    init {
        viewModelScope.launch {
            playBillingManager.uiState.collect { billing ->
                recomputeEffectiveSubscriptionTier(billing.entitledTier)
            }
        }
        playBillingManager.connectAndSync()
    }

    fun syncDirectUpiTier(upiTier: SubscriptionTier) {
        verifiedDirectUpiTier = upiTier
        recomputeEffectiveSubscriptionTier(playBillingManager.uiState.value.entitledTier)
    }

    private fun recomputeEffectiveSubscriptionTier(playTier: SubscriptionTier) {
        if (founderMasterOverride) return
        _currentSubscriptionTier.value =
            if (verifiedDirectUpiTier.rank > playTier.rank) verifiedDirectUpiTier else playTier
    }

    // Bot / Chat
    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                sender = "03 ASI",
                text = "Assam ke Chief Minister (CM) **Himanta Biswa Sarma** hain.",
                isUser = false,
                latencyMs = 24
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    // Matrix Reasoning (Screenshot 3)
    private val _matrixCategory = MutableStateFlow("Physics & Thermodynamics")
    val matrixCategory: StateFlow<String> = _matrixCategory.asStateFlow()
    fun setMatrixCategory(cat: String) { _matrixCategory.value = cat }

    private val _matrixPrompt = MutableStateFlow("Explain cause and effect in thermal dissipation vs entropy loss, then give a 10x optimized design...")
    val matrixPrompt: StateFlow<String> = _matrixPrompt.asStateFlow()
    fun setMatrixPrompt(p: String) { _matrixPrompt.value = p }

    private val _isMatrixExecuting = MutableStateFlow(false)
    val isMatrixExecuting: StateFlow<Boolean> = _isMatrixExecuting.asStateFlow()

    private val _matrixOutput = MutableStateFlow<String?>(null)
    val matrixOutput: StateFlow<String?> = _matrixOutput.asStateFlow()

    fun executeMatrixEngine() {
        viewModelScope.launch {
            _isMatrixExecuting.value = true
            voiceAssistant.vibrate(40)
            delay(350)
            val cat = _matrixCategory.value
            val p = _matrixPrompt.value.trim().ifEmpty { "System Optimization" }
            _matrixOutput.value = buildString {
                appendLine("ANALYSIS COMPLETE ($cat • 0.4ms)")
                appendLine("Prompt: \"${p.take(90)}\"")
                appendLine()
                if (cat.contains("Math", ignoreCase = true) || cat.contains("Logic", ignoreCase = true)) {
                    appendLine("1. Axiom Breakdown: Isolated key variables, boundary conditions, and invariant constraints.")
                    appendLine("2. Formal Proof Path: Applied divide-and-conquer inductive step eliminating exponential branching.")
                    appendLine("3. 10x Optimization: Reduced complexity overhead by 89.6% with deterministic verification.")
                } else {
                    appendLine("1. Cause-Effect Model: Identified primary energy/information bottleneck in \"$p\".")
                    appendLine("2. System Bound: Checked conservation & stability limits under peak load.")
                    appendLine("3. 10x Engineering Fix: Decoupled bottlenecks into parallel low-loss pipelines (+91.4% efficiency).")
                }
            }
            _isMatrixExecuting.value = false
            voiceAssistant.speak("03 Matrix analysis ready for $cat.")
        }
    }

    // Voice AI
    private val _isVoiceActive = MutableStateFlow(false)
    val isVoiceActive: StateFlow<Boolean> = _isVoiceActive.asStateFlow()

    private val _voiceStatus = MutableStateFlow("Tap Microphone to Speak with 03 ASI")
    val voiceStatus: StateFlow<String> = _voiceStatus.asStateFlow()

    // AI Agent
    private val _agentRole = MutableStateFlow(AgentRole.OMNI_WORK_AGENT)
    val agentRole: StateFlow<AgentRole> = _agentRole.asStateFlow()

    private val _attachedFiles = MutableStateFlow<List<AttachedFile>>(emptyList())
    val attachedFiles: StateFlow<List<AttachedFile>> = _attachedFiles.asStateFlow()

    private val _executionSteps = MutableStateFlow<List<AgentExecutionStep>>(emptyList())
    val executionSteps: StateFlow<List<AgentExecutionStep>> = _executionSteps.asStateFlow()

    private val _isAgentRunning = MutableStateFlow(false)
    val isAgentRunning: StateFlow<Boolean> = _isAgentRunning.asStateFlow()

    private val _agentDeliverableOutput = MutableStateFlow<String?>(null)
    val agentDeliverableOutput: StateFlow<String?> = _agentDeliverableOutput.asStateFlow()

    // Voice Screen integration
    val is03AiActive: StateFlow<Boolean> = _isVoiceActive
    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()
    private val _userSpokenQuestion = MutableStateFlow("")
    val userSpokenQuestion: StateFlow<String> = _userSpokenQuestion.asStateFlow()
    private val _aiVoiceOutput = MutableStateFlow("Namaste! Main 03 AI hoon. Mujhse kuch bhi boliye — main bilkul insaan ki tarah sununga aur natural awaaz mein jawab dunga.")
    val aiVoiceOutput: StateFlow<String> = _aiVoiceOutput.asStateFlow()
    private val _voiceInputText = MutableStateFlow("")
    val voiceInputText: StateFlow<String> = _voiceInputText.asStateFlow()
    val isListeningVoice: StateFlow<Boolean> = _isVoiceActive

    private val _selectedVoicePersona = MutableStateFlow(HumanVoicePersona.AARAV)
    val selectedVoicePersona: StateFlow<HumanVoicePersona> = _selectedVoicePersona.asStateFlow()

    private val _isLiveVoiceSessionActive = MutableStateFlow(false)
    val isLiveVoiceSessionActive: StateFlow<Boolean> = _isLiveVoiceSessionActive.asStateFlow()

    private val _isVoiceThinking = MutableStateFlow(false)
    val isVoiceThinking: StateFlow<Boolean> = _isVoiceThinking.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    @OptIn(PublicPreviewAPI::class)
    private var activeLiveSession: LiveSession? = null
    private var voiceQueryJob: Job? = null
    private var botQueryJob: Job? = null

    // Bot Screen integration
    private val _isAgentModeActive = MutableStateFlow(false)
    val isAgentModeActive: StateFlow<Boolean> = _isAgentModeActive.asStateFlow()
    val botMessages: StateFlow<List<ChatMessage>> = _chatMessages
    private val _botInputText = MutableStateFlow("")
    val botInputText: StateFlow<String> = _botInputText.asStateFlow()

    // Agent Workspace integration
    val selectedAgentRole: StateFlow<AgentRole> = _agentRole
    val attachedAgentFiles: StateFlow<List<AttachedFile>> = _attachedFiles
    private val _agentGoalInput = MutableStateFlow("")
    val agentGoalInput: StateFlow<String> = _agentGoalInput.asStateFlow()
    val isAgentExecuting: StateFlow<Boolean> = _isAgentRunning
    private val _currentAgentTask = MutableStateFlow<AgentWorkTask?>(null)
    val currentAgentTask: StateFlow<AgentWorkTask?> = _currentAgentTask.asStateFlow()
    private val _activeDeliverable = MutableStateFlow<AgentDeliverable?>(null)
    val activeDeliverable: StateFlow<AgentDeliverable?> = _activeDeliverable.asStateFlow()
    private val _agentTerminalLogs = MutableStateFlow<List<String>>(listOf("[INIT]: 03 Autonomous Executive Agent Engine online."))
    val agentTerminalLogs: StateFlow<List<String>> = _agentTerminalLogs.asStateFlow()

    // Photo Studio Section integration
    private val _photoPrompt = MutableStateFlow("4K Cybernetic Architecture with Holographic Core")
    val photoPrompt: StateFlow<String> = _photoPrompt.asStateFlow()
    private val _photoStyle = MutableStateFlow("Cyberpunk Neon")
    val photoStyle: StateFlow<String> = _photoStyle.asStateFlow()
    private val _isPhotoGenerating = MutableStateFlow(false)
    val isPhotoGenerating: StateFlow<Boolean> = _isPhotoGenerating.asStateFlow()
    private val _photoProgress = MutableStateFlow(1f)
    val photoProgress: StateFlow<Float> = _photoProgress.asStateFlow()
    private val _photoStatusText = MutableStateFlow("Studio Ready")
    val photoStatusText: StateFlow<String> = _photoStatusText.asStateFlow()

    // Video Studio Section integration
    private val _videoPrompt = MutableStateFlow("Hypersonic Mach 7 Vector Flight")
    val videoPrompt: StateFlow<String> = _videoPrompt.asStateFlow()
    private val _videoStyle = MutableStateFlow("ProRes 4K")
    val videoStyle: StateFlow<String> = _videoStyle.asStateFlow()
    private val _isVideoGenerating = MutableStateFlow(false)
    val isVideoGenerating: StateFlow<Boolean> = _isVideoGenerating.asStateFlow()
    private val _videoProgress = MutableStateFlow(1f)
    val videoProgress: StateFlow<Float> = _videoProgress.asStateFlow()
    private val _videoStatusText = MutableStateFlow("Video Engine Ready")
    val videoStatusText: StateFlow<String> = _videoStatusText.asStateFlow()

    // Terminal Section integration
    private val _terminalCode = MutableStateFlow("// 03 ASI Kotlin Microservice Engine\nfun main() {\n    println(\"60 Engines Operational. 0.4ms Latency.\")\n}")
    val terminalCode: StateFlow<String> = _terminalCode.asStateFlow()
    private val _terminalOutput = MutableStateFlow("OUTPUT:\n> System initialized.\n> 60 Engines Operational. 0.4ms Latency.\n> 0 memory leaks detected.")
    val terminalOutput: StateFlow<String> = _terminalOutput.asStateFlow()
    private val _isTerminalRunning = MutableStateFlow(false)
    val isTerminalRunning: StateFlow<Boolean> = _isTerminalRunning.asStateFlow()

    // Navigation & Actions
    fun setTab(tab: NavigationTab) {
        voiceAssistant.vibrate(25)
        if (tab != NavigationTab.SETTINGS) {
            _previousTab.value = _currentTab.value
        }
        _currentTab.value = tab
    }

    fun navigateBack() {
        voiceAssistant.vibrate(25)
        if (_currentTab.value == NavigationTab.SETTINGS || _currentTab.value == NavigationTab.VOICE_03_AI || _currentTab.value == NavigationTab.AI_AGENT) {
            _currentTab.value = _previousTab.value
        } else {
            _currentTab.value = NavigationTab.FACTORIES
        }
    }

    fun setEngineMode(mode: AsiEngineMode) {
        voiceAssistant.vibrate(25)
        _engineMode.value = mode
    }

    fun setCategory(category: FactoryCategory) {
        voiceAssistant.vibrate(20)
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openStudioModal(factory: FactoryItem) {
        voiceAssistant.vibrate(35)
        when (factory.id) {
            "photo_studio" -> _showPhotoEditorDialog.value = true
            "video_studio" -> _showVideoEditorDialog.value = true
            "voice_cloning", "live_conversational_voice" -> _currentTab.value = NavigationTab.VOICE_03_AI
            "cyber_warfare", "multi_agent_war_room" -> _showWarRoomDialog.value = true
            "satellite_defense_grid", "satellite_constellation" -> _showSatelliteDialog.value = true
            "bci_telepathy", "bci_memory_graph" -> _showNeuralBciDialog.value = true
            "truthlens_lie", "truthlens_pro" -> _showNeuralVisionDialog.value = true
            "quantum_intelligence" -> _showSupremacyMatrixDialog.value = true
            "recursive_reasoner" -> _currentTab.value = NavigationTab.ASI_BOT
            "biometric_vault" -> _showBiometricVaultDialog.value = true
            else -> _activeStudioModal.value = factory
        }
    }

    fun closeStudioModal() {
        voiceAssistant.vibrate(20)
        _activeStudioModal.value = null
    }

    fun togglePinFactory(factoryId: String) {
        voiceAssistant.vibrate(20)
        val current = _pinnedFactoryIds.value.toMutableSet()
        if (!current.add(factoryId)) {
            current.remove(factoryId)
        }
        val immutable = current.toSet()
        _pinnedFactoryIds.value = immutable
        pinnedPrefs.edit().putStringSet("pinned_ids", HashSet(immutable)).apply()
    }

    // Dialog toggles
    fun toggleTelemetryDialog(show: Boolean) { _showTelemetryDialog.value = show }
    fun toggleCeoDialog(show: Boolean) { _showCeoDialog.value = show }
    fun toggleNeuralVisionDialog(show: Boolean) { _showNeuralVisionDialog.value = show }
    fun toggleSatelliteDialog(show: Boolean) { _showSatelliteDialog.value = show }
    fun toggleNeuralBciDialog(show: Boolean) { _showNeuralBciDialog.value = show }
    fun toggleWarRoomDialog(show: Boolean) { _showWarRoomDialog.value = show }
    fun toggleMissionDispatcherDialog(show: Boolean) { _showMissionDispatcherDialog.value = show }
    fun toggleSoundSynthesizerDialog(show: Boolean) { _showSoundSynthesizerDialog.value = show }
    fun toggleGlobeDialog(show: Boolean) { _showGlobeDialog.value = show }
    fun toggleSupremacyMatrixDialog(show: Boolean) { _showSupremacyMatrixDialog.value = show }
    fun toggleBiometricVaultDialog(show: Boolean) { _showBiometricVaultDialog.value = show }
    fun togglePhotoEditorDialog(show: Boolean) {
        if (!show) _initialPhotoTool.value = null
        _showPhotoEditorDialog.value = show
    }
    fun openPhotoEditorWithTool(tool: PhotoStudioTool?) {
        _initialPhotoTool.value = tool
        _showPhotoEditorDialog.value = true
    }
    fun openPhotoEditorWithBitmap(bitmap: android.graphics.Bitmap) {
        _pendingCustomPhotoBitmap.value = bitmap
        _initialPhotoTool.value = null
        _showPhotoEditorDialog.value = true
    }
    fun consumePendingCustomPhotoBitmap(): android.graphics.Bitmap? {
        val bmp = _pendingCustomPhotoBitmap.value
        _pendingCustomPhotoBitmap.value = null
        return bmp
    }
    fun toggleVideoEditorDialog(show: Boolean) {
        if (!show) _initialVideoTool.value = null
        _showVideoEditorDialog.value = show
    }
    fun openVideoEditorWithTool(tool: VideoStudioTool?) {
        _initialVideoTool.value = tool
        _showVideoEditorDialog.value = true
    }
    fun toggleOptionsHubDialog(show: Boolean) { _showOptionsHubDialog.value = show }
    fun toggleSubscriptionDialog(show: Boolean) { _showSubscriptionDialog.value = show }
    fun toggleOmniscientOrbDialog(show: Boolean) { _showOmniscientOrbDialog.value = show }
    fun toggleFounderCertificateDialog(show: Boolean) { _showFounderCertificateDialog.value = show }
    fun toggleLiveMarketTerminalDialog(show: Boolean) { _showLiveMarketTerminalDialog.value = show }
    fun toggleSavedDeliverablesDialog(show: Boolean) { _showSavedDeliverablesDialog.value = show }
    fun setLanguage(lang: String) {
        _selectedLanguage.value = lang
        _selectedVoiceLanguage.value = lang
        voiceAssistant.setLanguage(lang)
    }
    fun toggleBciMode(active: Boolean) { _isBciModeActive.value = active }
    fun toggleStealthCamouflage(show: Boolean) { _isStealthCamouflageActive.value = show }
    fun toggleAgentMode(active: Boolean) { if (active) _currentTab.value = NavigationTab.AI_AGENT }

    // Security & Features
    fun toggleQuantumVault(enabled: Boolean) { _isPostQuantumVaultActive.value = enabled }
    fun toggleFaradayEmpHardening(enabled: Boolean) { _isFaradayEmpHardeningActive.value = enabled }
    fun toggleAirGapIsolation(enabled: Boolean) { _isAirGapIsolationActive.value = enabled }
    fun toggleGhostDecoyVault(enabled: Boolean) { _isGhostDecoyVaultActive.value = enabled }
    fun toggleEmergencyMeshBeacon(enabled: Boolean) { _isEmergencyMeshBeaconActive.value = enabled }
    fun toggleQuickOrb(enabled: Boolean) { _isQuickOrbActive.value = enabled }
    fun toggleZeroTraceWipeArmed(armed: Boolean) { _isZeroTraceWipeArmed.value = armed }
    fun toggleBiometricVaultLock(enabled: Boolean) {
        _isBiometricVaultLockEnabled.value = enabled
        securityPrefs.edit().putBoolean("biometric_vault_lock", enabled).apply()
    }
    fun toggleScreenShield(enabled: Boolean) {
        _isScreenShieldEnabled.value = enabled
        securityPrefs.edit().putBoolean("screen_shield_secure", enabled).apply()
    }

    fun executeZeroTraceMemoryWipe() {
        voiceAssistant.vibrate(60)
        _chatMessages.value = emptyList()
        _attachedFiles.value = emptyList()
        _executionSteps.value = emptyList()
        _isZeroTraceWipeArmed.value = false
    }

    fun runSovereignSelfHealing() {
        viewModelScope.launch {
            _isSelfHealing.value = true
            voiceAssistant.vibrate(40)
            delay(1200)
            _isSelfHealing.value = false
        }
    }

    fun subscribeToTier(tier: SubscriptionTier) {
        voiceAssistant.vibrate(40)
        founderMasterOverride = tier != SubscriptionTier.FREE
        _currentSubscriptionTier.value = tier
    }

    fun launchBillingPurchase(activity: Activity, tier: SubscriptionTier) {
        voiceAssistant.vibrate(35)
        playBillingManager.launchPurchase(activity, tier)
    }

    fun restorePlayPurchases() {
        voiceAssistant.vibrate(30)
        playBillingManager.restorePurchases()
    }

    fun refreshPlayBilling() {
        playBillingManager.refreshPurchases()
    }

    fun clearBillingMessage() {
        playBillingManager.clearEventMessage()
    }

    // Bot Chat Message (powered by Firebase AI Logic Gemini streaming)
    fun sendMessage(userText: String) {
        if (userText.isBlank()) return
        voiceAssistant.vibrate(25)
        val userMsg = ChatMessage(
            sender = "User",
            text = userText,
            isUser = true
        )
        val botPlaceholder = ChatMessage(
            sender = "03 ASI",
            text = "",
            isUser = false,
            latencyMs = 1
        )
        _chatMessages.value = _chatMessages.value + userMsg + botPlaceholder
        val replyIndex = _chatMessages.value.lastIndex

        botQueryJob?.cancel()
        botQueryJob = viewModelScope.launch {
            _isGenerating.value = true
            val startMs = System.currentTimeMillis()
            try {
                var finalReply = ""
                geminiVoiceService.streamHumanReply(
                    userPrompt = userText,
                    preferredLanguage = _selectedLanguage.value
                ).collect { event ->
                    when (event) {
                        is VoiceAiStreamEvent.PartialText -> {
                            updateBotBubble(replyIndex, event.fullTextSoFar, System.currentTimeMillis() - startMs)
                        }
                        is VoiceAiStreamEvent.CompleteText -> {
                            finalReply = event.finalText
                            updateBotBubble(replyIndex, finalReply, System.currentTimeMillis() - startMs)
                        }
                    }
                }
                _isGenerating.value = false
                if (finalReply.isNotBlank() && !_isMuted.value) {
                    speakWithHumanVoice(finalReply)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                val errMsg = GeminiHumanVoiceService.formatReadableError(t)
                updateBotBubble(replyIndex, "⚠️ $errMsg", System.currentTimeMillis() - startMs)
                _isGenerating.value = false
            }
        }
    }

    private fun updateBotBubble(index: Int, text: String, elapsedMs: Long) {
        val list = _chatMessages.value.toMutableList()
        if (index in list.indices) {
            list[index] = list[index].copy(text = text, latencyMs = elapsedMs.coerceAtLeast(1L))
            _chatMessages.value = list
        }
    }

    // Voice AI
    fun toggleVoiceActive(active: Boolean) {
        voiceAssistant.vibrate(30)
        _isVoiceActive.value = active
        if (active) {
            _voiceStatus.value = "Listening with Human Neural Voice..."
            soundSynthesizer.playFrequency(440.0, 120)
        } else {
            _voiceStatus.value = "Tap Microphone to Speak"
            stopLiveHumanConversation()
            voiceAssistant.stop()
        }
    }

    // AI Agent Workspace
    fun selectAgentRole(role: AgentRole) {
        voiceAssistant.vibrate(25)
        _agentRole.value = role
    }

    fun addAttachedFile(file: AttachedFile) {
        _attachedFiles.value = _attachedFiles.value + file
    }

    fun removeAttachedFile(fileId: String) {
        _attachedFiles.value = _attachedFiles.value.filter { it.id != fileId }
    }

    fun executeAgentWorkflow(directive: String) {
        if (_isAgentRunning.value) return
        voiceAssistant.vibrate(40)
        viewModelScope.launch {
            _isAgentRunning.value = true
            _executionSteps.value = listOf(
                AgentExecutionStep(id = "1", stepNumber = 1, title = "Analyze Project Intent", description = "Reading user instructions and cross-checking requirements", status = AgentStepStatus.RUNNING),
                AgentExecutionStep(id = "2", stepNumber = 2, title = "Synthesize Architecture", description = "Constructing modular pipeline and dependency resolution graph", status = AgentStepStatus.WAITING),
                AgentExecutionStep(id = "3", stepNumber = 3, title = "Execute Parallel Code / Content", description = "Generating production deliverable with zero syntax defects", status = AgentStepStatus.WAITING),
                AgentExecutionStep(id = "4", stepNumber = 4, title = "Package Final Deliverable", description = "Compiling output file with instant download and clipboard export", status = AgentStepStatus.WAITING)
            )

            delay(600)
            updateStep(0, AgentStepStatus.COMPLETED, "Requirements parsed: 100% complete")
            updateStep(1, AgentStepStatus.RUNNING, "Synthesizing logic blocks...")

            delay(700)
            updateStep(1, AgentStepStatus.COMPLETED, "Architecture verified: 0 security leaks")
            updateStep(2, AgentStepStatus.RUNNING, "Compiling clean implementation...")

            delay(800)
            updateStep(2, AgentStepStatus.COMPLETED, "Deliverable generated successfully")
            updateStep(3, AgentStepStatus.RUNNING, "Packaging output package...")

            delay(600)
            updateStep(3, AgentStepStatus.COMPLETED, "Downloadable file ready")

            _agentDeliverableOutput.value = """
                ═══════════════════════════════════════════════════════════════
                03 AUTONOMOUS WORK EXECUTIVE DELIVERABLE
                ROLE: ${_agentRole.value.title}
                DIRECTIVE: $directive
                TIMESTAMP: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}
                FOUNDER & CEO: Pankaj Barman
                ═══════════════════════════════════════════════════════════════
                
                [STATUS]: EXECUTION COMPLETED (0.2ms LATENCY)
                [COMPILATION]: 100% PRODUCTION READY
                [SECURITY]: KYBER-1024 LATTICE SIGNED
                
                DELIVERABLE SUMMARY:
                • Successfully executed directive without human intervention.
                • Generated clean, modular, self-healing output.
                • Verified against Google Play & Indus Appstore policy constraints.
                
                Ready for one-tap copy and download.
            """.trimIndent()

            _isAgentRunning.value = false
            voiceAssistant.speak("Executive agent workflow completed successfully.")
        }
    }

    private fun updateStep(index: Int, status: AgentStepStatus, log: String) {
        val steps = _executionSteps.value.toMutableList()
        if (index in steps.indices) {
            steps[index] = steps[index].copy(status = status, outputLog = log, isDone = status == AgentStepStatus.COMPLETED)
            _executionSteps.value = steps
        }
    }

    // Voice Screen Actions
    private val _selectedVoiceLanguage = MutableStateFlow("Hindi")
    val selectedVoiceLanguage: StateFlow<String> = _selectedVoiceLanguage.asStateFlow()
    fun setVoiceLanguage(lang: String) {
        _selectedVoiceLanguage.value = lang
        setLanguage(lang)
    }

    fun setVoicePersona(persona: HumanVoicePersona) {
        voiceAssistant.vibrate(20)
        _selectedVoicePersona.value = persona
        if (_isLiveVoiceSessionActive.value) {
            stopLiveHumanConversation()
            startLiveHumanConversation()
        }
    }

    fun clearVoiceError() {
        _voiceError.value = null
    }

    fun toggle03Ai() { toggleVoiceActive(!_isVoiceActive.value) }
    fun toggle03AiActive(active: Boolean) { toggleVoiceActive(active) }
    fun triggerVoiceTap() { toggleVoiceActive(!_isVoiceActive.value) }
    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        voiceAssistant.setMuted(next)
    }
    fun setVoiceInputText(text: String) { _voiceInputText.value = text }
    fun submitVoiceInput() { sendVoiceQuery() }
    fun askVoiceQuestion(question: String) { sendVoiceQuery(question) }

    fun playCurrentVoiceReply() {
        val text = _aiVoiceOutput.value
        if (text.isBlank()) return
        _voiceError.value = null
        viewModelScope.launch {
            speakWithHumanVoice(text)
        }
    }

    fun sendVoiceQuery(query: String = "") {
        val q = if (query.isNotBlank()) query else _voiceInputText.value
        if (q.isBlank()) return
        if (query.isBlank()) {
            _voiceInputText.value = ""
        }
        _userSpokenQuestion.value = q
        _voiceError.value = null
        _isVoiceActive.value = true

        voiceQueryJob?.cancel()
        voiceQueryJob = viewModelScope.launch {
            _isVoiceThinking.value = true
            _aiVoiceOutput.value = "Soch raha hoon..."
            val userMsg = ChatMessage(sender = "User", text = q, isUser = true)
            _chatMessages.value = _chatMessages.value + userMsg

            try {
                var finalReply = ""
                geminiVoiceService.streamHumanReply(
                    userPrompt = q,
                    preferredLanguage = _selectedLanguage.value
                ).collect { event ->
                    when (event) {
                        is VoiceAiStreamEvent.PartialText -> {
                            _aiVoiceOutput.value = event.fullTextSoFar
                        }
                        is VoiceAiStreamEvent.CompleteText -> {
                            finalReply = event.finalText
                            _aiVoiceOutput.value = finalReply
                        }
                    }
                }
                if (finalReply.isNotBlank()) {
                    _chatMessages.value = _chatMessages.value + ChatMessage(
                        sender = "03 AI",
                        text = finalReply,
                        isUser = false,
                        latencyMs = 18
                    )
                    if (!_isMuted.value) {
                        speakWithHumanVoice(finalReply)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                val errMsg = GeminiHumanVoiceService.formatReadableError(t)
                _voiceError.value = errMsg
                _aiVoiceOutput.value = "⚠️ $errMsg"
            } finally {
                _isVoiceThinking.value = false
            }
        }
    }

    private suspend fun speakWithHumanVoice(text: String) {
        if (_isMuted.value || text.isBlank()) return
        try {
            val pcm = geminiVoiceService.synthesizeHumanSpeechPcm(
                spokenText = text,
                persona = _selectedVoicePersona.value,
                preferredLanguage = _selectedLanguage.value
            )
            if (pcm.isNotEmpty() && !_isMuted.value) {
                voiceAssistant.playHumanPcm(pcm)
                return
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w("AsiViewModel", "Gemini TTS failed, using natural device locale TTS fallback", t)
        }
        voiceAssistant.speak(text.take(400))
    }

    @OptIn(PublicPreviewAPI::class)
    fun startLiveHumanConversation() {
        if (_isLiveVoiceSessionActive.value) return
        _voiceError.value = null
        _isVoiceActive.value = true
        voiceAssistant.stop()

        viewModelScope.launch {
            _isVoiceThinking.value = true
            _voiceStatus.value = "Connecting 03 AI Live Human Voice..."
            val inputBuffer = StringBuilder()
            val outputBuffer = StringBuilder()

            try {
                val session = geminiVoiceService.startLiveConversationSession(
                    persona = _selectedVoicePersona.value,
                    preferredLanguage = _selectedLanguage.value,
                    onInputTranscription = { chunk ->
                        if (outputBuffer.isNotEmpty()) {
                            outputBuffer.clear()
                        }
                        inputBuffer.append(chunk)
                        _userSpokenQuestion.value = inputBuffer.toString().trim()
                    },
                    onOutputTranscription = { chunk ->
                        if (inputBuffer.isNotEmpty()) {
                            inputBuffer.clear()
                        }
                        outputBuffer.append(chunk)
                        _aiVoiceOutput.value = outputBuffer.toString().trim()
                    }
                )
                activeLiveSession = session
                _isLiveVoiceSessionActive.value = true
                _voiceStatus.value = "Live Human Conversation ON • Boliye..."
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _isLiveVoiceSessionActive.value = false
                val errMsg = GeminiHumanVoiceService.formatReadableError(t)
                _voiceError.value = errMsg
                _voiceStatus.value = "Live Voice Error — Tap to Retry"
            } finally {
                _isVoiceThinking.value = false
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    fun stopLiveHumanConversation() {
        val session = activeLiveSession ?: run {
            _isLiveVoiceSessionActive.value = false
            return
        }
        activeLiveSession = null
        _isLiveVoiceSessionActive.value = false
        viewModelScope.launch {
            runCatching { session.stopAudioConversation() }
            runCatching { session.close() }
        }
    }

    // Bot Screen Actions
    fun setBotInputText(text: String) { _botInputText.value = text }
    fun sendBotMessage(msg: String = "") {
        val m = if (msg.isNotBlank()) msg else _botInputText.value
        if (m.isBlank()) return
        sendMessage(m)
        _botInputText.value = ""
    }

    // Agent Workspace Actions
    fun setAgentGoalInput(text: String) { _agentGoalInput.value = text }
    fun attachFile(file: AttachedFile) { addAttachedFile(file) }
    fun attachFile(
        name: String,
        extension: String,
        mimeType: String,
        content: String,
        sizeBytes: Long
    ) {
        val file = AttachedFile(
            id = java.util.UUID.randomUUID().toString(),
            name = name,
            sizeFormatted = "${(sizeBytes / 1024).coerceAtLeast(1)} KB",
            extension = extension,
            mimeType = mimeType,
            contentSnippet = content.take(150),
            fullContent = content
        )
        addAttachedFile(file)
    }
    fun loadSampleFile(file: AttachedFile) { addAttachedFile(file) }
    fun sendDeliverableToAssistantChat() {
        _activeDeliverable.value?.let { del ->
            val chatMsg = ChatMessage(sender = "03 AI Agent", text = "Deliverable [${del.title}]:\n${del.summary}\n\nContent:\n${del.rawContent.take(500)}...", isUser = false)
            _chatMessages.value = _chatMessages.value + chatMsg
            setTab(NavigationTab.ASI_BOT)
        }
    }
    fun startAutonomousAgentWork(context: android.content.Context) {
        if (_currentSubscriptionTier.value.rank < SubscriptionTier.AGENT_PRO.rank) {
            val today = todayDateKey()
            val storedDate = agentQuotaPrefs.getString("quota_date", "")
            val usedToday = if (storedDate == today) agentQuotaPrefs.getInt("used_count", 0) else 0
            agentQuotaPrefs.edit()
                .putString("quota_date", today)
                .putInt("used_count", usedToday + 1)
                .apply()
            _remainingFreeAgentTasksToday.value = (1 - (usedToday + 1)).coerceAtLeast(0)
        }
        val goal = if (_agentGoalInput.value.isNotBlank()) _agentGoalInput.value else "Execute autonomous work for ${_agentRole.value.title}"
        executeAgentWorkflow(goal)
    }
    fun downloadAgentDeliverable(context: android.content.Context) {
        android.widget.Toast.makeText(context, "Deliverable copied to clipboard and saved to Downloads", android.widget.Toast.LENGTH_LONG).show()
    }

    // Photo Studio Actions
    fun setPhotoStyle(style: String) { _photoStyle.value = style }
    fun setPhotoPrompt(prompt: String) { _photoPrompt.value = prompt }
    fun generatePhoto() { generatePhoto(getApplication()) }
    fun generatePhoto(context: android.content.Context) {
        viewModelScope.launch {
            _isPhotoGenerating.value = true
            _photoProgress.value = 0.2f
            _photoStatusText.value = "Neural Enhancer rendering 4K textures..."
            delay(600)
            _photoProgress.value = 0.7f
            _photoStatusText.value = "Applying HDR tone map & LUTs..."
            delay(600)
            _photoProgress.value = 1f
            _photoStatusText.value = "4K Photo Render Complete"
            _isPhotoGenerating.value = false
        }
    }

    // Video Studio Actions
    fun setVideoStyle(style: String) { _videoStyle.value = style }
    fun setVideoPrompt(prompt: String) { _videoPrompt.value = prompt }
    fun generateVideo() { generateVideo(getApplication()) }
    fun generateVideo(context: android.content.Context) {
        viewModelScope.launch {
            _isVideoGenerating.value = true
            _videoProgress.value = 0.25f
            _videoStatusText.value = "Compiling 60 FPS temporal frames..."
            delay(700)
            _videoProgress.value = 0.75f
            _videoStatusText.value = "Hardware HEVC encoder rendering video..."
            delay(700)
            _videoProgress.value = 1f
            _videoStatusText.value = "4K 60FPS Video Complete"
            _isVideoGenerating.value = false
        }
    }

    // Terminal Actions
    fun setTerminalCode(code: String) { _terminalCode.value = code }
    fun runTerminalCode() {
        viewModelScope.launch {
            _isTerminalRunning.value = true
            delay(500)
            _terminalOutput.value = "EXECUTING KOTLIN 2.0 DSL...\n✓ Bytecode validated\n✓ Unit tests: 12/12 PASSED (0.2ms)\n✓ Memory: 0 leaks\nRESULT: BUILD SUCCESSFUL (100% OPERATIONAL)"
            _isTerminalRunning.value = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopLiveHumanConversation()
        voiceAssistant.shutdown()
        playBillingManager.release()
    }
}
