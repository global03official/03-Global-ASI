package com.example.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

enum class StoreDistributionChannel {
    GOOGLE_PLAY,
    INDUS_APPSTORE,
    SAMSUNG_GALAXY_STORE,
    XIAOMI_GETAPPS,
    VIVO_APPSTORE,
    REALME_OPPO_MARKET,
    DIRECT_SIDELOAD,
    OTHER_STORE
}

data class StoreInstallInfo(
    val channel: StoreDistributionChannel,
    val installerPackage: String?,
    val displayName: String,
    val isPlayBillingSupported: Boolean,
    val summaryNote: String
)

object StoreInstallerDetector {

    private val INDUS_PACKAGES = setOf(
        "com.indusappstore",
        "com.phonepe.app",
        "com.appbazar",
        "com.indusos.appstore"
    )

    private val SAMSUNG_PACKAGES = setOf(
        "com.sec.android.app.samsungapps",
        "com.samsung.android.apps.scloud",
        "com.galaxystore"
    )

    private val XIAOMI_PACKAGES = setOf(
        "com.xiaomi.market",
        "com.xiaomi.mipicks"
    )

    private val VIVO_PACKAGES = setOf(
        "com.vivo.appstore",
        "com.bbk.appstore"
    )

    private val REALME_OPPO_PACKAGES = setOf(
        "com.heytap.market",
        "com.oppo.market",
        "com.realme.appstore"
    )

    fun detect(context: Context): StoreInstallInfo {
        val installerPackage = resolveInstallerPackage(context)
        val normalized = installerPackage?.lowercase().orEmpty()

        return when {
            normalized == "com.android.vending" -> StoreInstallInfo(
                channel = StoreDistributionChannel.GOOGLE_PLAY,
                installerPackage = installerPackage,
                displayName = "Google Play Store",
                isPlayBillingSupported = true,
                summaryNote = "Installed via Google Play Store. Google Play Billing & Direct Owner UPI checkout are active."
            )
            normalized in INDUS_PACKAGES ||
                normalized.contains("indus") -> StoreInstallInfo(
                channel = StoreDistributionChannel.INDUS_APPSTORE,
                installerPackage = installerPackage,
                displayName = "PhonePe Indus Appstore",
                isPlayBillingSupported = false,
                summaryNote = "Installed via PhonePe Indus Appstore (0% store fee). Direct UPI (PhonePe / GPay / Paytm) pays straight to Owner's bank account."
            )
            normalized in SAMSUNG_PACKAGES ||
                normalized.contains("samsungapps") -> StoreInstallInfo(
                channel = StoreDistributionChannel.SAMSUNG_GALAXY_STORE,
                installerPackage = installerPackage,
                displayName = "Samsung Galaxy Store",
                isPlayBillingSupported = false,
                summaryNote = "Installed via Samsung Galaxy Store (0% UPI fee). Direct UPI (PhonePe / GPay / Paytm) pays straight to Owner's bank account."
            )
            normalized in XIAOMI_PACKAGES || normalized.contains("xiaomi") -> StoreInstallInfo(
                channel = StoreDistributionChannel.XIAOMI_GETAPPS,
                installerPackage = installerPackage,
                displayName = "Xiaomi Mi GetApps",
                isPlayBillingSupported = false,
                summaryNote = "Installed via Xiaomi Mi GetApps (0% store fee). Direct UPI (PhonePe / GPay / Paytm) pays straight to Owner's bank account."
            )
            normalized in VIVO_PACKAGES || normalized.contains("vivo") -> StoreInstallInfo(
                channel = StoreDistributionChannel.VIVO_APPSTORE,
                installerPackage = installerPackage,
                displayName = "Vivo V-Appstore",
                isPlayBillingSupported = false,
                summaryNote = "Installed via Vivo App Store (0% store fee). Direct UPI (PhonePe / GPay / Paytm) pays straight to Owner's bank account."
            )
            normalized in REALME_OPPO_PACKAGES ||
                normalized.contains("heytap") ||
                normalized.contains("realme") ||
                normalized.contains("oppo") -> StoreInstallInfo(
                channel = StoreDistributionChannel.REALME_OPPO_MARKET,
                installerPackage = installerPackage,
                displayName = "Realme / OPPO App Market",
                isPlayBillingSupported = false,
                summaryNote = "Installed via Realme / OPPO Market (0% store fee). Direct UPI (PhonePe / GPay / Paytm) pays straight to Owner's bank account."
            )
            installerPackage.isNullOrBlank() ||
                normalized == "com.google.android.packageinstaller" ||
                normalized == "com.android.packageinstaller" ||
                normalized == "com.miui.packageinstaller" ||
                normalized == "com.samsung.android.packageinstaller" -> StoreInstallInfo(
                channel = StoreDistributionChannel.DIRECT_SIDELOAD,
                installerPackage = installerPackage,
                displayName = "Direct APK / Indus / OEM Build",
                isPlayBillingSupported = false,
                summaryNote = "Direct / OEM store build (0% store fee). Pay securely via PhonePe / GPay / Paytm Direct UPI."
            )
            else -> StoreInstallInfo(
                channel = StoreDistributionChannel.OTHER_STORE,
                installerPackage = installerPackage,
                displayName = "App Store ($installerPackage)",
                isPlayBillingSupported = false,
                summaryNote = "Installed from $installerPackage. Use Direct UPI (PhonePe / GPay / Paytm) to pay directly to Owner's bank account."
            )
        }
    }

    private fun resolveInstallerPackage(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(pkg).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(pkg)
            }
        }.getOrNull()
    }

    fun getSigningSha1Hex(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            val signatureBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                val signers = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                signers?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return null

            val digest = MessageDigest.getInstance("SHA-1").digest(signatureBytes)
            digest.joinToString(":") { byte -> "%02X".format(byte) }
        }.getOrNull()
    }
}
