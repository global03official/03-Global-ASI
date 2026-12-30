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
import com.example.ai.GeminiMultiTaskEngine
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LiveMarketTicker(
    val symbol: String,
    val name: String,
    val inrPrice: String,
    val usdPrice: String,
    val change24h: Double?,
    val source: String
)

private suspend fun fetchLiveMarketTickers(): Pair<List<LiveMarketTicker>, String?> = withContext(Dispatchers.IO) {
    val result = mutableListOf<LiveMarketTicker>()
    var errorNote: String? = null

    try {
        val cryptoConn = (URL("https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,solana,ripple,pax-gold&vs_currencies=inr,usd&include_24hr_change=true").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
        }
        val cryptoJson = cryptoConn.inputStream.bufferedReader().use { it.readText() }
        val root = JSONObject(cryptoJson)

        val entries = listOf(
            "bitcoin" to ("BTC" to "Bitcoin"),
            "ethereum" to ("ETH" to "Ethereum"),
            "solana" to ("SOL" to "Solana"),
            "ripple" to ("XRP" to "XRP Ledger"),
            "pax-gold" to ("GOLD (PAXG)" to "Gold Troy Oz Spot")
        )
        entries.forEach { (id, meta) ->
            root.optJSONObject(id)?.let { obj ->
                val inr = obj.optDouble("inr", 0.0)
                val usd = obj.optDouble("usd", 0.0)
                val chg = if (obj.has("usd_24h_change")) obj.optDouble("usd_24h_change") else null
                if (inr > 0.0) {
                    result.add(
                        LiveMarketTicker(
                            symbol = meta.first,
                            name = meta.second,
                            inrPrice = String.format(Locale.US, "₹%,.2f", inr),
                            usdPrice = String.format(Locale.US, "$%,.2f", usd),
                            change24h = chg,
                            source = "CoinGecko Live"
                        )
                    )
                }
            }
        }
    } catch (t: Throwable) {
        errorNote = "Crypto feed: ${t.localizedMessage ?: "Network unavailable"}"
    }

    try {
        val fxConn = (URL("https://open.er-api.com/v6/latest/USD").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
        }
        val fxJson = fxConn.inputStream.bufferedReader().use { it.readText() }
        val rates = JSONObject(fxJson).optJSONObject("rates")
        if (rates != null) {
            val inrRate = rates.optDouble("INR", 0.0)
            val eurRate = rates.optDouble("EUR", 0.0)
            val gbpRate = rates.optDouble("GBP", 0.0)
            val aedRate = rates.optDouble("AED", 0.0)
            if (inrRate > 0.0) {
                result.add(
                    LiveMarketTicker(
                        symbol = "USD / INR",
                        name = "Live Spot FX Rate",
                        inrPrice = String.format(Locale.US, "₹%.3f", inrRate),
                        usdPrice = "1.00 USD",
                        change24h = null,
                        source = "ExchangeRate API"
                    )
                )
            }
            if (eurRate > 0.0 && inrRate > 0.0) {
                result.add(
                    LiveMarketTicker(
                        symbol = "EUR / INR",
                        name = "Euro Cross Rate",
                        inrPrice = String.format(Locale.US, "₹%.2f", inrRate / eurRate),
                        usdPrice = String.format(Locale.US, "$%.3f", 1.0 / eurRate),
                        change24h = null,
                        source = "ExchangeRate API"
                    )
                )
            }
            if (gbpRate > 0.0 && inrRate > 0.0) {
                result.add(
                    LiveMarketTicker(
                        symbol = "GBP / INR",
                        name = "British Pound Cross",
                        inrPrice = String.format(Locale.US, "₹%.2f", inrRate / gbpRate),
                        usdPrice = String.format(Locale.US, "$%.3f", 1.0 / gbpRate),
                        change24h = null,
                        source = "ExchangeRate API"
                    )
                )
            }
            if (aedRate > 0.0 && inrRate > 0.0) {
                result.add(
                    LiveMarketTicker(
                        symbol = "AED / INR",
                        name = "UAE Dirham Cross",
                        inrPrice = String.format(Locale.US, "₹%.2f", inrRate / aedRate),
                        usdPrice = String.format(Locale.US, "$%.3f", 1.0 / aedRate),
                        change24h = null,
                        source = "ExchangeRate API"
                    )
                )
            }
        }
    } catch (t: Throwable) {
        if (errorNote == null) errorNote = "FX feed: ${t.localizedMessage ?: "Network unavailable"}"
    }

    result to errorNote
}

