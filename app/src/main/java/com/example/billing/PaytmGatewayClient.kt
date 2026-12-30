package com.example.billing

import com.example.data.PaymentItemType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale

data class PaytmInitiateResponse(
    val ok: Boolean,
    val mid: String = "",
    val orderId: String = "",
    val txnToken: String = "",
    val amountInr: Int = 0,
    val checkoutPageUrl: String = "",
    val errorMessage: String? = null
)

data class PaytmVerifyResponse(
    val ok: Boolean,
    val unlocked: Boolean = false,
    val verificationStatus: String = "PENDING_REVIEW",
    val txnId: String = "",
    val message: String = ""
)

data class PaytmHealthResponse(
    val ok: Boolean,
    val mid: String = "",
    val env: String = "",
    val merchantKeyConfigured: Boolean = false,
    val message: String = ""
)

object PaytmGatewayClient {

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000

    fun normalizeBaseUrl(rawUrl: String): String =
        rawUrl.trim().trimEnd('/')

    fun isSafeHttpsUrl(rawUrl: String): Boolean {
        val candidate = rawUrl.trim()
        if (candidate.isEmpty() || candidate.any { it.isWhitespace() || it.code < 0x20 }) return false
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return false
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        if (!uri.rawUserInfo.isNullOrEmpty()) return false
        val host = uri.host?.lowercase(Locale.US)?.trimEnd('.') ?: return false
        if (host.isEmpty() || !host.contains('.')) return false
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return false
        if (host == "0.0.0.0" || host.startsWith("127.") || host.startsWith("10.") || host.startsWith("192.168.")) return false
        if (host.startsWith("169.254.")) return false
        if (host.startsWith("172.")) {
            val secondOctet = host.split('.').getOrNull(1)?.toIntOrNull()
            if (secondOctet != null && secondOctet in 16..31) return false
        }
        return true
    }

    fun parseHealthResponse(jsonText: String): PaytmHealthResponse {
        return runCatching {
            val obj = JSONObject(jsonText)
            val ok = obj.optBoolean("ok", false)
            val mid = obj.optString("mid", "")
            val env = obj.optString("env", "")
            val keyReady = obj.optBoolean("merchantKeyConfigured", false)
            val msg = when {
                !ok -> obj.optString("error", "Paytm verification server returned error.")
                !keyReady -> "Server online (MID: $mid), lekin PAYTM_MERCHANT_KEY env secret abhi missing hai."
                else -> "Paytm Gateway Server LIVE ($env • MID: $mid) — 100% Automatic Verify Ready!"
            }
            PaytmHealthResponse(ok = ok, mid = mid, env = env, merchantKeyConfigured = keyReady, message = msg)
        }.getOrElse { err ->
            PaytmHealthResponse(ok = false, message = err.message ?: "Invalid server response")
        }
    }

    fun parseInitiateResponse(jsonText: String): PaytmInitiateResponse {
        return runCatching {
            val obj = JSONObject(jsonText)
            val ok = obj.optBoolean("ok", false)
            if (!ok) {
                return@runCatching PaytmInitiateResponse(
                    ok = false,
                    errorMessage = obj.optString("error", "Could not start Paytm Gateway session.")
                )
            }
            val checkoutUrl = obj.optString("checkoutPageUrl", "").trim()
            if (checkoutUrl.isNotEmpty() && !isSafeHttpsUrl(checkoutUrl)) {
                return@runCatching PaytmInitiateResponse(
                    ok = false,
                    errorMessage = "Rejected unsafe payment checkout URL."
                )
            }
            PaytmInitiateResponse(
                ok = true,
                mid = obj.optString("mid", ""),
                orderId = obj.optString("orderId", ""),
                txnToken = obj.optString("txnToken", ""),
                amountInr = obj.optInt("amountInr", 0),
                checkoutPageUrl = checkoutUrl
            )
        }.getOrElse { err ->
            PaytmInitiateResponse(ok = false, errorMessage = err.message ?: "Malformed initiate response")
        }
    }

