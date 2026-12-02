package com.example.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.util.Base64
import com.example.data.UpiAppTarget
import com.example.data.UpiCallbackResult
import com.example.data.UpiCallbackStatus
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

object DirectUpiPaymentEngine {

    private const val MAX_SCREENSHOT_DIMENSION = 640
    private const val MAX_SCREENSHOT_BYTES = 160_000

    fun generateOrderReference(prefix: String = "ASI03"): String {
        val ts = System.currentTimeMillis().toString().takeLast(9)
        val suffix = (100..999).random()
        return "${prefix}${ts}${suffix}"
    }

    fun buildUpiPayUri(
        upiId: String,
        payeeName: String,
        orderRef: String,
        note: String,
        amountInr: Int,
        merchantCode: String = ""
    ): Uri {
        val formattedAmount = String.format(Locale.US, "%.2f", amountInr.coerceAtLeast(1).toDouble())
        val builder = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", upiId.trim())
            .appendQueryParameter("pn", payeeName.trim().ifBlank { "Pankaj Barman" })
            .appendQueryParameter("tr", orderRef.trim())
            .appendQueryParameter("tn", note.trim().ifBlank { "03 Global ASI Payment" }.take(60))
            .appendQueryParameter("am", formattedAmount)
            .appendQueryParameter("cu", "INR")

        val cleanMc = merchantCode.trim()
        if (cleanMc.length == 4 && cleanMc.all { it.isDigit() }) {
            builder.appendQueryParameter("mc", cleanMc)
        }
        return builder.build()
    }

    private val DUMMY_UTR_PATTERNS = setOf(
        "123456789012",
        "012345678901",
        "987654321098",
        "210987654321"
    )

    fun isValidNpciUtr(utr: String): Boolean {
        val clean = utr.trim()
        if (clean.length != 12 || !clean.all { it.isDigit() }) return false
        if (clean.toSet().size <= 1) return false
        if (clean.chunked(2).toSet().size <= 1) return false
        if (clean.chunked(3).toSet().size <= 1) return false
        if (clean in DUMMY_UTR_PATTERNS) return false

        // Reject any 9+ consecutive ascending or descending digits (e.g., 123456789..., 987654321...)
        var ascRun = 1
        var descRun = 1
        for (i in 1 until clean.length) {
            val diff = clean[i] - clean[i - 1]
            ascRun = if (diff == 1) ascRun + 1 else 1
            descRun = if (diff == -1) descRun + 1 else 1
            if (ascRun >= 9 || descRun >= 9) return false
        }
        return true
    }

