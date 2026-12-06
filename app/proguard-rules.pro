# 03 Global ASI - R8 Code Obfuscation & Release Hardening Rules

# Keep @Keep annotated classes and members (Firestore DTOs, payout/ad models)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

-keep @androidx.annotation.Keep class * {
    *;
}

# Preserve Firestore data model classes & no-arg constructors used via reflection
-keepclassmembers class com.example.data.** {
    @com.google.firebase.firestore.DocumentId *;
    @com.google.firebase.firestore.ServerTimestamp *;
}
-keep @com.google.firebase.firestore.IgnoreExtraProperties class com.example.data.** {
    *;
}

# Keep MainActivity entry point
-keep public class com.example.MainActivity

# Google Play Billing Library
-keep class com.android.billingclient.api.** { *; }

# Credential Manager & Google Sign-In
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Firebase AI Logic (Gemini Chat, TTS & Live Audio) & App Check
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.example.ai.** { *; }
-keep class com.example.engine.** { *; }
-keep class com.example.billing.** { *; }

# Kotlinx Serialization & Ktor (used by Firebase AI Live WebSocket & JSON payloads)
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontwarn io.ktor.**

# Preserve source file & line numbers cleanly without revealing local file structure
-renamesourcefileattribute SourceFile
-keepattributes SourceFile,LineNumberTable

# Strip verbose/debug logs in release APK so no internal trace leaks
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
