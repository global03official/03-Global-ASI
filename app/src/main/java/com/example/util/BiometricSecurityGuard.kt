package com.example.util

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.DialogInterface
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

object BiometricSecurityGuard {

    fun isDeviceLockConfigured(context: Context): Boolean {
        val kg = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
        return kg.isDeviceSecure
    }
}

class SensitiveVaultAuthenticator(
    private val context: Context,
    private val launchCredentialFallback: (title: String, subtitle: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) -> Unit
) {
    fun authenticate(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (!BiometricSecurityGuard.isDeviceLockConfigured(context)) {
            onSuccess()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val triedPrompt = runCatching {
                val builder = BiometricPrompt.Builder(context)
                    .setTitle(title)
                    .setSubtitle(subtitle)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    builder.setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                } else {
                    @Suppress("DEPRECATION")
                    builder.setDeviceCredentialAllowed(true)
                }

                val prompt = builder.build()
                val cancellation = CancellationSignal()
                val executor = context.mainExecutor
                prompt.authenticate(
                    cancellation,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            val msg = errString?.toString().orEmpty()
                            if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS ||
                                errorCode == BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT
                            ) {
                                launchCredentialFallback(title, subtitle, onSuccess, onFailure)
                            } else {
                                onFailure(msg.ifBlank { "Authentication cancelled" })
                            }
                        }

                        override fun onAuthenticationFailed() {
                            // System handles retry feedback in dialog
                        }
                    }
                )
            }
            if (triedPrompt.isSuccess) return
        }

        launchCredentialFallback(title, subtitle, onSuccess, onFailure)
    }
}

@Composable
fun rememberSensitiveVaultAuthenticator(): SensitiveVaultAuthenticator {
    val context = LocalContext.current
    var pendingOnSuccess by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingOnFailure by remember { mutableStateOf<((String) -> Unit)?>(null) }

    val credentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val successCb = pendingOnSuccess
        val failureCb = pendingOnFailure
        pendingOnSuccess = null
        pendingOnFailure = null
        if (result.resultCode == Activity.RESULT_OK) {
            successCb?.invoke()
        } else {
            failureCb?.invoke("Device PIN / Biometric verification required")
        }
    }

    return remember(context) {
        SensitiveVaultAuthenticator(
            context = context,
            launchCredentialFallback = { title, subtitle, onSuccess, onFailure ->
                val kg = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                @Suppress("DEPRECATION")
                val intent = kg?.createConfirmDeviceCredentialIntent(title, subtitle)
                if (intent == null) {
                    onSuccess()
                } else {
                    pendingOnSuccess = onSuccess
                    pendingOnFailure = onFailure
                    credentialLauncher.launch(intent)
                }
            }
        )
    }
}
