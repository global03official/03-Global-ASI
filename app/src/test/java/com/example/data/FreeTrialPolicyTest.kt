package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeTrialPolicyTest {

    private class InMemoryTrialStore : FreeTrialKeyValueStore {
        private val map = mutableMapOf<String, Int>()
        override fun getInt(key: String, default: Int): Int = map[key] ?: default
        override fun putInt(key: String, value: Int) {
            map[key] = value
        }
    }

    @Test
    fun allVipPlansAndPassesHaveThreeToFourFreeTests() {
        assertEquals(3, FreeTrialPolicy.maxTrialsForKey(FreeTrialPolicy.TRIAL_KEY_CREATOR_PRO))
        assertEquals(3, FreeTrialPolicy.maxTrialsForKey(FreeTrialPolicy.TRIAL_KEY_AGENT_PRO))
        assertEquals(4, FreeTrialPolicy.maxTrialsForKey(FreeTrialPolicy.TRIAL_KEY_SOVEREIGN_VIP))
        assertEquals(4, FreeTrialPolicy.maxTrialsForKey(FreeTrialPolicy.TRIAL_KEY_VIDEO_IMAGE_GEN))
        assertEquals(3, FreeTrialPolicy.maxTrialsForKey(FreeTrialPolicy.TRIAL_KEY_GRAPHIC_DESIGN))

        FreeTrialPolicy.allTrialKeys.forEach { key ->
            val max = FreeTrialPolicy.maxTrialsForKey(key)
            assertTrue("Trial key $key must allow 3 to 4 tests", max in 3..4)
        }
    }

    @Test
    fun freeTrialTrackerAllowsExactCapAndBlocksAfterExhaustion() {
        val tracker = FreeTrialTracker(InMemoryTrialStore())

        // Creator Pro: 3 free test runs
        repeat(3) { idx ->
            val res = tracker.consume(FreeTrialPolicy.TRIAL_KEY_CREATOR_PRO)
            assertTrue("Creator Pro test ${idx + 1} should succeed", res.allowed)
            assertEquals(3 - (idx + 1), res.remainingAfter)
        }
        val blockedCreator = tracker.consume(FreeTrialPolicy.TRIAL_KEY_CREATOR_PRO)
        assertFalse("4th Creator Pro test must be blocked", blockedCreator.allowed)
        assertEquals(0, blockedCreator.remainingAfter)

        // Sovereign VIP: 4 free test runs
        repeat(4) { idx ->
            val res = tracker.consume(FreeTrialPolicy.TRIAL_KEY_SOVEREIGN_VIP)
            assertTrue("Sovereign VIP test ${idx + 1} should succeed", res.allowed)
            assertEquals(4 - (idx + 1), res.remainingAfter)
        }
        val blockedVip = tracker.consume(FreeTrialPolicy.TRIAL_KEY_SOVEREIGN_VIP)
        assertFalse("5th Sovereign VIP test must be blocked", blockedVip.allowed)

        // Other plans remain unaffected
        assertEquals(3, tracker.remainingFor(FreeTrialPolicy.TRIAL_KEY_AGENT_PRO))
        assertEquals(4, tracker.remainingFor(FreeTrialPolicy.TRIAL_KEY_VIDEO_IMAGE_GEN))
        assertEquals(3, tracker.remainingFor(FreeTrialPolicy.TRIAL_KEY_GRAPHIC_DESIGN))
    }

    @Test
    fun everyPaidToolSpecMapsToValidTrialCap() {
        MasterToolAccessPolicy.paidToolSpecs.values.forEach { spec ->
            val max = FreeTrialPolicy.maxTrialsForSpec(spec)
            assertTrue("Paid tool ${spec.toolId} must have 3-4 free tests", max in 3..4)
        }
    }

    @Test
    fun mergeRemoteUsedCountsRestoresConsumedTrialsAfterDataClear() {
        val freshStore = InMemoryTrialStore()
        val tracker = FreeTrialTracker(freshStore)

        // Fresh install initially thinks all free tests remain
        assertEquals(3, tracker.remainingFor(FreeTrialPolicy.TRIAL_KEY_CREATOR_PRO))
        assertEquals(4, tracker.remainingFor(FreeTrialPolicy.TRIAL_KEY_SOVEREIGN_VIP))

        // Cloud restores consumed counts after Google Sign-In
        val changed = tracker.mergeRemoteUsedCounts(
            mapOf(
                FreeTrialPolicy.TRIAL_KEY_CREATOR_PRO to 3,
                FreeTrialPolicy.TRIAL_KEY_SOVEREIGN_VIP to 2,
                FreeTrialPolicy.TRIAL_KEY_VIDEO_IMAGE_GEN to 99 // clamped safely to max (4)
            )
        )
        assertTrue("Remote merge should update fresh local store", changed)
        assertFalse("Exhausted cloud trial must stay blocked", tracker.consume(FreeTrialPolicy.TRIAL_KEY_CREATOR_PRO).allowed)
        assertEquals(2, tracker.remainingFor(FreeTrialPolicy.TRIAL_KEY_SOVEREIGN_VIP))
        assertEquals(0, tracker.remainingFor(FreeTrialPolicy.TRIAL_KEY_VIDEO_IMAGE_GEN))
        assertEquals(3, tracker.remainingFor(FreeTrialPolicy.TRIAL_KEY_AGENT_PRO))
    }
}
