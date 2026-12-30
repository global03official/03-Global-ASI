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
data class UserVipTrialRecord(
    val userId: String = "",
    val creatorProUsed: Int = 0,
    val agentProUsed: Int = 0,
    val sovereignVipUsed: Int = 0,
    val videoImageGenUsed: Int = 0,
    val graphicDesignUsed: Int = 0
) {
    fun toUsedMap(): Map<String, Int> = mapOf(
        FreeTrialPolicy.TRIAL_KEY_CREATOR_PRO to creatorProUsed.coerceAtLeast(0),
        FreeTrialPolicy.TRIAL_KEY_AGENT_PRO to agentProUsed.coerceAtLeast(0),
        FreeTrialPolicy.TRIAL_KEY_SOVEREIGN_VIP to sovereignVipUsed.coerceAtLeast(0),
        FreeTrialPolicy.TRIAL_KEY_VIDEO_IMAGE_GEN to videoImageGenUsed.coerceAtLeast(0),
        FreeTrialPolicy.TRIAL_KEY_GRAPHIC_DESIGN to graphicDesignUsed.coerceAtLeast(0)
    )
}

/**
 * Server-backed free VIP trial counter repository.
 * Persists consumed 3-4 free testing runs per authenticated Firebase UID in Cloud Firestore
 * (/user_vip_trials/{userId}) with monotonic anti-decrement rules so clearing app data
 * or reinstalling cannot reset free VIP trial tests.
 */
class UserVipTrialRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {
    companion object {
        const val COLLECTION_USER_VIP_TRIALS = "user_vip_trials"
        private const val MAX_ALLOWED_COUNTER = 10

        fun create(context: Context): UserVipTrialRepository {
            val databaseId = context.getString(R.string.firestore_database_id)
            val firestore = runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
            val firebaseAuth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
            return UserVipTrialRepository(firestore, firebaseAuth)
        }
    }

    fun observeOwnTrials(userId: String): Flow<UserVipTrialRecord?> = callbackFlow {
        if (userId.isBlank() || db == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }

        val registration = db.collection(COLLECTION_USER_VIP_TRIALS)
            .document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(
                        error,
                        OperationType.GET,
                        "$COLLECTION_USER_VIP_TRIALS/$userId",
                        auth
                    )
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    val record = snapshot.toObject(
                        UserVipTrialRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    trySend(record)
                } else {
                    trySend(null)
                }
            }

        awaitClose { registration.remove() }
    }

    suspend fun syncMaxUsed(
        userId: String,
        localUsed: Map<String, Int>
    ): Result<UserVipTrialRecord> {
        val currentUid = auth?.currentUser?.uid
        if (currentUid.isNullOrBlank() || currentUid != userId) {
            return Result.failure(IllegalStateException("Signed-in account mismatch for trial sync."))
        }
        val firestore = db
            ?: return Result.failure(IllegalStateException("Cloud database unavailable."))

        val docRef = firestore.collection(COLLECTION_USER_VIP_TRIALS).document(userId)
        val path = "$COLLECTION_USER_VIP_TRIALS/$userId"

        return try {
            val mergedRecord = firestore.runTransaction { transaction ->
                val snap = transaction.get(docRef)
                val existing = if (snap.exists()) {
                    snap.toObject(UserVipTrialRecord::class.java)
                } else {
                    null
                }

                fun mergedCount(trialKey: String, existingVal: Int): Int {
                    val maxAllowed = FreeTrialPolicy.maxTrialsForKey(trialKey).coerceAtMost(MAX_ALLOWED_COUNTER)
                    val localVal = (localUsed[trialKey] ?: 0).coerceIn(0, maxAllowed)
                    val remoteVal = existingVal.coerceIn(0, maxAllowed)
                    return maxOf(localVal, remoteVal).coerceIn(0, maxAllowed)
                }

                val nextCreator = mergedCount(FreeTrialPolicy.TRIAL_KEY_CREATOR_PRO, existing?.creatorProUsed ?: 0)
                val nextAgent = mergedCount(FreeTrialPolicy.TRIAL_KEY_AGENT_PRO, existing?.agentProUsed ?: 0)
                val nextVip = mergedCount(FreeTrialPolicy.TRIAL_KEY_SOVEREIGN_VIP, existing?.sovereignVipUsed ?: 0)
                val nextVideoImage = mergedCount(FreeTrialPolicy.TRIAL_KEY_VIDEO_IMAGE_GEN, existing?.videoImageGenUsed ?: 0)
                val nextDesign = mergedCount(FreeTrialPolicy.TRIAL_KEY_GRAPHIC_DESIGN, existing?.graphicDesignUsed ?: 0)

                val result = UserVipTrialRecord(
                    userId = userId,
                    creatorProUsed = nextCreator,
                    agentProUsed = nextAgent,
                    sovereignVipUsed = nextVip,
                    videoImageGenUsed = nextVideoImage,
                    graphicDesignUsed = nextDesign
                )

                val alreadyMatches = existing != null &&
                    existing.creatorProUsed == nextCreator &&
                    existing.agentProUsed == nextAgent &&
                    existing.sovereignVipUsed == nextVip &&
                    existing.videoImageGenUsed == nextVideoImage &&
                    existing.graphicDesignUsed == nextDesign

                if (!alreadyMatches) {
                    if (snap.exists()) {
                        val updates = mapOf<String, Any>(
                            "creatorProUsed" to nextCreator,
                            "agentProUsed" to nextAgent,
                            "sovereignVipUsed" to nextVip,
                            "videoImageGenUsed" to nextVideoImage,
                            "graphicDesignUsed" to nextDesign,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        transaction.update(docRef, updates)
                    } else {
                        val payload = hashMapOf<String, Any>(
                            "userId" to userId,
                            "creatorProUsed" to nextCreator,
                            "agentProUsed" to nextAgent,
                            "sovereignVipUsed" to nextVip,
                            "videoImageGenUsed" to nextVideoImage,
                            "graphicDesignUsed" to nextDesign,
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
