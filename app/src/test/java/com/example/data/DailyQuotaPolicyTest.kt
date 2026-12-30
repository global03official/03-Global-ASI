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
    fun allTiersHaveStrictFiniteDailyLimitsIncludingChatAndVoice() {
        val allTiers = listOf(
            SubscriptionTier.FREE,
            SubscriptionTier.CREATOR_PRO,
            SubscriptionTier.AGENT_PRO,
            SubscriptionTier.SOVEREIGN_VIP,
            SubscriptionTier.LIFETIME_VIP
        )

        allTiers.forEach { tier ->
            val limits = DailyQuotaPolicy.limitsFor(tier, emptySet(), isVerifiedFounder = false)
            assertTrue("${tier.name} chat/voice limit should be finite > 0", limits.chatAndVoicePerDay in 1..1000)
            assertTrue("${tier.name} vipAiLabs limit should be finite > 0", limits.vipAiLabsPerDay in 1..200)
            assertTrue("${tier.name} agentAndCode limit should be finite > 0", limits.agentAndCodePerDay in 1..100)
            assertTrue("${tier.name} imageGen limit should be finite > 0 and <= 20", limits.imageGenPerDay in 1..20)
        }

        assertEquals(40, DailyQuotaPolicy.limitsFor(SubscriptionTier.FREE).chatAndVoicePerDay)
        assertEquals(150, DailyQuotaPolicy.limitsFor(SubscriptionTier.CREATOR_PRO).chatAndVoicePerDay)
        assertEquals(250, DailyQuotaPolicy.limitsFor(SubscriptionTier.AGENT_PRO).chatAndVoicePerDay)
        val vipLimits = DailyQuotaPolicy.limitsFor(SubscriptionTier.SOVEREIGN_VIP)
        assertEquals(400, vipLimits.chatAndVoicePerDay)
        assertEquals(60, vipLimits.vipAiLabsPerDay)
        assertEquals(35, vipLimits.agentAndCodePerDay)
        assertEquals(10, vipLimits.imageGenPerDay)
        assertEquals(600, DailyQuotaPolicy.limitsFor(SubscriptionTier.LIFETIME_VIP).chatAndVoicePerDay)
    }

    @Test
    fun chatAndVoiceEnforcesFreeDailyCapBlocksAntiSpamAndResetsNextDay() {
        var fakeDate = "2026-12-18"
        val tracker = DailyQuotaTracker(
            store = InMemoryQuotaStore(),
            dateProvider = { fakeDate }
        )

        repeat(40) { idx ->
            val res = tracker.tryConsume(DailyQuotaBucket.CHAT_AND_VOICE, SubscriptionTier.FREE)
            assertTrue("Chat & Voice call ${idx + 1} should succeed", res.allowed)
            assertEquals(40 - (idx + 1), res.remainingAfter)
        }

        val blocked = tracker.tryConsume(DailyQuotaBucket.CHAT_AND_VOICE, SubscriptionTier.FREE)
        assertFalse("41st Chat & Voice call on Free must be blocked", blocked.allowed)
        assertEquals(0, blocked.remainingAfter)

        val snap = tracker.snapshot(SubscriptionTier.FREE)
        assertFalse(snap.chatAndVoice.isUnlimitedFree)
        assertTrue(snap.chatAndVoice.isExhausted)

        // Rolling clock backward MUST NOT reset today's exhausted usage
        fakeDate = "2026-12-17"
        val rollbackAttempt = tracker.tryConsume(DailyQuotaBucket.CHAT_AND_VOICE, SubscriptionTier.FREE)
        assertFalse("Clock rollback must not reset exhausted quota", rollbackAttempt.allowed)

        // Next calendar day resets cleanly
        fakeDate = "2026-12-19"
        val nextDay = tracker.tryConsume(DailyQuotaBucket.CHAT_AND_VOICE, SubscriptionTier.FREE)
        assertTrue("Next day should reset Chat & Voice quota", nextDay.allowed)
        assertEquals(39, nextDay.remainingAfter)
    }

    @Test
    fun mergeRemoteCountsRestoresUsageAfterReinstallOrDataClear() {
        val freshStoreAfterReinstall = InMemoryQuotaStore()
        val tracker = DailyQuotaTracker(
            store = freshStoreAfterReinstall,
            dateProvider = { "2026-12-18" }
        )

        // Before cloud sync, fresh install thinks 0 used; once user signs in, cloud sends 40 used today
        val changed = tracker.mergeRemoteCounts(
            remoteDateKey = "2026-12-18",
            remoteCounts = mapOf(
                DailyQuotaBucket.CHAT_AND_VOICE to 40,
                DailyQuotaBucket.VIP_AI_LABS to 3,
                DailyQuotaBucket.AGENT_AND_CODE to 3,
                DailyQuotaBucket.IMAGE_GEN to 4
            )
        )
        assertTrue("Remote merge should update fresh local store", changed)

        val blockedChat = tracker.tryConsume(DailyQuotaBucket.CHAT_AND_VOICE, SubscriptionTier.FREE)
        assertFalse("Exhausted cloud quota must remain blocked after reinstall", blockedChat.allowed)

        val blockedImage = tracker.tryConsume(DailyQuotaBucket.IMAGE_GEN, SubscriptionTier.FREE)
        assertFalse("Exhausted cloud image quota must remain blocked after reinstall", blockedImage.allowed)
    }

    @Test
    fun freeTierHasUnlockedDailyImageAllowanceAndProPassBoostsIt() {
        val baseFree = DailyQuotaPolicy.limitsFor(SubscriptionTier.FREE)
        assertEquals(4, baseFree.imageGenPerDay)
        assertEquals(3, baseFree.agentAndCodePerDay)
        assertEquals(5, baseFree.vipAiLabsPerDay)
        assertEquals(6, DailyQuotaPolicy.limitsFor(SubscriptionTier.CREATOR_PRO).imageGenPerDay)
        assertEquals(8, DailyQuotaPolicy.limitsFor(SubscriptionTier.AGENT_PRO).imageGenPerDay)

        val mediaPassLimits = DailyQuotaPolicy.limitsFor(
            tier = SubscriptionTier.FREE,
            unlockedProToolKeys = setOf("TOOL_AI_VIDEO_IMAGE_GEN")
        )
        assertEquals(8, mediaPassLimits.imageGenPerDay)
        assertEquals(15, mediaPassLimits.vipAiLabsPerDay)
    }

    @Test
    fun dailyQuotaTrackerAllowsFreeImagesUpToDailyLimitAndResetsNextDay() {
        var fakeDate = "2026-12-09"
        val tracker = DailyQuotaTracker(
            store = InMemoryQuotaStore(),
            dateProvider = { fakeDate }
        )

        // Citizen Free gets 4 AI images/day for free testing
        repeat(4) { idx ->
            val ok = tracker.tryConsume(DailyQuotaBucket.IMAGE_GEN, SubscriptionTier.FREE)
            assertTrue("Free image ${idx + 1} should succeed", ok.allowed)
            assertEquals(4 - (idx + 1), ok.remainingAfter)
        }

        // 5th image on Free on same day MUST be blocked
        val blockedFree = tracker.tryConsume(DailyQuotaBucket.IMAGE_GEN, SubscriptionTier.FREE)
        assertFalse("5th image on Free should be blocked by 4/day cap", blockedFree.allowed)
        assertEquals(0, blockedFree.remainingAfter)

        // Advancing to next day resets Free AI image allowance back to 4
        fakeDate = "2026-12-10"
        val resetFree = tracker.tryConsume(DailyQuotaBucket.IMAGE_GEN, SubscriptionTier.FREE)
        assertTrue("Next day should reset free AI image quota", resetFree.allowed)
        assertEquals(3, resetFree.remainingAfter)
    }

    @Test
    fun dailyQuotaTrackerBlocksWhenExhaustedAndResetsNextDay() {
        var fakeDate = "2026-12-09"
        val tracker = DailyQuotaTracker(
            store = InMemoryQuotaStore(),
            dateProvider = { fakeDate }
        )

        // Creator Pro gets 5 agent/code runs per day
        repeat(5) { idx ->
            val res = tracker.tryConsume(
                bucket = DailyQuotaBucket.AGENT_AND_CODE,
                tier = SubscriptionTier.CREATOR_PRO
            )
            assertTrue("Run ${idx + 1} should succeed", res.allowed)
            assertEquals(5 - (idx + 1), res.remainingAfter)
        }

        // 6th run on the same day MUST be blocked
        val blocked = tracker.tryConsume(
            bucket = DailyQuotaBucket.AGENT_AND_CODE,
            tier = SubscriptionTier.CREATOR_PRO
        )
        assertFalse("6th run should be blocked by Creator Pro 5/day cap", blocked.allowed)
        assertEquals(0, blocked.remainingAfter)

        // Sovereign VIP user gets 10 AI images/day max (not unlimited)
        repeat(10) {
            val ok = tracker.tryConsume(DailyQuotaBucket.IMAGE_GEN, SubscriptionTier.SOVEREIGN_VIP)
            assertTrue(ok.allowed)
        }
        val blockedImage = tracker.tryConsume(DailyQuotaBucket.IMAGE_GEN, SubscriptionTier.SOVEREIGN_VIP)
        assertFalse("11th image on Sovereign VIP should be blocked", blockedImage.allowed)

        // Advancing date resets both buckets cleanly
        fakeDate = "2026-12-10"
        val nextDayRes = tracker.tryConsume(DailyQuotaBucket.AGENT_AND_CODE, SubscriptionTier.CREATOR_PRO)
        assertTrue(nextDayRes.allowed)
        assertEquals(4, nextDayRes.remainingAfter)
    }

    @Test
    fun burstRateLimiterBlocksSpamWithinOneMinuteAndRecoversAfterWindow() {
        AiBurstRateLimiter.reset()
        var now = 1_000_000L

        repeat(AiBurstRateLimiter.STANDARD_MAX_REQUESTS_PER_MINUTE) { idx ->
            val (allowed, retry) = AiBurstRateLimiter.checkAndRecord(isFounder = false, nowMs = now)
            assertTrue("Request ${idx + 1} within 1-min limit should pass", allowed)
            assertEquals(0, retry)
            now += 500L
        }

        val (blocked, retrySec) = AiBurstRateLimiter.checkAndRecord(isFounder = false, nowMs = now)
        assertFalse("13th request in same minute must be throttled", blocked)
        assertTrue("Retry-after seconds should be positive", retrySec in 1..60)

        // Advance past 60s window from first request
        val afterWindow = 1_000_000L + AiBurstRateLimiter.WINDOW_MS + 100L
        val (recovered, _) = AiBurstRateLimiter.checkAndRecord(isFounder = false, nowMs = afterWindow)
        assertTrue("Rate limiter should allow requests again after 60s window", recovered)
        AiBurstRateLimiter.reset()
    }

    @Test
    fun everyPaidVipTierAndProPassStillEnforcesStrictDailyCapAcrossAllBuckets() {
        val paidTiers = listOf(
            SubscriptionTier.CREATOR_PRO,
            SubscriptionTier.AGENT_PRO,
            SubscriptionTier.SOVEREIGN_VIP,
            SubscriptionTier.LIFETIME_VIP
        )
        val proPassSets = listOf(
            emptySet(),
            setOf("TOOL_AI_VIDEO_IMAGE_GEN"),
            setOf("TOOL_AI_GRAPHIC_DESIGN"),
            setOf("TOOL_AI_VIDEO_IMAGE_GEN", "TOOL_AI_GRAPHIC_DESIGN")
        )

        paidTiers.forEach { tier ->
            proPassSets.forEach { passKeys ->
                val limits = DailyQuotaPolicy.limitsFor(tier, passKeys, isVerifiedFounder = false)
                DailyQuotaBucket.entries.forEach { bucket ->
                    val cap = limits.limitFor(bucket)
                    assertTrue("$tier + $passKeys $bucket limit must never be unlimited", cap != DailyQuotaPolicy.UNLIMITED_FREE_DAILY_LIMIT)
                    assertTrue("$tier + $passKeys $bucket limit must be finite positive", cap in 1..600)
                }
            }
        }

        // Verify exhaustion blocks on SOVEREIGN_VIP for VIP_AI_LABS (60/day cap) and AGENT_PRO for AGENT_AND_CODE (20/day cap)
        val tracker = DailyQuotaTracker(
            store = InMemoryQuotaStore(),
            dateProvider = { "2026-12-18" }
        )
        repeat(60) {
            assertTrue(tracker.tryConsume(DailyQuotaBucket.VIP_AI_LABS, SubscriptionTier.SOVEREIGN_VIP).allowed)
        }
        val blockedVipLab = tracker.tryConsume(DailyQuotaBucket.VIP_AI_LABS, SubscriptionTier.SOVEREIGN_VIP)
        assertFalse("61st VIP_AI_LABS call on SOVEREIGN_VIP must be blocked", blockedVipLab.allowed)
        assertEquals(0, blockedVipLab.remainingAfter)

        repeat(20) {
            assertTrue(tracker.tryConsume(DailyQuotaBucket.AGENT_AND_CODE, SubscriptionTier.AGENT_PRO).allowed)
        }
        val blockedAgentPro = tracker.tryConsume(DailyQuotaBucket.AGENT_AND_CODE, SubscriptionTier.AGENT_PRO)
        assertFalse("21st AGENT_AND_CODE call on AGENT_PRO must be blocked", blockedAgentPro.allowed)
        assertEquals(0, blockedAgentPro.remainingAfter)
    }
}
