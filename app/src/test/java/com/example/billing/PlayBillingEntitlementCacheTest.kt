package com.example.billing

import com.example.data.PaymentProof
import com.example.data.SubscriptionTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayBillingEntitlementCacheTest {

    @Test
    fun cachedSubscriptionExpiresStrictlyAfter28DaysOrRollback() {
        val t0 = 1_700_000_000_000L
        val day27 = t0 + (27L * 24L * 60L * 60L * 1000L)
        val day28 = t0 + PaymentProof.VALIDITY_MILLIS

        // Active within 28 days
        assertEquals(
            SubscriptionTier.SOVEREIGN_VIP,
            PlayBillingEntitlementCache.resolveCachedTier(
                savedTier = SubscriptionTier.SOVEREIGN_VIP,
                syncEpochMs = t0,
                purchaseTimeMs = t0,
                effectiveNowMs = day27
            )
        )

        // Exact 28-day boundary expires back to FREE
        assertEquals(
            SubscriptionTier.FREE,
            PlayBillingEntitlementCache.resolveCachedTier(
                savedTier = SubscriptionTier.SOVEREIGN_VIP,
                syncEpochMs = t0,
                purchaseTimeMs = t0,
                effectiveNowMs = day28
            )
        )

        // Even if cache was re-synced on day 27, original purchaseTimeMs > 28 days expires back to FREE
        assertEquals(
            SubscriptionTier.FREE,
            PlayBillingEntitlementCache.resolveCachedTier(
                savedTier = SubscriptionTier.CREATOR_PRO,
                syncEpochMs = day27,
                purchaseTimeMs = t0,
                effectiveNowMs = day28
            )
        )

        // Missing syncEpochMs or rolled-back clock resets cached subscription to FREE
        assertEquals(
            SubscriptionTier.FREE,
            PlayBillingEntitlementCache.resolveCachedTier(
                savedTier = SubscriptionTier.AGENT_PRO,
                syncEpochMs = 0L,
                purchaseTimeMs = 0L,
                effectiveNowMs = day27
            )
        )
        assertEquals(
            SubscriptionTier.FREE,
            PlayBillingEntitlementCache.resolveCachedTier(
                savedTier = SubscriptionTier.AGENT_PRO,
                syncEpochMs = day27,
                purchaseTimeMs = t0,
                effectiveNowMs = t0
            )
        )

        // Lifetime tier remains entitled permanently
        assertEquals(
            SubscriptionTier.LIFETIME_VIP,
            PlayBillingEntitlementCache.resolveCachedTier(
                savedTier = SubscriptionTier.LIFETIME_VIP,
                syncEpochMs = t0,
                purchaseTimeMs = t0,
                effectiveNowMs = day28 + PaymentProof.VALIDITY_MILLIS
            )
        )
    }

    @Test
    fun nonAutoRenewingPlayPurchaseExpiresAfter28Days() {
        val purchaseTime = 1_700_000_000_000L
        val day27 = purchaseTime + (27L * 24L * 60L * 60L * 1000L)
        val day28 = purchaseTime + PaymentProof.VALIDITY_MILLIS

        assertTrue(
            PlayBillingEntitlementCache.isPlayPurchaseActive(
                tier = SubscriptionTier.CREATOR_PRO,
                isAutoRenewing = false,
                purchaseTimeMs = purchaseTime,
                effectiveNowMs = day27
            )
        )
        assertFalse(
            PlayBillingEntitlementCache.isPlayPurchaseActive(
                tier = SubscriptionTier.CREATOR_PRO,
                isAutoRenewing = false,
                purchaseTimeMs = purchaseTime,
                effectiveNowMs = day28
            )
        )
        assertTrue(
            PlayBillingEntitlementCache.isPlayPurchaseActive(
                tier = SubscriptionTier.SOVEREIGN_VIP,
                isAutoRenewing = true,
                purchaseTimeMs = purchaseTime,
                effectiveNowMs = day28 + PaymentProof.VALIDITY_MILLIS
            )
        )
    }
}
