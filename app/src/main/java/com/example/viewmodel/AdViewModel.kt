package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdCategory
import com.example.data.AdPackageTier
import com.example.data.SponsoredAd
import com.example.data.SponsoredAdRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AdFeedUiState {
    data object SignedOut : AdFeedUiState
    data object Loading : AdFeedUiState
    data class Success(val ads: List<SponsoredAd>) : AdFeedUiState
    data class Error(val message: String) : AdFeedUiState
}

class AdViewModel(
    private val repository: SponsoredAdRepository?,
    val currentUserId: String?,
    val userEmail: String?,
    val isEmailVerified: Boolean
) : ViewModel() {

    val isSignedIn: Boolean
        get() = repository != null && !currentUserId.isNullOrBlank()

    val isVerifiedFounder: Boolean
        get() = isSignedIn && isEmailVerified && userEmail.equals(SponsoredAdRepository.FOUNDER_EMAIL, ignoreCase = true)

    val activeAdsState: StateFlow<AdFeedUiState> = if (repository != null && !currentUserId.isNullOrBlank()) {
        repository.observeActiveAds()
            .map<List<SponsoredAd>, AdFeedUiState> { AdFeedUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing active ads", rootError)
                emit(AdFeedUiState.Error(rootError.message ?: "Failed to load sponsored ads"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = AdFeedUiState.Loading
            )
    } else {
        MutableStateFlow<AdFeedUiState>(AdFeedUiState.SignedOut).asStateFlow()
    }

    val myAdsState: StateFlow<AdFeedUiState> = if (repository != null && !currentUserId.isNullOrBlank()) {
        repository.observeMyAds(currentUserId)
            .map<List<SponsoredAd>, AdFeedUiState> { AdFeedUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing user campaigns", rootError)
                emit(AdFeedUiState.Error(rootError.message ?: "Failed to load your ad campaigns"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = AdFeedUiState.Loading
            )
    } else {
        MutableStateFlow<AdFeedUiState>(AdFeedUiState.SignedOut).asStateFlow()
    }

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _showAdExchangeDialog = MutableStateFlow(false)
    val showAdExchangeDialog: StateFlow<Boolean> = _showAdExchangeDialog.asStateFlow()

    private val _preselectedCategory = MutableStateFlow(AdCategory.SHOPPING_MALL)
    val preselectedCategory: StateFlow<AdCategory> = _preselectedCategory.asStateFlow()

    private val recordedImpressions = mutableSetOf<String>()

    fun openAdExchange(category: AdCategory = AdCategory.SHOPPING_MALL) {
        _preselectedCategory.value = category
        _showAdExchangeDialog.value = true
    }

    fun closeAdExchange() {
        _showAdExchangeDialog.value = false
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun publishPaidAd(
        advertiserName: String,
        category: AdCategory,
        headline: String,
        description: String,
        actionUrl: String,
        ctaLabel: String,
        packageTier: AdPackageTier,
        playOrderId: String,
        onSuccess: () -> Unit = {}
    ) {
        val repo = repository
        if (repo == null || !isSignedIn) {
            _actionMessage.value = "Please sign in with Google inside 03 AdExchange to publish ads."
            return
        }
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repo.createAd(
                advertiserName = advertiserName,
                category = category,
                headline = headline,
                description = description,
                actionUrl = actionUrl,
                ctaLabel = ctaLabel,
                packageTier = packageTier,
                playOrderId = playOrderId
            )
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "Ad Published Live on 03 Global ASI Master Suite!"
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not publish ad."
            }
        }
    }

    fun toggleAdStatus(adId: String, isActive: Boolean) {
        val repo = repository ?: return
        if (!isSignedIn) return
        viewModelScope.launch {
            val result = repo.setAdStatus(adId, isActive)
            result.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not update ad status."
            }
        }
    }

    fun deleteAd(adId: String) {
        val repo = repository ?: return
        if (!isSignedIn) return
        viewModelScope.launch {
            val result = repo.deleteAd(adId)
            result.onSuccess {
                _actionMessage.value = "Ad campaign deleted."
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not delete ad."
            }
        }
    }

    fun recordClick(adId: String) {
        val repo = repository ?: return
        if (!isSignedIn || adId.isBlank()) return
        viewModelScope.launch {
            repo.recordAdClick(adId)
        }
    }

    fun recordImpressionOnce(adId: String) {
        val repo = repository ?: return
        if (!isSignedIn || adId.isBlank() || !recordedImpressions.add(adId)) return
        viewModelScope.launch {
            repo.recordAdImpression(adId)
        }
    }

    private companion object {
        const val TAG = "AdViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
