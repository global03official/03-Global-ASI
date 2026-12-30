package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.R
import com.example.auth.GoogleAuthHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class UserProfileRepository(
    context: Context,
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {
    companion object {
        const val COLLECTION_USER_PROFILES = "user_profiles"
        private const val PREFS_NAME = "03_user_profile_cache_v1"

        private val ALL_APP_PREFS_TO_WIPE = listOf(
            PREFS_NAME,
            "03_owner_payout_cache_v1",
            "asi_pinned_factories_v1",
            "asi_agent_quota_v1",
            "asi_daily_quota_v1",
            "asi_security_shield_v1",
            "asi_secret_vault_aes",
            "asi_khata_ledger",
            "asi_dpdp_consent_v1"
        )

        fun create(context: Context): UserProfileRepository {
            val databaseId = context.getString(R.string.firestore_database_id)
            val firestore = runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
            val firebaseAuth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
            return UserProfileRepository(context.applicationContext, firestore, firebaseAuth)
        }
    }

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getCachedProfile(uid: String): UserAccountProfile? {
        if (uid.isBlank()) return null
        val savedUid = prefs.getString("uid", null) ?: return null
        if (savedUid != uid) return null
        val fullName = prefs.getString("fullName", "").orEmpty()
        val dob = prefs.getString("dateOfBirth", "").orEmpty()
        val email = prefs.getString("email", "").orEmpty()
        val profileId = prefs.getString("userProfileId", "").orEmpty()
        val birthYear = prefs.getInt("birthYear", 0)
        val verified = prefs.getBoolean("ageVerified18Plus", false)
        if (!verified || fullName.length < 2 || !AgeVerificationPolicy.evaluateIsoDob(dob).isAdult18Plus) {
            return null
        }
        return UserAccountProfile(
            id = uid,
            userId = uid,
            userProfileId = profileId.ifBlank { UserProfileIdGenerator.forUid(uid) },
            email = email,
            fullName = fullName,
            dateOfBirth = dob,
            birthYear = birthYear,
            ageVerified18Plus = true
        )
    }

    private fun cacheProfile(profile: UserAccountProfile) {
        prefs.edit()
            .putString("uid", profile.userId)
            .putString("userProfileId", profile.userProfileId)
            .putString("email", profile.email)
            .putString("fullName", profile.fullName)
            .putString("dateOfBirth", profile.dateOfBirth)
            .putInt("birthYear", profile.birthYear)
            .putBoolean("ageVerified18Plus", profile.ageVerified18Plus)
            .apply()
    }

    fun clearCachedProfile() {
        prefs.edit().clear().apply()
    }

    fun observeOwnProfile(
        userId: String,
        email: String,
        suggestedName: String
    ): Flow<AccountProfileState> = callbackFlow {
        if (userId.isBlank() || db == null) {
            trySend(AccountProfileState.SignedOut)
            awaitClose { }
            return@callbackFlow
        }

        val cached = getCachedProfile(userId)
        if (cached != null) {
            trySend(AccountProfileState.Registered(cached))
        } else {
            trySend(AccountProfileState.Loading)
        }

        val registration = db.collection(COLLECTION_USER_PROFILES)
            .document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(
                        error,
                        OperationType.GET,
                        "$COLLECTION_USER_PROFILES/$userId",
                        auth
                    )
                    if (cached == null) {
                        trySend(
                            AccountProfileState.Error(
                                error.message ?: "Unable to load 18+ account profile."
                            )
                        )
                    }
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    val profile = snapshot.toObject(
                        UserAccountProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    val dobEval = profile?.let { AgeVerificationPolicy.evaluateIsoDob(it.dateOfBirth) }
                    if (profile != null &&
                        profile.ageVerified18Plus &&
                        profile.fullName.trim().length >= 2 &&
                        dobEval?.isAdult18Plus == true
                    ) {
                        cacheProfile(profile)
                        trySend(AccountProfileState.Registered(profile))
                    } else {
                        clearCachedProfile()
                        trySend(
                            AccountProfileState.NeedsRegistration(
                                uid = userId,
                                email = email,
                                suggestedName = suggestedName
                            )
                        )
                    }
                } else {
                    clearCachedProfile()
                    trySend(
                        AccountProfileState.NeedsRegistration(
                            uid = userId,
                            email = email,
                            suggestedName = suggestedName
                        )
                    )
                }
            }

        awaitClose { registration.remove() }
    }

    suspend fun saveVerifiedAdultProfile(
        fullName: String,
        dayStr: String,
        monthStr: String,
        yearStr: String
    ): Result<UserAccountProfile> {
        val user = auth?.currentUser
            ?: return Result.failure(IllegalStateException("Google Sign-In required before creating an account."))
        val firestore = db
            ?: return Result.failure(IllegalStateException("Cloud database unavailable."))

        val nameErr = AgeVerificationPolicy.validateFullName(fullName)
        if (nameErr != null) {
            return Result.failure(IllegalArgumentException(nameErr))
        }
        val cleanName = AgeVerificationPolicy.sanitizeFullName(fullName)

        val dobEval = AgeVerificationPolicy.evaluateDobParts(dayStr, monthStr, yearStr)
        if (!dobEval.isValidDate || !dobEval.isAdult18Plus) {
            return Result.failure(
                IllegalArgumentException(
                    dobEval.errorMessage ?: "18+ age verification is required to create an account."
                )
            )
        }

        val uid = user.uid
        val profileId = UserProfileIdGenerator.forUid(uid)
        val cleanEmail = (user.email ?: "").trim().take(120)
        val docRef = firestore.collection(COLLECTION_USER_PROFILES).document(uid)
        val path = "$COLLECTION_USER_PROFILES/$uid"

        return try {
            val existing = runCatching { docRef.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                val updates = mapOf<String, Any>(
                    "email" to cleanEmail,
                    "fullName" to cleanName,
                    "dateOfBirth" to dobEval.isoDate,
                    "birthYear" to dobEval.birthYear,
                    "ageVerified18Plus" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "userProfileId" to profileId,
                    "email" to cleanEmail,
                    "fullName" to cleanName,
                    "dateOfBirth" to dobEval.isoDate,
                    "birthYear" to dobEval.birthYear,
                    "ageVerified18Plus" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }

            val saved = UserAccountProfile(
                id = uid,
                userId = uid,
                userProfileId = profileId,
                email = cleanEmail,
                fullName = cleanName,
                dateOfBirth = dobEval.isoDate,
                birthYear = dobEval.birthYear,
                ageVerified18Plus = true
            )
            cacheProfile(saved)
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountPermanently(): DeleteAccountOutcome {
        val firebaseAuth = auth
            ?: return DeleteAccountOutcome.Failed("Authentication service unavailable.")
        val user = firebaseAuth.currentUser
            ?: return DeleteAccountOutcome.Failed("No signed-in account found.")
        val firestore = db
            ?: return DeleteAccountOutcome.Failed("Cloud database unavailable.")

        val uid = user.uid
        return withContext(NonCancellable) {
            try {
                // 1. Delete user's AdExchange campaigns (owner-deletable per Firestore rules)
                runCatching {
                    val adsSnap = firestore.collection(SponsoredAdRepository.COLLECTION_SPONSORED_ADS)
                        .whereEqualTo("userId", uid)
                        .get()
                        .await()
                    adsSnap.documents.forEach { doc ->
                        runCatching { doc.reference.delete().await() }
                    }
                }

                // 2. Delete user's pending/rejected payment proofs (audit ledger records remain read-protected)
                runCatching {
                    val proofsSnap = firestore.collection(DirectPayoutRepository.COLLECTION_PAYMENT_PROOFS)
                        .whereEqualTo("userId", uid)
                        .get()
                        .await()
                    proofsSnap.documents.forEach { doc ->
                        val status = doc.getString("verificationStatus")
                        if (status == PaymentVerificationStatus.PENDING_REVIEW.wireValue ||
                            status == PaymentVerificationStatus.REJECTED.wireValue
                        ) {
                            runCatching { doc.reference.delete().await() }
                        }
                    }
                }

                // 3. Delete user's personal 18+ profile (Name, DOB, email, Profile ID)
                firestore.collection(COLLECTION_USER_PROFILES)
                    .document(uid)
                    .delete()
                    .await()

                // 4. Delete Firebase Auth account itself
                user.delete().await()

                // 5. Wipe local caches & sign out Credential Manager cleanly
                wipeAllLocalUserCaches()
                GoogleAuthHelper.signOutCompletely(appContext, firebaseAuth)
                DeleteAccountOutcome.Deleted
            } catch (recentLogin: FirebaseAuthRecentLoginRequiredException) {
                DeleteAccountOutcome.RequiresRecentLogin(
                    "For your security, please verify Google Sign-In once to finalize permanent account deletion."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_USER_PROFILES/$uid", firebaseAuth)
                DeleteAccountOutcome.Failed(
                    e.message ?: "Unable to delete account right now. Please try again."
                )
            }
        }
    }

    private fun wipeAllLocalUserCaches() {
        ALL_APP_PREFS_TO_WIPE.forEach { prefName ->
            runCatching {
                appContext.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply()
            }
        }
    }
}
