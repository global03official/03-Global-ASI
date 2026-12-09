package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyQuotaPolicyTest {

    private class InMemoryQuotaStore : DailyQuotaKeyValueStore {
        private val strings = mutableMapOf<String, String>()
        private val ints = mutableMapOf<String, Int>()

        override fun getString(key: String, default: String): String = strings[key] ?: default
        override fun getInt(key: String, default: Int): Int = ints[key] ?: default
        override fun putDateAndCounts(dateKey: String, counts: Map<DailyQuotaBucket, Int>) {
            strings["quota_date"] = dateKey
            counts.forEach { (bucket, count) ->
                ints["used_${bucket.name}"] = count
            }
        }
    }

    @Test
    fun allVipTiersHaveStrictFiniteDailyLimits() {
        val allTiers = listOf(
            SubscriptionTier.FREE,
            SubscriptionTier.CREATOR_PRO,
            SubscriptionTier.AGENT_PRO,
            SubscriptionTier.SOVEREIGN_VIP,
            SubscriptionTier.LIFETIME_VIP
        )

        allTiers.forEach { tier ->
            val limits = DailyQuotaPolicy.limitsFor(tier, emptySet(), isVerifiedFounder = false)
            assertTrue("${tier.name} chat/voice limit should be finite > 0", limits.chatAndVoicePerDay in 1..200)
            assertTrue("${tier.name} vipAiLabs limit should be finite > 0", limits.vipAiLabsPerDay in 1..200)
            assertTrue("${tier.name} agentAndCode limit should be finite > 0", limits.agentAndCodePerDay in 1..100)
            assertTrue("${tier.name} imageGen limit should be finite > 0 and <= 20", limits.imageGenPerDay in 1..20)
        }

        val vipLimits = DailyQuotaPolicy.limitsFor(SubscriptionTier.SOVEREIGN_VIP)
        assertEquals(120, vipLimits.chatAndVoicePerDay)
        assertEquals(60, vipLimits.vipAiLabsPerDay)
        assertEquals(35, vipLimits.agentAndCodePerDay)
        assertEquals(8, vipLimits.imageGenPerDay)
    }

    @Test
    fun freeTierHasUnlockedDailyImageAllowanceAndProPassBoostsIt() {
        val baseFree = DailyQuotaPolicy.limitsFor(SubscriptionTier.FREE)
        assertEquals(2, baseFree.imageGenPerDay)
        assertEquals(5, baseFree.vipAiLabsPerDay)
        assertEquals(4, DailyQuotaPolicy.limitsFor(SubscriptionTier.CREATOR_PRO).imageGenPerDay)
        assertEquals(6, DailyQuotaPolicy.limitsFor(SubscriptionTier.AGENT_PRO).imageGenPerDay)

        val mediaPassLimits = DailyQuotaPolicy.limitsFor(
            tier = SubscriptionTier.FREE,
            unlockedProToolKeys = setOf("TOOL_AI_VIDEO_IMAGE_GEN")
        )
        assertEquals(6, mediaPassLimits.imageGenPerDay)
        assertEquals(15, mediaPassLimits.vipAiLabsPerDay)
    }

    @Test
    fun dailyQuotaTrackerAllowsFreeImagesUpToDailyLimitAndResetsNextDay() {
        var fakeDate = "2026-12-09"
        val tracker = DailyQuotaTracker(
            store = InMemoryQuotaStore(),
            dateProvider = { fakeDate }
        )

        // Citizen Free gets 2 AI images/day for free
        repeat(2) { idx ->
            val ok = tracker.tryConsume(DailyQuotaBucket.IMAGE_GEN, SubscriptionTier.FREE)
            assertTrue("Free image ${idx + 1} should succeed", ok.allowed)
            assertEquals(2 - (idx + 1), ok.remainingAfter)
        }

        // 3rd image on Free on same day MUST be blocked
        val blockedFree = tracker.tryConsume(DailyQuotaBucket.IMAGE_GEN, SubscriptionTier.FREE)
        assertFalse("3rd image on Free should be blocked by 2/day cap", blockedFree.allowed)
        assertEquals(0, blockedFree.remainingAfter)

        // Advancing to next day resets Free AI image allowance back to 2
        fakeDate = "2026-12-10"
        val resetFree = tracker.tryConsume(DailyQuotaBucket.IMAGE_GEN, SubscriptionTier.FREE)
        assertTrue("Next day should reset free AI image quota", resetFree.allowed)
        assertEquals(1, resetFree.remainingAfter)
    }

    @Test
    fun dailyQuotaTrackerBlocksWhenExhaustedAndResetsNextDay() {
        var fakeDate = "2026-12-09"
        val tracker = DailyQuotaTracker(
            store = InMemoryQuotaStore(),
            dateProvider = { fakeDate }
        )

        // Creator Pro gets 3 agent/code runs per day
        repeat(3) { idx ->
            val res = tracker.tryConsume(
                bucket = DailyQuotaBucket.AGENT_AND_CODE,
                tier = SubscriptionTier.CREATOR_PRO
            )
            assertTrue("Run ${idx + 1} should succeed", res.allowed)
            assertEquals(3 - (idx + 1), res.remainingAfter)
        }

        // 4th run on the same day MUST be blocked
        val blocked = tracker.tryConsume(
            bucket = DailyQuotaBucket.AGENT_AND_CODE,
            tier = SubscriptionTier.CREATOR_PRO
        )
        assertFalse("4th run should be blocked by Creator Pro 3/day cap", blocked.allowed)
        assertEquals(0, blocked.remainingAfter)

        // Sovereign VIP user gets 8 AI images/day max (not unlimited)
        repeat(8) {
            val ok = tracker.tryConsume(DailyQuotaBucket.IMAGE_GEN, SubscriptionTier.SOVEREIGN_VIP)
            assertTrue(ok.allowed)
        }
        val blockedImage = tracker.tryConsume(DailyQuotaBucket.IMAGE_GEN, SubscriptionTier.SOVEREIGN_VIP)
        assertFalse("9th image on Sovereign VIP should be blocked", blockedImage.allowed)

        // Advancing date resets both buckets cleanly
        fakeDate = "2026-12-10"
        val nextDayRes = tracker.tryConsume(DailyQuotaBucket.AGENT_AND_CODE, SubscriptionTier.CREATOR_PRO)
        assertTrue(nextDayRes.allowed)
        assertEquals(2, nextDayRes.remainingAfter)
    }
}
