package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AiContentReportRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {
    companion object {
        const val COLLECTION_AI_REPORTS = "ai_content_reports"

        fun create(context: Context): AiContentReportRepository {
            val databaseId = context.getString(R.string.firestore_database_id)
            val firestore = runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
            val firebaseAuth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
            return AiContentReportRepository(firestore, firebaseAuth)
        }
    }

    suspend fun submitReport(
        sourceScreen: String,
        reason: String,
        contentExcerpt: String,
        details: String
    ): Result<String> {
        val user = auth?.currentUser
            ?: return Result.failure(IllegalStateException("Sign in with Google or email Global03official@gmail.com to submit."))
        val firestore = db
            ?: return Result.failure(IllegalStateException("Cloud moderation database unavailable."))

        val cleanSource = sourceScreen.trim().ifBlank { "AI Studio" }.take(80)
        val cleanReason = reason.trim().ifBlank { "Unsafe / Inappropriate AI Output" }.take(80)
        val cleanExcerpt = contentExcerpt.trim().ifBlank { "[AI Output Flagged]" }.take(500)
        val cleanDetails = details.trim().take(500)

        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "$COLLECTION_AI_REPORTS/$reportId"

        val payload = hashMapOf<String, Any>(
            "userId" to user.uid,
            "userEmail" to (user.email ?: "").take(120),
            "sourceScreen" to cleanSource,
            "reason" to cleanReason,
            "contentExcerpt" to cleanExcerpt,
            "details" to cleanDetails,
            "status" to "OPEN",
            "createdAt" to FieldValue.serverTimestamp()
        )

        return try {
            firestore.collection(COLLECTION_AI_REPORTS)
                .document(reportId)
                .set(payload)
                .await()
            Result.success(reportId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, auth)
            Result.failure(e)
        }
    }
}
