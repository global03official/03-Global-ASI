package com.example.util

import android.app.Application
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.ai.HumanVoiceLanguageMapper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "VoiceAssistant"
private const val GEMINI_TTS_SAMPLE_RATE = 24_000

class VoiceAssistant(private val application: Application) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var currentLocaleLanguage: String = "Hindi"
    private var isMutedState: Boolean = false

    private val playbackScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activePcmJob: Job? = null
    private var activeAudioTrack: AudioTrack? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        try {
            tts = TextToSpeech(application, this)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                }
            })
        } catch (e: Exception) {
            Log.w(TAG, "System TTS init failed", e)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            applyNaturalHumanTtsSettings(currentLocaleLanguage)
            isReady = true
        }
    }

    fun setMuted(muted: Boolean) {
        isMutedState = muted
        if (muted) stop()
    }

    fun setLanguage(languageName: String) {
        currentLocaleLanguage = languageName
        if (isReady) {
            applyNaturalHumanTtsSettings(languageName)
        }
    }

    private fun applyNaturalHumanTtsSettings(languageName: String) {
        val engine = tts ?: return
        val locale = HumanVoiceLanguageMapper.localeFor(languageName)
        val res = engine.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(HumanVoiceLanguageMapper.localeFor("English"))
        }
        // Brisk, natural conversational cadence for fallback TTS
        engine.setPitch(1.0f)
        engine.setSpeechRate(1.03f)
    }

    /**
     * Streams raw 24kHz 16-bit mono PCM audio chunks immediately into AudioTrack as they arrive,
     * eliminating full-clip download buffering latency. Returns true if any audio played.
     */
    suspend fun playHumanPcmStream(chunkFlow: kotlinx.coroutines.flow.Flow<ByteArray>): Boolean {
        if (isMutedState) return false
        stop()

        return withContext(Dispatchers.IO) {
            var track: AudioTrack? = null
            var playedAnyChunk = false
            try {
                chunkFlow.collect { chunk ->
                    if (chunk.isEmpty() || !isActive || isMutedState) return@collect
                    if (track == null) {
                        val minBuf = AudioTrack.getMinBufferSize(
                            GEMINI_TTS_SAMPLE_RATE,
                            AudioFormat.CHANNEL_OUT_MONO,
                            AudioFormat.ENCODING_PCM_16BIT
                        ).coerceAtLeast(8192)

                        val audioAttributes = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()

                        val audioFormat = AudioFormat.Builder()
                            .setSampleRate(GEMINI_TTS_SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()

                        track = AudioTrack.Builder()
                            .setAudioAttributes(audioAttributes)
                            .setAudioFormat(audioFormat)
                            .setBufferSizeInBytes(minBuf)
                            .setTransferMode(AudioTrack.MODE_STREAM)
                            .build()

                        activeAudioTrack = track
                        _isSpeaking.value = true
                        track?.play()
                    }
                    var offset = 0
                    val step = 4096
                    while (offset < chunk.size && isActive && !isMutedState) {
                        val toWrite = minOf(step, chunk.size - offset)
                        val written = track?.write(chunk, offset, toWrite) ?: -1
                        if (written <= 0) break
                        playedAnyChunk = true
                        offset += written
                    }
                }
                track?.let { runCatching { it.stop() } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Streaming Gemini human PCM audio ended early", e)
            } finally {
                _isSpeaking.value = false
                runCatching { track?.release() }
                if (activeAudioTrack === track) {
                    activeAudioTrack = null
                }
            }
            playedAnyChunk
        }
    }

    /**
     * Plays raw 24kHz 16-bit mono PCM audio generated by Gemini Human TTS (`gemini-3.1-flash-tts-preview`).
     */
    suspend fun playHumanPcm(pcmData: ByteArray) {
        if (isMutedState || pcmData.isEmpty()) return
        stop()

        withContext(Dispatchers.IO) {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    GEMINI_TTS_SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(8192)

                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()

                val audioFormat = AudioFormat.Builder()
                    .setSampleRate(GEMINI_TTS_SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                track = AudioTrack.Builder()
                    .setAudioAttributes(audioAttributes)
                    .setAudioFormat(audioFormat)
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                activeAudioTrack = track
                _isSpeaking.value = true
                track.play()

                var offset = 0
                val chunkSize = 4096
                while (offset < pcmData.size && isActive && !isMutedState) {
                    val toWrite = minOf(chunkSize, pcmData.size - offset)
                    val written = track.write(pcmData, offset, toWrite)
                    if (written <= 0) break
                    offset += written
                }
                track.stop()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error playing Gemini human PCM audio", e)
            } finally {
                _isSpeaking.value = false
                runCatching { track?.release() }
                if (activeAudioTrack === track) {
                    activeAudioTrack = null
                }
            }
        }
    }

    fun playHumanPcmAsync(pcmData: ByteArray) {
        if (isMutedState || pcmData.isEmpty()) return
        activePcmJob?.cancel()
        activePcmJob = playbackScope.launch {
            playHumanPcm(pcmData)
        }
    }

    fun speak(text: String) {
        if (isMutedState) return
        if (isReady && text.isNotBlank()) {
            applyNaturalHumanTtsSettings(currentLocaleLanguage)
            _isSpeaking.value = true
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ASI_VOICE_ID")
        }
    }

    fun stop() {
        activePcmJob?.cancel()
        activePcmJob = null
        runCatching {
            activeAudioTrack?.pause()
            activeAudioTrack?.flush()
            activeAudioTrack?.stop()
            activeAudioTrack?.release()
        }
        activeAudioTrack = null
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun vibrate(durationMs: Long = 25) {
        CyberSoundEngine.vibrate(application, durationMs)
    }

    fun shutdown() {
        stop()
        playbackScope.coroutineContext.cancelChildren()
        runCatching { tts?.shutdown() }
    }
}
