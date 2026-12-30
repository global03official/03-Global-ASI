package com.example.data

import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DailyQuotaBucket(
    val shortLabel: String,
    val title: String
) {
    CHAT_AND_VOICE("Chat & Voice AI", "03 ASI Bot & Voice AI"),
    VIP_AI_LABS("VIP AI Studios & Labs", "VIP AI Factories, Vision, Scripts & Prompts"),
    AGENT_AND_CODE("Agent & AI Coding", "Autonomous Work Agent & 03 AI Coding"),
    IMAGE_GEN("AI Image Gen", "Nano Banana 2.1 HD Image Generator")
}

data class TierDailyLimits(
    val chatAndVoicePerDay: Int,
    val vipAiLabsPerDay: Int,
    val agentAndCodePerDay: Int,
    val imageGenPerDay: Int
) {
    fun limitFor(bucket: DailyQuotaBucket): Int = when (bucket) {
        DailyQuotaBucket.CHAT_AND_VOICE -> chatAndVoicePerDay
        DailyQuotaBucket.VIP_AI_LABS -> vipAiLabsPerDay
        DailyQuotaBucket.AGENT_AND_CODE -> agentAndCodePerDay
        DailyQuotaBucket.IMAGE_GEN -> imageGenPerDay
    }
}

data class DailyBucketStatus(
    val bucket: DailyQuotaBucket,
    val usedToday: Int,
    val dailyLimit: Int,
    val isFounderUnlimited: Boolean = false,
    val isUnlimitedFree: Boolean = false
) {
    val remainingToday: Int
        get() = if (isFounderUnlimited || isUnlimitedFree || dailyLimit == Int.MAX_VALUE) {
            Int.MAX_VALUE
        } else {
            (dailyLimit - usedToday).coerceAtLeast(0)
        }

    val isExhausted: Boolean
        get() = !isFounderUnlimited && !isUnlimitedFree && dailyLimit != Int.MAX_VALUE && remainingToday <= 0
}

data class DailyQuotaSnapshot(
    val dateKey: String,
    val tier: SubscriptionTier,
    val isFounderUnlimited: Boolean,
    val chatAndVoice: DailyBucketStatus,
    val vipAiLabs: DailyBucketStatus,
    val agentAndCode: DailyBucketStatus,
    val imageGen: DailyBucketStatus
) {
    fun statusFor(bucket: DailyQuotaBucket): DailyBucketStatus = when (bucket) {
        DailyQuotaBucket.CHAT_AND_VOICE -> chatAndVoice
        DailyQuotaBucket.VIP_AI_LABS -> vipAiLabs
        DailyQuotaBucket.AGENT_AND_CODE -> agentAndCode
        DailyQuotaBucket.IMAGE_GEN -> imageGen
    }
}

data class DailyQuotaConsumeResult(
    val allowed: Boolean,
    val bucket: DailyQuotaBucket,
    val usedAfter: Int,
    val dailyLimit: Int,
    val remainingAfter: Int,
    val message: String
)

object DailyQuotaPolicy {

    const val UNLIMITED_FREE_DAILY_LIMIT = Int.MAX_VALUE

    fun isBucketUnlimitedFree(@Suppress("UNUSED_PARAMETER") bucket: DailyQuotaBucket): Boolean = false

