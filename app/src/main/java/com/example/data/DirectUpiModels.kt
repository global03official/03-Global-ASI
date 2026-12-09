package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class OwnerPayoutConfig(
    val upiId: String = DEFAULT_FOUNDER_UPI_ID,
    val payeeName: String = "Pankaj Barman",
    val bankLabel: String = "Paytm Business • Bank of Baroda",
    val merchantCode: String = "",
    val notePrefix: String = "03 Global ASI",
    val paytmMid: String = DEFAULT_PAYTM_MID,
    val paytmGatewayUrl: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isConfigured: Boolean
        get() = upiId.trim().length >= 5 && upiId.contains("@") && !upiId.contains(" ")

    val isPaytmGatewayReady: Boolean
        get() = paytmMid.trim().length >= 6 &&
            paytmGatewayUrl.trim().startsWith("https://", ignoreCase = true)

    companion object {
        const val DEFAULT_FOUNDER_UPI_ID = "paytmqr28100505010111qrzf79b4h9@paytm"
        const val DEFAULT_PAYTM_MID = "sIuiDe59923479807212"
    }
}

enum class PaymentItemType(
    val wireValue: String,
    val label: String
) {
    VIP_PLAN("VIP_PLAN", "VIP Plan"),
    PRO_TOOL("PRO_TOOL", "Pro Tool Pass"),
    SPONSORED_AD("SPONSORED_AD", "Sponsored Ad"),
    DIRECT_DEPOSIT("DIRECT_DEPOSIT", "Direct Deposit");

    companion object {
        fun fromWire(value: String): PaymentItemType =
            entries.firstOrNull { it.wireValue == value } ?: DIRECT_DEPOSIT
    }
}

enum class PaymentVerificationStatus(
    val wireValue: String,
    val displayLabel: String
) {
    AUTO_VERIFIED("AUTO_VERIFIED", "Auto Verified (UPI)"),
    PENDING_REVIEW("PENDING_REVIEW", "Pending Owner Verify"),
    APPROVED("APPROVED", "Approved & Active"),
    REJECTED("REJECTED", "Needs Re-Check");

    val isUnlocked: Boolean
        get() = this == AUTO_VERIFIED || this == APPROVED

    companion object {
        fun fromWire(value: String): PaymentVerificationStatus =
            entries.firstOrNull { it.wireValue == value } ?: PENDING_REVIEW
    }
}

object UserProfileIdGenerator {
    fun forUid(uid: String?): String {
        val clean = uid?.trim().orEmpty()
        if (clean.isEmpty()) return ""
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(clean.toByteArray(Charsets.UTF_8))
        val value = ((digest[0].toLong() and 0xFFL) shl 24) or
            ((digest[1].toLong() and 0xFFL) shl 16) or
            ((digest[2].toLong() and 0xFFL) shl 8) or
            (digest[3].toLong() and 0xFFL)
        val eightDigits = (value % 100_000_000L).toString().padStart(8, '0')
        return "ASI03-$eightDigits"
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentProof(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userProfileId: String = "",
    val userEmail: String = "",
    val payerName: String = "",
    val itemType: String = PaymentItemType.DIRECT_DEPOSIT.wireValue,
    val itemKey: String = "",
    val itemTitle: String = "",
    val amountInr: Int = 0,
    val orderRef: String = "",
    val ownerUpiId: String = "",
    val paymentApp: String = "UPI App",
    val upiTxnId: String = "",
    val utrNumber: String = "",
    val screenshotBase64: String = "",
    val proofNote: String = "",
    val verificationStatus: String = PaymentVerificationStatus.PENDING_REVIEW.wireValue,
    val reviewedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val itemTypeEnum: PaymentItemType
        get() = PaymentItemType.fromWire(itemType)

    val statusEnum: PaymentVerificationStatus
        get() = PaymentVerificationStatus.fromWire(verificationStatus)

    fun isPermanentLifetime(): Boolean =
        itemTypeEnum == PaymentItemType.VIP_PLAN &&
            (itemKey == SubscriptionTier.LIFETIME_VIP.name || itemKey == SubscriptionTier.LIFETIME_VIP.productId)

    fun isTimeLimited28DayPass(): Boolean =
        !isPermanentLifetime() &&
            (itemTypeEnum == PaymentItemType.VIP_PLAN || itemTypeEnum == PaymentItemType.PRO_TOOL)

    fun validityAnchorMillis(): Long? {
        val anchor = if (statusEnum == PaymentVerificationStatus.APPROVED) {
            updatedAt ?: createdAt
        } else {
            createdAt ?: updatedAt
        }
        return anchor?.toDate()?.time
    }

    fun isWithin28DayValidity(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!statusEnum.isUnlocked) return false
        if (isPermanentLifetime()) return true
        if (!isTimeLimited28DayPass()) return false
        val anchorMillis = validityAnchorMillis() ?: return true
        val elapsedMillis = (nowMillis - anchorMillis).coerceAtLeast(0L)
        return elapsedMillis < VALIDITY_MILLIS
    }

    fun isExpiredAfter28Days(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!statusEnum.isUnlocked || !isTimeLimited28DayPass()) return false
        val anchorMillis = validityAnchorMillis() ?: return false
        val elapsedMillis = (nowMillis - anchorMillis).coerceAtLeast(0L)
        return elapsedMillis >= VALIDITY_MILLIS
    }

