package com.example.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyBucketStatus
import com.example.data.SubscriptionTier
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberRed

@Composable
fun DailyQuotaCompactStrip(
    status: DailyBucketStatus,
    tier: SubscriptionTier,
    onUpgradeClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isFreeUnlimited = status.isUnlimitedFree || status.dailyLimit == Int.MAX_VALUE
    val exhausted = status.isExhausted
    val accent = when {
        status.isFounderUnlimited || isFreeUnlimited -> CyberGreen
        exhausted -> CyberRed
        status.remainingToday <= 2 -> CyberAmber
        else -> CyberCyan
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (exhausted) Color(0xFF280D16) else Color(0xFF091B2E))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag("daily_quota_strip_${status.bucket.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (exhausted) Icons.Default.LockClock else Icons.Default.Bolt,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    val label = when {
                        status.isFounderUnlimited -> "Founder Admin • ${status.bucket.shortLabel}"
                        isFreeUnlimited -> "FREE UNLIMITED • ${status.bucket.shortLabel} (Fast Mode)"
                        exhausted -> "Daily Limit Full (${status.usedToday}/${status.dailyLimit}) • Resets Midnight"
                        else -> "${tier.title}: ${status.remainingToday}/${status.dailyLimit} ${status.bucket.shortLabel} left today"
                    }
                    Text(
                        text = label,
                        color = if (exhausted) Color(0xFFFCA5A5) else Color(0xFFE2E8F0),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (onUpgradeClick != null && !status.isFounderUnlimited && !isFreeUnlimited && tier.rank < SubscriptionTier.LIFETIME_VIP.rank) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (exhausted) Color(0xFFD97706) else Color(0xFF10314E))
                        .clickable { onUpgradeClick() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("daily_quota_upgrade_pill")
                ) {
                    Text(
                        text = if (exhausted) "UPGRADE" else "+LIMIT",
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