    fun limitsFor(
        tier: SubscriptionTier,
        unlockedProToolKeys: Set<String> = emptySet(),
        isVerifiedFounder: Boolean = false
    ): TierDailyLimits {
        if (isVerifiedFounder) {
            return TierDailyLimits(
                chatAndVoicePerDay = 9999,
                vipAiLabsPerDay = 9999,
                agentAndCodePerDay = 9999,
                imageGenPerDay = 9999
            )
        }

        val base = when (tier) {
            SubscriptionTier.FREE -> TierDailyLimits(
                chatAndVoicePerDay = 40,
                vipAiLabsPerDay = 5,
                agentAndCodePerDay = 3,
                imageGenPerDay = 4
            )
            SubscriptionTier.CREATOR_PRO -> TierDailyLimits(
                chatAndVoicePerDay = 150,
                vipAiLabsPerDay = 25,
                agentAndCodePerDay = 5,
                imageGenPerDay = 6
            )
            SubscriptionTier.AGENT_PRO -> TierDailyLimits(
                chatAndVoicePerDay = 250,
                vipAiLabsPerDay = 45,
                agentAndCodePerDay = 20,
                imageGenPerDay = 8
            )
            SubscriptionTier.SOVEREIGN_VIP -> TierDailyLimits(
                chatAndVoicePerDay = 400,
                vipAiLabsPerDay = 60,
                agentAndCodePerDay = 35,
                imageGenPerDay = 10
            )
            SubscriptionTier.LIFETIME_VIP -> TierDailyLimits(
                chatAndVoicePerDay = 600,
                vipAiLabsPerDay = 80,
                agentAndCodePerDay = 45,
                imageGenPerDay = 12
            )
        }

        val hasMediaPass = unlockedProToolKeys.contains("TOOL_AI_VIDEO_IMAGE_GEN")
        val hasDesignPass = unlockedProToolKeys.contains("TOOL_AI_GRAPHIC_DESIGN")

        return base.copy(
            imageGenPerDay = if (hasMediaPass && base.imageGenPerDay < 8) 8 else base.imageGenPerDay,
            vipAiLabsPerDay = if ((hasMediaPass || hasDesignPass) && base.vipAiLabsPerDay < 15) 15 else base.vipAiLabsPerDay
        )
    }

    fun summaryLineFor(tier: SubscriptionTier): String {
        val limits = limitsFor(tier)
        return buildString {
            append("Daily Limits: ${limits.chatAndVoicePerDay} Chat/Voice • ${limits.vipAiLabsPerDay} AI Studios • ${limits.agentAndCodePerDay} Agent/Code")
            if (limits.imageGenPerDay > 0) {
                append(" • ${limits.imageGenPerDay} AI Images")
            }
        }
    }
}

interface DailyQuotaKeyValueStore {
    fun getString(key: String, default: String): String
    fun getInt(key: String, default: Int): Int
    fun putDateAndCounts(dateKey: String, counts: Map<DailyQuotaBucket, Int>)
}

class SharedPreferencesDailyQuotaStore(
    private val prefs: SharedPreferences
) : DailyQuotaKeyValueStore {
    override fun getString(key: String, default: String): String =
        prefs.getString(key, default) ?: default

    override fun getInt(key: String, default: Int): Int =
        prefs.getInt(key, default)

    override fun putDateAndCounts(dateKey: String, counts: Map<DailyQuotaBucket, Int>) {
        prefs.edit().apply {
            putString("quota_date", dateKey)
            counts.forEach { (bucket, value) ->
                putInt("used_${bucket.name}", value)
            }
        }.apply()
    }
}

