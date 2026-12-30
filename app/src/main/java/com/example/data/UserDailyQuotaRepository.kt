package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class UserDailyQuotaRecord(
    val userId: String = "",
    val dateKey: String = "",
    val chatAndVoiceUsed: Int = 0,
    val vipAiLabsUsed: Int = 0,
    val agentAndCodeUsed: Int = 0,
    val imageGenUsed: Int = 0
) {
    fun toCountsMap(): Map<DailyQuotaBucket, Int> = mapOf(
        DailyQuotaBucket.CHAT_AND_VOICE to chatAndVoiceUsed.coerceAtLeast(0),
        DailyQuotaBucket.VIP_AI_LABS to vipAiLabsUsed.coerceAtLeast(0),
        DailyQuotaBucket.AGENT_AND_CODE to agentAndCodeUsed.coerceAtLeast(0),
        DailyQuotaBucket.IMAGE_GEN to imageGenUsed.coerceAtLeast(0)
    )
}

/**
 * Server-backed daily AI quota synchronization repository.
 * Persists daily AI consumption per authenticated Firebase UID in Firestore
 * (/user_daily_quotas/{userId}) with monotonic anti-decrement rules so clearing
 * app data or reinstalling cannot reset today's exhausted counters.
 */
class UserDailyQuotaRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {
    companion object {
        const val COLLECTION_USER_DAILY_QUOTAS = "user_daily_quotas"
        private const val MAX_ALLOWED_COUNTER = 10_000

        fun create(context: Context): UserDailyQuotaRepository {
            val databaseId = context.getString(R.string.firestore_database_id)
            val firestore = runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
            val firebaseAuth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
            return UserDailyQuotaRepository(firestore, firebaseAuth)
        }
    }

    fun observeOwnQuota(userId: String): Flow<UserDailyQuotaRecord?> = callbackFlow {
        if (userId.isBlank() || db == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }

        val registration = db.collection(COLLECTION_USER_DAILY_QUOTAS)
            .document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(
                        error,
                        OperationType.GET,
                        "$COLLECTION_USER_DAILY_QUOTAS/$userId",
                        auth
                    )
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    val record = snapshot.toObject(
                        UserDailyQuotaRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    trySend(record)
                } else {
                    trySend(null)
                }
            }

        awaitClose { registration.remove() }
    }

    suspend fun syncMaxCounts(
        userId: String,
        dateKey: String,
        localCounts: Map<DailyQuotaBucket, Int>
    ): Result<UserDailyQuotaRecord> {
        val currentUid = auth?.currentUser?.uid
        if (currentUid.isNullOrBlank() || currentUid != userId) {
            return Result.failure(IllegalStateException("Signed-in account mismatch for quota sync."))
        }
        val firestore = db
            ?: return Result.failure(IllegalStateException("Cloud database unavailable."))
        if (!DailyQuotaTracker.isValidDateKey(dateKey)) {
            return Result.failure(IllegalArgumentException("Invalid quota dateKey: $dateKey"))
        }

        val docRef = firestore.collection(COLLECTION_USER_DAILY_QUOTAS).document(userId)
        val path = "$COLLECTION_USER_DAILY_QUOTAS/$userId"

        return try {
            val mergedRecord = firestore.runTransaction { transaction ->
                val snap = transaction.get(docRef)
                val existing = if (snap.exists()) {
                    snap.toObject(UserDailyQuotaRecord::class.java)
                } else {
                    null
                }

                val existingDate = existing?.dateKey.orEmpty()
                val hasValidExistingDate = DailyQuotaTracker.isValidDateKey(existingDate)
                val effectiveDate = if (hasValidExistingDate && existingDate > dateKey) {
                    existingDate
                } else {
                    dateKey
                }

                fun mergedCount(bucket: DailyQuotaBucket, existingVal: Int): Int {
                    val localVal = if (effectiveDate == dateKey) {
                        (localCounts[bucket] ?: 0).coerceIn(0, MAX_ALLOWED_COUNTER)
                    } else {
                        0
                    }
                    val remoteVal = if (hasValidExistingDate && existingDate == effectiveDate) {
                        existingVal.coerceIn(0, MAX_ALLOWED_COUNTER)
                    } else {
                        0
                    }
                    return maxOf(localVal, remoteVal).coerceIn(0, MAX_ALLOWED_COUNTER)
                }

                val nextChat = mergedCount(DailyQuotaBucket.CHAT_AND_VOICE, existing?.chatAndVoiceUsed ?: 0)
                val nextLabs = mergedCount(DailyQuotaBucket.VIP_AI_LABS, existing?.vipAiLabsUsed ?: 0)
                val nextAgent = mergedCount(DailyQuotaBucket.AGENT_AND_CODE, existing?.agentAndCodeUsed ?: 0)
                val nextImage = mergedCount(DailyQuotaBucket.IMAGE_GEN, existing?.imageGenUsed ?: 0)

                val result = UserDailyQuotaRecord(
                    userId = userId,
                    dateKey = effectiveDate,
                    chatAndVoiceUsed = nextChat,
                    vipAiLabsUsed = nextLabs,
                    agentAndCodeUsed = nextAgent,
                    imageGenUsed = nextImage
                )

                val alreadyMatchesExisting = existing != null &&
                    existingDate == effectiveDate &&
                    existing.chatAndVoiceUsed == nextChat &&
                    existing.vipAiLabsUsed == nextLabs &&
                    existing.agentAndCodeUsed == nextAgent &&
                    existing.imageGenUsed == nextImage

                if (!alreadyMatchesExisting) {
                    if (snap.exists()) {
                        val updates = mapOf<String, Any>(
                            "dateKey" to effectiveDate,
                            "chatAndVoiceUsed" to nextChat,
                            "vipAiLabsUsed" to nextLabs,
                            "agentAndCodeUsed" to nextAgent,
                            "imageGenUsed" to nextImage,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        transaction.update(docRef, updates)
                    } else {
                        val payload = hashMapOf<String, Any>(
                            "userId" to userId,
                            "dateKey" to effectiveDate,
                            "chatAndVoiceUsed" to nextChat,
                            "vipAiLabsUsed" to nextLabs,
                            "agentAndCodeUsed" to nextAgent,
                            "imageGenUsed" to nextImage,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        transaction.set(docRef, payload)
                    }
                }
                result
            }.await()

            Result.success(mergedRecord)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }
}
