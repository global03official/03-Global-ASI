package com.example.components.worldclass

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.GeminiMultiTaskEngine
import com.example.data.DailyQuotaBucket
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.util.PhotoEnhancerEngine
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

private fun copyText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied to clipboard", Toast.LENGTH_SHORT).show()
}

@Composable
fun CreatorViralStudioSection(viewModel: AsiViewModel, onCloseModal: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var platform by remember { mutableStateOf("YouTube Shorts") }
    var language by remember { mutableStateOf("Hinglish") }
    var topic by remember { mutableStateOf("AI tools se online business aur productivity kaise badhaye") }
    var generatedKit by remember { mutableStateOf<String?>(null) }
    var isGenerating by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("VIRAL REELS & SHORTS CREATOR ENGINE (LIVE AI)", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("YouTube Shorts", "Instagram Reels", "Facebook Video").forEach { plat ->
                FilterChip(
                    selected = platform == plat,
                    onClick = { platform = plat },
                    label = { Text(plat, fontSize = 11.sp) }
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Hinglish", "Hindi", "Bengali", "English").forEach { lang ->
                FilterChip(
                    selected = language == lang,
                    onClick = { language = lang },
                    label = { Text(lang, fontSize = 11.sp) }
                )
            }
        }

        OutlinedTextField(
            value = topic,
            onValueChange = { topic = it },
            label = { Text("Video Topic / Idea", fontSize = 11.sp) },
            modifier = Modifier.fillMaxWidth().testTag("creator_topic_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberBorder,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )

        Button(
            onClick = {
                val cleanTopic = topic.trim()
                if (cleanTopic.isEmpty()) {
                    Toast.makeText(context, "Enter a video topic first", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                if (!quota.allowed) {
                    generatedKit = "⚠️ ${quota.message}"
                    return@Button
                }
                CyberSoundEngine.playQuantumPulse(context)
                scope.launch {
                    isGenerating = true
                    generatedKit = "Generating bespoke viral script via 03 AI..."
                    try {
                        GeminiMultiTaskEngine.streamText(
                            systemInstruction = "You are a Viral Short-Form Video Strategist. Produce: (1) 3-Second Scroll-Stopping Hook, (2) Timed 30s Spoken Script in the requested language, (3) High-CTR Thumbnail Text Idea, (4) 6 targeted hashtags. Keep it punchy and ready to shoot.",
                            prompt = "Platform: $platform\nLanguage: $language\nTopic: $cleanTopic",
                            preferFastLite = true,
                            maxTokens = 1200
                        ).collect { chunk ->
                            generatedKit = chunk
                        }
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        generatedKit = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
                    } catch (t: Throwable) {
                        generatedKit = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
                    } finally {
                        isGenerating = false
                    }
                }
            },
            enabled = !isGenerating,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_viral_kit_button"),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isGenerating) {
                CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("WRITING LIVE SCRIPT...", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            } else {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("GENERATE VIRAL SCRIPT & TAGS", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        generatedKit?.let { kit ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF071B2E))
                    .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(kit, color = CyberTextPrimary, fontSize = 11.5.sp, lineHeight = 16.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { copyText(context, "Viral Kit", kit) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Kit", fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                onCloseModal()
                                viewModel.toggleVideoEditorDialog(true)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberPurple)
                        ) {
                            Text("Video Studio →", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmartDocScannerSection(viewModel: AsiViewModel, onCloseModal: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var rawText by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var imageMeta by remember { mutableStateOf<String?>(null) }
    var analysisResult by remember { mutableStateOf<String?>(null) }
    var isScanningAi by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                if (decoded != null) {
                    pickedBitmap = decoded
                    imageMeta = "Document Photo Loaded: ${decoded.width}x${decoded.height}px — Tap 'Scan Photo with AI OCR' below."
                } else {
                    Toast.makeText(context, "Could not read selected image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("DOCUMENT, BILL OCR & NOTES INSPECTOR", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f).testTag("doc_pick_image_button")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pick Bill/Page", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = {
                    rawText = "INVOICE #IND-2048 | Bharat Tech Supplies | GSTIN: 27AABCU9603R1ZM | Total: Rs 14,500 | Due Date: 30/11/2026 | Contact: billing@bharattech.in"
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Load Sample Bill", fontSize = 11.sp)
            }
        }

        imageMeta?.let {
            Text(it, color = CyberGreen, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }

        pickedBitmap?.let { bmp ->
            Button(
                onClick = {
                    val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                    if (!quota.allowed) {
                        analysisResult = "⚠️ ${quota.message}"
                        return@Button
                    }
                    CyberSoundEngine.playQuantumPulse(context)
                    scope.launch {
                        isScanningAi = true
                        analysisResult = "Running live Gemini Vision OCR on picked document..."
                        try {
                            GeminiMultiTaskEngine.analyzeImageStream(
                                bitmap = bmp,
                                systemInstruction = "You are a Precision Document & Invoice OCR Extractor. Transcribe all visible amounts, GSTIN/tax IDs, vendor names, dates, and key bullet points accurately.",
                                prompt = "Extract all text, amounts, dates, and summarize this document image cleanly."
                            ).collect { chunk ->
                                analysisResult = chunk
                            }
                        } catch (e: CancellationException) {
                            if (e !is TimeoutCancellationException) throw e
                            analysisResult = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
                        } catch (t: Throwable) {
                            analysisResult = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
                        } finally {
                            isScanningAi = false
                        }
                    }
                },
                enabled = !isScanningAi,
                modifier = Modifier.fillMaxWidth().height(46.dp).testTag("ocr_photo_ai_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberGreen, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isScanningAi) "READING DOCUMENT..." else "SCAN PHOTO WITH GEMINI OCR", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        OutlinedTextField(
            value = rawText,
            onValueChange = { rawText = it },
            label = { Text("Paste Invoice, SMS, Study Notes or Contract Text", fontSize = 11.sp) },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth().testTag("doc_scanner_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberBorder,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    CyberSoundEngine.playQuantumPulse(context)
                    val text = rawText.trim()
                    if (text.isEmpty()) {
                        Toast.makeText(context, "Paste text or load sample bill first", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
                    val amounts = Regex("(?:₹|Rs\\.?|INR)\\s?[0-9,]+(?:\\.\\d+)?", RegexOption.IGNORE_CASE)
                        .findAll(text).map { it.value }.toList()
                    val emails = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
                        .findAll(text).map { it.value }.toList()
                    val gstins = Regex("\\b[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}\\b")
                        .findAll(text).map { it.value }.toList()
                    val dates = Regex("\\b\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}\\b")
                        .findAll(text).map { it.value }.toList()

                    analysisResult = buildString {
                        appendLine("📊 WORD COUNT: ${words.size} words • ${text.lines().size} lines")
                        if (amounts.isNotEmpty()) appendLine("💰 AMOUNTS FOUND: ${amounts.joinToString(", ")}")
                        if (gstins.isNotEmpty()) appendLine("🏛️ GSTIN DETECTED: ${gstins.joinToString(", ")}")
                        if (dates.isNotEmpty()) appendLine("📅 DATES DETECTED: ${dates.joinToString(", ")}")
                        if (emails.isNotEmpty()) appendLine("✉️ EMAILS FOUND: ${emails.joinToString(", ")}")
                        appendLine()
                        appendLine("📝 KEY POINTS:")
                        text.split(Regex("[.|\\n]")).map { it.trim() }.filter { it.length > 4 }.take(4).forEach {
                            appendLine("• $it")
                        }
                    }
                },
                modifier = Modifier.weight(1f).height(48.dp).testTag("analyze_doc_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("FAST EXTRACT", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }

            Button(
                onClick = {
                    val text = rawText.trim()
                    if (text.isEmpty()) {
                        Toast.makeText(context, "Paste text first", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                    if (!quota.allowed) {
                        analysisResult = "⚠️ ${quota.message}"
                        return@Button
                    }
                    CyberSoundEngine.playQuantumPulse(context)
                    scope.launch {
                        isScanningAi = true
                        analysisResult = "Summarizing document with 03 AI..."
                        try {
                            GeminiMultiTaskEngine.streamText(
                                systemInstruction = "Summarize the pasted document cleanly with: (1) Key Entities & Numbers, (2) Action Items / Deadlines, (3) Any Risk or Red Flags.",
                                prompt = text,
                                preferFastLite = true,
                                maxTokens = 1200
                            ).collect { chunk ->
                                analysisResult = chunk
                            }
                        } catch (e: CancellationException) {
                            if (e !is TimeoutCancellationException) throw e
                            analysisResult = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
                        } catch (t: Throwable) {
                            analysisResult = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
                        } finally {
                            isScanningAi = false
                        }
                    }
                },
                enabled = !isScanningAi,
                modifier = Modifier.weight(1f).height(48.dp).testTag("ai_summarize_doc_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberPurple, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (isScanningAi) "AI READING..." else "✨ AI SUMMARY", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }
        }

        analysisResult?.let { res ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF071B2E))
                    .border(1.dp, CyberGreen.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(res, color = Color.White, fontSize = 11.5.sp, lineHeight = 16.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { copyText(context, "Document Summary", res) }, modifier = Modifier.weight(1f)) {
                            Text("Copy Summary", fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                onCloseModal()
                                viewModel.launchAgentWithPreset(
                                    com.example.data.AgentRole.DOCUMENT_SYNTHESIZER,
                                    "Audit and expand this document text into a downloadable report:\n\n${rawText.take(2000)}"
                                )
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
                        ) {
                            Text("AI Agent →", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BharatTranslatorSection(viewModel: AsiViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languages = listOf("Hindi", "Bengali", "Tamil", "Telugu", "Marathi", "Gujarati", "Punjabi", "English", "Japanese", "Arabic", "Spanish", "French")
    var targetLang by remember { mutableStateOf("Hindi") }
    var selectedPhraseKey by remember { mutableStateOf("Namaste / Greeting") }
    var customNote by remember { mutableStateOf("") }
    var aiTranslatedText by remember { mutableStateOf<String?>(null) }
    var isTranslating by remember { mutableStateOf(false) }

    val phraseBook = mapOf(
        "Namaste / Greeting" to mapOf(
            "Hindi" to "नमस्ते! आपका स्वागत है, आज मैं आपकी क्या मदद कर सकता हूँ?",
            "Bengali" to "নমস্কার! স্বাগতম, আজ আমি আপনাকে কীভাবে সাহায্য করতে পারি?",
            "Tamil" to "வணக்கம்! நல்வரவு, இன்று நான் உங்களுக்கு எப்படி உதவ முடியும்?",
            "Telugu" to "నమస్కారం! స్వాగతం, ఈరోజు నేను మీకు ఎలా సహాయం చేయగలను?",
            "Marathi" to "नमस्कार! स्वागत आहे, आज मी तुम्हाला कशी मदत करू शकतो?",
            "Gujarati" to "નમસ્તે! સ્વાગત છે, આજે હું તમને કેવી રીતે મદદ કરી શકું?",
            "Punjabi" to "ਸਤ ਸ੍ਰੀ ਅਕਾਲ! ਜੀ ਆਇਆਂ ਨੂੰ, ਅੱਜ ਮੈਂ ਤੁਹਾਡੀ ਕੀ ਮਦਦ ਕਰ ਸਕਦਾ ਹਾਂ?",
            "English" to "Hello! Welcome, how can I help you today?"
        ),
        "Shop Payment / UPI" to mapOf(
            "Hindi" to "कृपया यह UPI QR स्कैन करके पेमेंट पूरा करें। धन्यवाद!",
            "Bengali" to "দয়া করে এই UPI QR স্ক্যান করে পেমেন্ট সম্পন্ন করুন। ধন্যবাদ!",
            "Tamil" to "தயவுசெய்து இந்த UPI QR-ஐ ஸ்கேன் செய்து பணம் செலுத்தவும். நன்றி!",
            "Telugu" to "దయచేసి ఈ UPI QR స్కాన్ చేసి చెల్లింపు పూర్తి చేయండి. ధన్యవాదాలు!",
            "Marathi" to "कृपया हा UPI QR स्कॅन करून पेमेंट पूर्ण करा. धन्यवाद!",
            "Gujarati" to "કૃપા કરીને આ UPI QR સ્કેન કરીને ચુકવણી પૂર્ણ કરો. આભાર!",
            "Punjabi" to "ਕਿਰਪਾ ਕਰਕੇ ਇਹ UPI QR ਸਕੈਨ ਕਰਕੇ ਭੁਗਤਾਨ ਪੂਰਾ ਕਰੋ। ਧੰਨਵਾਦ!",
            "English" to "Please scan this UPI QR code to complete the payment. Thank you!"
        ),
        "Subscribe / Share" to mapOf(
            "Hindi" to "अगर वीडियो पसंद आया तो लाइक और सब्सक्राइब ज़रूर करें!",
            "Bengali" to "ভিডিওটি ভালো লাগলে অবশ্যই লাইক এবং সাবস্ক্রাইব করবেন!",
            "Tamil" to "வீடியோ பிடித்திருந்தால் லைக் மற்றும் சப்ஸ்கிரைப் செய்யுங்கள்!",
            "Telugu" to "వీడియో నచ్చితే తప్పకుండా లైక్ మరియు సబ్స్క్రైబ్ చేయండి!",
            "Marathi" to "व्हिडिओ आवडला असेल तर नक्की लाईक आणि सबस्क्राईब करा!",
            "Gujarati" to "જો વિડિયો ગમ્યો હોય તો લાઇક અને સબ્સ્ક્રાઇબ જરૂર કરો!",
            "Punjabi" to "ਜੇਕਰ ਵੀਡੀਓ ਵਧੀਆ ਲੱਗੀ ਤਾਂ ਲਾਈਕ ਅਤੇ ਸਬਸਕ੍ਰਾਈਬ ਜ਼ਰੂਰ ਕਰੋ!",
            "English" to "If you liked this video, please like and subscribe!"
        ),
        "Order Dispatch" to mapOf(
            "Hindi" to "आपका ऑर्डर पैक हो चुका है और जल्द ही डिलीवर किया जाएगा।",
            "Bengali" to "আপনার অর্ডার প্যাক করা হয়েছে এবং শীঘ্রই পৌঁছে দেওয়া হবে।",
            "Tamil" to "உங்கள் ஆர்டர் பேக் செய்யப்பட்டது, விரைவில் டெலிவரி செய்யப்படும்.",
            "Telugu" to "మీ ఆర్డర్ ప్యాక్ చేయబడింది మరియు త్వరలో డెలివరీ చేయబడుతుంది.",
            "Marathi" to "तुमची ऑर्डर पॅक झाली आहे आणि लवकरच पोहोचवली जाईल.",
            "Gujarati" to "તમારો ઓર્ડર પેક થઈ ગયો છે અને જલ્દી પહોંચાડવામાં આવશે.",
            "Punjabi" to "ਤੁਹਾਡਾ ਆਰਡਰ ਪੈਕ ਹੋ ਗਿਆ ਹੈ ਅਤੇ ਜਲਦੀ ਹੀ ਡਿਲੀਵਰ ਕੀਤਾ ਜਾਵੇਗਾ।",
            "English" to "Your order is packed and will be delivered shortly."
        )
    )

    val displayTranslation = aiTranslatedText ?: phraseBook[selectedPhraseKey]?.get(targetLang) ?: ""

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("BHARAT & GLOBAL AI TRANSLATOR + TTS", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            languages.forEach { lang ->
                FilterChip(
                    selected = targetLang == lang,
                    onClick = {
                        targetLang = lang
                        aiTranslatedText = null
                    },
                    label = { Text(lang, fontSize = 11.sp) }
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            phraseBook.keys.forEach { key ->
                FilterChip(
                    selected = selectedPhraseKey == key && aiTranslatedText == null,
                    onClick = {
                        selectedPhraseKey = key
                        aiTranslatedText = null
                    },
                    label = { Text(key, fontSize = 11.sp) }
                )
            }
        }

        OutlinedTextField(
            value = customNote,
            onValueChange = { customNote = it },
            label = { Text("Type Any Sentence to Translate via AI", fontSize = 11.sp) },
            modifier = Modifier.fillMaxWidth().testTag("translator_custom_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberBorder,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )

        Button(
            onClick = {
                val input = customNote.trim()
                if (input.isEmpty()) {
                    Toast.makeText(context, "Type custom text above to translate into $targetLang", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                val quota = viewModel.tryConsumeAiQuota(DailyQuotaBucket.VIP_AI_LABS)
                if (!quota.allowed) {
                    aiTranslatedText = "⚠️ ${quota.message}"
                    return@Button
                }
                CyberSoundEngine.playQuantumPulse(context)
                scope.launch {
                    isTranslating = true
                    try {
                        val out = GeminiMultiTaskEngine.generateText(
                            systemInstruction = "Translate the user's text naturally and accurately into $targetLang. Output only the translation (plus a short romanized pronunciation guide in parentheses if non-Latin script).",
                            prompt = input,
                            preferFastLite = true,
                            maxTokens = 600
                        )
                        aiTranslatedText = out
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        aiTranslatedText = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(e)}"
                    } catch (t: Throwable) {
                        aiTranslatedText = "⚠️ ${GeminiMultiTaskEngine.formatReadableError(t)}"
                    } finally {
                        isTranslating = false
                    }
                }
            },
            enabled = !isTranslating,
            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("translator_ai_translate_button"),
            colors = ButtonDefaults.buttonColors(containerColor = CyberPurple, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isTranslating) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("TRANSLATING...", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            } else {
                Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("TRANSLATE CUSTOM TEXT TO $targetLang", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }
        }

        if (displayTranslation.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF071B2E))
                    .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$targetLang OUTPUT:", color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(displayTranslation, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                CyberSoundEngine.playTactileChime(context)
                                viewModel.voiceAssistant.speak(displayTranslation)
                            },
                            modifier = Modifier.weight(1f).testTag("translator_speak_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Speak Audio", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { copyText(context, "$targetLang Translation", displayTranslation) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Text", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QrAndCompressorStudioSection() {
    val context = LocalContext.current
    var modeTab by remember { mutableIntStateOf(0) } // 0 = QR / UPI QR, 1 = Image Compressor

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = modeTab == 0,
                onClick = { modeTab = 0 },
                label = { Text("QR & UPI QR Maker", fontSize = 11.5.sp) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = modeTab == 1,
                onClick = { modeTab = 1 },
                label = { Text("Image KB Compressor", fontSize = 11.5.sp) },
                modifier = Modifier.weight(1f)
            )
        }

        if (modeTab == 0) {
            var isUpiMode by remember { mutableStateOf(true) }
            var upiId by remember { mutableStateOf("pankaj@upi") }
            var payeeName by remember { mutableStateOf("03 Global ASI") }
            var amount by remember { mutableStateOf("199") }
            var rawText by remember { mutableStateOf("https://03globalasi.com") }
            var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = isUpiMode, onClick = { isUpiMode = true }, label = { Text("Bharat UPI QR", fontSize = 11.sp) })
                FilterChip(selected = !isUpiMode, onClick = { isUpiMode = false }, label = { Text("Link / Text QR", fontSize = 11.sp) })
            }

            if (isUpiMode) {
                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it },
                    label = { Text("UPI ID (e.g. name@ybl)", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("qr_upi_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = payeeName,
                        onValueChange = { payeeName = it },
                        label = { Text("Shop / Name", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount ₹", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }
            } else {
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Website URL / Wi-Fi / Text", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            }

            Button(
                onClick = {
                    val payload = if (isUpiMode) {
                        val encName = Uri.encode(payeeName.ifBlank { "Merchant" })
                        val amtPart = if (amount.isNotBlank()) "&am=${amount.trim()}" else ""
                        "upi://pay?pa=${upiId.trim()}&pn=$encName$amtPart&cu=INR"
                    } else rawText.trim()

                    if (payload.isBlank()) {
                        Toast.makeText(context, "Enter valid QR content", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    qrBitmap = generateQrBitmap(payload, 512)
                    CyberSoundEngine.playQuantumPulse(context)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_qr_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("GENERATE SCANNABLE QR CODE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            qrBitmap?.let { bmp ->
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = "Generated QR Code", modifier = Modifier.size(180.dp))
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val saved = PhotoEnhancerEngine.saveBitmapToGallery(context, bmp, "03_ASI_QR")
                            Toast.makeText(context, if (saved != null) "QR Saved to Gallery!" else "Save failed", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A), contentColor = CyberCyan)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save QR to Gallery", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            var quality by remember { mutableIntStateOf(60) }
            var originalKb by remember { mutableIntStateOf(0) }
            var compressedKb by remember { mutableIntStateOf(0) }
            var compressedBmp by remember { mutableStateOf<Bitmap?>(null) }

            val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
                if (uri != null) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    if (bytes != null) {
                        originalKb = (bytes.size / 1024).coerceAtLeast(1)
                        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (decoded != null) {
                            val scaled = if (decoded.width > 1280) {
                                val ratio = 1280f / decoded.width
                                Bitmap.createScaledBitmap(decoded, 1280, (decoded.height * ratio).toInt().coerceAtLeast(1), true)
                            } else decoded
                            val out = ByteArrayOutputStream()
                            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                            val finalBytes = out.toByteArray()
                            compressedKb = (finalBytes.size / 1024).coerceAtLeast(1)
                            compressedBmp = BitmapFactory.decodeByteArray(finalBytes, 0, finalBytes.size)
                        }
                    }
                }
            }

            Text("JPEG QUALITY: $quality%", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Slider(
                value = quality.toFloat(),
                onValueChange = { quality = it.toInt() },
                valueRange = 15f..95f
            )

            Button(
                onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_compress_image_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Compress, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("PICK PHOTO & COMPRESS SIZE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            compressedBmp?.let { bmp ->
                val savedPct = if (originalKb > 0) (((originalKb - compressedKb) * 100f) / originalKb).coerceAtLeast(0f) else 0f
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberGreen, RoundedCornerShape(12.dp)).padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format(Locale.US, "Original: %d KB  →  Compressed: %d KB (%.0f%% smaller)", originalKb, compressedKb, savedPct),
                            color = CyberGreen,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "Compressed Preview", modifier = Modifier.height(140.dp).clip(RoundedCornerShape(8.dp)))
                        Button(
                            onClick = {
                                val saved = PhotoEnhancerEngine.saveBitmapToGallery(context, bmp, "03_ASI_Compressed")
                                Toast.makeText(context, if (saved != null) "Compressed photo saved to Gallery!" else "Save failed", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberGreen, contentColor = Color.Black)
                        ) {
                            Text("Save Compressed Image", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun generateQrBitmap(content: String, sizePx: Int): Bitmap? {
    return runCatching {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
            }
        }
        bmp
    }.getOrNull()
}
