package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.AiBurstRateLimiter
import com.example.data.AiRateLimitException
import com.example.data.SponsoredAdRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.HarmBlockThreshold
import com.google.firebase.ai.type.HarmCategory
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SafetySetting
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

object GeminiMultiTaskEngine {

    private const val TAG = "GeminiMultiTask"
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val IMAGE_MODEL = "gemini-nano-banana-2.1"

    private const val PRIMARY_TIMEOUT_MS = 15_000L
    private const val FALLBACK_TIMEOUT_MS = 25_000L
    private const val IMAGE_TIMEOUT_MS = 60_000L

    private val DEFAULT_SAFETY_SETTINGS = listOf(
        SafetySetting(HarmCategory.HARASSMENT, HarmBlockThreshold.MEDIUM_AND_ABOVE),
        SafetySetting(HarmCategory.HATE_SPEECH, HarmBlockThreshold.MEDIUM_AND_ABOVE),
        SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, HarmBlockThreshold.LOW_AND_ABOVE),
        SafetySetting(HarmCategory.DANGEROUS_CONTENT, HarmBlockThreshold.MEDIUM_AND_ABOVE)
    )

    private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")

    private fun isVerifiedFounderSession(): Boolean {
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return false
        return user.email.equals(SponsoredAdRepository.FOUNDER_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun isTransientFailure(t: Throwable): Boolean {
        if (t is CancellationException && t !is TimeoutCancellationException) return false
        val msg = t.message.orEmpty()
        if (NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
        return t is TimeoutCancellationException ||
            t is RequestTimeoutException ||
            t is QuotaExceededException ||
            (t is ServerException && TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) ||
            TRANSIENT_HTTP_REGEX.containsMatchIn(msg)
    }

    private fun buildTextModel(
        modelName: String,
        thinkingLevel: ThinkingLevel,
        systemInstruction: String,
        maxTokens: Int = 4096
    ): GenerativeModel {
        return Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.65f
                topP = 0.92f
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    this.thinkingLevel = thinkingLevel
                }
            },
            safetySettings = DEFAULT_SAFETY_SETTINGS,
            systemInstruction = content {
                text("${AiContentSafetyPolicy.GLOBAL_AI_SAFETY_DIRECTIVE}\n\n$systemInstruction")
            }
        )
    }

    private fun buildJsonModel(
        modelName: String,
        thinkingLevel: ThinkingLevel,
        systemInstruction: String,
        responseSchema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel {
        return Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.45f
                maxOutputTokens = maxTokens
                responseMimeType = "application/json"
                this.responseSchema = responseSchema
                thinkingConfig = thinkingConfig {
                    this.thinkingLevel = thinkingLevel
                }
            },
            safetySettings = DEFAULT_SAFETY_SETTINGS,
            systemInstruction = content {
                text("${AiContentSafetyPolicy.GLOBAL_AI_SAFETY_DIRECTIVE}\n\n$systemInstruction")
            }
        )
    }

    fun streamText(
        systemInstruction: String,
        prompt: String,
        preferFastLite: Boolean = false,
        maxTokens: Int = 4096
    ): Flow<String> {
        AiAuthGate.requireSignedInUser()
        AiContentSafetyPolicy.requireSafePrompt(prompt)
        AiBurstRateLimiter.requireWithinLimit(isFounder = isVerifiedFounderSession())
        return streamContentInternal(
            inputContent = content { text(prompt) },
            systemInstruction = systemInstruction,
            preferFastLite = preferFastLite,
            maxTokens = maxTokens
        )
    }

    fun analyzeImageStream(
        bitmap: Bitmap,
        systemInstruction: String,
        prompt: String
    ): Flow<String> {
        AiAuthGate.requireSignedInUser()
        AiContentSafetyPolicy.requireSafePrompt(prompt)
        AiBurstRateLimiter.requireWithinLimit(isFounder = isVerifiedFounderSession())
        val scaled = scaleBitmapForVision(bitmap, maxDim = 1400)
        return streamContentInternal(
            inputContent = content {
                image(scaled)
                text(prompt)
            },
            systemInstruction = systemInstruction,
            preferFastLite = false,
            maxTokens = 3072
        )
    }

    private fun streamContentInternal(
        inputContent: Content,
        systemInstruction: String,
        preferFastLite: Boolean,
        maxTokens: Int
    ): Flow<String> = flow {
        val acc = StringBuilder()
        var emittedChars = 0

        suspend fun runAttempt(modelName: String, thinking: ThinkingLevel, timeoutMs: Long) {
            val model = buildTextModel(modelName, thinking, systemInstruction, maxTokens)
            withTimeout(timeoutMs) {
                model.generateContentStream(inputContent).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        acc.append(piece)
                        emittedChars += piece.length
                        emit(acc.toString())
                    }
                }
            }
        }

        if (preferFastLite) {
            runAttempt(FALLBACK_MODEL, ThinkingLevel.MINIMAL, FALLBACK_TIMEOUT_MS)
        } else {
            val primaryThinking = if (maxTokens > 4096) ThinkingLevel.LOW else ThinkingLevel.MINIMAL
            try {
                runAttempt(PRIMARY_MODEL, primaryThinking, PRIMARY_TIMEOUT_MS)
            } catch (t: Throwable) {
                currentCoroutineContext().ensureActive()
                if (t is CancellationException && t !is TimeoutCancellationException) throw t
                if (emittedChars == 0 && isTransientFailure(t)) {
                    Log.w(TAG, "Primary stream failed transiently, switching to $FALLBACK_MODEL", t)
                    runAttempt(FALLBACK_MODEL, ThinkingLevel.MINIMAL, FALLBACK_TIMEOUT_MS)
                } else {
                    throw t
                }
            }
        }

        if (acc.toString().isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please try again.")
        }
    }

    suspend fun generateText(
        systemInstruction: String,
        prompt: String,
        preferFastLite: Boolean = false,
        maxTokens: Int = 4096
    ): String {
        var finalText = ""
        streamText(systemInstruction, prompt, preferFastLite, maxTokens).collect { full ->
            finalText = full
        }
        if (finalText.isBlank()) {
            throw IllegalStateException("AI returned an empty response.")
        }
        return finalText.trim()
    }

    suspend fun generateStructuredJson(
        systemInstruction: String,
        prompt: String,
        responseSchema: Schema,
        maxTokens: Int = 4096
    ): String {
        AiAuthGate.requireSignedInUser()
        AiContentSafetyPolicy.requireSafePrompt(prompt)
        AiBurstRateLimiter.requireWithinLimit(isFounder = isVerifiedFounderSession())
        suspend fun runJsonAttempt(modelName: String, thinking: ThinkingLevel, timeoutMs: Long): String {
            val model = buildJsonModel(modelName, thinking, systemInstruction, responseSchema, maxTokens)
            val sb = StringBuilder()
            withTimeout(timeoutMs) {
                model.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) sb.append(piece)
                }
            }
            val raw = sb.toString().trim()
            if (raw.isBlank()) {
                throw IllegalStateException("AI returned empty JSON output.")
            }
            return raw
        }

        return try {
            runJsonAttempt(PRIMARY_MODEL, ThinkingLevel.LOW, PRIMARY_TIMEOUT_MS)
        } catch (t: Throwable) {
            currentCoroutineContext().ensureActive()
            if (t is CancellationException && t !is TimeoutCancellationException) throw t
            if (isTransientFailure(t)) {
                Log.w(TAG, "Primary JSON stream failed transiently, switching to $FALLBACK_MODEL", t)
                runJsonAttempt(FALLBACK_MODEL, ThinkingLevel.MINIMAL, FALLBACK_TIMEOUT_MS)
            } else {
                throw t
            }
        }
    }

    suspend fun generateImage(
        prompt: String,
        style: String = "Photorealistic Studio",
        aspectRatioLabel: String = "1:1"
    ): Bitmap {
        AiAuthGate.requireSignedInUser()
        AiContentSafetyPolicy.requireSafePrompt(prompt)
        AiBurstRateLimiter.requireWithinLimit(isFounder = isVerifiedFounderSession())
        val ratio = when {
            aspectRatioLabel.contains("16:9") -> AspectRatio.LANDSCAPE_16x9
            aspectRatioLabel.contains("9:16") -> AspectRatio.PORTRAIT_9x16
            aspectRatioLabel.contains("4:5") || aspectRatioLabel.contains("3:4") -> AspectRatio.PORTRAIT_3x4
            aspectRatioLabel.contains("4:3") -> AspectRatio.LANDSCAPE_4x3
            else -> AspectRatio.SQUARE_1x1
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(ratio)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        val imageModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = config,
            safetySettings = DEFAULT_SAFETY_SETTINGS
        )
        val styledPrompt = "$prompt\nVisual art direction: $style, crisp detail, clean framing, high visual fidelity."
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            imageModel.generateContent(styledPrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("No image bitmap returned from $IMAGE_MODEL. Verify Firebase Blaze billing & App Check.")
    }

    suspend fun benchmarkInferenceLatency(): Pair<Long, String> {
        val start = System.currentTimeMillis()
        val reply = generateText(
            systemInstruction = "Respond in 1 short plain-text sentence confirming operational status.",
            prompt = "Confirm 03 Global ASI neural inference readiness in one sentence.",
            preferFastLite = true,
            maxTokens = 256
        )
        val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
        return elapsed to reply
    }

    private fun scaleBitmapForVision(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width.coerceAtLeast(1)
        val h = src.height.coerceAtLeast(1)
        if (w <= maxDim && h <= maxDim) return src
        val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
        val newW = (w * scale).toInt().coerceAtLeast(1)
        val newH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, newW, newH, true)
    }

    fun formatReadableError(t: Throwable): String {
        if (t is CancellationException && t !is TimeoutCancellationException) throw t
        Log.e(TAG, "Firebase AI execution error", t)
        val raw = t.localizedMessage.orEmpty()
        return when {
            t is AiAuthRequiredException ->
                t.message ?: "03 AI use karne ke liye Google Sign-In zaroori hai."
            t is AiSafetyPolicyException ->
                t.message ?: "Prompt blocked by 03 AI Content Safety Policy."
            t is AiRateLimitException ->
                t.message ?: "Too many AI requests in 1 minute. Please wait a few seconds."
            t is PromptBlockedException ->
                "Blocked by AI Safety Filters: This prompt or output violates safety guidelines."
            t is TimeoutCancellationException ->
                "Network slow hai — AI request timed out. Internet check karke dobara try karein."
            raw.contains("403") || raw.contains("AppCheck", ignoreCase = true) ->
                "Firebase App Check attestation error (403). Release APK mein SHA-1/SHA-256 Firebase Console mein register hona chahiye ($raw)."
            raw.contains("quota", ignoreCase = true) || raw.contains("429") || raw.contains("billing", ignoreCase = true) ->
                "AI quota ya Blaze billing limit hit hui hai: $raw"
            else -> raw.ifBlank { "AI service unavailable. Internet connection verify karein." }
        }
    }
}
