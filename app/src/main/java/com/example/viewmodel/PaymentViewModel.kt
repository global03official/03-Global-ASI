package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.billing.PaytmGatewayClient
import com.example.billing.PaytmHealthResponse
import com.example.billing.PaytmInitiateResponse
import com.example.billing.PaytmVerifyResponse
import com.example.data.AccountProfileState
import com.example.data.AdPackageTier
import com.example.data.DeleteAccountOutcome
import com.example.data.DirectPayoutRepository
import com.example.data.OwnerPayoutConfig
import com.example.data.PaymentItemType
import com.example.data.PaymentProof
import com.example.data.PaymentVerificationStatus
import com.example.data.SponsoredAdRepository
import com.example.data.SubscriptionEntitlementEvaluator
import com.example.data.SubscriptionEntitlementSnapshot
import com.example.data.SubscriptionTier
import com.example.data.UserAccountProfile
import com.example.data.UserProfileRepository
import com.example.util.MonotonicTimeGuard
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PaymentViewModel(
    private val repository: DirectPayoutRepository?,
    val currentUserId: String?,
    val userEmail: String?,
    val isEmailVerified: Boolean,
    private val appContext: Context? = null,
    private val profileRepository: UserProfileRepository? = null,
    val userDisplayName: String? = null
) : ViewModel() {

    private val _clockMillis = MutableStateFlow(
        MonotonicTimeGuard.getEffectiveNowMillis(appContext)
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(CLOCK_TICK_MILLIS)
                _clockMillis.value = MonotonicTimeGuard.getEffectiveNowMillis(
                    context = appContext,
                    knownServerTimestampsMillis = extractServerTimestamps(myPaymentProofs.value)
                )
            }
        }
    }

    fun refreshSubscriptionValidity() {
        _clockMillis.value = MonotonicTimeGuard.getEffectiveNowMillis(
            context = appContext,
            knownServerTimestampsMillis = extractServerTimestamps(myPaymentProofs.value)
        )
    }

    private fun extractServerTimestamps(proofs: List<PaymentProof>): List<Long> =
        proofs.flatMap { p ->
            listOfNotNull(p.createdAt?.toDate()?.time, p.updatedAt?.toDate()?.time)
        }

    val isSignedIn: Boolean
        get() = repository != null && !currentUserId.isNullOrBlank()

    val userProfileId: String
        get() = com.example.data.UserProfileIdGenerator.forUid(currentUserId)

    val isVerifiedFounder: Boolean
        get() = isSignedIn &&
            isEmailVerified &&
            userEmail.equals(SponsoredAdRepository.FOUNDER_EMAIL, ignoreCase = true)

    val accountProfileState: StateFlow<AccountProfileState> = if (profileRepository != null && !currentUserId.isNullOrBlank()) {
        profileRepository.observeOwnProfile(
            userId = currentUserId,
            email = userEmail.orEmpty(),
            suggestedName = userDisplayName.orEmpty()
        ).catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing 18+ account profile", firestoreError ?: error)
            emit(AccountProfileState.Error((firestoreError ?: error).message ?: "Unable to verify 18+ account profile."))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = profileRepository.getCachedProfile(currentUserId)
                ?.let { AccountProfileState.Registered(it) }
                ?: AccountProfileState.Loading
        )
    } else {
        MutableStateFlow<AccountProfileState>(AccountProfileState.SignedOut).asStateFlow()
    }

    val ownerPayoutConfig: StateFlow<OwnerPayoutConfig> = if (repository != null) {
        repository.observeOwnerPayoutConfig()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing owner payout config", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = repository.getCachedOwnerPayoutConfig()
            )
    } else {
        MutableStateFlow(OwnerPayoutConfig()).asStateFlow()
    }

    val myPaymentProofs: StateFlow<List<PaymentProof>> = if (repository != null && !currentUserId.isNullOrBlank()) {
        repository.observeMyPaymentProofs(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing my payment proofs", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )
    } else {
        MutableStateFlow<List<PaymentProof>>(emptyList()).asStateFlow()
    }

    val founderAllProofs: StateFlow<List<PaymentProof>> = if (repository != null && isVerifiedFounder) {
        repository.observeAllPaymentProofsForFounder()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing all payment proofs for CEO", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )
    } else {
        MutableStateFlow<List<PaymentProof>>(emptyList()).asStateFlow()
    }

    val entitlementSnapshot: StateFlow<SubscriptionEntitlementSnapshot> = combine(
        myPaymentProofs,
        _clockMillis
    ) { proofs, nowMillis ->
        val safeNowMillis = MonotonicTimeGuard.getEffectiveNowMillis(
            context = appContext,
            knownServerTimestampsMillis = extractServerTimestamps(proofs),
            wallNowMillis = nowMillis
        )
        SubscriptionEntitlementEvaluator.evaluate(proofs, safeNowMillis)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SubscriptionEntitlementSnapshot()
    )

    val highestVerifiedVipTier: StateFlow<SubscriptionTier> = entitlementSnapshot
        .map { it.activeVipTier }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SubscriptionTier.FREE
        )

    val activeVipDaysRemaining: StateFlow<Int?> = entitlementSnapshot
        .map { it.activeVipDaysRemaining }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val hasExpiredPaidPlan: StateFlow<Boolean> = entitlementSnapshot
        .map { it.hasExpiredPaidPlan }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = false
        )

    val unlockedProToolKeys: StateFlow<Set<String>> = entitlementSnapshot
        .map { it.unlockedProToolKeys }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    private val _showOwnerPayoutHubDialog = MutableStateFlow(false)
    val showOwnerPayoutHubDialog: StateFlow<Boolean> = _showOwnerPayoutHubDialog.asStateFlow()

    private val _activePaytmOrderId = MutableStateFlow<String?>(null)
    val activePaytmOrderId: StateFlow<String?> = _activePaytmOrderId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun openOwnerPayoutHub() {
        _showOwnerPayoutHubDialog.value = true
    }

    fun closeOwnerPayoutHub() {
        _showOwnerPayoutHubDialog.value = false
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun clearActivePaytmOrder() {
        _activePaytmOrderId.value = null
    }

    fun saveOwnerUpiSettings(
        upiId: String,
        payeeName: String,
        bankLabel: String,
        merchantCode: String,
        notePrefix: String,
        paytmMid: String = OwnerPayoutConfig.DEFAULT_PAYTM_MID,
        paytmGatewayUrl: String = "",
        onSaved: () -> Unit = {}
    ) {
        val repo = repository ?: return
        if (!isVerifiedFounder) {
            _actionMessage.value = "Only Founder (${SponsoredAdRepository.FOUNDER_EMAIL}) can update payout bank UPI."
            return
        }
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repo.saveOwnerPayoutConfig(
                upiId = upiId,
                payeeName = payeeName,
                bankLabel = bankLabel,
                merchantCode = merchantCode,
                notePrefix = notePrefix,
                paytmMid = paytmMid,
                paytmGatewayUrl = paytmGatewayUrl
            )
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = if (it.isPaytmGatewayReady) {
                    "Owner UPI & Automatic Paytm Gateway saved (MID: ${it.paytmMid})!"
                } else {
                    "Owner UPI '${it.upiId}' saved! All user payments now go straight to your account."
                }
                onSaved()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not save Owner UPI settings."
            }
        }
    }

    fun testPaytmGatewayServer(
        gatewayUrl: String,
        onResult: (PaytmHealthResponse) -> Unit
    ) {
        if (!isVerifiedFounder || _isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val health = PaytmGatewayClient.checkHealth(gatewayUrl)
            _isBusy.value = false
            onResult(health)
        }
    }

    fun initiatePaytmGatewayOrder(
        itemType: PaymentItemType,
        itemKey: String,
        itemTitle: String,
        amountInr: Int,
        onInitiated: (PaytmInitiateResponse) -> Unit,
        onError: (String) -> Unit
    ) {
        val repo = repository
        if (repo == null || !isSignedIn) {
            onError("Please sign in with Google first before starting Paytm automatic checkout.")
            return
        }
        val config = ownerPayoutConfig.value
        if (!config.isPaytmGatewayReady) {
            onError("Paytm Automatic Gateway Server URL is not configured yet.")
            return
        }
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val idToken = repo.getCurrentUserIdToken()
            if (idToken.isNullOrBlank()) {
                _isBusy.value = false
                onError("Could not verify Google session. Please re-sign in.")
                return@launch
            }
            val resp = PaytmGatewayClient.initiateTransaction(
                gatewayBaseUrl = config.paytmGatewayUrl,
                firebaseIdToken = idToken,
                itemType = itemType,
                itemKey = itemKey,
                itemTitle = itemTitle,
                amountInr = amountInr
            )
            _isBusy.value = false
            if (resp.ok && resp.orderId.isNotBlank() && resp.checkoutPageUrl.isNotBlank()) {
                _activePaytmOrderId.value = resp.orderId
                onInitiated(resp)
            } else {
                onError(resp.errorMessage ?: "Could not start Paytm Gateway payment.")
            }
        }
    }

    fun verifyPaytmGatewayOrder(
        orderId: String,
        onResult: (PaytmVerifyResponse) -> Unit = {}
    ) {
        val repo = repository ?: return
        val gatewayUrl = ownerPayoutConfig.value.paytmGatewayUrl
        if (!isSignedIn || !gatewayUrl.startsWith("https://")) return
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val idToken = repo.getCurrentUserIdToken()
            if (idToken.isNullOrBlank()) {
                _isBusy.value = false
                onResult(PaytmVerifyResponse(ok = false, message = "Google auth session expired."))
                return@launch
            }
            val resp = PaytmGatewayClient.verifyOrder(gatewayUrl, idToken, orderId)
            _isBusy.value = false
            if (resp.unlocked) {
                _activePaytmOrderId.value = null
                _actionMessage.value = "Paytm Verified Automatically! VIP / Feature is now ACTIVE ON."
            }
            onResult(resp)
        }
    }

    fun submitDirectUpiProof(
        itemType: PaymentItemType,
        itemKey: String,
        itemTitle: String,
        amountInr: Int,
        orderRef: String,
        ownerUpiId: String,
        paymentApp: String,
        upiTxnId: String,
        utrNumber: String,
        screenshotBase64: String,
        proofNote: String,
        autoVerified: Boolean,
        onSubmitted: (proofId: String, unlockedImmediately: Boolean) -> Unit = { _, _ -> }
    ) {
        val repo = repository
        if (repo == null || !isSignedIn) {
            _actionMessage.value = "Please sign in with Google first so your payment proof links securely to your account."
            return
        }
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repo.submitPaymentProof(
                itemType = itemType,
                itemKey = itemKey,
                itemTitle = itemTitle,
                amountInr = amountInr,
                orderRef = orderRef,
                ownerUpiId = ownerUpiId,
                paymentApp = paymentApp,
                upiTxnId = upiTxnId,
                utrNumber = utrNumber,
                screenshotBase64 = screenshotBase64,
                proofNote = proofNote,
                autoVerified = autoVerified
            )
            _isBusy.value = false
            result.onSuccess { res ->
                val msg = if (res.unlockedImmediately) {
                    "Payment Successful! Verified via UPI app & plan is now ACTIVE ON."
                } else {
                    "UTR / Proof submitted for Founder verification! Your plan unlocks as soon as approved."
                }
                _actionMessage.value = msg
                onSubmitted(res.proofId, res.unlockedImmediately)
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to record payment proof."
            }
        }
    }

    fun reviewProofAsFounder(
        proofId: String,
        approve: Boolean,
        note: String
    ) {
        val repo = repository ?: return
        if (!isVerifiedFounder || _isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val status = if (approve) PaymentVerificationStatus.APPROVED else PaymentVerificationStatus.REJECTED
            val finalNote = note.trim().ifBlank {
                if (approve) "Verified in Owner bank statement & approved." else "Transaction not found in statement. Please re-check UTR."
            }
            val result = repo.reviewPaymentProof(proofId, status, finalNote)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = if (approve) "Payment Approved! User entitlement unlocked." else "Payment marked Rejected."
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to update payment status."
            }
        }
    }

    fun findApprovedProofForAdPackage(pkg: AdPackageTier): PaymentProof? {
        return myPaymentProofs.value.firstOrNull { proof ->
            proof.itemTypeEnum == PaymentItemType.SPONSORED_AD &&
                proof.statusEnum.isUnlocked &&
                proof.itemKey == pkg.wireValue
        }
    }

    fun saveVerifiedAdultProfile(
        fullName: String,
        dayStr: String,
        monthStr: String,
        yearStr: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val repo = profileRepository
        if (repo == null || !isSignedIn) {
            onError("Google Sign-In required before saving 18+ account profile.")
            return
        }
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repo.saveVerifiedAdultProfile(
                fullName = fullName,
                dayStr = dayStr,
                monthStr = monthStr,
                yearStr = yearStr
            )
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "18+ Account Verified & Active!"
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: "Failed to save 18+ profile.")
            }
        }
    }

    fun clearProfileCacheOnSignOut() {
        profileRepository?.clearCachedProfile()
    }

    fun deleteAccountPermanently(
        onOutcome: (DeleteAccountOutcome) -> Unit
    ) {
        val repo = profileRepository
        if (repo == null || !isSignedIn) {
            onOutcome(DeleteAccountOutcome.Failed("No signed-in account found."))
            return
        }
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val outcome = repo.deleteAccountPermanently()
            _isBusy.value = false
            if (outcome is DeleteAccountOutcome.Deleted) {
                _actionMessage.value = "Account and personal data permanently deleted."
            }
            onOutcome(outcome)
        }
    }

    private companion object {
        const val TAG = "PaymentViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val CLOCK_TICK_MILLIS = 60_000L
    }
}
