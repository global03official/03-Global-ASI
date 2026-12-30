package com.example.data

import android.content.SharedPreferences

/**
 * Result returned when a free user attempts to start a limited trial run of a VIP plan/tool.
 */
data class FreeTrialConsumeResult(
    val allowed: Boolean,
    val trialKey: String,
    val planLabel: String,
    val usedAfter: Int,
    val maxTrials: Int,
    val remainingAfter: Int,
    val message: String
)

/**
 * Central policy controlling how many free testing runs (3 to 4 max) a user receives
 * for each paid VIP plan or standalone Pro tool pass before purchasing.
 */
object FreeTrialPolicy {

    const val TRIAL_KEY_CREATOR_PRO = "CREATOR_PRO"
    const val TRIAL_KEY_AGENT_PRO = "AGENT_PRO"
    const val TRIAL_KEY_SOVEREIGN_VIP = "SOVEREIGN_VIP"
    const val TRIAL_KEY_VIDEO_IMAGE_GEN = "TOOL_AI_VIDEO_IMAGE_GEN"
    const val TRIAL_KEY_GRAPHIC_DESIGN = "TOOL_AI_GRAPHIC_DESIGN"

    val allTrialKeys: List<String> = listOf(
        TRIAL_KEY_CREATOR_PRO,
        TRIAL_KEY_AGENT_PRO,
        TRIAL_KEY_SOVEREIGN_VIP,
        TRIAL_KEY_VIDEO_IMAGE_GEN,
        TRIAL_KEY_GRAPHIC_DESIGN
    )

    fun maxTrialsForKey(trialKey: String): Int = when (trialKey) {
        TRIAL_KEY_CREATOR_PRO -> 3
        TRIAL_KEY_AGENT_PRO -> 3
        TRIAL_KEY_SOVEREIGN_VIP -> 4
        TRIAL_KEY_VIDEO_IMAGE_GEN -> 4
        TRIAL_KEY_GRAPHIC_DESIGN -> 3
        else -> 3
    }

    fun trialKeyForSpec(spec: MasterToolPricingSpec): String = spec.passItemKey

    fun maxTrialsForSpec(spec: MasterToolPricingSpec): Int =
        maxTrialsForKey(trialKeyForSpec(spec))

    fun labelForKey(trialKey: String): String = when (trialKey) {
        TRIAL_KEY_CREATOR_PRO -> "Creator Pro (₹299)"
        TRIAL_KEY_AGENT_PRO -> "AI Agent Pro (₹599)"
        TRIAL_KEY_SOVEREIGN_VIP -> "Master Sovereign VIP (₹999)"
        TRIAL_KEY_VIDEO_IMAGE_GEN -> "AI Video + Image Pro (₹499)"
        TRIAL_KEY_GRAPHIC_DESIGN -> "AI Graphic Design Pro (₹699)"
        else -> "VIP Plan"
    }
}

interface FreeTrialKeyValueStore {
    fun getInt(key: String, default: Int): Int
    fun putInt(key: String, value: Int)
}

class SharedPreferencesFreeTrialStore(
    private val prefs: SharedPreferences
) : FreeTrialKeyValueStore {
    override fun getInt(key: String, default: Int): Int = prefs.getInt(key, default)
    override fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }
}

/**
 * Persistent tracker that enforces the 3-4 free trial test cap per VIP plan/pass key.
 */
class FreeTrialTracker(
    private val store: FreeTrialKeyValueStore
) {
    private val lock = Any()

    private fun prefKey(trialKey: String): String = "used_trial_$trialKey"

    fun usedFor(trialKey: String): Int = synchronized(lock) {
        store.getInt(prefKey(trialKey), 0).coerceAtLeast(0)
    }

    fun remainingFor(trialKey: String): Int = synchronized(lock) {
        val max = FreeTrialPolicy.maxTrialsForKey(trialKey)
        val used = store.getInt(prefKey(trialKey), 0).coerceAtLeast(0)
        (max - used).coerceAtLeast(0)
    }

    fun snapshotRemainingMap(): Map<String, Int> = synchronized(lock) {
        FreeTrialPolicy.allTrialKeys.associateWith { key ->
            val max = FreeTrialPolicy.maxTrialsForKey(key)
            val used = store.getInt(prefKey(key), 0).coerceAtLeast(0)
            (max - used).coerceAtLeast(0)
        }
    }

    fun currentUsedMap(): Map<String, Int> = synchronized(lock) {
        FreeTrialPolicy.allTrialKeys.associateWith { key ->
            store.getInt(prefKey(key), 0).coerceAtLeast(0)
        }
    }

    fun mergeRemoteUsedCounts(remoteUsed: Map<String, Int>): Boolean = synchronized(lock) {
        var changed = false
        FreeTrialPolicy.allTrialKeys.forEach { key ->
            val localVal = store.getInt(prefKey(key), 0).coerceAtLeast(0)
            val remoteVal = (remoteUsed[key] ?: 0).coerceAtLeast(0)
            val max = FreeTrialPolicy.maxTrialsForKey(key)
            val merged = maxOf(localVal, remoteVal).coerceIn(0, max)
            if (merged != localVal) {
                store.putInt(prefKey(key), merged)
                changed = true
            }
        }
        changed
    }

    fun consume(trialKey: String, planLabel: String = FreeTrialPolicy.labelForKey(trialKey)): FreeTrialConsumeResult =
        synchronized(lock) {
            val max = FreeTrialPolicy.maxTrialsForKey(trialKey)
            val used = store.getInt(prefKey(trialKey), 0).coerceAtLeast(0)
            if (used >= max) {
                return@synchronized FreeTrialConsumeResult(
                    allowed = false,
                    trialKey = trialKey,
                    planLabel = planLabel,
                    usedAfter = used,
                    maxTrials = max,
                    remainingAfter = 0,
                    message = "All $max/$max free tests for $planLabel are used. Upgrade to unlock full 28-day access."
                )
            }
            val nextUsed = used + 1
            store.putInt(prefKey(trialKey), nextUsed)
            val remaining = (max - nextUsed).coerceAtLeast(0)
            FreeTrialConsumeResult(
                allowed = true,
                trialKey = trialKey,
                planLabel = planLabel,
                usedAfter = nextUsed,
                maxTrials = max,
                remainingAfter = remaining,
                message = "Free test started for $planLabel! ($remaining/$max tests left)"
            )
        }
}
