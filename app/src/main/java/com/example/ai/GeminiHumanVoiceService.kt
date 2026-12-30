package com.example.ai

import android.annotation.SuppressLint
import android.util.Log
import com.example.data.AiBurstRateLimiter
import com.example.data.AiRateLimitException
import com.example.data.SponsoredAdRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.HarmBlockThreshold
import com.google.firebase.ai.type.HarmCategory
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SafetySetting
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiHumanVoice"

private const val CHAT_MODEL = "gemini-3.8-flash"
private const val FAST_FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val LIVE_AUDIO_MODEL = "gemini-3.1-flash-live-preview"

private const val CHAT_PRIMARY_TIMEOUT_MS = 10_000L
private const val CHAT_FALLBACK_TIMEOUT_MS = 18_000L
private const val TTS_TIMEOUT_MS = 5_000L
private const val LIVE_CONNECT_TIMEOUT_MS = 12_000L

sealed interface VoiceAiStreamEvent {
    data class PartialText(val fullTextSoFar: String) : VoiceAiStreamEvent
    data class CompleteText(val finalText: String) : VoiceAiStreamEvent
}

class GeminiHumanVoiceService {

    private var chatLanguage: String = "Hindi"
    private var chatSession: Chat? = null
    private var fallbackChatSession: Chat? = null

