package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.concurrent.thread
import kotlin.math.sin

object CyberSoundEngine {
    fun playTactileChime(context: Context) {
        vibrate(context, 20)
        playFreq(880.0, 80)
    }

    fun playCyberChime(context: Context) {
        vibrate(context, 25)
        playFreq(1200.0, 100)
    }

    fun playQuantumWarpPulse(context: Context) {
        vibrate(context, 40)
        playFreq(432.0, 250)
    }

    fun playQuantumPulse(context: Context) {
        playQuantumWarpPulse(context)
    }

    fun playEmpShockwave(context: Context) {
        vibrate(context, 60)
        playFreq(150.0, 300)
    }

    private fun playFreq(freq: Double, durationMs: Int) {
        thread(start = true) {
            try {
                val sampleRate = 44100
                val numSamples = (durationMs * sampleRate) / 1000
                val buffer = ShortArray(numSamples)

                for (i in 0 until numSamples) {
                    val angle = 2.0 * Math.PI * i * freq / sampleRate
                    val envelope = (1.0 - (i.toDouble() / numSamples))
                    buffer[i] = (sin(angle) * 32767 * envelope * 0.35).toInt().toShort()
                }

                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.play()
                Thread.sleep(durationMs.toLong() + 20)
                audioTrack.release()
            } catch (_: Exception) {}
        }
    }

    fun vibrate(context: Context, durationMs: Long = 25) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            }
        } catch (_: Exception) {}
    }
}

class CyberSoundSynthesizer {
    private var isPlaying = false

    fun playFrequency(freq: Double, durationMs: Int = 500) {
        thread(start = true) {
            try {
                val sampleRate = 44100
                val numSamples = (durationMs * sampleRate) / 1000
                val buffer = ShortArray(numSamples)

                for (i in 0 until numSamples) {
                    val angle = 2.0 * Math.PI * i * freq / sampleRate
                    buffer[i] = (sin(angle) * 32767 * 0.4).toInt().toShort()
                }

                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.play()
                Thread.sleep(durationMs.toLong() + 20)
                audioTrack.release()
            } catch (_: Exception) {}
        }
    }

    fun playQuantumWarpPulse() {
        playFrequency(432.0, 300)
    }

    fun playEmpShockwave() {
        playFrequency(160.0, 350)
    }

    fun playCyberChime() {
        playFrequency(1200.0, 150)
    }

    fun playSovereignChime(context: Context? = null, freq: Float = 528f) {
        playFrequency(freq.toDouble(), 400)
    }
}
