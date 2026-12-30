package com.example.billing

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.data.AdPackageTier
import com.example.data.PaymentProof
import com.example.data.SubscriptionTier
import com.example.util.MonotonicTimeGuard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class BillingConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    UNAVAILABLE
}

data class VerifiedAdPayment(
    val packageTier: AdPackageTier,
    val productId: String,
    val orderId: String,
    val purchaseToken: String
)

data class BillingUiState(
    val connectionState: BillingConnectionState = BillingConnectionState.DISCONNECTED,
    val statusMessage: String = "Connecting to Google Play Billing...",
    val entitledTier: SubscriptionTier = SubscriptionTier.FREE,
    val livePrices: Map<String, String> = emptyMap(),
    val availableProductIds: Set<String> = emptySet(),
    val activeProductId: String? = null,
    val activeOrderId: String? = null,
    val isPendingPurchase: Boolean = false,
    val isBusy: Boolean = false,
    val lastEventMessage: String? = null,
    val lastSyncTimestamp: String? = null,
    val verifiedAdPayment: VerifiedAdPayment? = null
)

internal object PlayBillingEntitlementCache {
    fun resolveCachedTier(
        savedTier: SubscriptionTier,
        syncEpochMs: Long,
        purchaseTimeMs: Long,
        effectiveNowMs: Long
    ): SubscriptionTier {
        if (savedTier == SubscriptionTier.FREE) return SubscriptionTier.FREE
        if (!savedTier.isSubscription) return savedTier
        if (syncEpochMs <= 0L) return SubscriptionTier.FREE
        val elapsedSinceSync = effectiveNowMs - syncEpochMs
        if (elapsedSinceSync < 0L || elapsedSinceSync >= PaymentProof.VALIDITY_MILLIS) {
            return SubscriptionTier.FREE
        }
        if (purchaseTimeMs > 0L && (effectiveNowMs - purchaseTimeMs) >= PaymentProof.VALIDITY_MILLIS) {
            return SubscriptionTier.FREE
        }
        return savedTier
    }

    fun isPlayPurchaseActive(
        tier: SubscriptionTier,
        isAutoRenewing: Boolean,
        purchaseTimeMs: Long,
        effectiveNowMs: Long
    ): Boolean {
        if (!tier.isSubscription) return true
        if (isAutoRenewing) return true
        if (purchaseTimeMs <= 0L) return true
        val elapsed = effectiveNowMs - purchaseTimeMs
        return elapsed in 0L until PaymentProof.VALIDITY_MILLIS
    }
}

