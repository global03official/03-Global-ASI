package com.example.components.worldclass

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.GeminiMultiTaskEngine
import com.example.data.DailyQuotaBucket
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import com.google.firebase.ai.type.Schema
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Locale

private val quizQuestionSchema: Schema by lazy {
    Schema.obj(
        mapOf(
            "subject" to Schema.string("Short subject label"),
            "question" to Schema.string("Challenging competitive exam multiple-choice question"),
            "optionA" to Schema.string("Option A text"),
            "optionB" to Schema.string("Option B text"),
            "optionC" to Schema.string("Option C text"),
            "optionD" to Schema.string("Option D text"),
            "correctIndex" to Schema.integer("0 for A, 1 for B, 2 for C, or 3 for D"),
            "explanation" to Schema.string("Concise clear explanation of why the correct option is right")
        )
    )
}

private fun copyAndToast(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied!", Toast.LENGTH_SHORT).show()
}

private fun sharePlainText(context: Context, subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, "Share via"))
}

@Composable
fun StartupMsmeLaunchpadSection(viewModel: AsiViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var shopName by remember { mutableStateOf("Barman Digital Store") }
    var costPrice by remember { mutableStateOf("500") }
    var sellPrice by remember { mutableStateOf("750") }
    var qty by remember { mutableStateOf("10") }
    var gstPct by remember { mutableIntStateOf(18) }
    var customAiPromo by remember { mutableStateOf<String?>(null) }
    var isWritingPromo by remember { mutableStateOf(false) }

    val cp = costPrice.toDoubleOrNull() ?: 0.0
    val sp = sellPrice.toDoubleOrNull() ?: 0.0
    val q = (qty.toIntOrNull() ?: 1).coerceAtLeast(1)
    val subTotal = sp * q
    val gstAmt = subTotal * (gstPct / 100.0)
    val grandTotal = subTotal + gstAmt
    val netProfit = (sp - cp) * q
    val marginPct = if (sp > 0) ((sp - cp) / sp) * 100.0 else 0.0

    val whatsappDraft = customAiPromo ?: "🌟 *$shopName — Special Offer!* 🌟\nPrice: ₹${sp.toInt()} per unit (+${gstPct}% GST)\nOrder $q+ units & save! Message us now for fast delivery & UPI payment."

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("DUKAAN & MSME PROFIT, GST & MARKETING STUDIO", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = shopName,
            onValueChange = { shopName = it },
            label = { Text("Shop / Brand Name", fontSize = 11.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("msme_shop_name_input"),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = costPrice,
                onValueChange = { costPrice = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Cost ₹", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )
            OutlinedTextField(
                value = sellPrice,
                onValueChange = { sellPrice = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Sell ₹", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )
            OutlinedTextField(
                value = qty,
                onValueChange = { qty = it.filter { c -> c.isDigit() } },
                label = { Text("Qty", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(0.7f),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0, 5, 12, 18, 28).forEach { rate ->
                FilterChip(
                    selected = gstPct == rate,
                    onClick = { gstPct = rate },
                    label = { Text("GST $rate%", fontSize = 11.sp) }
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberGreen, RoundedCornerShape(12.dp)).padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("Net Profit ($q units):", color = Color(0xFF94A3B8), fontSize = 11.5.sp)
                    Text(String.format(Locale.US, "₹%.2f (%.1f%% Margin)", netProfit, marginPct), color = if (netProfit >= 0) CyberGreen else CyberRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("GST ($gstPct%):", color = Color(0xFF94A3B8), fontSize = 11.5.sp)
                    Text(String.format(Locale.US, "₹%.2f", gstAmt), color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("Customer Invoice Total:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.US, "₹%.2f", grandTotal), color = CyberYellow, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        OutlinedButton(
            onClick = {
                val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                if (!quota.allowed) {
                    customAiPromo = "⚠️ ${quota.message}"
                    return@OutlinedButton
                }
                CyberSoundEngine.playQuantumPulse(context)
                scope.launch {
                    isWritingPromo = true
                    try {
                        customAiPromo = GeminiMultiTaskEngine.generateText(
                            systemInstruction = "Write a warm, trustworthy WhatsApp & SMS promotional offer in Hinglish for an Indian retail shop with UPI payment CTA. Max 6 lines.",
                            prompt = "Shop: $shopName\nUnit Price: ₹${sp.toInt()} + ${gstPct}% GST\nBulk Qty: $q units (Total ₹${grandTotal.toInt()})",
                            preferFastLite = true,
                            maxTokens = 300
                        )
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        Toast.makeText(context, GeminiMultiTaskEngine.formatReadableError(e), Toast.LENGTH_LONG).show()
                    } catch (t: Throwable) {
                        Toast.makeText(context, GeminiMultiTaskEngine.formatReadableError(t), Toast.LENGTH_LONG).show()
                    } finally {
                        isWritingPromo = false
                    }
                }
            },
            enabled = !isWritingPromo,
            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("msme_ai_promo_button")
        ) {
            Text(if (isWritingPromo) "Writing AI Offer..." else "✨ Generate Custom WhatsApp Promo via AI", color = CyberCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }

        customAiPromo?.let { promo ->
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF0A1D33)).padding(10.dp)
            ) {
                Text(promo, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { copyAndToast(context, "WhatsApp Offer", whatsappDraft) }, modifier = Modifier.weight(1f)) {
                Text("Copy Promo", fontSize = 11.sp)
            }
            Button(
                onClick = { sharePlainText(context, "$shopName Offer", whatsappDraft) },
                modifier = Modifier.weight(1f).testTag("msme_share_offer_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share Offer", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class ExamQuestion(
    val subject: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

@Composable
fun StudentExamTutorSection(viewModel: AsiViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val questions = remember {
        mutableStateListOf(
            ExamQuestion("GK & India", "Which Indian space mission successfully landed near the lunar south pole in 2023?", listOf("Chandrayaan-2", "Chandrayaan-3", "Mangalyaan", "Aditya-L1"), 1, "ISRO's Chandrayaan-3 (Vikram lander) made India the 1st country to land near the lunar south pole."),
            ExamQuestion("Science", "What is the SI unit of electrical resistance?", listOf("Volt", "Ampere", "Ohm", "Watt"), 2, "Resistance is measured in Ohms (Ω), defined by Ohm's Law R = V / I."),
            ExamQuestion("Math", "If x + 1/x = 4, what is the value of x² + 1/x²?", listOf("12", "14", "16", "18"), 1, "(x + 1/x)² = x² + 1/x² + 2 => 16 - 2 = 14."),
            ExamQuestion("Coding", "Which time complexity represents Binary Search on a sorted array?", listOf("O(n)", "O(n²)", "O(log n)", "O(1)"), 2, "Binary search halves the search interval at every step: O(log n)."),
            ExamQuestion("GK & India", "Where is the headquarters of the Reserve Bank of India (RBI)?", listOf("New Delhi", "Mumbai", "Kolkata", "Bengaluru"), 1, "RBI headquarters is in Mumbai, Maharashtra.")
        )
    }
    var customExamTopic by remember { mutableStateOf("UPSC / SSC Quantitative & Reasoning") }
    var isFetchingQuestion by remember { mutableStateOf(false) }
    var qIndex by remember { mutableIntStateOf(0) }
    var selectedOpt by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }

    // 25-Min Study Focus Pomodoro Timer
    var secondsLeft by remember { mutableIntStateOf(25 * 60) }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
            if (secondsLeft == 0) {
                timerRunning = false
                CyberSoundEngine.playQuantumPulse(context)
                Toast.makeText(context, "Focus Session Complete! Great job!", Toast.LENGTH_LONG).show()
            }
        }
    }

    val currentQ = questions[qIndex.coerceIn(0, questions.lastIndex)]
    val mins = secondsLeft / 60
    val secs = secondsLeft % 60

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Pomodoro Card
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF0A2138)).border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column {
                    Text("STUDY FOCUS TIMER", color = CyberYellow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.US, "%02d:%02d", mins, secs), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { timerRunning = !timerRunning },
                        colors = ButtonDefaults.buttonColors(containerColor = if (timerRunning) CyberAmber else CyberGreen, contentColor = Color.Black)
                    ) {
                        Text(if (timerRunning) "Pause" else "Start", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = { timerRunning = false; secondsLeft = 25 * 60 }) {
                        Text("Reset", fontSize = 11.sp)
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = customExamTopic,
                onValueChange = { customExamTopic = it },
                label = { Text("Custom Exam Topic", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )
            Button(
                onClick = {
                    val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                    if (!quota.allowed) {
                        Toast.makeText(context, quota.message, Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    val topic = customExamTopic.trim().ifBlank { "General Science" }
                    CyberSoundEngine.playQuantumPulse(context)
                    scope.launch {
                        isFetchingQuestion = true
                        try {
                            val jsonStr = GeminiMultiTaskEngine.generateStructuredJson(
                                systemInstruction = "Generate 1 accurate, verifiable competitive-exam MCQ on the requested topic with 4 distinct options and a factual explanation.",
                                prompt = "Exam Topic: $topic",
                                responseSchema = quizQuestionSchema,
                                maxTokens = 800
                            )
                            val j = JSONObject(jsonStr)
                            val newQ = ExamQuestion(
                                subject = j.optString("subject", topic.take(18)),
                                question = j.optString("question"),
                                options = listOf(
                                    j.optString("optionA"),
                                    j.optString("optionB"),
                                    j.optString("optionC"),
                                    j.optString("optionD")
                                ),
                                correctIndex = j.optInt("correctIndex", 0).coerceIn(0, 3),
                                explanation = j.optString("explanation")
                            )
                            if (newQ.question.isNotBlank()) {
                                questions.add(newQ)
                                qIndex = questions.lastIndex
                                selectedOpt = null
                            }
                        } catch (e: CancellationException) {
                            if (e !is TimeoutCancellationException) throw e
                            Toast.makeText(context, GeminiMultiTaskEngine.formatReadableError(e), Toast.LENGTH_LONG).show()
                        } catch (t: Throwable) {
                            Toast.makeText(context, GeminiMultiTaskEngine.formatReadableError(t), Toast.LENGTH_LONG).show()
                        } finally {
                            isFetchingQuestion = false
                        }
                    }
                },
                enabled = !isFetchingQuestion,
                modifier = Modifier.height(50.dp).testTag("generate_ai_quiz_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberPurple, contentColor = Color.White)
            ) {
                Text(if (isFetchingQuestion) "..." else "✨ New AI Q", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text("MOCK QUIZ • ${currentQ.subject} (${qIndex + 1}/${questions.size})", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("Score: $score/${questions.size}", color = CyberGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        Text(currentQ.question, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp)

        currentQ.options.forEachIndexed { idx, optText ->
            val bg = when {
                selectedOpt == null -> Color(0xFF091B2E)
                idx == currentQ.correctIndex -> CyberGreen.copy(alpha = 0.25f)
                idx == selectedOpt -> CyberRed.copy(alpha = 0.25f)
                else -> Color(0xFF091B2E)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .border(1.dp, if (selectedOpt == idx) CyberCyan else CyberBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("${'A' + idx}. $optText", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            if (selectedOpt == null) {
                                selectedOpt = idx
                                if (idx == currentQ.correctIndex) score++
                                CyberSoundEngine.playTactileChime(context)
                            }
                        },
                        enabled = selectedOpt == null
                    ) {
                        Text(if (selectedOpt == null) "Select" else if (idx == currentQ.correctIndex) "✓" else "", color = CyberCyan, fontSize = 11.sp)
                    }
                }
            }
        }

        if (selectedOpt != null) {
            Text(currentQ.explanation, color = Color(0xFFCBD5E1), fontSize = 11.5.sp)
            Button(
                onClick = {
                    if (qIndex < questions.lastIndex) {
                        qIndex++
                        selectedOpt = null
                    } else {
                        qIndex = 0
                        score = 0
                        selectedOpt = null
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("quiz_next_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
            ) {
                Text(if (qIndex < questions.lastIndex) "Next Question →" else "Restart Quiz", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun BharatAgriKisanSection(viewModel: AsiViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val crops = listOf("Wheat (Gehu)", "Paddy (Dhan)", "Mustard (Sarson)", "Potato (Aloo)", "Tomato")
    val symptoms = listOf("Healthy / Routine", "Yellow Leaves", "Leaf Spots / Fungus", "Dry Soil / Wilt")
    var selectedCrop by remember { mutableStateOf(crops.first()) }
    var selectedSymptom by remember { mutableStateOf(symptoms.first()) }
    var acresText by remember { mutableStateOf("2") }
    var aiKisanOutput by remember { mutableStateOf<String?>(null) }
    var isAskingKisan by remember { mutableStateOf(false) }

    val acres = (acresText.toDoubleOrNull() ?: 1.0).coerceIn(0.25, 500.0)
    val (ureaPerAcre, dapPerAcre, mopPerAcre, waterDays) = when (selectedCrop) {
        "Paddy (Dhan)" -> listOf(105, 55, 35, 4)
        "Mustard (Sarson)" -> listOf(65, 45, 20, 18)
        "Potato (Aloo)" -> listOf(110, 80, 60, 7)
        "Tomato" -> listOf(95, 75, 55, 5)
        else -> listOf(90, 55, 25, 15)
    }

    val remedy = when (selectedSymptom) {
        "Yellow Leaves" -> "Possible Nitrogen/Zinc deficiency. Check soil moisture and consult KVK for foliar Urea/Zinc Sulphate spray."
        "Leaf Spots / Fungus" -> "Avoid overhead watering in evening; ensure airflow and verify fungicide dose with local Krishi Vigyan Kendra."
        "Dry Soil / Wilt" -> "Critical irrigation stage: irrigate during morning/evening hours and apply organic mulching to retain soil moisture."
        else -> "Crop schedule optimal. Irrigate every ~$waterDays days depending on local rainfall and soil type."
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("BHARAT KISAN CROP & NPK CALCULATOR + AI", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            crops.forEach { c ->
                FilterChip(selected = selectedCrop == c, onClick = { selectedCrop = c }, label = { Text(c, fontSize = 11.sp) })
            }
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            symptoms.forEach { s ->
                FilterChip(selected = selectedSymptom == s, onClick = { selectedSymptom = s }, label = { Text(s, fontSize = 11.sp) })
            }
        }

        OutlinedTextField(
            value = acresText,
            onValueChange = { acresText = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Land Area (Acres)", fontSize = 11.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("agri_acres_input"),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )

        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberGreen, RoundedCornerShape(12.dp)).padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("RECOMMENDED ESTIMATE FOR ${String.format(Locale.US, "%.1f", acres)} ACRE(S):", color = CyberGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("• Urea: ${(ureaPerAcre * acres).toInt()} kg  |  DAP: ${(dapPerAcre * acres).toInt()} kg  |  MOP: ${(mopPerAcre * acres).toInt()} kg", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("• Advisory: $remedy", color = Color(0xFFCBD5E1), fontSize = 11.5.sp, lineHeight = 16.sp)
                Text("Note: Verify dosage with your nearest Krishi Vigyan Kendra (KVK) soil test report.", color = CyberAmber, fontSize = 10.sp)
            }
        }

        Button(
            onClick = {
                val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                if (!quota.allowed) {
                    aiKisanOutput = "⚠️ ${quota.message}"
                    return@Button
                }
                CyberSoundEngine.playQuantumPulse(context)
                scope.launch {
                    isAskingKisan = true
                    aiKisanOutput = "Consulting 03 Kisan Agronomy AI..."
                    try {
                        GeminiMultiTaskEngine.streamText(
                            systemInstruction = "You are an Indian Agronomy Advisor. Give practical Hinglish step-by-step guidance for the crop, acreage, and visible symptom, including safe organic/KVK best practices.",
                            prompt = "Crop: $selectedCrop\nArea: $acres acres\nObserved Issue: $selectedSymptom",
                            preferFastLite = true,
                            maxTokens = 700
                        ).collect { chunk ->
                            aiKisanOutput = chunk
                        }
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        aiKisanOutput = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
                    } catch (t: Throwable) {
                        aiKisanOutput = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
                    } finally {
                        isAskingKisan = false
                    }
                }
            },
            enabled = !isAskingKisan,
            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("kisan_ai_consult_button"),
            colors = ButtonDefaults.buttonColors(containerColor = CyberGreen, contentColor = Color.Black)
        ) {
            Text(if (isAskingKisan) "Checking Agronomy Plan..." else "✨ Get Custom Kisan AI Plan", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        aiKisanOutput?.let { out ->
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF0A1D33)).padding(10.dp)
            ) {
                Text(out, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
fun HealthWellnessLabSection(viewModel: AsiViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var weightKg by remember { mutableStateOf("68") }
    var heightCm by remember { mutableStateOf("172") }
    var goal by remember { mutableStateOf("Maintain") }
    var breathActive by remember { mutableStateOf(false) }
    var breathPhase by remember { mutableStateOf("Ready • 4-7-8 Pranayama") }
    var aiWellnessPlan by remember { mutableStateOf<String?>(null) }
    var isGeneratingPlan by remember { mutableStateOf(false) }

    LaunchedEffect(breathActive) {
        while (breathActive) {
            breathPhase = "INHALE SLOWLY (4 sec)"
            delay(4000L)
            if (!breathActive) break
            breathPhase = "HOLD BREATH (7 sec)"
            delay(7000L)
            if (!breathActive) break
            breathPhase = "EXHALE CALMLY (8 sec)"
            CyberSoundEngine.playTactileChime(context)
            delay(8000L)
        }
        if (!breathActive) breathPhase = "Ready • 4-7-8 Pranayama"
    }

    val w = (weightKg.toDoubleOrNull() ?: 68.0).coerceIn(20.0, 250.0)
    val hM = ((heightCm.toDoubleOrNull() ?: 172.0).coerceIn(90.0, 240.0)) / 100.0
    val bmi = w / (hM * hM)
    val bmiLabel = when {
        bmi < 18.5 -> "Underweight"
        bmi < 25.0 -> "Healthy Range"
        bmi < 30.0 -> "Overweight"
        else -> "High BMI"
    }
    val baseCalories = (w * 28.0).toInt()
    val targetCal = when (goal) {
        "Weight Loss" -> baseCalories - 400
        "Muscle Gain" -> baseCalories + 350
        else -> baseCalories
    }
    val waterLiters = String.format(Locale.US, "%.1f L", w * 0.035)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("WELLNESS, BMI & PRANAYAMA LAB (INFORMATIONAL)", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = weightKg,
                onValueChange = { weightKg = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Weight (kg)", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )
            OutlinedTextField(
                value = heightCm,
                onValueChange = { heightCm = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Height (cm)", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Weight Loss", "Maintain", "Muscle Gain").forEach { g ->
                FilterChip(selected = goal == g, onClick = { goal = g }, label = { Text(g, fontSize = 11.sp) })
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp)).padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(String.format(Locale.US, "BMI: %.1f (%s)", bmi, bmiLabel), color = CyberGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Daily Target: ~$targetCal kcal • Water: $waterLiters • Steps: 8,000+", color = Color.White, fontSize = 11.5.sp)
                Text("Disclaimer: General fitness info only, not medical advice. Consult a qualified doctor for medical conditions.", color = CyberAmber, fontSize = 10.sp)
            }
        }

        Button(
            onClick = { breathActive = !breathActive },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pranayama_toggle_button"),
            colors = ButtonDefaults.buttonColors(containerColor = if (breathActive) CyberPink else CyberCyan, contentColor = Color.Black),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.SelfImprovement, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (breathActive) "STOP • $breathPhase" else "START 4-7-8 PRANAYAMA TIMER", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        OutlinedButton(
            onClick = {
                val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                if (!quota.allowed) {
                    aiWellnessPlan = "⚠️ ${quota.message}"
                    return@OutlinedButton
                }
                CyberSoundEngine.playQuantumPulse(context)
                scope.launch {
                    isGeneratingPlan = true
                    aiWellnessPlan = "Creating custom Indian meal & mobility guide..."
                    try {
                        GeminiMultiTaskEngine.streamText(
                            systemInstruction = "Provide a practical, balanced Indian daily meal & light exercise guide for general wellness based on BMI & calorie goal. Include a clear 'not medical advice' reminder.",
                            prompt = "BMI: ${String.format(Locale.US, "%.1f", bmi)} ($bmiLabel)\nGoal: $goal\nTarget Calories: ~$targetCal kcal",
                            preferFastLite = true,
                            maxTokens = 700
                        ).collect { chunk ->
                            aiWellnessPlan = chunk
                        }
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        aiWellnessPlan = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
                    } catch (t: Throwable) {
                        aiWellnessPlan = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
                    } finally {
                        isGeneratingPlan = false
                    }
                }
            },
            enabled = !isGeneratingPlan,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isGeneratingPlan) "Preparing Guide..." else "✨ Get Custom AI Meal & Yoga Routine", color = CyberCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }

        aiWellnessPlan?.let { plan ->
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF0A1D33)).padding(10.dp)
            ) {
                Text(plan, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
fun EmailResumeCopilotSection(viewModel: AsiViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var docType by remember { mutableStateOf("Email") }
    var fullName by remember { mutableStateOf("Pankaj Barman") }
    var roleOrSubject by remember { mutableStateOf("Android & AI Systems Developer") }
    var companyOrRecipient by remember { mutableStateOf("Hiring Manager / Partner") }
    var draftOutput by remember { mutableStateOf<String?>(null) }
    var isDrafting by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("EMAIL, RESUME & OFFICIAL LETTER COPILOT (LIVE AI)", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Email", "Resume Bio", "Official Letter").forEach { type ->
                FilterChip(selected = docType == type, onClick = { docType = type }, label = { Text(type, fontSize = 11.sp) })
            }
        }

        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Your Name", fontSize = 11.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )
        OutlinedTextField(
            value = roleOrSubject,
            onValueChange = { roleOrSubject = it },
            label = { Text("Subject / Job Role", fontSize = 11.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )
        OutlinedTextField(
            value = companyOrRecipient,
            onValueChange = { companyOrRecipient = it },
            label = { Text("Recipient / Organization", fontSize = 11.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )

        Button(
            onClick = {
                val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                if (!quota.allowed) {
                    draftOutput = "⚠️ ${quota.message}"
                    return@Button
                }
                CyberSoundEngine.playQuantumPulse(context)
                scope.launch {
                    isDrafting = true
                    draftOutput = "Drafting polished $docType with 03 AI..."
                    try {
                        GeminiMultiTaskEngine.streamText(
                            systemInstruction = "You are an Executive Business & Career Writer. Write a crisp, ready-to-send $docType customized exactly to the sender name, role/subject, and recipient. Zero generic placeholder brackets.",
                            prompt = "Document Type: $docType\nSender Name: $fullName\nRole / Subject: $roleOrSubject\nRecipient / Organization: $companyOrRecipient",
                            preferFastLite = true,
                            maxTokens = 1000
                        ).collect { chunk ->
                            draftOutput = chunk
                        }
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        draftOutput = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
                    } catch (t: Throwable) {
                        draftOutput = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
                    } finally {
                        isDrafting = false
                    }
                }
            },
            enabled = !isDrafting,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_copilot_draft_button"),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isDrafting) {
                CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("DRAFTING VIA 03 AI...", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            } else {
                Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("GENERATE READY-TO-SEND DRAFT", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        draftOutput?.let { draft ->
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(draft, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { copyAndToast(context, docType, draft) }, modifier = Modifier.weight(1f)) {
                            Text("Copy", fontSize = 11.sp)
                        }
                        Button(onClick = { sharePlainText(context, roleOrSubject, draft) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)) {
                            Text("Share", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