    fun detectInstalledUpiApps(context: Context): Map<UpiAppTarget, Boolean> {
        val pm = context.packageManager
        return UpiAppTarget.entries.associateWith { target ->
            val pkg = target.packageName
            if (pkg == null) {
                val genericIntent = Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"))
                pm.queryIntentActivities(genericIntent, 0).isNotEmpty()
            } else {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkg, 0)
                    }
                    true
                }.getOrDefault(false)
            }
        }
    }

    fun buildPaymentLaunchIntent(
        context: Context,
        upiUri: Uri,
        target: UpiAppTarget
    ): Intent? {
        val baseIntent = Intent(Intent.ACTION_VIEW).apply {
            data = upiUri
        }
        val pm = context.packageManager
        val pkg = target.packageName
        if (pkg != null) {
            val targeted = Intent(baseIntent).apply { setPackage(pkg) }
            if (targeted.resolveActivity(pm) != null) {
                return targeted
            }
            return null
        }
        if (baseIntent.resolveActivity(pm) == null) {
            return null
        }
        return Intent.createChooser(baseIntent, "Pay via PhonePe / Google Pay / Paytm / UPI")
    }

    fun parseUpiActivityResponse(resultCode: Int, data: Intent?): UpiCallbackResult {
        if (data == null) {
            return UpiCallbackResult(
                status = if (resultCode == Activity.RESULT_CANCELED) UpiCallbackStatus.CANCELLED else UpiCallbackStatus.FAILURE,
                rawResponse = "",
                message = "UPI app returned without transaction details. If amount was debited, submit your 12-digit UTR or Screenshot below."
            )
        }

        val rawResponse = data.getStringExtra("response")
            ?: data.extras?.getString("response")
            ?: ""

        val parsed = mutableMapOf<String, String>()
        if (rawResponse.isNotBlank()) {
            rawResponse.split("&").forEach { part ->
                val eq = part.indexOf('=')
                if (eq > 0) {
                    val key = Uri.decode(part.substring(0, eq)).trim().lowercase(Locale.US)
                    val value = Uri.decode(part.substring(eq + 1)).trim()
                    parsed[key] = value
                }
            }
        }

        val statusRaw = (
            parsed["status"]
                ?: data.getStringExtra("Status")
                ?: data.getStringExtra("status")
                ?: ""
            ).trim().uppercase(Locale.US)

        val txnId = (parsed["txnid"] ?: data.getStringExtra("txnId") ?: "").trim()
        val approvalRef = (parsed["approvalrefno"] ?: data.getStringExtra("ApprovalRefNo") ?: "").trim()
        val txnRef = (parsed["txnref"] ?: data.getStringExtra("txnRef") ?: "").trim()
        val responseCode = (parsed["responsecode"] ?: data.getStringExtra("responseCode") ?: "").trim()

        val hasSuccessCode = statusRaw == "SUCCESS"
        val effectiveTxnId = txnId.ifBlank { approvalRef }.ifBlank { txnRef }

        return when {
            resultCode == Activity.RESULT_OK && hasSuccessCode -> UpiCallbackResult(
                status = UpiCallbackStatus.SUCCESS,
                rawResponse = rawResponse,
                txnId = effectiveTxnId,
                approvalRefNo = approvalRef,
                txnRef = txnRef,
                responseCode = responseCode,
                message = "Payment verified automatically via UPI (${effectiveTxnId.ifBlank { "SUCCESS" }})!"
            )
            statusRaw == "SUBMITTED" || statusRaw == "PENDING" -> UpiCallbackResult(
                status = UpiCallbackStatus.SUBMITTED,
                rawResponse = rawResponse,
                txnId = effectiveTxnId,
                approvalRefNo = approvalRef,
                txnRef = txnRef,
                responseCode = responseCode,
                message = "UPI app reported status: $statusRaw. Please enter your 12-digit UTR number or upload screenshot proof below."
            )
            resultCode == Activity.RESULT_CANCELED && statusRaw.isBlank() -> UpiCallbackResult(
                status = UpiCallbackStatus.CANCELLED,
                rawResponse = rawResponse,
                txnId = effectiveTxnId,
                approvalRefNo = approvalRef,
                txnRef = txnRef,
                responseCode = responseCode,
                message = "UPI app closed/cancelled. Retry another UPI app or submit UTR / Screenshot if paid."
            )
            else -> UpiCallbackResult(
                status = UpiCallbackStatus.FAILURE,
                rawResponse = rawResponse,
                txnId = effectiveTxnId,
                approvalRefNo = approvalRef,
                txnRef = txnRef,
                responseCode = responseCode,
                message = "UPI returned '$statusRaw'. If bank account was debited, submit UTR Number or Screenshot below to complete."
            )
        }
    }

    fun generateUpiQrBitmap(upiUri: String, sizePx: Int = 512): Bitmap? {
        return runCatching {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(upiUri, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    fun compressScreenshotToBase64(context: Context, uri: Uri): String? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return null

            var sampleSize = 1
            while ((srcW / sampleSize) > MAX_SCREENSHOT_DIMENSION * 2 || (srcH / sampleSize) > MAX_SCREENSHOT_DIMENSION * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val longest = max(decoded.width, decoded.height)
            val scaled = if (longest > MAX_SCREENSHOT_DIMENSION) {
                val ratio = MAX_SCREENSHOT_DIMENSION.toFloat() / longest.toFloat()
                val targetW = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            var quality = 72
            var bytes: ByteArray
            do {
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                bytes = baos.toByteArray()
                quality -= 12
            } while (bytes.size > MAX_SCREENSHOT_BYTES && quality >= 24)

            scaled.recycle()
            if (bytes.size > 235_000) return null
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
    }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