    fun remainingValidityDays(nowMillis: Long = System.currentTimeMillis()): Int {
        if (!statusEnum.isUnlocked) return 0
        if (isPermanentLifetime()) return Int.MAX_VALUE
        if (!isTimeLimited28DayPass()) return 0
        val anchorMillis = validityAnchorMillis() ?: return VALIDITY_DAYS
        val elapsedMillis = (nowMillis - anchorMillis).coerceAtLeast(0L)
        if (elapsedMillis >= VALIDITY_MILLIS) return 0
        val remainingMillis = VALIDITY_MILLIS - elapsedMillis
        return ((remainingMillis + DAY_MILLIS - 1L) / DAY_MILLIS)
            .toInt()
            .coerceIn(1, VALIDITY_DAYS)
    }

    companion object {
        const val VALIDITY_DAYS = 28
        const val DAY_MILLIS = 24L * 60L * 60L * 1000L
        const val VALIDITY_MILLIS = VALIDITY_DAYS.toLong() * DAY_MILLIS
    }
}

data class SubscriptionEntitlementSnapshot(
    val activeVipTier: SubscriptionTier = SubscriptionTier.FREE,
    val activeVipDaysRemaining: Int? = null,
    val unlockedProToolKeys: Set<String> = emptySet(),
    val proToolDaysRemaining: Map<String, Int> = emptyMap(),
    val hasExpiredPaidPlan: Boolean = false
)

object SubscriptionEntitlementEvaluator {
    fun evaluate(
        proofs: List<PaymentProof>,
        nowMillis: Long = System.currentTimeMillis()
    ): SubscriptionEntitlementSnapshot {
        var bestTier = SubscriptionTier.FREE
        var bestTierDays: Int? = null

        proofs
            .filter { it.itemTypeEnum == PaymentItemType.VIP_PLAN && it.isWithin28DayValidity(nowMillis) }
            .forEach { proof ->
                val tier = SubscriptionTier.entries.firstOrNull {
                    it.name == proof.itemKey || it.productId == proof.itemKey
                } ?: return@forEach
                val daysLeft = proof.remainingValidityDays(nowMillis)
                if (tier.rank > bestTier.rank) {
                    bestTier = tier
                    bestTierDays = daysLeft
                } else if (tier == bestTier && tier != SubscriptionTier.FREE) {
                    val currentDays = bestTierDays ?: 0
                    if (daysLeft > currentDays) {
                        bestTierDays = daysLeft
                    }
                }
            }

        val activeTools = mutableSetOf<String>()
        val toolDaysMap = mutableMapOf<String, Int>()
        proofs
            .filter { it.itemTypeEnum == PaymentItemType.PRO_TOOL && it.isWithin28DayValidity(nowMillis) }
            .forEach { proof ->
                if (proof.itemKey.isNotBlank()) {
                    activeTools.add(proof.itemKey)
                    val days = proof.remainingValidityDays(nowMillis)
                    val prev = toolDaysMap[proof.itemKey] ?: 0
                    if (days > prev) toolDaysMap[proof.itemKey] = days
                }
            }

        val expiredVipUncovered = bestTier == SubscriptionTier.FREE && proofs.any {
            it.itemTypeEnum == PaymentItemType.VIP_PLAN && it.isExpiredAfter28Days(nowMillis)
        }
        val expiredToolUncovered = bestTier.rank < SubscriptionTier.SOVEREIGN_VIP.rank && proofs.any {
            it.itemTypeEnum == PaymentItemType.PRO_TOOL &&
                it.isExpiredAfter28Days(nowMillis) &&
                it.itemKey !in activeTools
        }

        return SubscriptionEntitlementSnapshot(
            activeVipTier = bestTier,
            activeVipDaysRemaining = bestTierDays,
            unlockedProToolKeys = activeTools,
            proToolDaysRemaining = toolDaysMap,
            hasExpiredPaidPlan = expiredVipUncovered || expiredToolUncovered
        )
    }
}

enum class UpiAppTarget(
    val label: String,
    val packageName: String?,
    val accentHex: Long
) {
    PHONEPE("PhonePe", "com.phonepe.app", 0xFF7C3AED),
    GOOGLE_PAY("Google Pay", "com.google.android.apps.nbu.paisa.user", 0xFF2563EB),
    PAYTM("Paytm", "net.one97.paytm", 0xFF0284C7),
    BHIM("BHIM UPI", "in.org.npci.upiapp", 0xFFEA580C),
    AMAZON_PAY("Amazon Pay", "in.amazon.mShop.android.shopping", 0xFFD97706),
    ANY_UPI("All UPI Apps", null, 0xFF059669)
}

enum class UpiCallbackStatus {
    SUCCESS,
    SUBMITTED,
    FAILURE,
    CANCELLED
}

data class UpiCallbackResult(
    val status: UpiCallbackStatus,
    val rawResponse: String,
    val txnId: String = "",
    val approvalRefNo: String = "",
    val txnRef: String = "",
    val responseCode: String = "",
    val message: String = ""
)
