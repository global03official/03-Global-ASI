package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.R
import com.example.billing.DirectUpiPaymentEngine
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class SubmittedProofResult(
    val proofId: String,
    val unlockedImmediately: Boolean
)

class DirectPayoutRepository(
    context: Context,
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {
    companion object {
        const val COLLECTION_APP_CONFIG = "app_config"
        const val DOC_OWNER_PAYOUT = "owner_payout"
        const val COLLECTION_PAYMENT_PROOFS = "payment_proofs"

        private const val PREFS_NAME = "03_owner_payout_cache_v1"
        private const val KEY_UPI_ID = "cached_upi_id"
        private const val KEY_PAYEE_NAME = "cached_payee_name"
        private const val KEY_BANK_LABEL = "cached_bank_label"
        private const val KEY_MERCHANT_CODE = "cached_merchant_code"
        private const val KEY_NOTE_PREFIX = "cached_note_prefix"
        private const val KEY_PAYTM_MID = "cached_paytm_mid"
        private const val KEY_PAYTM_GATEWAY_URL = "cached_paytm_gateway_url"

        fun create(context: Context): DirectPayoutRepository {
            val databaseId = context.getString(R.string.firestore_database_id)
            val firestore = runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
            val firebaseAuth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
            return DirectPayoutRepository(context.applicationContext, firestore, firebaseAuth)
        }
    }

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getCachedOwnerPayoutConfig(): OwnerPayoutConfig {
        val cachedUpi = prefs.getString(KEY_UPI_ID, null)?.trim()?.takeIf { it.isNotBlank() }
        val cachedBank = prefs.getString(KEY_BANK_LABEL, null)?.trim()?.takeIf { it.isNotBlank() }
        val cachedMid = prefs.getString(KEY_PAYTM_MID, null)?.trim()?.takeIf { it.isNotBlank() }
        return OwnerPayoutConfig(
            upiId = cachedUpi ?: OwnerPayoutConfig.DEFAULT_FOUNDER_UPI_ID,
            payeeName = prefs.getString(KEY_PAYEE_NAME, "Pankaj Barman") ?: "Pankaj Barman",
            bankLabel = cachedBank ?: "Paytm Business • Bank of Baroda",
            merchantCode = prefs.getString(KEY_MERCHANT_CODE, "") ?: "",
            notePrefix = prefs.getString(KEY_NOTE_PREFIX, "03 Global ASI") ?: "03 Global ASI",
            paytmMid = cachedMid ?: OwnerPayoutConfig.DEFAULT_PAYTM_MID,
            paytmGatewayUrl = prefs.getString(KEY_PAYTM_GATEWAY_URL, "") ?: ""
        )
    }

    private fun cacheOwnerPayoutConfig(config: OwnerPayoutConfig) {
        if (!config.isConfigured) return
        prefs.edit()
            .putString(KEY_UPI_ID, config.upiId.trim())
            .putString(KEY_PAYEE_NAME, config.payeeName.trim())
            .putString(KEY_BANK_LABEL, config.bankLabel.trim())
            .putString(KEY_MERCHANT_CODE, config.merchantCode.trim())
            .putString(KEY_NOTE_PREFIX, config.notePrefix.trim())
            .putString(KEY_PAYTM_MID, config.paytmMid.trim())
            .putString(KEY_PAYTM_GATEWAY_URL, config.paytmGatewayUrl.trim())
            .apply()
    }

    suspend fun getCurrentUserIdToken(): String? {
        val user = auth?.currentUser ?: return null
        return runCatching { user.getIdToken(false).await().token }.getOrNull()
    }

    fun observeOwnerPayoutConfig(): Flow<OwnerPayoutConfig> = callbackFlow {
        val cached = getCachedOwnerPayoutConfig()
        trySend(cached)

        val firestore = db
        if (firestore == null || auth?.currentUser == null) {
            awaitClose { }
            return@callbackFlow
        }

        val registration = firestore.collection(COLLECTION_APP_CONFIG)
            .document(DOC_OWNER_PAYOUT)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "$COLLECTION_APP_CONFIG/$DOC_OWNER_PAYOUT", auth)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val remote = snapshot.toObject(
                        OwnerPayoutConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (remote != null && remote.isConfigured) {
                        cacheOwnerPayoutConfig(remote)
                        trySend(remote)
                    }
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveOwnerPayoutConfig(
        upiId: String,
        payeeName: String,
        bankLabel: String,
        merchantCode: String,
        notePrefix: String,
        paytmMid: String = OwnerPayoutConfig.DEFAULT_PAYTM_MID,
        paytmGatewayUrl: String = ""
    ): Result<OwnerPayoutConfig> {
        val cleanUpi = upiId.trim()
        val cleanName = payeeName.trim().ifBlank { "Pankaj Barman" }.take(60)
        val cleanBank = bankLabel.trim().take(80)
        val cleanMc = merchantCode.trim().take(12)
        val cleanNote = notePrefix.trim().ifBlank { "03 Global ASI" }.take(40)
        val cleanMid = paytmMid.trim().ifBlank { OwnerPayoutConfig.DEFAULT_PAYTM_MID }.take(40)
        val cleanGatewayUrl = paytmGatewayUrl.trim().trimEnd('/').take(200)

        if (cleanUpi.length !in 5..100 || !cleanUpi.matches(Regex("^[^@\\s]+@[^@\\s]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. name@okaxis or merchant@ybl)."))
        }
        if (cleanGatewayUrl.isNotEmpty() && !com.example.billing.PaytmGatewayClient.isSafeHttpsUrl(cleanGatewayUrl)) {
            return Result.failure(IllegalArgumentException("Paytm Server URL must be a valid public https:// URL (e.g. https://asi03-paytm-gateway-xxxx.a.run.app)."))
        }
        if (!cleanMid.matches(Regex("^[A-Za-z0-9_-]{0,40}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid alphanumeric Paytm Merchant ID (MID)."))
        }
        val uid = auth?.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Founder Google account (${SponsoredAdRepository.FOUNDER_EMAIL}) first."))

        val firestore = db
            ?: return Result.failure(IllegalStateException("Cloud database is not initialized."))

        val payload = hashMapOf<String, Any>(
            "upiId" to cleanUpi,
            "payeeName" to cleanName,
            "bankLabel" to cleanBank,
            "merchantCode" to cleanMc,
            "notePrefix" to cleanNote,
            "paytmMid" to cleanMid,
            "paytmGatewayUrl" to cleanGatewayUrl,
            "updatedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val path = "$COLLECTION_APP_CONFIG/$DOC_OWNER_PAYOUT"

        return try {
            firestore.collection(COLLECTION_APP_CONFIG)
                .document(DOC_OWNER_PAYOUT)
                .set(payload)
                .await()
            val saved = OwnerPayoutConfig(
                upiId = cleanUpi,
                payeeName = cleanName,
                bankLabel = cleanBank,
                merchantCode = cleanMc,
                notePrefix = cleanNote,
                paytmMid = cleanMid,
                paytmGatewayUrl = cleanGatewayUrl,
                updatedByUid = uid
            )
            cacheOwnerPayoutConfig(saved)
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    fun observeMyPaymentProofs(userId: String): Flow<List<PaymentProof>> = callbackFlow {
        val firestore = db
        if (firestore == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }

        val registration = firestore.collection(COLLECTION_PAYMENT_PROOFS)
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "$COLLECTION_PAYMENT_PROOFS?userId=$userId", auth)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(PaymentProof::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }?.sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeAllPaymentProofsForFounder(): Flow<List<PaymentProof>> = callbackFlow {
        val firestore = db
        if (firestore == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }

        val registration = firestore.collection(COLLECTION_PAYMENT_PROOFS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, COLLECTION_PAYMENT_PROOFS, auth)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(PaymentProof::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }?.sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun submitPaymentProof(
        itemType: PaymentItemType,
        itemKey: String,
        itemTitle: String,
        amountInr: Int,
        orderRef: String,
        ownerUpiId: String,
        paymentApp: String,
        upiTxnId: String,
        utrNumber: String,
        screenshotBase64: String,
        proofNote: String,
        autoVerified: Boolean
    ): Result<SubmittedProofResult> {
        val user = auth?.currentUser
            ?: return Result.failure(IllegalStateException("Google Sign-In required to verify & save payment."))
        val firestore = db
            ?: return Result.failure(IllegalStateException("Cloud database unavailable."))

        val cleanOwnerUpi = ownerUpiId.trim()
        if (cleanOwnerUpi.length < 5 || !cleanOwnerUpi.contains("@")) {
            return Result.failure(IllegalArgumentException("Owner UPI ID is not configured yet."))
        }
        val cleanTxn = upiTxnId.trim().take(100)
        val cleanUtr = utrNumber.trim().take(40)
        val cleanShot = screenshotBase64.trim().take(320_000)
        val profileId = UserProfileIdGenerator.forUid(user.uid)

        if (!profileId.matches(Regex("^ASI03-[0-9]{8}$"))) {
            return Result.failure(IllegalStateException("Valid 03 Profile ID required. Please re-sign in with Google."))
        }

        val hasValidUtr = DirectUpiPaymentEngine.isValidNpciUtr(cleanUtr)
        if (!hasValidUtr) {
            return Result.failure(
                IllegalArgumentException("Enter a valid 12-digit numeric UPI UTR number (e.g. 432819283746).")
            )
        }
        if (cleanShot.length < 100) {
            return Result.failure(
                IllegalArgumentException("Please attach your Payment Screenshot along with the 12-digit UTR and Profile ID.")
            )
        }

        // 1. Check global cross-account UTR uniqueness lock first
        val globalUtrDoc = runCatching {
            firestore.collection("used_utrs")
                .document(cleanUtr)
                .get()
                .await()
        }.getOrNull()
        if (globalUtrDoc != null && globalUtrDoc.exists()) {
            return Result.failure(
                IllegalArgumentException("This 12-digit UTR ($cleanUtr) has already been submitted on an order.")
            )
        }

        // 2. Also prevent duplicate reuse across this user's prior payment_proofs
        val existingSnap = runCatching {
            firestore.collection(COLLECTION_PAYMENT_PROOFS)
                .whereEqualTo("userId", user.uid)
                .whereEqualTo("utrNumber", cleanUtr)
                .limit(1)
                .get()
                .await()
        }.getOrNull()
        if (existingSnap != null && !existingSnap.isEmpty) {
            return Result.failure(
                IllegalArgumentException("This UTR number ($cleanUtr) was already submitted for an earlier order.")
            )
        }

        val status = PaymentVerificationStatus.PENDING_REVIEW

        val proofId = "pay_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "$COLLECTION_PAYMENT_PROOFS/$proofId"

        val payload = hashMapOf<String, Any>(
            "userId" to user.uid,
            "userProfileId" to profileId,
            "userEmail" to (user.email ?: "").take(120),
            "payerName" to (user.displayName?.ifBlank { null } ?: user.email ?: "03 User").take(80),
            "itemType" to itemType.wireValue,
            "itemKey" to itemKey.trim().take(64).ifBlank { "CUSTOM" },
            "itemTitle" to itemTitle.trim().take(80).ifBlank { "03 Global ASI Payment" },
            "amountInr" to amountInr.coerceIn(1, 500000),
            "orderRef" to orderRef.trim().take(64),
            "ownerUpiId" to cleanOwnerUpi.take(100),
            "paymentApp" to paymentApp.trim().take(40).ifBlank { "UPI App" },
            "upiTxnId" to cleanTxn,
            "utrNumber" to cleanUtr,
            "screenshotBase64" to cleanShot,
            "proofNote" to proofNote.trim().take(200),
            "verificationStatus" to status.wireValue,
            "reviewedByEmail" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val utrLockPayload = hashMapOf<String, Any>(
            "utrNumber" to cleanUtr,
            "userId" to user.uid,
            "proofId" to proofId,
            "createdAt" to FieldValue.serverTimestamp()
        )

        return try {
            val batch = firestore.batch()
            batch.set(firestore.collection(COLLECTION_PAYMENT_PROOFS).document(proofId), payload)
            batch.set(firestore.collection("used_utrs").document(cleanUtr), utrLockPayload)
            batch.commit().await()
            Result.success(
                SubmittedProofResult(
                    proofId = proofId,
                    unlockedImmediately = status.isUnlocked
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, auth)
            Result.failure(
                if (e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true) {
                    IllegalArgumentException("This 12-digit UTR ($cleanUtr) is invalid or has already been used.")
                } else {
                    e
                }
            )
        }
    }

    suspend fun reviewPaymentProof(
        proofId: String,
        newStatus: PaymentVerificationStatus,
        reviewNote: String
    ): Result<Unit> {
        val user = auth?.currentUser
            ?: return Result.failure(IllegalStateException("Founder sign-in required."))
        val firestore = db
            ?: return Result.failure(IllegalStateException("Cloud database unavailable."))

        val path = "$COLLECTION_PAYMENT_PROOFS/$proofId"
        val updates = mapOf(
            "verificationStatus" to newStatus.wireValue,
            "reviewedByEmail" to (user.email ?: SponsoredAdRepository.FOUNDER_EMAIL),
            "proofNote" to reviewNote.trim().take(200),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            firestore.collection(COLLECTION_PAYMENT_PROOFS)
                .document(proofId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }
}