@Composable
fun LiveMarketTerminalDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quotaState by viewModel.dailyQuotaState.collectAsState()

    var tickers by remember { mutableStateOf<List<LiveMarketTicker>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var feedError by remember { mutableStateOf<String?>(null) }
    var lastUpdated by remember { mutableStateOf("Fetching...") }

    // Real Arbitrage Spread & Fee Calculator state
    var buyPriceStr by remember { mutableStateOf("7500000") }
    var sellPriceStr by remember { mutableStateOf("7585000") }
    var capitalStr by remember { mutableStateOf("100000") }
    var totalFeePctStr by remember { mutableStateOf("0.4") }

    // Gemini Market Brief state
    var aiAnalysis by remember { mutableStateOf<String?>(null) }
    var isAnalyzingAi by remember { mutableStateOf(false) }

    fun refreshFeeds() {
        scope.launch {
            isLoading = true
            feedError = null
            val (items, err) = fetchLiveMarketTickers()
            tickers = items
            feedError = err
            lastUpdated = if (items.isNotEmpty()) {
                SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            } else "Offline"
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshFeeds()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1200, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
        label = "glow"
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
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background((if (tickers.isNotEmpty()) CyberGreen else CyberAmber).copy(alpha = glowAlpha))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "03 LIVE MARKET & ARBITRAGE TERMINAL",
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Real Public Crypto & INR FX Feeds • Updated: $lastUpdated",
                                    color = CyberCyan,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        IconButton(onClick = { refreshFeeds() }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh Prices", tint = CyberCyan)
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    DailyQuotaCompactStrip(
                        status = quotaState.vipAiLabs,
                        tier = quotaState.tier,
                        onUpgradeClick = {
                            onDismiss()
                            viewModel.toggleSubscriptionDialog(true)
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isLoading) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(color = CyberCyan, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Fetching live CoinGecko & FX spot prices...", color = CyberCyan, fontSize = 12.sp)
                                }
                            }
                        }

                        feedError?.let { err ->
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF280D14)).border(1.dp, CyberRed, RoundedCornerShape(10.dp)).padding(10.dp)
                                ) {
                                    Text("⚠️ $err", color = CyberRed, fontSize = 11.sp)
                                }
                            }
                        }

                        if (tickers.isNotEmpty()) {
                            item {
                                Text("LIVE CRYPTO & INR SPOT RATES", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            items(tickers) { item ->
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
                                            Text("${item.name} • ${item.source}", color = Color(0xFF64748B), fontSize = 10.sp)
                                            Text("USD Ref: ${item.usdPrice}", color = CyberCyan, fontSize = 10.sp)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(item.inrPrice, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            item.change24h?.let { chg ->
                                                val pos = chg >= 0.0
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(if (pos) Color(0xFF064E3B) else Color(0xFF7F1D1D))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        String.format(Locale.US, "%+.2f%% (24h)", chg),
                                                        color = if (pos) CyberGreen else Color(0xFFEF4444),
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Real Arbitrage Spread & Fee Calculator
                        item {
                            val buyP = (buyPriceStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            val sellP = (sellPriceStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            val cap = (capitalStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            val feePct = (totalFeePctStr.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 20.0)
                            val grossPct = if (buyP > 0) ((sellP - buyP) / buyP) * 100.0 else 0.0
                            val netPct = grossPct - feePct
                            val netProfit = cap * (netPct / 100.0)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF071A2C))
                                    .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("CROSS-EXCHANGE ARBITRAGE SPREAD CALCULATOR", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = buyPriceStr,
                                            onValueChange = { buyPriceStr = it.filter { c -> c.isDigit() || c == '.' } },
                                            label = { Text("Buy Price ₹", fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                        )
                                        OutlinedTextField(
                                            value = sellPriceStr,
                                            onValueChange = { sellPriceStr = it.filter { c -> c.isDigit() || c == '.' } },
                                            label = { Text("Sell Price ₹", fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = capitalStr,
                                            onValueChange = { capitalStr = it.filter { c -> c.isDigit() || c == '.' } },
                                            label = { Text("Capital ₹", fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                        )
                                        OutlinedTextField(
                                            value = totalFeePctStr,
                                            onValueChange = { totalFeePctStr = it.filter { c -> c.isDigit() || c == '.' } },
                                            label = { Text("Round-Trip Fee %", fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                        )
                                    }
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "Gross Spread: %.2f%% • Net After Fees: %.2f%% • Est. Net P&L: %s₹%,.2f",
                                            grossPct,
                                            netPct,
                                            if (netProfit >= 0) "+" else "",
                                            netProfit
                                        ),
                                        color = if (netProfit > 0) CyberGreen else CyberRed,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Real AI Analyst Action
                        item {
                            Button(
                                onClick = {
                                    if (isAnalyzingAi) return@Button
                                    val quota = viewModel.tryConsumeAiQuota(com.example.data.DailyQuotaBucket.VIP_AI_LABS)
                                    if (!quota.allowed) {
                                        aiAnalysis = "⚠️ ${quota.message}"
                                        return@Button
                                    }
                                    CyberSoundEngine.playQuantumPulse(context)
                                    isAnalyzingAi = true
                                    aiAnalysis = "Running 03 AI Market Brief..."
                                    val snapshot = if (tickers.isNotEmpty()) {
                                        tickers.joinToString("\n") { "${it.symbol}: ${it.inrPrice} (${it.usdPrice}, 24h=${it.change24h ?: "N/A"}%)" }
                                    } else {
                                        "Live ticker feed offline — analyze Indian Rupee FX, BTC macro risk & conservative treasury allocation."
                                    }
                                    scope.launch {
                                        try {
                                            GeminiMultiTaskEngine.streamText(
                                                systemInstruction = "You are a Chief Macro & Crypto Risk Analyst inside 03 Global ASI. Give educational risk & trend analysis on the supplied live market prices (clearly include: Educational market analysis, not personalized SEBI financial advice).",
                                                prompt = "Current fetched market prices:\n$snapshot\n\nAnalyze key momentum, INR currency impact, and risk management considerations.",
                                                preferFastLite = true,
                                                maxTokens = 1600
                                            ).collect { aiAnalysis = it }
                                        } catch (e: CancellationException) {
                                            if (e !is TimeoutCancellationException) throw e
                                            aiAnalysis = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
                                        } catch (t: Throwable) {
                                            aiAnalysis = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
                                        } finally {
                                            isAnalyzingAi = false
                                        }
                                    }
                                },
                                enabled = !isAnalyzingAi,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
                            ) {
                                Text(if (isAnalyzingAi) "ANALYZING MARKETS..." else "ANALYZE LIVE DATA WITH 03 AI", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        aiAnalysis?.let { analysis ->
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071D31)).border(1.dp, CyberCyan, RoundedCornerShape(12.dp)).padding(12.dp)
                                ) {
                                    Text(analysis, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
