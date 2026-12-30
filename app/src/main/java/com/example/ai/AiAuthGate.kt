package com.example.ai

import com.google.firebase.auth.FirebaseAuth

class AiAuthRequiredException(
    message: String = "03 AI use karne ke liye Google Sign-In zaroori hai. Please Settings se Google login karein."
) : IllegalStateException(message)

/**
 * Blocks unauthenticated and anonymous Cloud AI calls so every request is
 * tied to a verified Google Sign-In account with daily and burst quotas.
 */
object AiAuthGate {

    fun isSignedInNonAnonymous(): Boolean {
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return false
        return !user.isAnonymous && user.uid.isNotBlank()
    }

    fun requireSignedInUser() {
        if (!isSignedInNonAnonymous()) {
            throw AiAuthRequiredException()
        }
    }
}
