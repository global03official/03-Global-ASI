package com.example.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PaytmGatewayClientTest {

    @Test
    fun isSafeHttpsUrl_acceptsPublicHttpsAndRejectsUnsafeSchemesAndInternalHosts() {
        // Allowed public HTTPS endpoints
        assertTrue(PaytmGatewayClient.isSafeHttpsUrl("https://asi03-paytm-gateway.a.run.app"))
        assertTrue(PaytmGatewayClient.isSafeHttpsUrl("https://securegw.paytm.in/theia/api/v1/showPaymentPage"))
        assertTrue(PaytmGatewayClient.isSafeHttpsUrl("https://pay.example.com:8443/checkout?order=123"))

        // Rejected schemes, credentials, whitespace, loopback, and private network ranges
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("http://securegw.paytm.in/checkout"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("javascript:alert(1)"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("intent://evil/#Intent;end"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("file:///etc/passwd"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("https://user:pass@securegw.paytm.in/checkout"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("https://localhost/api"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("https://127.0.0.1/api"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("https://169.254.169.254/latest/meta-data/"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("https://10.0.0.1/api"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("https://192.168.1.1/api"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("https://172.16.0.1/api"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("https://0.0.0.0/api"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("https://intranet/api"))
        assertFalse(PaytmGatewayClient.isSafeHttpsUrl("https://securegw.paytm.in/bad url"))
    }

    @Test
    fun parseInitiateResponse_blocksUnsafeCheckoutPageUrl() {
        val unsafeJson = """
            {
              "ok": true,
              "mid": "TESTMID",
              "orderId": "ORD_123",
              "txnToken": "tok_abc",
              "amountInr": 299,
              "checkoutPageUrl": "intent://attacker/#Intent;end"
            }
        """.trimIndent()
        val unsafeRes = PaytmGatewayClient.parseInitiateResponse(unsafeJson)
        assertFalse(unsafeRes.ok)
        assertEquals("", unsafeRes.checkoutPageUrl)

        val safeJson = """
            {
              "ok": true,
              "mid": "TESTMID",
              "orderId": "ORD_123",
              "txnToken": "tok_abc",
              "amountInr": 299,
              "checkoutPageUrl": "https://securegw.paytm.in/theia/api/v1/showPaymentPage"
            }
        """.trimIndent()
        val safeRes = PaytmGatewayClient.parseInitiateResponse(safeJson)
        assertTrue(safeRes.ok)
        assertEquals("https://securegw.paytm.in/theia/api/v1/showPaymentPage", safeRes.checkoutPageUrl)
    }
}
