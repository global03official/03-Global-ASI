package com.example.components

import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel

data class MarketIndex(
    val symbol: String,
    val name: String,
    val price: String,
    val change: String,
    val isPositive: Boolean,
    val volume: String,
    val sentiment: String
)

@Composable
fun LiveMarketTerminalDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isExecutingArbitrage by remember { mutableStateOf(false) }
    var arbitrageProfit by remember { mutableStateOf("+₹3,42,850.00") }
    var arbitrageCycleCount by remember { mutableStateOf(48) }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    val indices = listOf(
        MarketIndex("NIFTY 50", "NSE Benchmark", "25,410.80", "+0.84%", true, "₹48.2B", "Super Bullish"),
        MarketIndex("SENSEX", "BSE Indian 30", "83,120.45", "+0.72%", true, "₹36.9B", "Strong Accumulation"),
        MarketIndex("GOLD 24K", "MCX Bullion", "₹78,450", "+1.15%", true, "₹12.4B", "Safe Haven Hedge"),
        MarketIndex("BITCOIN", "BTC/USDT", "$92,480.00", "+4.35%", true, "$52.1B", "Post-Halving Surge"),
        MarketIndex("NASDAQ", "US Tech 100", "20,185.30", "+1.20%", true, "$84.7B", "AI Supercycle"),
        MarketIndex("BRENT CRUDE", "Global Oil", "$74.20", "-0.85%", false, "$18.3B", "Macro Tailwind")
    )

    val topEquities = listOf(
        Triple("RELIANCE", "₹3,024.50", "+1.42%"),
        Triple("TATA MOTORS", "₹1,048.20", "+2.85%"),
        Triple("INFOSYS", "₹1,940.10", "+1.10%"),
        Triple("HDFC BANK", "₹1,780.60", "+0.95%"),
        Triple("NVIDIA", "$148.60", "+3.40%")
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .clickable { onDismiss() }
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.94f)
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.5.dp,
                        Brush.verticalGradient(listOf(CyberCyan, CyberGreen, Color(0xFF0F243A))),
                        RoundedCornerShape(22.dp)
                    )
                    .testTag("live_market_terminal_dialog"),
                color = Color(0xFF040A12)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(CyberGreen.copy(alpha = glowAlpha))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "03 LIVE MARKET TERMINAL",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "High-Frequency Quantum Arbitrage Engine (NSE • BSE • NASDAQ • CRYPTO)",
                                    color = CyberCyan,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Flash Arbitrage Execution Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF0B243B), Color(0xFF051726))
                                )
                            )
                            .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("03 QUANTUM MICRO-ARBITRAGE", color = Color(0xFF94A3B8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text("Realized Session Yield: $arbitrageProfit", color = CyberGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        CyberSoundEngine.playQuantumPulse(context)
                                        isExecutingArbitrage = true
                                        arbitrageCycleCount += 1
                                        val newAmt = 342850L + (arbitrageCycleCount.toLong() * 1240L)
                                        arbitrageProfit = "+₹$newAmt.00"
                                        Toast.makeText(context, "⚡ 03 Micro-Arbitrage Executed: Latency 0.4ms | Sub-Cent Slippage 0.00%", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.FlashOn, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Execute Arb", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Active Nodes: 60 ASI Microservices • Cycles: $arbitrageCycleCount • Zero Latency Execution",
                                color = Color(0xFF64748B),
                                fontSize = 9.5.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("GLOBAL TICKERS & COMMODITIES", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Grid / List of Indices
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(indices) { item ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF081524))
                                    .border(1.dp, Color(0xFF132A44), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(item.symbol, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(item.name, color = Color(0xFF64748B), fontSize = 10.sp)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text("Vol: ${item.volume} • ${item.sentiment}", color = CyberCyan, fontSize = 9.5.sp)
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(item.price, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (item.isPositive) Color(0xFF064E3B) else Color(0xFF7F1D1D))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                item.change,
                                                color = if (item.isPositive) CyberGreen else Color(0xFFEF4444),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("BREAKOUT ASI RADAR EQUITIES", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                topEquities.take(3).forEach { eq ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF091C2E))
                                            .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(8.dp))
                                            .padding(8.dp)
                                    ) {
                                        Column {
                                            Text(eq.first, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text(eq.second, color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            Text(eq.third, color = CyberGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(10.dp))
                            // Regulatory & Founder Sovereign Notice
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF061320))
                                    .padding(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Institutional Level 0 Execution feeds encrypted via 03 Post-Quantum Vault. All arbitrage operations authenticated under Founder Pankaj Barman sovereign signature.",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 9.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
