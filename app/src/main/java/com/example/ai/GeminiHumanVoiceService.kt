package com.example.ai

import android.annotation.SuppressLint
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiHumanVoice"

private const val CHAT_MODEL = "gemini-3.8-flash"
private const val TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val LIVE_AUDIO_MODEL = "gemini-3.1-flash-live-preview"

sealed interface VoiceAiStreamEvent {
    data class PartialText(val fullTextSoFar: String) : VoiceAiStreamEvent
    data class CompleteText(val finalText: String) : VoiceAiStreamEvent
}

class GeminiHumanVoiceService {

    private var chatLanguage: String = "Hindi"
    private var chatSession: Chat? = null

    private fun humanSystemInstruction(preferredLanguage: String): Content = content {
        text(
            """
            You are 03 AI, the intelligent voice companion inside the 03 Global ASI app (founded by Pankaj Barman).
            CRITICAL VOICE PERSONALITY:
            - Speak like a real, warm, empathetic, intelligent human being — NEVER like a robot, never list generic menu templates, and never use markdown formatting like asterisks (**), hashtags (#), bullet symbols (•), or raw URLs in spoken replies.
            - Respond naturally in the user's language or Hinglish style! Preferred UI language hint: $preferredLanguage (if the user speaks in Hindi, Hinglish, Bengali, Assamese, English, Tamil, Telugu, Marathi, Gujarati, or Kannada, reply seamlessly in that exact natural conversational tone).
            - Keep voice answers crisp, clear, natural, and directly helpful (usually 2 to 4 natural spoken sentences unless the user asks for deep detail).
            - When the user shares any problem, question, business idea, personal thought, math calculation, or casual chat, answer genuinely, warmly, and accurately right away like a knowledgeable human friend sitting next to them.
            """.trimIndent()
        )
    }

    private fun getOrCreateChat(preferredLanguage: String): Chat {
        val existing = chatSession
        if (existing != null && chatLanguage == preferredLanguage) {
            return existing
        }
        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = CHAT_MODEL,
            generationConfig = generationConfig {
                temperature = 0.75f
                topP = 0.92f
            },
            systemInstruction = humanSystemInstruction(preferredLanguage)
        )
        val newChat = model.startChat()
        chatLanguage = preferredLanguage
        chatSession = newChat
        return newChat
    }

    fun resetConversation() {
        chatSession = null
    }

    fun streamHumanReply(
        userPrompt: String,
        preferredLanguage: String
    ): Flow<VoiceAiStreamEvent> = flow {
        val chat = getOrCreateChat(preferredLanguage)
        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val partText = chunk.text.orEmpty()
                if (partText.isNotEmpty()) {
                    accumulated.append(partText)
                    emit(VoiceAiStreamEvent.PartialText(accumulated.toString()))
                }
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
        val chat = getOrCreateChat(preferredLanguage)
        val response = withTimeout(60_000L) {
            chat.sendMessage(userPrompt)
        }
        val clean = cleanForNaturalSpeech(response.text.orEmpty())
        if (clean.isBlank()) {
            throw IllegalStateException("03 AI returned an empty response.")
        }
        return clean
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun synthesizeHumanSpeechPcm(
        spokenText: String,
        persona: HumanVoicePersona,
        preferredLanguage: String
    ): ByteArray {
        val sanitized = cleanForNaturalSpeech(spokenText).take(1800)
        if (sanitized.isBlank()) return ByteArray(0)

        val ttsConfig = generationConfig {
            responseModalities = listOf(ResponseModality.AUDIO)
            speechConfig = SpeechConfig(
                voice = Voice(persona.voiceId)
            )
        }
        val ttsModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = TTS_MODEL,
            generationConfig = ttsConfig
        )

        val prompt = buildString {
            append("Read this naturally, warmly, and expressively like a real human speaking in $preferredLanguage conversation, with natural pauses and emotion. Do not add extra words:\n")
            append(sanitized)
        }

        val response = withTimeout(45_000L) {
            ttsModel.generateContent(prompt)
        }

        val audioChunks = response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<InlineDataPart>()
            ?.filter { it.mimeType.startsWith("audio/", ignoreCase = true) }
            .orEmpty()

        if (audioChunks.isEmpty()) {
            throw IllegalStateException("No audio stream returned from Gemini TTS model.")
        }

        val totalBytes = audioChunks.sumOf { it.inlineData.size }
        val merged = ByteArray(totalBytes)
        var offset = 0
        audioChunks.forEach { part ->
            System.arraycopy(part.inlineData, 0, merged, offset, part.inlineData.size)
            offset += part.inlineData.size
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
        val liveInstruction = content {
            text(
                """
                You are 03 AI inside the 03 Global ASI app (founded by Pankaj Barman).
                You are having a live, real-time spoken conversation with a human user.
                Speak completely like an original, warm, friendly human being — natural pacing, conversational warmth, subtle human empathy, and concise spoken answers.
                Detect the user's spoken language automatically (Hindi, Hinglish, Bengali, Assamese, English, Tamil, Telugu, Marathi, Gujarati, Kannada) and reply unmistakably in that same natural style.
                Preferred language fallback: $preferredLanguage.
                Never use markdown, code syntax, or robotic disclaimers while speaking.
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

        val session = withTimeout(30_000L) {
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
            is TimeoutCancellationException -> "Network slow hai — 03 AI response timed out. Dobara try karein."
            is CancellationException -> throw t
            else -> {
                Log.e(TAG, "Firebase AI Voice call failed", t)
                t.localizedMessage ?: "03 AI voice engine error."
            }
        }
    }
}
