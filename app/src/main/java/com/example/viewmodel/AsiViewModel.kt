package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiHumanVoiceService
import com.example.ai.GeminiMultiTaskEngine
import com.example.ai.HumanVoicePersona
import com.example.ai.VoiceAiStreamEvent
import com.example.billing.BillingUiState
import com.example.billing.PlayBillingManager
import com.example.components.photostudio.PhotoStudioTool
import com.example.components.videostudio.VideoClipItem
import com.example.components.videostudio.VideoStudioTool
import com.example.data.*
import com.example.engine.AiAgentEngine
import com.example.util.CyberSoundEngine
import com.example.util.CyberSoundSynthesizer
import com.example.util.VoiceAssistant
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MatrixLogItem(
    val id: String,
    val category: String,
    val title: String,
    val output: String,
    val timestamp: String,
    val isBookmarked: Boolean = false
)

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

    private val _pendingVipUnlockSpec = MutableStateFlow<MasterToolPricingSpec?>(null)
    val pendingVipUnlockSpec: StateFlow<MasterToolPricingSpec?> = _pendingVipUnlockSpec.asStateFlow()
    private var pendingVipUnlockAction: (() -> Unit)? = null

    private val _catalogAuditReport = MutableStateFlow<CatalogAuditReport?>(null)
    val catalogAuditReport: StateFlow<CatalogAuditReport?> = _catalogAuditReport.asStateFlow()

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

    // Unified Daily AI Quota Engine (protects Cloud Gemini / Firebase margin across FREE & ALL VIP Plans)
    private val agentQuotaPrefs = application.getSharedPreferences("asi_agent_quota_v1", android.content.Context.MODE_PRIVATE)
    private val dailyQuotaPrefs = application.getSharedPreferences("asi_daily_quota_v1", android.content.Context.MODE_PRIVATE)
    private val dailyQuotaTracker = DailyQuotaTracker(
        store = SharedPreferencesDailyQuotaStore(dailyQuotaPrefs),
        legacyAgentPrefs = agentQuotaPrefs,
        dateProvider = {
            val nowMs = com.example.util.MonotonicTimeGuard.getEffectiveNowMillis(application)
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
        }
    )
    private var syncedFounderStatus = false
    private var syncedProToolKeys: Set<String> = emptySet()
    private var boundQuotaUserId: String? = null
    private var boundQuotaRepository: UserDailyQuotaRepository? = null
    private var quotaObserverJob: Job? = null

    private val _dailyQuotaState = MutableStateFlow(
        dailyQuotaTracker.snapshot(
            tier = playBillingManager.uiState.value.entitledTier,
            unlockedProToolKeys = emptySet(),
            isVerifiedFounder = false
        )
    )
    val dailyQuotaState: StateFlow<DailyQuotaSnapshot> = _dailyQuotaState.asStateFlow()

    private val _quotaLimitAlert = MutableStateFlow<String?>(null)
    val quotaLimitAlert: StateFlow<String?> = _quotaLimitAlert.asStateFlow()

    private val _remainingFreeAgentTasksToday = MutableStateFlow(_dailyQuotaState.value.agentAndCode.remainingToday)
    val remainingFreeAgentTasksToday: StateFlow<Int> = _remainingFreeAgentTasksToday.asStateFlow()

    // Persistent Free Trial Tracker (3-4 free testing runs per VIP plan / standalone Pro pass)
    private val freeTrialPrefs = application.getSharedPreferences("asi_vip_trial_v1", android.content.Context.MODE_PRIVATE)
    private val freeTrialTracker = FreeTrialTracker(SharedPreferencesFreeTrialStore(freeTrialPrefs))
    private val _freeTrialRemaining = MutableStateFlow(freeTrialTracker.snapshotRemainingMap())
    val freeTrialRemaining: StateFlow<Map<String, Int>> = _freeTrialRemaining.asStateFlow()

    // Temporary in-memory single-session unlock grants for tools currently being tested on a free trial
    private val _activeTrialToolIds = MutableStateFlow<Set<String>>(emptySet())
    val activeTrialToolIds: StateFlow<Set<String>> = _activeTrialToolIds.asStateFlow()

    private var boundTrialUserId: String? = null
    private var boundTrialRepository: UserVipTrialRepository? = null
    private var trialObserverJob: Job? = null

    fun bindSignedInTrialUser(userId: String?, repository: UserVipTrialRepository?) {
        val cleanUid = userId?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanUid == null || repository == null) {
            trialObserverJob?.cancel()
            trialObserverJob = null
            boundTrialUserId = null
            boundTrialRepository = null
            return
        }
        if (boundTrialUserId == cleanUid && boundTrialRepository != null && trialObserverJob?.isActive == true) {
            return
        }

        trialObserverJob?.cancel()
        boundTrialUserId = cleanUid
        boundTrialRepository = repository

        trialObserverJob = viewModelScope.launch {
            repository.observeOwnTrials(cleanUid).collect { remoteRecord ->
                if (remoteRecord != null) {
                    val remoteUsed = remoteRecord.toUsedMap()
                    val changed = freeTrialTracker.mergeRemoteUsedCounts(remoteUsed)
                    if (changed) {
                        _freeTrialRemaining.value = freeTrialTracker.snapshotRemainingMap()
                    }
                    val localUsed = freeTrialTracker.currentUsedMap()
                    val localAhead = localUsed.any { (key, count) -> count > (remoteUsed[key] ?: 0) }
                    if (localAhead) {
                        repository.syncMaxUsed(cleanUid, localUsed)
                    }
                } else {
                    val localUsed = freeTrialTracker.currentUsedMap()
                    if (localUsed.values.any { it > 0 }) {
                        repository.syncMaxUsed(cleanUid, localUsed)
                    }
                }
            }
        }
    }

    fun remainingTrialsFor(spec: MasterToolPricingSpec): Int {
        val key = FreeTrialPolicy.trialKeyForSpec(spec)
        return _freeTrialRemaining.value[key] ?: freeTrialTracker.remainingFor(key)
    }

    fun maxTrialsFor(spec: MasterToolPricingSpec): Int =
        FreeTrialPolicy.maxTrialsForSpec(spec)

    fun consumeTrialFor(spec: MasterToolPricingSpec): FreeTrialConsumeResult {
        val key = FreeTrialPolicy.trialKeyForSpec(spec)
        val result = freeTrialTracker.consume(
            trialKey = key,
            planLabel = FreeTrialPolicy.labelForKey(key)
        )
        _freeTrialRemaining.value = freeTrialTracker.snapshotRemainingMap()
        if (result.allowed) {
            val uid = boundTrialUserId
            val repo = boundTrialRepository
            if (!uid.isNullOrBlank() && repo != null) {
                val localUsed = freeTrialTracker.currentUsedMap()
                viewModelScope.launch {
                    repo.syncMaxUsed(uid, localUsed)
                }
            }
        }
        return result
    }

    fun grantSessionTrial(toolId: String) {
        val next = _activeTrialToolIds.value.toMutableSet()
        next.add(toolId)
        if (toolId == "truthlens_lie") next.add("truthlens_pro")
        _activeTrialToolIds.value = next
    }

    fun clearSessionTrial(toolId: String) {
        val next = _activeTrialToolIds.value.toMutableSet()
        next.remove(toolId)
        if (toolId == "truthlens_pro") next.remove("truthlens_lie")
        _activeTrialToolIds.value = next
    }

    private fun refreshDailyQuotaSnapshot() {
        val snap = dailyQuotaTracker.snapshot(
            tier = _currentSubscriptionTier.value,
            unlockedProToolKeys = syncedProToolKeys,
            isVerifiedFounder = syncedFounderStatus
        )
        _dailyQuotaState.value = snap
        _remainingFreeAgentTasksToday.value = snap.agentAndCode.remainingToday
    }

    fun bindSignedInQuotaUser(userId: String?, repository: UserDailyQuotaRepository?) {
        val cleanUid = userId?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanUid == null || repository == null) {
            quotaObserverJob?.cancel()
            quotaObserverJob = null
            boundQuotaUserId = null
            boundQuotaRepository = null
            return
        }
        if (boundQuotaUserId == cleanUid && boundQuotaRepository != null && quotaObserverJob?.isActive == true) {
            return
        }

        quotaObserverJob?.cancel()
        boundQuotaUserId = cleanUid
        boundQuotaRepository = repository

        quotaObserverJob = viewModelScope.launch {
            repository.observeOwnQuota(cleanUid).collect { remoteRecord ->
                if (remoteRecord != null) {
                    val changed = dailyQuotaTracker.mergeRemoteCounts(
                        remoteDateKey = remoteRecord.dateKey,
                        remoteCounts = remoteRecord.toCountsMap()
                    )
                    if (changed) {
                        refreshDailyQuotaSnapshot()
                    }
                    // If local had already recorded higher usage (e.g., before sign-in), push back to cloud
                    val (localDate, localCounts) = dailyQuotaTracker.currentDateAndCounts()
                    val remoteCounts = remoteRecord.toCountsMap()
                    val localAhead = localDate > remoteRecord.dateKey ||
                        (localDate == remoteRecord.dateKey && localCounts.any { (b, v) -> v > (remoteCounts[b] ?: 0) })
                    if (localAhead) {
                        repository.syncMaxCounts(cleanUid, localDate, localCounts)
                    }
                } else {
                    val (localDate, localCounts) = dailyQuotaTracker.currentDateAndCounts()
                    if (localCounts.values.any { it > 0 }) {
                        repository.syncMaxCounts(cleanUid, localDate, localCounts)
                    }
                }
            }
        }
    }

    fun syncEntitlementContext(isVerifiedFounder: Boolean, unlockedProToolKeys: Set<String>) {
        if (syncedFounderStatus != isVerifiedFounder || syncedProToolKeys != unlockedProToolKeys) {
            syncedFounderStatus = isVerifiedFounder
            syncedProToolKeys = unlockedProToolKeys
            refreshDailyQuotaSnapshot()
        }
    }

    fun clearQuotaLimitAlert() {
        _quotaLimitAlert.value = null
    }

    fun tryConsumeAiQuota(bucket: DailyQuotaBucket): DailyQuotaConsumeResult {
        if (!com.example.ai.AiAuthGate.isSignedInNonAnonymous()) {
            val status = dailyQuotaTracker.snapshot(
                tier = _currentSubscriptionTier.value,
                unlockedProToolKeys = syncedProToolKeys,
                isVerifiedFounder = syncedFounderStatus
            ).statusFor(bucket)
            val msg = "03 AI use karne ke liye Google Sign-In zaroori hai. Please Settings se Google login karein."
            _quotaLimitAlert.value = msg
            return DailyQuotaConsumeResult(
                allowed = false,
                bucket = bucket,
                usedAfter = status.usedToday,
                dailyLimit = status.dailyLimit,
                remainingAfter = status.remainingToday,
                message = msg
            )
        }
        val result = dailyQuotaTracker.tryConsume(
            bucket = bucket,
            tier = _currentSubscriptionTier.value,
            unlockedProToolKeys = syncedProToolKeys,
            isVerifiedFounder = syncedFounderStatus
        )
        refreshDailyQuotaSnapshot()
        if (!result.allowed) {
            _quotaLimitAlert.value = result.message
        } else {
            val uid = boundQuotaUserId
            val repo = boundQuotaRepository
            if (uid != null && repo != null) {
                val (dateKey, counts) = dailyQuotaTracker.currentDateAndCounts()
                viewModelScope.launch {
                    repo.syncMaxCounts(uid, dateKey, counts).onSuccess { remoteSynced ->
                        if (dailyQuotaTracker.mergeRemoteCounts(remoteSynced.dateKey, remoteSynced.toCountsMap())) {
                            refreshDailyQuotaSnapshot()
                        }
                    }
                }
            }
        }
        return result
    }

    fun isAgentWorkAllowedNow(isVerifiedFounder: Boolean): Boolean {
        val effectiveFounder = isVerifiedFounder || syncedFounderStatus
        val snap = dailyQuotaTracker.snapshot(
            tier = _currentSubscriptionTier.value,
            unlockedProToolKeys = syncedProToolKeys,
            isVerifiedFounder = effectiveFounder
        )
        _dailyQuotaState.value = snap
        _remainingFreeAgentTasksToday.value = snap.agentAndCode.remainingToday
        return !snap.agentAndCode.isExhausted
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

    private val _pendingVideoClip = MutableStateFlow<VideoClipItem?>(null)
    val pendingVideoClip: StateFlow<VideoClipItem?> = _pendingVideoClip.asStateFlow()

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

    private val _showSecurityAuditDialog = MutableStateFlow(false)
    val showSecurityAuditDialog: StateFlow<Boolean> = _showSecurityAuditDialog.asStateFlow()

    private val _showEmergencySosDialog = MutableStateFlow(false)
    val showEmergencySosDialog: StateFlow<Boolean> = _showEmergencySosDialog.asStateFlow()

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

    // Engine toggles persisted across sessions
    private val enginePrefs = application.getSharedPreferences("asi_engine_prefs_v1", android.content.Context.MODE_PRIVATE)
    private val _isHybridCloudEnabled = MutableStateFlow(enginePrefs.getBoolean("hybrid_cloud_enabled", true))
    val isHybridCloudEnabled: StateFlow<Boolean> = _isHybridCloudEnabled.asStateFlow()

    private val _isRecursiveOptEnabled = MutableStateFlow(enginePrefs.getBoolean("recursive_opt_enabled", true))
    val isRecursiveOptEnabled: StateFlow<Boolean> = _isRecursiveOptEnabled.asStateFlow()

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
        if (!founderMasterOverride) {
            _currentSubscriptionTier.value =
                if (verifiedDirectUpiTier.rank > playTier.rank) verifiedDirectUpiTier else playTier
        }
        refreshDailyQuotaSnapshot()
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

    private val _matrixHistory = MutableStateFlow<List<MatrixLogItem>>(emptyList())
    val matrixHistory: StateFlow<List<MatrixLogItem>> = _matrixHistory.asStateFlow()

    private var matrixJob: Job? = null

    fun toggleMatrixBookmark(id: String) {
        _matrixHistory.value = _matrixHistory.value.map {
            if (it.id == id) it.copy(isBookmarked = !it.isBookmarked) else it
        }
    }

    fun deleteMatrixLog(id: String) {
        _matrixHistory.value = _matrixHistory.value.filterNot { it.id == id }
    }

    fun selectMatrixHistoryItem(item: MatrixLogItem) {
        _matrixCategory.value = item.category
        _matrixPrompt.value = item.title
        _matrixOutput.value = item.output
    }

    fun executeMatrixEngine() {
        val quota = tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
        if (!quota.allowed) {
            _matrixOutput.value = "⚠️ ${quota.message}"
            return
        }
        val p = _matrixPrompt.value.trim().ifEmpty {
            "Explain cause and effect in thermal dissipation vs entropy loss, then propose an optimized architecture."
        }
        val cat = _matrixCategory.value
        val mode = _engineMode.value
        matrixJob?.cancel()
        matrixJob = viewModelScope.launch {
            _isMatrixExecuting.value = true
            _matrixOutput.value = "Running $mode ($cat) via 03 Gemini Engine..."
            voiceAssistant.vibrate(40)
            val startMs = System.currentTimeMillis()
            val recursiveHint = if (_isRecursiveOptEnabled.value) {
                " Apply recursive self-verification across assumptions and edge cases."
            } else ""
            val systemPrompt = when (mode) {
                AsiEngineMode.FLASH ->
                    "You are 03 ASI Matrix in FLASH mode ($cat). Deliver a crisp, structured 3-part first-principles breakdown: (1) Root Cause / Axioms, (2) Constraints & Edge Cases, (3) Practical Optimized Solution.$recursiveHint"
                AsiEngineMode.DEEPTHINK ->
                    "You are 03 ASI Matrix in DEEPTHINK mode ($cat). Perform rigorous mathematical/causal step-by-step reasoning, verify invariants, state trade-offs explicitly, and deliver a high-precision engineering solution.$recursiveHint"
                AsiEngineMode.PRIME ->
                    "You are 03 Sovereign Prime Multi-Domain Matrix ($cat). Synthesize architecture, quantitative estimates, failure modes, and a complete action roadmap.$recursiveHint"
            }
            try {
                var finalOut = ""
                GeminiMultiTaskEngine.streamText(
                    systemInstruction = systemPrompt,
                    prompt = "Category: $cat\nProblem / Dilemma:\n$p",
                    preferFastLite = mode == AsiEngineMode.FLASH || !_isHybridCloudEnabled.value,
                    maxTokens = 3072
                ).collect { full ->
                    finalOut = full
                    _matrixOutput.value = full
                }
                val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                val formatted = "✅ ANALYSIS COMPLETE ($cat • ${mode.displayName} • ${elapsed}ms)\n\n$finalOut"
                _matrixOutput.value = formatted
                val ts = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
                val item = MatrixLogItem(
                    id = "mtx_${System.currentTimeMillis()}",
                    category = cat,
                    title = p.take(64) + if (p.length > 64) "..." else "",
                    output = formatted,
                    timestamp = ts
                )
                _matrixHistory.value = (listOf(item) + _matrixHistory.value).take(20)
                voiceAssistant.speak("03 Matrix analysis ready.")
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                _matrixOutput.value = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
            } catch (t: Throwable) {
                _matrixOutput.value = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
            } finally {
                _isMatrixExecuting.value = false
            }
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
    private val _photoPrompt = MutableStateFlow("Futuristic Neon Cybernetic Cityscape in Rain")
    val photoPrompt: StateFlow<String> = _photoPrompt.asStateFlow()
    private val _photoStyle = MutableStateFlow("Cyberpunk Neon")
    val photoStyle: StateFlow<String> = _photoStyle.asStateFlow()
    private val _isPhotoGenerating = MutableStateFlow(false)
    val isPhotoGenerating: StateFlow<Boolean> = _isPhotoGenerating.asStateFlow()
    private val _photoProgress = MutableStateFlow(1f)
    val photoProgress: StateFlow<Float> = _photoProgress.asStateFlow()
    private val _photoStatusText = MutableStateFlow("Studio Ready • Nano Banana 2.1")
    val photoStatusText: StateFlow<String> = _photoStatusText.asStateFlow()
    private val _generatedPhotoBitmap = MutableStateFlow<Bitmap?>(null)
    val generatedPhotoBitmap: StateFlow<Bitmap?> = _generatedPhotoBitmap.asStateFlow()

    // Video Studio Section integration
    private val _videoPrompt = MutableStateFlow("Hypersonic Mach 7 Vector Flight")
    val videoPrompt: StateFlow<String> = _videoPrompt.asStateFlow()
    private val _videoStyle = MutableStateFlow("ProRes 4K")
    val videoStyle: StateFlow<String> = _videoStyle.asStateFlow()
    private val _isVideoGenerating = MutableStateFlow(false)
    val isVideoGenerating: StateFlow<Boolean> = _isVideoGenerating.asStateFlow()
    private val _videoProgress = MutableStateFlow(1f)
    val videoProgress: StateFlow<Float> = _videoProgress.asStateFlow()
    private val _videoStatusText = MutableStateFlow("Video Script & Storyboard Engine Ready")
    val videoStatusText: StateFlow<String> = _videoStatusText.asStateFlow()
    private val _videoScriptPreview = MutableStateFlow<String?>(null)
    val videoScriptPreview: StateFlow<String?> = _videoScriptPreview.asStateFlow()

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

    fun isToolUnlocked(toolId: String): Boolean =
        MasterToolAccessPolicy.isToolUnlocked(
            toolId = toolId,
            currentTier = _currentSubscriptionTier.value,
            unlockedProToolKeys = syncedProToolKeys,
            isVerifiedFounder = syncedFounderStatus
        )

    private fun openDialogWithVipGate(toolId: String, openAction: () -> Unit) {
        if (isToolUnlocked(toolId) || toolId in _activeTrialToolIds.value) {
            openAction()
            return
        }
        val spec = MasterToolAccessPolicy.specForTool(toolId)
        if (spec != null) {
            pendingVipUnlockAction = openAction
            _pendingVipUnlockSpec.value = spec
        } else {
            openAction()
        }
    }

    fun openStudioModal(factory: FactoryItem) {
        voiceAssistant.vibrate(35)
        if (!isToolUnlocked(factory.id) && factory.id !in _activeTrialToolIds.value) {
            val spec = MasterToolAccessPolicy.specForTool(factory.id)
            if (spec != null) {
                pendingVipUnlockAction = { openStudioModalInternal(factory) }
                _pendingVipUnlockSpec.value = spec
                return
            }
        }
        openStudioModalInternal(factory)
    }

    private fun openStudioModalInternal(factory: FactoryItem) {
        when (factory.id) {
            "photo_studio" -> _showPhotoEditorDialog.value = true
            "video_studio" -> _showVideoEditorDialog.value = true
            "voice_cloning", "live_conversational_voice" -> setTab(NavigationTab.VOICE_03_AI)
            "multi_agent_war_room" -> _showWarRoomDialog.value = true
            "truthlens_lie", "truthlens_pro" -> _showNeuralVisionDialog.value = true
            "recursive_reasoner" -> launchBotWithPreset("Apply 03 Recursive Reasoner first-principles logic to solve:")
            // Legacy modal aliases (still enforced via VIP gate)
            "satellite_constellation" -> openDialogWithVipGate("satellite_defense_grid") { _showSatelliteDialog.value = true }
            "bci_telepathy" -> openDialogWithVipGate("quantum_bci_mind_uplink") { _showNeuralBciDialog.value = true }
            "biometric_vault" -> openDialogWithVipGate("encrypted_secret_vault") { _showBiometricVaultDialog.value = true }
            else -> _activeStudioModal.value = factory
        }
    }

    fun completeVipUnlockDialog() {
        val action = pendingVipUnlockAction
        _pendingVipUnlockSpec.value = null
        pendingVipUnlockAction = null
        action?.invoke()
    }

    fun dismissVipUnlockDialog() {
        _pendingVipUnlockSpec.value = null
        pendingVipUnlockAction = null
    }

    fun runCatalogSelfAudit(): CatalogAuditReport {
        voiceAssistant.vibrate(30)
        val report = CatalogSelfAuditEngine.runAudit(checkRuntimePlatform = true)
        _catalogAuditReport.value = report
        return report
    }

    fun dismissCatalogAuditReport() {
        _catalogAuditReport.value = null
    }

    fun openFactoryById(factoryId: String) {
        val found = _factories.value.firstOrNull { it.id == factoryId }
        if (found != null) {
            openStudioModal(found)
        } else {
            _showOptionsHubDialog.value = true
        }
    }

    fun launchAgentWithPreset(role: AgentRole, presetGoal: String) {
        voiceAssistant.vibrate(25)
        _agentRole.value = role
        _agentGoalInput.value = presetGoal
        setTab(NavigationTab.AI_AGENT)
    }

    fun launchBotWithPreset(prompt: String, autoSend: Boolean = false) {
        voiceAssistant.vibrate(25)
        setTab(NavigationTab.ASI_BOT)
        if (autoSend && prompt.isNotBlank()) {
            sendBotMessage(prompt)
        } else {
            _botInputText.value = prompt
        }
    }

    fun launchMatrixWithPreset(category: String, prompt: String, autoExecute: Boolean = false) {
        voiceAssistant.vibrate(25)
        _matrixCategory.value = category
        _matrixPrompt.value = prompt
        setTab(NavigationTab.ASI_MATRIX)
        if (autoExecute) {
            executeMatrixEngine()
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

    // Dialog toggles (VIP-gated tools check entitlement across all Orb/Hub/Shortcut entry points)
    fun toggleTelemetryDialog(show: Boolean) { _showTelemetryDialog.value = show }
    fun toggleCeoDialog(show: Boolean) { _showCeoDialog.value = show }
    fun toggleNeuralVisionDialog(show: Boolean) {
        if (!show) _showNeuralVisionDialog.value = false
        else openDialogWithVipGate("truthlens_pro") { _showNeuralVisionDialog.value = true }
    }
    fun toggleSatelliteDialog(show: Boolean) {
        if (!show) _showSatelliteDialog.value = false
        else openDialogWithVipGate("satellite_defense_grid") { _showSatelliteDialog.value = true }
    }
    fun toggleNeuralBciDialog(show: Boolean) {
        if (!show) _showNeuralBciDialog.value = false
        else openDialogWithVipGate("quantum_bci_mind_uplink") { _showNeuralBciDialog.value = true }
    }
    fun toggleWarRoomDialog(show: Boolean) {
        if (!show) _showWarRoomDialog.value = false
        else openDialogWithVipGate("multi_agent_war_room") { _showWarRoomDialog.value = true }
    }
    fun toggleMissionDispatcherDialog(show: Boolean) {
        if (!show) _showMissionDispatcherDialog.value = false
        else openDialogWithVipGate(MasterToolAccessPolicy.TOOL_ID_AI_WORK_AGENT) { _showMissionDispatcherDialog.value = true }
    }
    fun toggleSoundSynthesizerDialog(show: Boolean) { _showSoundSynthesizerDialog.value = show }
    fun toggleGlobeDialog(show: Boolean) {
        if (!show) _showGlobeDialog.value = false
        else openDialogWithVipGate("climate_geoengineering_radar") { _showGlobeDialog.value = true }
    }
    fun toggleSupremacyMatrixDialog(show: Boolean) {
        if (!show) _showSupremacyMatrixDialog.value = false
        else openDialogWithVipGate("quantum_intelligence") { _showSupremacyMatrixDialog.value = true }
    }
    fun toggleBiometricVaultDialog(show: Boolean) {
        if (!show) _showBiometricVaultDialog.value = false
        else openDialogWithVipGate("encrypted_secret_vault") { _showBiometricVaultDialog.value = true }
    }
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
    fun setPendingVideoClip(clip: VideoClipItem?) {
        _pendingVideoClip.value = clip
    }
    fun consumePendingVideoClip(): VideoClipItem? {
        val clip = _pendingVideoClip.value
        _pendingVideoClip.value = null
        return clip
    }
    fun toggleOptionsHubDialog(show: Boolean) { _showOptionsHubDialog.value = show }
    fun toggleSubscriptionDialog(show: Boolean) { _showSubscriptionDialog.value = show }
    fun toggleOmniscientOrbDialog(show: Boolean) { _showOmniscientOrbDialog.value = show }
    fun toggleFounderCertificateDialog(show: Boolean) { _showFounderCertificateDialog.value = show }
    fun toggleLiveMarketTerminalDialog(show: Boolean) {
        if (!show) _showLiveMarketTerminalDialog.value = false
        else openDialogWithVipGate("sovereign_financial") { _showLiveMarketTerminalDialog.value = true }
    }
    fun toggleSavedDeliverablesDialog(show: Boolean) { _showSavedDeliverablesDialog.value = show }
    fun toggleSecurityAuditDialog(show: Boolean) { _showSecurityAuditDialog.value = show }
    fun toggleEmergencySosDialog(show: Boolean) { _showEmergencySosDialog.value = show }
    fun setLanguage(lang: String) {
        _selectedLanguage.value = lang
        _selectedVoiceLanguage.value = lang
        voiceAssistant.setLanguage(lang)
    }
    fun toggleBciMode(active: Boolean) { _isBciModeActive.value = active }
    fun toggleStealthCamouflage(show: Boolean) { _isStealthCamouflageActive.value = show }
    fun toggleAgentMode(active: Boolean) {
        setTab(if (active) NavigationTab.AI_AGENT else NavigationTab.ASI_BOT)
    }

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
    fun toggleHybridCloud(enabled: Boolean) {
        _isHybridCloudEnabled.value = enabled
        enginePrefs.edit().putBoolean("hybrid_cloud_enabled", enabled).apply()
    }
    fun toggleRecursiveOpt(enabled: Boolean) {
        _isRecursiveOptEnabled.value = enabled
        enginePrefs.edit().putBoolean("recursive_opt_enabled", enabled).apply()
    }

    fun executeZeroTraceMemoryWipe() {
        voiceAssistant.vibrate(60)
        _chatMessages.value = emptyList()
        _attachedFiles.value = emptyList()
        _executionSteps.value = emptyList()
        _isZeroTraceWipeArmed.value = false
        runCatching {
            val ctx = getApplication<android.app.Application>()
            ctx.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
            ctx.codeCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
        }
    }

    fun runSovereignSelfHealing() {
        viewModelScope.launch {
            _isSelfHealing.value = true
            voiceAssistant.vibrate(40)
            runCatching {
                val ctx = getApplication<android.app.Application>()
                ctx.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
                ctx.codeCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
            }
            System.gc()
            delay(300)
            _isSelfHealing.value = false
        }
    }

    fun subscribeToTier(tier: SubscriptionTier) {
        voiceAssistant.vibrate(40)
        founderMasterOverride = tier != SubscriptionTier.FREE
        _currentSubscriptionTier.value = tier
        refreshDailyQuotaSnapshot()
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
        val quota = tryConsumeAiQuota(DailyQuotaBucket.CHAT_AND_VOICE)
        if (!quota.allowed) {
            _chatMessages.value = _chatMessages.value + ChatMessage(
                sender = "03 ASI",
                text = "⚠️ ${quota.message}",
                isUser = false,
                latencyMs = 1
            )
            return
        }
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
        val cleanGoal = directive.trim().ifBlank { "Execute autonomous task for ${_agentRole.value.title}" }
        val role = _agentRole.value
        val filesSnapshot = _attachedFiles.value.toList()
        voiceAssistant.vibrate(40)

        val initialSteps = listOf(
            AgentExecutionStep(id = "1", stepNumber = 1, title = "Input & Context Ingestion", description = "Parsing directive and attached files", status = AgentStepStatus.RUNNING),
            AgentExecutionStep(id = "2", stepNumber = 2, title = "Role Decomposition Plan", description = "Drafting domain execution blueprint via 03 AI", status = AgentStepStatus.WAITING),
            AgentExecutionStep(id = "3", stepNumber = 3, title = "Autonomous Deliverable Synthesis", description = "Generating real production artifact with Firebase AI Logic", status = AgentStepStatus.WAITING),
            AgentExecutionStep(id = "4", stepNumber = 4, title = "Structural & Quality Verification", description = "Validating completeness, formatting & zero placeholders", status = AgentStepStatus.WAITING),
            AgentExecutionStep(id = "5", stepNumber = 5, title = "Deliverable Packaging", description = "Preparing Downloads export & Share payload", status = AgentStepStatus.WAITING)
        )

        val task = AgentWorkTask(
            title = "${role.title}: ${cleanGoal.take(40)}",
            userGoal = cleanGoal,
            role = role,
            attachedFiles = filesSnapshot,
            steps = initialSteps,
            isCompleted = false,
            currentStepIndex = 0
        )

        _currentAgentTask.value = task
        _executionSteps.value = initialSteps
        _activeDeliverable.value = null
        _agentDeliverableOutput.value = null
        _agentTerminalLogs.value = listOf(
            "[INIT]: Activated ${role.title}",
            "[INPUT]: ${filesSnapshot.size} attached file(s) • Goal ${cleanGoal.length} chars"
        )

        viewModelScope.launch {
            _isAgentRunning.value = true
            try {
                val deliverable = AiAgentEngine.executeTask(task, getApplication()) { stepIndex, updatedStep, logLine ->
                    val updatedList = (_executionSteps.value).toMutableList()
                    if (stepIndex in updatedList.indices) {
                        updatedList[stepIndex] = updatedStep.copy()
                    }
                    _executionSteps.value = updatedList
                    _currentAgentTask.value = task.copy(
                        steps = updatedList,
                        currentStepIndex = stepIndex
                    )
                    _agentTerminalLogs.value = (_agentTerminalLogs.value + "[STEP ${stepIndex + 1}]: $logLine").takeLast(40)
                }

                _currentAgentTask.value = task.copy(
                    steps = _executionSteps.value,
                    isCompleted = true,
                    currentStepIndex = initialSteps.lastIndex
                )
                _activeDeliverable.value = deliverable
                _agentDeliverableOutput.value = deliverable.rawContent
                _agentTerminalLogs.value = _agentTerminalLogs.value + "[COMPLETE]: ${deliverable.fileName} ready for Downloads export."
                voiceAssistant.speak("Executive agent workflow completed.")
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                val err = GeminiMultiTaskEngine.formatReadableError(e)
                markAgentFailed(task, err)
            } catch (t: Throwable) {
                val err = GeminiMultiTaskEngine.formatReadableError(t)
                markAgentFailed(task, err)
            } finally {
                _isAgentRunning.value = false
            }
        }
    }

    private fun markAgentFailed(task: AgentWorkTask, err: String) {
        val updated = _executionSteps.value.map { step ->
            if (step.status == AgentStepStatus.RUNNING) {
                step.copy(status = AgentStepStatus.FAILED, outputLog = err)
            } else step
        }
        _executionSteps.value = updated
        _currentAgentTask.value = task.copy(steps = updated, isCompleted = false)
        _agentTerminalLogs.value = _agentTerminalLogs.value + "[ERROR]: $err"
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
        val quota = tryConsumeAiQuota(DailyQuotaBucket.CHAT_AND_VOICE)
        if (!quota.allowed) {
            _voiceError.value = quota.message
            _aiVoiceOutput.value = "⚠️ ${quota.message}"
            return
        }
        if (query.isBlank()) {
            _voiceInputText.value = ""
        }
        _userSpokenQuestion.value = q
        _voiceError.value = null
        _isVoiceActive.value = true

        voiceQueryJob?.cancel()
        voiceQueryJob = viewModelScope.launch {
            _isVoiceThinking.value = true
            _aiVoiceOutput.value = "⚡ Jawaab aa raha hai..."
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
                _isVoiceThinking.value = false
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
            val played = voiceAssistant.playHumanPcmStream(
                geminiVoiceService.streamHumanSpeechPcm(
                    spokenText = text,
                    persona = _selectedVoicePersona.value,
                    preferredLanguage = _selectedLanguage.value
                )
            )
            if (played || _isMuted.value) return
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w("AsiViewModel", "Gemini streaming TTS fallback to instant device TTS", t)
        }
        voiceAssistant.speak(text.take(450))
    }

    @OptIn(PublicPreviewAPI::class)
    fun startLiveHumanConversation() {
        if (_isLiveVoiceSessionActive.value) return
        val quota = tryConsumeAiQuota(DailyQuotaBucket.CHAT_AND_VOICE)
        if (!quota.allowed) {
            _voiceError.value = quota.message
            _voiceStatus.value = "Daily Limit Reached (${quota.dailyLimit}/day)"
            return
        }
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
        if (_isAgentRunning.value) return
        val quota = tryConsumeAiQuota(DailyQuotaBucket.AGENT_AND_CODE)
        if (!quota.allowed) {
            android.widget.Toast.makeText(context, quota.message, android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val goal = if (_agentGoalInput.value.isNotBlank()) _agentGoalInput.value else "Execute autonomous work for ${_agentRole.value.title}"
        executeAgentWorkflow(goal)
    }
    fun downloadAgentDeliverable(context: Context) {
        val del = _activeDeliverable.value
        if (del == null) {
            android.widget.Toast.makeText(context, "Run an agent workflow first to create a deliverable.", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(del.title, del.rawContent))
        viewModelScope.launch {
            val saved = AiAgentEngine.saveDeliverableToDevice(context, del)
            withContext(Dispatchers.Main) {
                val msg = if (saved) {
                    "✅ Copied & saved ${del.fileName} to Downloads/03_ASI_Deliverables"
                } else {
                    "Copied to clipboard (Downloads save unavailable)"
                }
                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    // Photo Studio Actions
    fun setPhotoStyle(style: String) { _photoStyle.value = style }
    fun setPhotoPrompt(prompt: String) { _photoPrompt.value = prompt }
    fun generatePhoto() { generatePhoto(getApplication()) }
    fun generatePhoto(@Suppress("UNUSED_PARAMETER") context: Context) {
        val p = _photoPrompt.value.trim()
        if (p.isEmpty()) {
            _photoStatusText.value = "Enter a prompt first"
            return
        }
        val quota = tryConsumeAiQuota(DailyQuotaBucket.IMAGE_GEN)
        if (!quota.allowed) {
            _photoStatusText.value = "⚠️ ${quota.message}"
            return
        }
        viewModelScope.launch {
            _isPhotoGenerating.value = true
            _photoProgress.value = 0.25f
            _photoStatusText.value = "Generating real image via Nano Banana 2.1 (30-60s)..."
            try {
                val bmp = GeminiMultiTaskEngine.generateImage(
                    prompt = p,
                    style = _photoStyle.value,
                    aspectRatioLabel = "1:1"
                )
                _generatedPhotoBitmap.value = bmp
                _photoProgress.value = 1f
                _photoStatusText.value = "✅ Generated ${bmp.width}x${bmp.height} AI Image"
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                _photoStatusText.value = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
            } catch (t: Throwable) {
                _photoStatusText.value = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
            } finally {
                _isPhotoGenerating.value = false
            }
        }
    }

    // Video Studio Actions
    fun setVideoStyle(style: String) { _videoStyle.value = style }
    fun setVideoPrompt(prompt: String) { _videoPrompt.value = prompt }
    fun generateVideo() { generateVideo(getApplication()) }
    fun generateVideo(@Suppress("UNUSED_PARAMETER") context: Context) {
        val p = _videoPrompt.value.trim()
        if (p.isEmpty()) {
            _videoStatusText.value = "Enter a video prompt first"
            return
        }
        val quota = tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
        if (!quota.allowed) {
            _videoStatusText.value = "⚠️ ${quota.message}"
            return
        }
        viewModelScope.launch {
            _isVideoGenerating.value = true
            _videoProgress.value = 0.25f
            _videoStatusText.value = "Writing scene storyboard & shot list via 03 AI..."
            try {
                val script = GeminiMultiTaskEngine.generateText(
                    systemInstruction = "You are a 4K Film Director. Write a crisp 4-shot video storyboard with camera angles, lighting, and voiceover script for the user's concept.",
                    prompt = "Style: ${_videoStyle.value}\nConcept: $p",
                    preferFastLite = true,
                    maxTokens = 1500
                )
                _videoScriptPreview.value = script
                _videoProgress.value = 1f
                _videoStatusText.value = "✅ Director Storyboard Ready (${script.lines().size} lines)"
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                _videoStatusText.value = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
            } catch (t: Throwable) {
                _videoStatusText.value = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
            } finally {
                _isVideoGenerating.value = false
            }
        }
    }

    // Terminal Actions
    fun setTerminalCode(code: String) { _terminalCode.value = code }
    fun runTerminalCode() {
        val code = _terminalCode.value.trim()
        if (code.isEmpty()) return
        val quota = tryConsumeAiQuota(DailyQuotaBucket.AGENT_AND_CODE)
        if (!quota.allowed) {
            _terminalOutput.value = "⚠️ ${quota.message}"
            return
        }
        viewModelScope.launch {
            _isTerminalRunning.value = true
            _terminalOutput.value = "Analyzing & tracing code with 03 AI Compiler Check..."
            try {
                val trace = GeminiMultiTaskEngine.generateText(
                    systemInstruction = "You are a strict Code Execution & Static Analysis Tracer. Inspect the user's code snippet: (1) show expected STDOUT if valid, (2) report any syntax/logic/security bugs, (3) state time complexity. Be factual and concise.",
                    prompt = code,
                    preferFastLite = true,
                    maxTokens = 1024
                )
                _terminalOutput.value = trace
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                _terminalOutput.value = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
            } catch (t: Throwable) {
                _terminalOutput.value = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
            } finally {
                _isTerminalRunning.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopLiveHumanConversation()
        voiceAssistant.shutdown()
        playBillingManager.release()
    }
}
