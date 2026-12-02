package com.example.ai

import java.util.Locale

enum class HumanVoicePersona(
    val voiceId: String,
    val displayName: String,
    val styleLabel: String,
    val isFemale: Boolean
) {
    AARAV(
        voiceId = "Achird",
        displayName = "Aarav",
        styleLabel = "Natural Warm",
        isFemale = false
    ),
    ANANYA(
        voiceId = "Sulafat",
        displayName = "Ananya",
        styleLabel = "Warm & Clear",
        isFemale = true
    ),
    KABIR(
        voiceId = "Puck",
        displayName = "Kabir",
        styleLabel = "Lively Human",
        isFemale = false
    ),
    DIYA(
        voiceId = "Aoede",
        displayName = "Diya",
        styleLabel = "Smooth Expressive",
        isFemale = true
    ),
    DEV(
        voiceId = "Orus",
        displayName = "Dev",
        styleLabel = "Calm Deep",
        isFemale = false
    )
}

object HumanVoiceLanguageMapper {
    fun bcp47For(languageName: String): String = when (languageName) {
        "Hindi" -> "hi-IN"
        "Bengali" -> "bn-IN"
        "Assamese" -> "as-IN"
        "Tamil" -> "ta-IN"
        "Telugu" -> "te-IN"
        "Marathi" -> "mr-IN"
        "Gujarati" -> "gu-IN"
        "Kannada" -> "kn-IN"
        else -> "en-IN"
    }

    fun localeFor(languageName: String): Locale = when (languageName) {
        "Hindi" -> Locale("hi", "IN")
        "Bengali" -> Locale("bn", "IN")
        "Assamese" -> Locale("as", "IN")
        "Tamil" -> Locale("ta", "IN")
        "Telugu" -> Locale("te", "IN")
        "Marathi" -> Locale("mr", "IN")
        "Gujarati" -> Locale("gu", "IN")
        "Kannada" -> Locale("kn", "IN")
        else -> Locale("en", "IN")
    }
}