    private val safetySettings = listOf(
        SafetySetting(HarmCategory.HARASSMENT, HarmBlockThreshold.MEDIUM_AND_ABOVE),
        SafetySetting(HarmCategory.HATE_SPEECH, HarmBlockThreshold.MEDIUM_AND_ABOVE),
        SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, HarmBlockThreshold.LOW_AND_ABOVE),
        SafetySetting(HarmCategory.DANGEROUS_CONTENT, HarmBlockThreshold.MEDIUM_AND_ABOVE)
    )

    private fun isVerifiedFounderSession(): Boolean {
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return false
        return user.email.equals(SponsoredAdRepository.FOUNDER_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun humanSystemInstruction(preferredLanguage: String): Content = content {
        text(
            """
            You are 03 AI, the fast, natural human-like AI companion inside 03 Global ASI (founded by Pankaj Barman).
            CRITICAL VOICE & SPEED RULES:
            - Reply IMMEDIATELY with the direct answer first — crisp, warm, intelligent, and natural in 2 to 3 short spoken sentences (under 65 words unless user explicitly asks for a long explanation).
            - Never list generic menu templates and never use markdown symbols (**bold**, # headings, • bullets, backticks, or raw URLs).
            - Respond naturally in the user's language or Hinglish style! Preferred UI language hint: $preferredLanguage (if the user speaks in Hindi, Hinglish, Bengali, Assamese, English, Tamil, Telugu, Marathi, Gujarati, or Kannada, reply seamlessly in that exact natural conversational tone).
            - ${AiContentSafetyPolicy.GLOBAL_AI_SAFETY_DIRECTIVE}
            """.trimIndent()
        )
    }

    private fun getOrCreateChat(preferredLanguage: String, useFallbackModel: Boolean = false): Chat {
        if (chatLanguage != preferredLanguage) {
            chatSession = null
            fallbackChatSession = null
            chatLanguage = preferredLanguage
        }
        val cached = if (useFallbackModel) fallbackChatSession else chatSession
        if (cached != null) return cached

        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = if (useFallbackModel) FAST_FALLBACK_MODEL else CHAT_MODEL,
            generationConfig = generationConfig {
                temperature = 0.7f
                topP = 0.9f
                maxOutputTokens = 640
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            safetySettings = safetySettings,
            systemInstruction = humanSystemInstruction(preferredLanguage)
        )
        val newChat = model.startChat()
        if (useFallbackModel) {
            fallbackChatSession = newChat
        } else {
            chatSession = newChat
        }
        return newChat
    }

    fun resetConversation() {
        chatSession = null
        fallbackChatSession = null
    }

    fun streamHumanReply(
        userPrompt: String,
        preferredLanguage: String
    ): Flow<VoiceAiStreamEvent> = flow {
        AiAuthGate.requireSignedInUser()
        AiContentSafetyPolicy.requireSafePrompt(userPrompt)
        AiBurstRateLimiter.requireWithinLimit(isFounder = isVerifiedFounderSession())
        val accumulated = StringBuilder()

        suspend fun runChatStream(useFallback: Boolean, timeoutMs: Long) {
            val chat = getOrCreateChat(preferredLanguage, useFallbackModel = useFallback)
            withTimeout(timeoutMs) {
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    val partText = chunk.text.orEmpty()
                    if (partText.isNotEmpty()) {
                        accumulated.append(partText)
                        emit(VoiceAiStreamEvent.PartialText(accumulated.toString()))
                    }
                }
            }
        }

        try {
            runChatStream(useFallback = false, timeoutMs = CHAT_PRIMARY_TIMEOUT_MS)
        } catch (t: Throwable) {
            currentCoroutineContext().ensureActive()
            if (t is CancellationException && t !is TimeoutCancellationException) throw t
            if (t is AiAuthRequiredException || t is AiSafetyPolicyException || t is AiRateLimitException || t is PromptBlockedException) throw t
            if (accumulated.isEmpty()) {
                Log.w(TAG, "Primary voice chat slow/failed, switching to $FAST_FALLBACK_MODEL", t)
                runChatStream(useFallback = true, timeoutMs = CHAT_FALLBACK_TIMEOUT_MS)
            } else {
                throw t
            }
        }

        val finalClean = cleanForNaturalSpeech(accumulated.toString())
        if (finalClean.isBlank()) {
            throw IllegalStateException("03 AI returned an empty response.")
        }
        emit(VoiceAiStreamEvent.CompleteText(finalClean))
    }

    suspend fun generateHumanReply(
        userPrompt: String,
        preferredLanguage: String
    ): String {
        var reply = ""
        streamHumanReply(userPrompt, preferredLanguage).collect { event ->
            if (event is VoiceAiStreamEvent.CompleteText) {
                reply = event.finalText
            }
        }
        return reply.ifBlank {
            throw IllegalStateException("03 AI returned an empty response.")
        }
    }

    @OptIn(PublicPreviewAPI::class)
    fun streamHumanSpeechPcm(
        spokenText: String,
        persona: HumanVoicePersona,
        preferredLanguage: String
    ): Flow<ByteArray> = flow {
        AiAuthGate.requireSignedInUser()
        val sanitized = cleanForNaturalSpeech(spokenText).take(480)
        if (sanitized.isBlank()) return@flow

        val ttsConfig = generationConfig {
            responseModalities = listOf(ResponseModality.AUDIO)
            speechConfig = SpeechConfig(
                voice = Voice(persona.voiceId)
            )
        }
        val ttsModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = TTS_MODEL,
            generationConfig = ttsConfig,
            safetySettings = safetySettings
        )

        val prompt = "Read warmly and naturally in $preferredLanguage:\n$sanitized"

        withTimeout(TTS_TIMEOUT_MS) {
            ttsModel.generateContentStream(prompt).collect { chunk ->
                val audioParts = chunk.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    ?.filter { it.mimeType.startsWith("audio/", ignoreCase = true) }
                    .orEmpty()
                audioParts.forEach { part ->
                    if (part.inlineData.isNotEmpty()) {
                        emit(part.inlineData)
                    }
                }
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun synthesizeHumanSpeechPcm(
        spokenText: String,
        persona: HumanVoicePersona,
        preferredLanguage: String
    ): ByteArray {
        val sanitized = cleanForNaturalSpeech(spokenText).take(480)
        if (sanitized.isBlank()) return ByteArray(0)

        val chunks = mutableListOf<ByteArray>()
        streamHumanSpeechPcm(sanitized, persona, preferredLanguage).collect { part ->
            chunks.add(part)
        }
        if (chunks.isEmpty()) {
            throw IllegalStateException("No audio stream returned from Gemini TTS model.")
        }
        val totalBytes = chunks.sumOf { it.size }
        val merged = ByteArray(totalBytes)
        var offset = 0
        chunks.forEach { part ->
            System.arraycopy(part, 0, merged, offset, part.size)
            offset += part.size
        }
        return merged
    }

    @OptIn(PublicPreviewAPI::class)
    @SuppressLint("MissingPermission")
    suspend fun startLiveConversationSession(
        persona: HumanVoicePersona,
        preferredLanguage: String,
        onInputTranscription: (String) -> Unit,
        onOutputTranscription: (String) -> Unit
    ): LiveSession {
        AiAuthGate.requireSignedInUser()
        AiBurstRateLimiter.requireWithinLimit(isFounder = isVerifiedFounderSession())
        val liveInstruction = content {
            text(
                """
                You are 03 AI inside the 03 Global ASI app (founded by Pankaj Barman).
                You are having a live, real-time spoken conversation with a human user.
                Speak completely like an original, warm, friendly human being — quick natural replies, subtle empathy, and concise spoken answers (2-3 sentences).
                Detect the user's spoken language automatically (Hindi, Hinglish, Bengali, Assamese, English, Tamil, Telugu, Marathi, Gujarati, Kannada) and reply unmistakably in that same natural style.
                Preferred language fallback: $preferredLanguage.
                Never use markdown, code syntax, or robotic disclaimers while speaking.
                ${AiContentSafetyPolicy.GLOBAL_AI_SAFETY_DIRECTIVE}
                """.trimIndent()
            )
        }

        val liveModel = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
            modelName = LIVE_AUDIO_MODEL,
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice(persona.voiceId))
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
            },
            systemInstruction = liveInstruction
        )

        val session = withTimeout(LIVE_CONNECT_TIMEOUT_MS) {
            liveModel.connect()
        }

        session.startAudioConversation(
            null,
            { input, output ->
                input?.text?.takeIf { it.isNotBlank() }?.let(onInputTranscription)
                output?.text?.takeIf { it.isNotBlank() }?.let(onOutputTranscription)
            },
            true
        )
        return session
    }

    companion object {
        fun cleanForNaturalSpeech(raw: String): String {
            return raw
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
                .replace(Regex("^#+\\s*", RegexOption.MULTILINE), "")
                .replace(Regex("\\s{2,}"), " ")
                .trim()
        }

        fun formatReadableError(t: Throwable): String = when (t) {
            is AiAuthRequiredException -> t.message ?: "03 AI use karne ke liye Google Sign-In zaroori hai."
            is AiSafetyPolicyException -> t.message ?: "Prompt blocked by 03 AI Content Safety Policy."
            is AiRateLimitException -> t.message ?: "Too many AI requests in 1 minute. Please wait a few seconds."
            is PromptBlockedException -> "Blocked by AI Safety Filters: This prompt violates safety guidelines."
            is TimeoutCancellationException -> "Network slow hai — 03 AI response timed out. Dobara try karein."
            is CancellationException -> throw t
            else -> {
                Log.e(TAG, "Firebase AI Voice call failed", t)
                t.localizedMessage ?: "03 AI voice engine error."
            }
        }
    }
}
