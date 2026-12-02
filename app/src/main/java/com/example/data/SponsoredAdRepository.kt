package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SponsoredAdRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    companion object {
        const val COLLECTION_SPONSORED_ADS = "sponsored_ads"
        const val FOUNDER_EMAIL = "global03official@gmail.com"

        fun create(context: Context): SponsoredAdRepository {
            val databaseId = context.getString(R.string.firestore_database_id)
            return SponsoredAdRepository(
                db = FirebaseFirestore.getInstance(databaseId),
                auth = FirebaseAuth.getInstance()
            )
        }
    }

    fun observeActiveAds(): Flow<List<SponsoredAd>> = callbackFlow {
        val registration = db.collection(COLLECTION_SPONSORED_ADS)
            .whereEqualTo("status", "ACTIVE")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, COLLECTION_SPONSORED_ADS, auth)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(SponsoredAd::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }?.sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeMyAds(userId: String): Flow<List<SponsoredAd>> = callbackFlow {
        val registration = db.collection(COLLECTION_SPONSORED_ADS)
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "$COLLECTION_SPONSORED_ADS?userId=$userId", auth)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(SponsoredAd::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }?.sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun getAdById(adId: String): Result<SponsoredAd?> {
        val path = "$COLLECTION_SPONSORED_ADS/$adId"
        return try {
            val snap = db.collection(COLLECTION_SPONSORED_ADS).document(adId).get().await()
            val ad = if (snap.exists()) {
                snap.toObject(SponsoredAd::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(ad)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path, auth)
            Result.failure(e)
        }
    }

    suspend fun createAd(
        advertiserName: String,
        category: AdCategory,
        headline: String,
        description: String,
        actionUrl: String,
        ctaLabel: String,
        packageTier: AdPackageTier,
        playOrderId: String,
        customAdId: String? = null
    ): Result<String> {
        val currentUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required before publishing ads."))

        val adId = (customAdId ?: "ad_${UUID.randomUUID().toString().replace("-", "").take(16)}")
        val path = "$COLLECTION_SPONSORED_ADS/$adId"

        val payload = hashMapOf<String, Any>(
            "userId" to currentUid,
            "advertiserName" to advertiserName.trim(),
            "category" to category.wireValue,
            "headline" to headline.trim(),
            "description" to description.trim(),
            "actionUrl" to actionUrl.trim(),
            "ctaLabel" to ctaLabel.trim(),
            "packageTier" to packageTier.wireValue,
            "amountPaidInr" to packageTier.amountInr,
            "playOrderId" to playOrderId.trim(),
            "status" to "ACTIVE",
            "clicks" to 0,
            "impressions" to 0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            db.collection(COLLECTION_SPONSORED_ADS)
                .document(adId)
                .set(payload)
                .await()
            Result.success(adId)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun updateAd(
        adId: String,
        advertiserName: String,
        category: AdCategory,
        headline: String,
        description: String,
        actionUrl: String,
        ctaLabel: String,
        isActive: Boolean
    ): Result<Unit> {
        val path = "$COLLECTION_SPONSORED_ADS/$adId"
        val updates = mapOf(
            "advertiserName" to advertiserName.trim(),
            "category" to category.wireValue,
            "headline" to headline.trim(),
            "description" to description.trim(),
            "actionUrl" to actionUrl.trim(),
            "ctaLabel" to ctaLabel.trim(),
            "status" to if (isActive) "ACTIVE" else "PAUSED",
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection(COLLECTION_SPONSORED_ADS).document(adId).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun setAdStatus(adId: String, isActive: Boolean): Result<Unit> {
        val path = "$COLLECTION_SPONSORED_ADS/$adId"
        return try {
            db.collection(COLLECTION_SPONSORED_ADS).document(adId).update(
                mapOf(
                    "status" to if (isActive) "ACTIVE" else "PAUSED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun recordAdClick(adId: String): Result<Unit> {
        val path = "$COLLECTION_SPONSORED_ADS/$adId"
        return try {
            db.collection(COLLECTION_SPONSORED_ADS).document(adId).update(
                mapOf(
                    "clicks" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun recordAdImpression(adId: String): Result<Unit> {
        val path = "$COLLECTION_SPONSORED_ADS/$adId"
        return try {
            db.collection(COLLECTION_SPONSORED_ADS).document(adId).update(
                mapOf(
                    "impressions" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteAd(adId: String): Result<Unit> {
        val path = "$COLLECTION_SPONSORED_ADS/$adId"
        return try {
            db.collection(COLLECTION_SPONSORED_ADS).document(adId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path, auth)
            Result.failure(e)
        }
    }
}
