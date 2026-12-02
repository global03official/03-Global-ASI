package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AdCategory(
    val wireValue: String,
    val label: String,
    val emoji: String
) {
    SHOPPING_MALL("SHOPPING_MALL", "Shopping Mall", "🏬"),
    MEDICAL("MEDICAL", "Medical & Clinic", "🏥"),
    CREATOR("CREATOR", "YouTube / FB Creator", "🎬"),
    BUSINESS_SHOP("BUSINESS_SHOP", "Shop & Business", "🏪"),
    APP_SOFTWARE("APP_SOFTWARE", "App & Software", "📱");

    companion object {
        fun fromWire(value: String): AdCategory =
            entries.firstOrNull { it.wireValue == value } ?: BUSINESS_SHOP
    }
}

enum class AdPackageTier(
    val wireValue: String,
    val playProductId: String?,
    val title: String,
    val durationLabel: String,
    val amountInr: Int,
    val badgeText: String,
    val founderOnly: Boolean = false
) {
    STARTER_24H(
        wireValue = "STARTER_24H",
        playProductId = "ad_slot_starter_24h",
        title = "24-Hour Boost",
        durationLabel = "24 Hours Live",
        amountInr = 99,
        badgeText = "₹99 • 24h"
    ),
    CREATOR_7D(
        wireValue = "CREATOR_7D",
        playProductId = "ad_slot_creator_7d",
        title = "7-Day Growth",
        durationLabel = "7 Days Priority",
        amountInr = 499,
        badgeText = "₹499 • 7d"
    ),
    ENTERPRISE_30D(
        wireValue = "ENTERPRISE_30D",
        playProductId = "ad_slot_enterprise_30d",
        title = "30-Day Dominator",
        durationLabel = "30 Days Featured",
        amountInr = 1999,
        badgeText = "₹1,999 • 30d"
    ),
    FOUNDER_SHOWCASE(
        wireValue = "FOUNDER_SHOWCASE",
        playProductId = null,
        title = "Founder Showcase",
        durationLabel = "CEO Verified Slot",
        amountInr = 0,
        badgeText = "CEO ₹0",
        founderOnly = true
    );

    companion object {
        val paidPackages: List<AdPackageTier> = entries.filter { !it.founderOnly }

        fun fromWire(value: String): AdPackageTier =
            entries.firstOrNull { it.wireValue == value } ?: STARTER_24H

        fun fromProductId(productId: String): AdPackageTier? =
            entries.firstOrNull { it.playProductId == productId }
    }
}

@Keep
@IgnoreExtraProperties
data class SponsoredAd(
    @DocumentId val id: String = "",
    val userId: String = "",
    val advertiserName: String = "",
    val category: String = AdCategory.BUSINESS_SHOP.wireValue,
    val headline: String = "",
    val description: String = "",
    val actionUrl: String = "",
    val ctaLabel: String = "Visit Now",
    val packageTier: String = AdPackageTier.STARTER_24H.wireValue,
    val amountPaidInr: Int = 99,
    val playOrderId: String = "",
    val status: String = "ACTIVE",
    val clicks: Long = 0L,
    val impressions: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: AdCategory
        get() = AdCategory.fromWire(category)

    val packageEnum: AdPackageTier
        get() = AdPackageTier.fromWire(packageTier)

    val isActive: Boolean
        get() = status == "ACTIVE"
}