    fun parseVerifyResponse(jsonText: String): PaytmVerifyResponse {
        return runCatching {
            val obj = JSONObject(jsonText)
            val ok = obj.optBoolean("ok", false)
            if (!ok) {
                return@runCatching PaytmVerifyResponse(
                    ok = false,
                    message = obj.optString("error", "Verification failed.")
                )
            }
            PaytmVerifyResponse(
                ok = true,
                unlocked = obj.optBoolean("unlocked", false),
                verificationStatus = obj.optString("verificationStatus", "PENDING_REVIEW"),
                txnId = obj.optString("txnId", ""),
                message = obj.optString("message", "")
            )
        }.getOrElse { err ->
            PaytmVerifyResponse(ok = false, message = err.message ?: "Malformed verify response")
        }
    }

    suspend fun checkHealth(gatewayBaseUrl: String): PaytmHealthResponse = withContext(Dispatchers.IO) {
        val baseUrl = normalizeBaseUrl(gatewayBaseUrl)
        if (!isSafeHttpsUrl(baseUrl)) {
            return@withContext PaytmHealthResponse(
                ok = false,
                message = "Valid public HTTPS Server URL required (https://...)"
            )
        }
        runCatching {
            val conn = (URL("$baseUrl/health").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
            }
            try {
                if (conn.responseCode in 300..399) {
                    return@runCatching PaytmHealthResponse(ok = false, message = "Unexpected redirect from gateway server.")
                }
                val body = readResponseBody(conn)
                parseHealthResponse(body)
            } finally {
                conn.disconnect()
            }
        }.getOrElse { err ->
            PaytmHealthResponse(ok = false, message = "Server unreachable: ${err.message ?: "Network error"}")
        }
    }

    suspend fun initiateTransaction(
        gatewayBaseUrl: String,
        firebaseIdToken: String,
        itemType: PaymentItemType,
        itemKey: String,
        itemTitle: String,
        amountInr: Int
    ): PaytmInitiateResponse = withContext(Dispatchers.IO) {
        val baseUrl = normalizeBaseUrl(gatewayBaseUrl)
        if (!isSafeHttpsUrl(baseUrl)) {
            return@withContext PaytmInitiateResponse(ok = false, errorMessage = "Valid HTTPS Paytm Gateway URL not configured.")
        }
        val payload = JSONObject().apply {
            put("itemType", itemType.wireValue)
            put("itemKey", itemKey)
            put("itemTitle", itemTitle)
            put("amountInr", amountInr)
        }
        runCatching {
            val body = postJson("$baseUrl/api/paytm/initiate", firebaseIdToken, payload.toString())
            parseInitiateResponse(body)
        }.getOrElse { err ->
            PaytmInitiateResponse(ok = false, errorMessage = err.message ?: "Network error contacting Paytm server.")
        }
    }

    suspend fun verifyOrder(
        gatewayBaseUrl: String,
        firebaseIdToken: String,
        orderId: String
    ): PaytmVerifyResponse = withContext(Dispatchers.IO) {
        val baseUrl = normalizeBaseUrl(gatewayBaseUrl)
        if (!isSafeHttpsUrl(baseUrl)) {
            return@withContext PaytmVerifyResponse(ok = false, message = "Valid HTTPS Paytm Gateway URL not configured.")
        }
        val payload = JSONObject().apply {
            put("orderId", orderId)
        }
        runCatching {
            val body = postJson("$baseUrl/api/paytm/verify-order", firebaseIdToken, payload.toString())
            parseVerifyResponse(body)
        }.getOrElse { err ->
            PaytmVerifyResponse(ok = false, message = err.message ?: "Network error verifying order.")
        }
    }

    private fun postJson(urlString: String, bearerToken: String, jsonBody: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Authorization", "Bearer $bearerToken")
        }
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(jsonBody)
                writer.flush()
            }
            if (conn.responseCode in 300..399) {
                throw IllegalStateException("Unexpected redirect from Paytm gateway server.")
            }
            readResponseBody(conn)
        } finally {
            conn.disconnect()
        }
    }

    private fun readResponseBody(conn: HttpURLConnection): String {
        val stream = if (conn.responseCode in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }
}