class DailyQuotaTracker(
    private val store: DailyQuotaKeyValueStore,
    private val legacyAgentPrefs: SharedPreferences? = null,
    private val dateProvider: () -> String = {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
) {
    private val lock = Any()

    companion object {
        private val ISO_DATE_REGEX = Regex("""^(19|20)\d{2}-(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01])$""")

        fun isValidDateKey(value: String): Boolean = ISO_DATE_REGEX.matches(value)
    }

    private fun effectiveDateLocked(today: String, vararg extraDates: String): String {
        var best = today
        val storedDate = store.getString("quota_date", "")
        if (isValidDateKey(storedDate) && storedDate > best) {
            best = storedDate
        }
        extraDates.forEach { candidate ->
            if (isValidDateKey(candidate) && candidate > best) {
                best = candidate
            }
        }
        return best
    }

    private fun readCountsLocked(today: String): Pair<String, MutableMap<DailyQuotaBucket, Int>> {
        val effectiveDate = effectiveDateLocked(today)
        val storedDate = store.getString("quota_date", "")
        val map = mutableMapOf<DailyQuotaBucket, Int>()
        if (storedDate == effectiveDate) {
            DailyQuotaBucket.entries.forEach { bucket ->
                map[bucket] = store.getInt("used_${bucket.name}", 0).coerceAtLeast(0)
            }
        } else {
            DailyQuotaBucket.entries.forEach { bucket ->
                map[bucket] = 0
            }
            // Carry over any already-consumed legacy free agent task on same day during migration
            if (legacyAgentPrefs != null && legacyAgentPrefs.getString("quota_date", "") == effectiveDate) {
                val legacyUsed = legacyAgentPrefs.getInt("used_count", 0).coerceAtLeast(0)
                map[DailyQuotaBucket.AGENT_AND_CODE] = legacyUsed
            }
            store.putDateAndCounts(effectiveDate, map)
        }
        return effectiveDate to map
    }

    fun currentDateAndCounts(): Pair<String, Map<DailyQuotaBucket, Int>> = synchronized(lock) {
        val (effectiveDate, counts) = readCountsLocked(dateProvider())
        effectiveDate to counts.toMap()
    }

    fun mergeRemoteCounts(
        remoteDateKey: String,
        remoteCounts: Map<DailyQuotaBucket, Int>
    ): Boolean = synchronized(lock) {
        if (!isValidDateKey(remoteDateKey)) return@synchronized false

        val today = dateProvider()
        val storedDate = store.getString("quota_date", "")
        val effectiveDate = effectiveDateLocked(today, remoteDateKey)
        val localCounts = if (storedDate == effectiveDate) {
            DailyQuotaBucket.entries.associateWith { bucket ->
                store.getInt("used_${bucket.name}", 0).coerceAtLeast(0)
            }
        } else {
            DailyQuotaBucket.entries.associateWith { 0 }
        }

        val merged = DailyQuotaBucket.entries.associateWith { bucket ->
            val localVal = localCounts[bucket] ?: 0
            val remoteVal = if (remoteDateKey == effectiveDate) {
                (remoteCounts[bucket] ?: 0).coerceAtLeast(0)
            } else {
                0
            }
            maxOf(localVal, remoteVal)
        }

        val changed = storedDate != effectiveDate || merged.any { (bucket, count) ->
            count != (localCounts[bucket] ?: 0)
        }
        if (changed) {
            store.putDateAndCounts(effectiveDate, merged)
            if (legacyAgentPrefs != null) {
                legacyAgentPrefs.edit()
                    .putString("quota_date", effectiveDate)
                    .putInt("used_count", merged[DailyQuotaBucket.AGENT_AND_CODE] ?: 0)
                    .apply()
            }
        }
        changed
    }

    fun snapshot(
        tier: SubscriptionTier,
        unlockedProToolKeys: Set<String> = emptySet(),
        isVerifiedFounder: Boolean = false
    ): DailyQuotaSnapshot = synchronized(lock) {
        val (effectiveDate, counts) = readCountsLocked(dateProvider())
        val limits = DailyQuotaPolicy.limitsFor(tier, unlockedProToolKeys, isVerifiedFounder)

        fun status(bucket: DailyQuotaBucket): DailyBucketStatus {
            val limit = limits.limitFor(bucket)
            return DailyBucketStatus(
                bucket = bucket,
                usedToday = counts[bucket] ?: 0,
                dailyLimit = limit,
                isFounderUnlimited = isVerifiedFounder,
                isUnlimitedFree = DailyQuotaPolicy.isBucketUnlimitedFree(bucket) || limit == DailyQuotaPolicy.UNLIMITED_FREE_DAILY_LIMIT
            )
        }

        DailyQuotaSnapshot(
            dateKey = effectiveDate,
            tier = tier,
            isFounderUnlimited = isVerifiedFounder,
            chatAndVoice = status(DailyQuotaBucket.CHAT_AND_VOICE),
            vipAiLabs = status(DailyQuotaBucket.VIP_AI_LABS),
            agentAndCode = status(DailyQuotaBucket.AGENT_AND_CODE),
            imageGen = status(DailyQuotaBucket.IMAGE_GEN)
        )
    }

    fun tryConsume(
        bucket: DailyQuotaBucket,
        tier: SubscriptionTier,
        unlockedProToolKeys: Set<String> = emptySet(),
        isVerifiedFounder: Boolean = false
    ): DailyQuotaConsumeResult = synchronized(lock) {
        val (today, counts) = readCountsLocked(dateProvider())
        val limits = DailyQuotaPolicy.limitsFor(tier, unlockedProToolKeys, isVerifiedFounder)
        val limit = limits.limitFor(bucket)
        val currentUsed = counts[bucket] ?: 0

        if (isVerifiedFounder) {
            val nextUsed = currentUsed + 1
            counts[bucket] = nextUsed
            store.putDateAndCounts(today, counts)
            return@synchronized DailyQuotaConsumeResult(
                allowed = true,
                bucket = bucket,
                usedAfter = nextUsed,
                dailyLimit = limit,
                remainingAfter = Int.MAX_VALUE,
                message = "Founder access active"
            )
        }

        if (DailyQuotaPolicy.isBucketUnlimitedFree(bucket) || limit == DailyQuotaPolicy.UNLIMITED_FREE_DAILY_LIMIT) {
            val nextUsed = currentUsed + 1
            counts[bucket] = nextUsed
            store.putDateAndCounts(today, counts)
            return@synchronized DailyQuotaConsumeResult(
                allowed = true,
                bucket = bucket,
                usedAfter = nextUsed,
                dailyLimit = DailyQuotaPolicy.UNLIMITED_FREE_DAILY_LIMIT,
                remainingAfter = Int.MAX_VALUE,
                message = "Free Unlimited (${bucket.shortLabel})"
            )
        }

        if (currentUsed >= limit) {
            val upgradeHint = if (tier.rank < SubscriptionTier.LIFETIME_VIP.rank) {
                " Higher VIP plan lene se daily limit badh jayegi, ya kal reset hogi."
            } else {
                " Aaj ka max quota poora ho gaya hai — kal raat 12 baje reset hoga."
            }
            return@synchronized DailyQuotaConsumeResult(
                allowed = false,
                bucket = bucket,
                usedAfter = currentUsed,
                dailyLimit = limit,
                remainingAfter = 0,
                message = "⏳ ${bucket.shortLabel} daily limit ($currentUsed/$limit) poori ho gayi hai.$upgradeHint"
            )
        }

        val nextUsed = currentUsed + 1
        counts[bucket] = nextUsed
        store.putDateAndCounts(today, counts)
        if (bucket == DailyQuotaBucket.AGENT_AND_CODE && legacyAgentPrefs != null) {
            legacyAgentPrefs.edit()
                .putString("quota_date", today)
                .putInt("used_count", nextUsed)
                .apply()
        }

        val remaining = (limit - nextUsed).coerceAtLeast(0)
        DailyQuotaConsumeResult(
            allowed = true,
            bucket = bucket,
            usedAfter = nextUsed,
            dailyLimit = limit,
            remainingAfter = remaining,
            message = "$remaining/$limit left today"
        )
    }
}

class AiRateLimitException(message: String) : IllegalStateException(message)

/**
 * Sliding-window per-minute anti-spam / anti-bot burst rate limiter for Cloud AI endpoints.
 */
object AiBurstRateLimiter {
    const val WINDOW_MS = 60_000L
    const val STANDARD_MAX_REQUESTS_PER_MINUTE = 20
    const val FOUNDER_MAX_REQUESTS_PER_MINUTE = 60

    private val lock = Any()
    private val timestamps = ArrayDeque<Long>()

    fun checkAndRecord(
        isFounder: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<Boolean, Int> = synchronized(lock) {
        val cutoff = nowMs - WINDOW_MS
        while (timestamps.isNotEmpty() && timestamps.first() <= cutoff) {
            timestamps.removeFirst()
        }
        val maxAllowed = if (isFounder) FOUNDER_MAX_REQUESTS_PER_MINUTE else STANDARD_MAX_REQUESTS_PER_MINUTE
        if (timestamps.size >= maxAllowed) {
            val oldest = timestamps.firstOrNull() ?: nowMs
            val retryAfterSec = (((oldest + WINDOW_MS) - nowMs) / 1000L).toInt().coerceIn(1, 60)
            return@synchronized false to retryAfterSec
        }
        timestamps.addLast(nowMs)
        true to 0
    }

    fun requireWithinLimit(
        isFounder: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val (allowed, retryAfterSec) = checkAndRecord(isFounder = isFounder, nowMs = nowMs)
        if (!allowed) {
            throw AiRateLimitException(
                "Too many AI requests in 1 minute (anti-spam rate limit). Please wait $retryAfterSec seconds before trying again."
            )
        }
    }

    fun reset() = synchronized(lock) {
        timestamps.clear()
    }
}