class PlayBillingManager(
    context: Context,
    private val scope: CoroutineScope
) {
    companion object {
        private const val PREFS_NAME = "03_asi_billing_prefs"
        private const val KEY_VERIFIED_TIER = "verified_tier"
        private const val KEY_ORDER_ID = "verified_order_id"
        private const val KEY_PRODUCT_ID = "verified_product_id"
        private const val KEY_LAST_SYNC = "last_sync"
        private const val KEY_SYNC_EPOCH_MS = "last_sync_epoch_ms"
        private const val KEY_PURCHASE_TIME_MS = "purchase_time_ms"
    }

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val productDetailsCache = mutableMapOf<String, ProductDetails>()

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        handlePurchasesUpdate(billingResult, purchases)
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    private fun loadInitialState(): BillingUiState {
        val savedTierName = prefs.getString(KEY_VERIFIED_TIER, SubscriptionTier.FREE.name)
        val rawSavedTier = SubscriptionTier.entries.firstOrNull { it.name == savedTierName }
            ?: SubscriptionTier.FREE
        val effectiveNowMs = MonotonicTimeGuard.getEffectiveNowMillis(appContext)
        val syncEpochMs = prefs.getLong(KEY_SYNC_EPOCH_MS, 0L)
        val purchaseTimeMs = prefs.getLong(KEY_PURCHASE_TIME_MS, 0L)
        val validTier = PlayBillingEntitlementCache.resolveCachedTier(
            savedTier = rawSavedTier,
            syncEpochMs = syncEpochMs,
            purchaseTimeMs = purchaseTimeMs,
            effectiveNowMs = effectiveNowMs
        )
        if (rawSavedTier != SubscriptionTier.FREE && validTier == SubscriptionTier.FREE) {
            clearCachedEntitlementPrefs()
            return BillingUiState(
                entitledTier = SubscriptionTier.FREE,
                activeOrderId = null,
                activeProductId = null,
                lastSyncTimestamp = prefs.getString(KEY_LAST_SYNC, null)
            )
        }
        return BillingUiState(
            entitledTier = validTier,
            activeOrderId = prefs.getString(KEY_ORDER_ID, null),
            activeProductId = prefs.getString(KEY_PRODUCT_ID, null),
            lastSyncTimestamp = prefs.getString(KEY_LAST_SYNC, null)
        )
    }

    private fun clearCachedEntitlementPrefs() {
        prefs.edit()
            .putString(KEY_VERIFIED_TIER, SubscriptionTier.FREE.name)
            .remove(KEY_ORDER_ID)
            .remove(KEY_PRODUCT_ID)
            .remove(KEY_SYNC_EPOCH_MS)
            .remove(KEY_PURCHASE_TIME_MS)
            .apply()
    }

    private fun expireStaleCacheIfNeeded() {
        val current = _uiState.value.entitledTier
        if (current == SubscriptionTier.FREE || !current.isSubscription) return
        val effectiveNowMs = MonotonicTimeGuard.getEffectiveNowMillis(appContext)
        val syncEpochMs = prefs.getLong(KEY_SYNC_EPOCH_MS, 0L)
        val purchaseTimeMs = prefs.getLong(KEY_PURCHASE_TIME_MS, 0L)
        val resolved = PlayBillingEntitlementCache.resolveCachedTier(
            savedTier = current,
            syncEpochMs = syncEpochMs,
            purchaseTimeMs = purchaseTimeMs,
            effectiveNowMs = effectiveNowMs
        )
        if (resolved == SubscriptionTier.FREE) {
            clearCachedEntitlementPrefs()
            _uiState.update {
                it.copy(
                    entitledTier = SubscriptionTier.FREE,
                    activeOrderId = null,
                    activeProductId = null,
                    lastEventMessage = "28-day Play subscription validity expired. Renew to re-unlock VIP tools."
                )
            }
        }
    }

    fun connectAndSync() {
        if (billingClient.isReady) {
            queryAllProductsAndPurchases()
            return
        }
        _uiState.update {
            it.copy(
                connectionState = BillingConnectionState.CONNECTING,
                statusMessage = "Connecting to Google Play Billing..."
            )
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                when (billingResult.responseCode) {
                    BillingClient.BillingResponseCode.OK -> {
                        _uiState.update {
                            it.copy(
                                connectionState = BillingConnectionState.CONNECTED,
                                statusMessage = "Google Play Billing Ready • Syncing SKUs..."
                            )
                        }
                        queryAllProductsAndPurchases()
                    }
                    BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                        _uiState.update {
                            it.copy(
                                connectionState = BillingConnectionState.UNAVAILABLE,
                                statusMessage = "Play Store Billing unavailable on this device/build (${billingResult.debugMessage.ifBlank { "Sign in to Play Store" }})"
                            )
                        }
                    }
                    else -> {
                        _uiState.update {
                            it.copy(
                                connectionState = BillingConnectionState.DISCONNECTED,
                                statusMessage = "Play Billing setup code ${billingResult.responseCode}: ${billingResult.debugMessage}"
                            )
                        }
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                _uiState.update {
                    it.copy(
                        connectionState = BillingConnectionState.DISCONNECTED,
                        statusMessage = "Play Billing disconnected (auto-reconnect armed)"
                    )
                }
            }
        })
    }

    fun refreshPurchases() {
        expireStaleCacheIfNeeded()
        if (!billingClient.isReady) {
            connectAndSync()
            return
        }
        queryActivePurchases()
    }

    fun restorePurchases() {
        _uiState.update { it.copy(isBusy = true, lastEventMessage = "Checking Google Play purchase history...") }
        if (!billingClient.isReady) {
            connectAndSync()
        } else {
            queryAllProductsAndPurchases()
        }
    }

    fun clearEventMessage() {
        _uiState.update { it.copy(lastEventMessage = null) }
    }

    fun clearVerifiedAdPayment() {
        _uiState.update { it.copy(verifiedAdPayment = null) }
    }

    private fun queryAllProductsAndPurchases() {
        queryProductsForType(BillingClient.ProductType.SUBS)
        queryProductsForType(BillingClient.ProductType.INAPP)
        queryActivePurchases()
    }

    private fun queryProductsForType(@BillingClient.ProductType productType: String) {
        val subscriptionProductIds = SubscriptionTier.entries.filter { tier ->
            tier.productId != null &&
                ((productType == BillingClient.ProductType.SUBS && tier.isSubscription) ||
                    (productType == BillingClient.ProductType.INAPP && !tier.isSubscription))
        }.mapNotNull { it.productId }

        val adProductIds = if (productType == BillingClient.ProductType.INAPP) {
            AdPackageTier.paidPackages.mapNotNull { it.playProductId }
        } else {
            emptyList()
        }

        val allProductIds = (subscriptionProductIds + adProductIds).distinct()
        if (allProductIds.isEmpty()) return

        val productList = allProductIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(productType)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val list = queryProductDetailsResult.productDetailsList
                val updatedPrices = _uiState.value.livePrices.toMutableMap()
                val updatedIds = _uiState.value.availableProductIds.toMutableSet()

                for (details in list) {
                    productDetailsCache[details.productId] = details
                    updatedIds.add(details.productId)
                    val formattedPrice = extractFormattedPrice(details)
                    if (!formattedPrice.isNullOrBlank()) {
                        updatedPrices[details.productId] = formattedPrice
                    }
                }

                val totalConfigured = updatedIds.size
                val statusMsg = if (totalConfigured > 0) {
                    "Play Billing Live • $totalConfigured Console SKUs active"
                } else {
                    "Play Billing Connected • Waiting for Play Console SKUs"
                }
                _uiState.update {
                    it.copy(
                        connectionState = BillingConnectionState.CONNECTED,
                        livePrices = updatedPrices,
                        availableProductIds = updatedIds,
                        statusMessage = statusMsg,
                        isBusy = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Product query code ${billingResult.responseCode}: ${billingResult.debugMessage}"
                    )
                }
            }
        }
    }

    private fun extractFormattedPrice(details: ProductDetails): String? {
        return if (details.productType == BillingClient.ProductType.SUBS) {
            details.subscriptionOfferDetails
                ?.firstOrNull()
                ?.pricingPhases
                ?.pricingPhaseList
                ?.firstOrNull()
                ?.formattedPrice
        } else {
            details.oneTimePurchaseOfferDetailsList
                ?.firstOrNull()
                ?.formattedPrice
                ?: details.oneTimePurchaseOfferDetails?.formattedPrice
        }
    }

    private fun queryActivePurchases() {
        val collectedPurchases = mutableListOf<Purchase>()
        var subsDone = false
        var inappDone = false
        var subsOk = false
        var inappOk = false

        fun finalizeQueryIfComplete() {
            if (!subsDone || !inappDone) return
            if (subsOk || inappOk) {
                evaluateActivePurchases(collectedPurchases, isRestore = true)
            } else {
                _uiState.update { it.copy(isBusy = false) }
            }
        }

        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        billingClient.queryPurchasesAsync(subsParams) { result, purchases ->
            subsDone = true
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                subsOk = true
                collectedPurchases.addAll(purchases)
            }
            finalizeQueryIfComplete()
        }

        val inappParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(inappParams) { result, purchases ->
            inappDone = true
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                inappOk = true
                collectedPurchases.addAll(purchases)
            }
            finalizeQueryIfComplete()
        }
    }

    private fun handlePurchasesUpdate(billingResult: BillingResult, purchases: List<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    evaluateActivePurchases(purchases, isRestore = false)
                } else {
                    _uiState.update {
                        it.copy(isBusy = false, lastEventMessage = "No purchase records returned.")
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        lastEventMessage = "Purchase canceled by user."
                    )
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        lastEventMessage = "Item already owned on Google Play — restoring entitlement..."
                    )
                }
                queryActivePurchases()
            }
            BillingClient.BillingResponseCode.ITEM_UNAVAILABLE -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        lastEventMessage = "Product not yet published in Google Play Console."
                    )
                }
            }
            else -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        lastEventMessage = "Google Play response (${billingResult.responseCode}): ${billingResult.debugMessage}"
                    )
                }
            }
        }
    }

    private fun evaluateActivePurchases(purchases: List<Purchase>, isRestore: Boolean) {
        val effectiveNowMs = MonotonicTimeGuard.getEffectiveNowMillis(appContext)
        var highestTier = SubscriptionTier.FREE
        var highestOrderId: String? = null
        var highestProductId: String? = null
        var highestPurchaseTimeMs = 0L
        var hasPending = false

        for (purchase in purchases) {
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    val matchedAdProductId = purchase.products.firstOrNull { AdPackageTier.fromProductId(it) != null }
                    val adTier = matchedAdProductId?.let { AdPackageTier.fromProductId(it) }
                    if (matchedAdProductId != null && adTier != null) {
                        consumeAdPurchase(purchase, adTier, matchedAdProductId)
                    } else {
                        if (!purchase.isAcknowledged) {
                            acknowledgePurchase(purchase)
                        }
                        for (productId in purchase.products) {
                            val matchedTier = SubscriptionTier.entries.firstOrNull { it.productId == productId }
                            if (matchedTier != null &&
                                matchedTier.rank > highestTier.rank &&
                                PlayBillingEntitlementCache.isPlayPurchaseActive(
                                    tier = matchedTier,
                                    isAutoRenewing = purchase.isAutoRenewing,
                                    purchaseTimeMs = purchase.purchaseTime,
                                    effectiveNowMs = effectiveNowMs
                                )
                            ) {
                                highestTier = matchedTier
                                highestOrderId = purchase.orderId
                                highestProductId = productId
                                highestPurchaseTimeMs = purchase.purchaseTime
                            }
                        }
                    }
                }
                Purchase.PurchaseState.PENDING -> {
                    hasPending = true
                }
                else -> Unit
            }
        }

        val now = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(effectiveNowMs))
        prefs.edit()
            .putString(KEY_VERIFIED_TIER, highestTier.name)
            .putString(KEY_ORDER_ID, highestOrderId)
            .putString(KEY_PRODUCT_ID, highestProductId)
            .putString(KEY_LAST_SYNC, now)
            .putLong(KEY_SYNC_EPOCH_MS, if (highestTier != SubscriptionTier.FREE) effectiveNowMs else 0L)
            .putLong(KEY_PURCHASE_TIME_MS, if (highestTier != SubscriptionTier.FREE) highestPurchaseTimeMs else 0L)
            .apply()

        val message = when {
            highestTier != SubscriptionTier.FREE ->
                "Verified via Google Play: ${highestTier.title} ACTIVE!"
            hasPending ->
                "Payment pending confirmation from Google Play (UPI/cash approval pending)."
            isRestore ->
                "Checked Google Play account: Active plans synced."
            else -> null
        }

        _uiState.update {
            it.copy(
                entitledTier = highestTier,
                activeOrderId = highestOrderId,
                activeProductId = highestProductId,
                isPendingPurchase = hasPending,
                isBusy = false,
                lastSyncTimestamp = now,
                lastEventMessage = message ?: it.lastEventMessage
            )
        }
    }

    private fun consumeAdPurchase(
        purchase: Purchase,
        adTier: AdPackageTier,
        productId: String
    ) {
        val params = ConsumeParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        scope.launch(Dispatchers.IO) {
            billingClient.consumeAsync(params) { consumeResult, token ->
                if (consumeResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    val orderId = purchase.orderId ?: "GPA-${System.currentTimeMillis()}"
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            verifiedAdPayment = VerifiedAdPayment(
                                packageTier = adTier,
                                productId = productId,
                                orderId = orderId,
                                purchaseToken = token
                            ),
                            lastEventMessage = "Google Play payment verified (${adTier.badgeText})! Publishing ad..."
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            lastEventMessage = "Ad payment consumption error (${consumeResult.responseCode}): ${consumeResult.debugMessage}"
                        )
                    }
                }
            }
        }
    }

    private fun acknowledgePurchase(purchase: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        scope.launch(Dispatchers.IO) {
            billingClient.acknowledgePurchase(params) { ackResult ->
                if (ackResult.responseCode != BillingClient.BillingResponseCode.OK) {
                    _uiState.update {
                        it.copy(
                            lastEventMessage = "Acknowledge warning (${ackResult.responseCode}): ${ackResult.debugMessage}"
                        )
                    }
                }
            }
        }
    }

    fun launchPurchase(activity: Activity, tier: SubscriptionTier) {
        val productId = tier.productId ?: return
        launchProductCheckout(activity, productId, tier.isSubscription)
    }

    fun launchAdPurchase(activity: Activity, packageTier: AdPackageTier) {
        val productId = packageTier.playProductId ?: return
        launchProductCheckout(activity, productId, isSubscription = false)
    }

    private fun launchProductCheckout(
        activity: Activity,
        productId: String,
        isSubscription: Boolean
    ) {
        if (!billingClient.isReady) {
            _uiState.update {
                it.copy(lastEventMessage = "Connecting to Google Play... please tap again in a second.")
            }
            connectAndSync()
            return
        }

        val details = productDetailsCache[productId]
        if (details == null) {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    lastEventMessage = "SKU '$productId' not found yet on Play Store. Upload build to Play Console Internal Testing & create in-app product '$productId'."
                )
            }
            queryAllProductsAndPurchases()
            return
        }

        val paramsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (isSubscription) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken.isNullOrBlank()) {
                _uiState.update {
                    it.copy(lastEventMessage = "No active base plan / offer token found in Play Console for $productId.")
                }
                return
            }
            paramsBuilder.setOfferToken(offerToken)
        } else {
            val oneTimeToken = details.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken
            if (!oneTimeToken.isNullOrBlank()) {
                paramsBuilder.setOfferToken(oneTimeToken)
            }
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(paramsBuilder.build()))
            .build()

        _uiState.update { it.copy(isBusy = true, lastEventMessage = null) }
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _uiState.update {
                it.copy(
                    isBusy = false,
                    lastEventMessage = "Could not open Google Play checkout (code ${result.responseCode}): ${result.debugMessage}"
                )
            }
        }
    }

    fun release() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}
