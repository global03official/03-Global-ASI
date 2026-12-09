package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private const val TAG = "GoogleAuthHelper"

data class ApkSigningInfo(
    val packageName: String,
    val sha1: String,
    val sha256: String
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object GoogleAuthHelper {

    fun getApkSigningInfo(context: Context): ApkSigningInfo? {
        return runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null) return null

            fun digestHex(algo: String): String {
                val md = MessageDigest.getInstance(algo).digest(certBytes)
                return md.joinToString(":") { "%02X".format(it) }
            }
            ApkSigningInfo(
                packageName = pkg,
                sha1 = digestHex("SHA-1"),
                sha256 = digestHex("SHA-256")
            )
        }.getOrNull()
    }

    fun hasValidWebClientId(context: Context): Boolean {
        return runCatching {
            context.getString(R.string.default_web_client_id).isNotBlank()
        }.getOrDefault(false)
    }

    fun getFirebaseAuthOrNull(context: Context): FirebaseAuth? {
        return runCatching {
            val appCtx = context.applicationContext
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx)
            }
            FirebaseAuth.getInstance()
        }.getOrNull()
    }

    suspend fun attemptAutoSignIn(
        context: Context,
        auth: FirebaseAuth = FirebaseAuth.getInstance()
    ): Result<FirebaseUser?> {
        if (auth.currentUser != null) return Result.success(auth.currentUser)
        return try {
            val webClientId = context.getString(R.string.default_web_client_id)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val activityOrContext: Context = context.findActivity() ?: context
            val credentialManager = CredentialManager.create(activityOrContext)
            val result = credentialManager.getCredential(activityOrContext, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCredential).await()
                Result.success(authResult.user)
            } else {
                Result.success(null)
            }
        } catch (_: NoCredentialException) {
            Result.success(null)
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Auto Google sign-in cancelled: ${e.message}", e)
            Result.success(null)
        } catch (e: Exception) {
            Log.w(TAG, "Auto Google sign-in skipped", e)
            Result.success(null)
        }
    }

    suspend fun signInWithGoogleInteractive(
        context: Context,
        auth: FirebaseAuth = FirebaseAuth.getInstance()
    ): Result<FirebaseUser> {
        return try {
            val activity = context.findActivity()
                ?: return Result.failure(
                    IllegalStateException("Google Sign-In requires an active screen (Activity) context.")
                )
            val webClientId = runCatching {
                activity.getString(R.string.default_web_client_id)
            }.getOrNull().orEmpty()
            if (webClientId.isBlank()) {
                return Result.failure(
                    IllegalStateException("Google Sign-In config missing (default_web_client_id). Re-check google-services.json.")
                )
            }

            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential

            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                    ?: return Result.failure(IllegalStateException("Google Sign-In completed without a Firebase user."))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Unexpected credential type received."))
            }
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credential available: ${e.message}", e)
            val shaHint = getApkSigningInfo(context)?.sha1?.let { " | App SHA-1: $it" }.orEmpty()
            Result.failure(
                IllegalStateException(
                    "Is phone me Google Account login nahi mila ya Play Services update chahiye. Agar Release APK hai to Firebase me App SHA-1 add karein$shaHint"
                )
            )
        } catch (e: GetCredentialCancellationException) {
            val rawDetail = listOfNotNull(e.errorMessage?.toString(), e.message)
                .map { it.trim() }
                .firstOrNull { it.isNotBlank() }
                .orEmpty()
            Log.w(TAG, "Google Sign-In cancelled/dismissed: $rawDetail", e)
            val shaHint = getApkSigningInfo(context)?.sha1
            val isConfigLikelyMismatch = rawDetail.contains("28444") ||
                rawDetail.contains("16") ||
                rawDetail.contains("10") ||
                rawDetail.contains("developer", ignoreCase = true) ||
                rawDetail.contains("sha", ignoreCase = true) ||
                rawDetail.contains("matching credential", ignoreCase = true) ||
                rawDetail.contains("configured", ignoreCase = true)
            val msg = when {
                isConfigLikelyMismatch ->
                    "Google Play Services ne Sign-In block kiya ($rawDetail). Release/Play APK ka SHA-1 Firebase Console me add karein: ${shaHint ?: "Settings -> APK SHA-1 dekhein"}"
                rawDetail.isNotBlank() ->
                    "Sign-in cancelled ($rawDetail). Google account select karein — ya Release APK ho to Firebase me APK SHA-1 (${shaHint ?: "see Settings"}) add karein."
                else ->
                    "Sign-in cancelled or blocked. Phone me Google Account active rakhein aur agar Release APK hai to niche Settings se APK SHA-1 copy karke Firebase Console me add karein."
            }
            Result.failure(IllegalStateException(msg))
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager error during Google Sign-In: ${e.errorMessage}", e)
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: e.message
                ?: "Google Sign-In unavailable on this device."
            Result.failure(IllegalStateException(detail))
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during Google Sign-In", e)
            Result.failure(e)
        }
    }

    suspend fun signOutCompletely(
        context: Context,
        auth: FirebaseAuth = FirebaseAuth.getInstance()
    ) {
        withContext(NonCancellable) {
            auth.signOut()
            runCatching {
                CredentialManager.create(context)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }
}
