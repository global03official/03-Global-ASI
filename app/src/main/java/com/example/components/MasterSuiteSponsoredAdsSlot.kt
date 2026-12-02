package com.example.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdCategory
import com.example.data.SponsoredAd
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import com.example.viewmodel.AdFeedUiState
import kotlinx.coroutines.delay

@Composable
fun MasterSuiteSponsoredAdsSlot(
    adsState: AdFeedUiState,
    onAdDisplayed: (SponsoredAd) -> Unit,
    onAdClicked: (SponsoredAd) -> Unit,
    onOpenAdExchange: (AdCategory) -> Unit
) {
    val activeAds = when (adsState) {
        is AdFeedUiState.Success -> adsState.ads
        else -> emptyList()
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(activeAds.size) {
        if (currentIndex >= activeAds.size) currentIndex = 0
        while (activeAds.size > 1) {
            delay(5000L)
            currentIndex = (currentIndex + 1) % activeAds.size
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0A1D33), Color(0xFF15192B), Color(0xFF0A1D33))
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color(0xFFF59E0B), CyberCyan)),
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
            .testTag("master_suite_sponsored_ads_slot")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top bar: Sponsored Badge + Quick Post CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFF59E0B).copy(alpha = 0.2f))
                            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "SPONSORED • 03 ADEXCHANGE",
                            color = Color(0xFFFBBF24),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (activeAds.size > 1) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${(currentIndex % activeAds.size) + 1}/${activeAds.size}",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFD97706))
                        .clickable { onOpenAdExchange(AdCategory.SHOPPING_MALL) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("post_sponsored_ad_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = "Post Ad",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Post Paid Ad (₹99+)",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (activeAds.isNotEmpty()) {
                val safeIdx = currentIndex % activeAds.size
                val currentAd = activeAds[safeIdx]

                LaunchedEffect(currentAd.id) {
                    onAdDisplayed(currentAd)
                }

                AnimatedContent(
                    targetState = currentAd,
                    label = "sponsored_ad_carousel"
                ) { ad ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${ad.categoryEnum.emoji} ${ad.categoryEnum.label} • ${ad.advertiserName}",
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (ad.packageEnum.founderOnly) "OFFICIAL" else "FEATURED",
                                color = CyberGreen,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = ad.headline,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = ad.description,
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (activeAds.size > 1) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            currentIndex = if (safeIdx == 0) activeAds.lastIndex else safeIdx - 1
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronLeft,
                                            contentDescription = "Previous Ad",
                                            tint = Color(0xFF94A3B8),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    activeAds.forEachIndexed { idx, _ ->
                                        Box(
                                            modifier = Modifier
                                                .size(if (idx == safeIdx) 8.dp else 5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (idx == safeIdx) CyberCyan else Color(0xFF475569)
                                                )
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            currentIndex = (safeIdx + 1) % activeAds.size
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Next Ad",
                                            tint = Color(0xFF94A3B8),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Live Paid Promotion",
                                    color = Color(0xFF64748B),
                                    fontSize = 10.sp
                                )
                            }

                            Button(
                                onClick = { onAdClicked(ad) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberCyan,
                                    contentColor = Color.Black
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .testTag("visit_sponsored_ad_button")
                            ) {
                                Text(
                                    text = ad.ctaLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Live Advertiser Invitation when no active ads are published yet
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (adsState is AdFeedUiState.Error) {
                            "03 AdExchange Syncing..."
                        } else {
                            "Promote Your Shopping Mall, Medical, Channel, Shop or App Here"
                        },
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Shopping Mall, Medical Clinic, YouTube / Facebook Creator, Local Dukan ya Apps/Software — PhonePe / GPay / Paytm UPI ya Google Play se pay karke live ad chalayein.",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }

            // Quick Category Launch Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AdCategory.entries.forEach { cat ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0E233A))
                            .border(1.dp, Color(0xFF1F3E61), RoundedCornerShape(14.dp))
                            .clickable { onOpenAdExchange(cat) }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${cat.emoji} ${cat.label}",
                            color = Color(0xFFCBD5E1),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
