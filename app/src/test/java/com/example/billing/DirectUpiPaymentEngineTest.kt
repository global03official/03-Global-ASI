package com.example.billing

import android.app.Activity
import android.content.Intent
import com.example.data.UpiCallbackStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DirectUpiPaymentEngineTest {

    @Test
    fun buildUpiPayUri_includesRequiredNpciParameters() {
        val uri = DirectUpiPaymentEngine.buildUpiPayUri(
            upiId = "pankajbusiness@ybl",
            payeeName = "Pankaj Barman",
            orderRef = "ASI03123456789",
            note = "03 Global ASI - VIP Pass",
            amountInr = 999,
            merchantCode = "5734"
        )
        assertEquals("upi", uri.scheme)
        assertEquals("pay", uri.authority)
        assertEquals("pankajbusiness@ybl", uri.getQueryParameter("pa"))
        assertEquals("Pankaj Barman", uri.getQueryParameter("pn"))
        assertEquals("ASI03123456789", uri.getQueryParameter("tr"))
        assertEquals("999.00", uri.getQueryParameter("am"))
        assertEquals("INR", uri.getQueryParameter("cu"))
        assertEquals("5734", uri.getQueryParameter("mc"))
    }

    @Test
    fun buildUpiPayUri_omitsInvalidMerchantCode() {
        val uri = DirectUpiPaymentEngine.buildUpiPayUri(
            upiId = "owner@okaxis",
            payeeName = "Pankaj Barman",
            orderRef = "ASI03999888777",
            note = "Deposit",
            amountInr = 499,
            merchantCode = "12"
        )
        assertNull(uri.getQueryParameter("mc"))
    }

    @Test
    fun parseUpiActivityResponse_detectsSuccessSubmittedAndCancelled() {
        val successIntent = Intent().apply {
            putExtra("response", "txnId=T251123001&responseCode=00&Status=SUCCESS&txnRef=ASI03111&ApprovalRefNo=432899")
        }
        val success = DirectUpiPaymentEngine.parseUpiActivityResponse(Activity.RESULT_OK, successIntent)
        assertEquals(UpiCallbackStatus.SUCCESS, success.status)
        assertEquals("T251123001", success.txnId)
        assertEquals("432899", success.approvalRefNo)

        val submittedIntent = Intent().apply {
            putExtra("response", "txnId=T251123002&Status=SUBMITTED&txnRef=ASI03222")
        }
        val submitted = DirectUpiPaymentEngine.parseUpiActivityResponse(Activity.RESULT_OK, submittedIntent)
        assertEquals(UpiCallbackStatus.SUBMITTED, submitted.status)

        val cancelled = DirectUpiPaymentEngine.parseUpiActivityResponse(Activity.RESULT_CANCELED, null)
        assertEquals(UpiCallbackStatus.CANCELLED, cancelled.status)
    }

    @Test
    fun generateUpiQrBitmap_returnsValidBitmap() {
        val bmp = DirectUpiPaymentEngine.generateUpiQrBitmap(
            "upi://pay?pa=owner@ybl&pn=Pankaj%20Barman&am=99.00&cu=INR",
            256
        )
        assertNotNull(bmp)
        assertEquals(256, bmp!!.width)
        assertEquals(256, bmp.height)
    }

    @Test
    fun isValidNpciUtr_validatesReal12DigitUtrAndRejectsDummyInputs() {
        assertTrue(DirectUpiPaymentEngine.isValidNpciUtr("432819283746"))
        assertTrue(DirectUpiPaymentEngine.isValidNpciUtr(" 512098765432 "))
        assertFalse(DirectUpiPaymentEngine.isValidNpciUtr("123456789012"))
        assertFalse(DirectUpiPaymentEngine.isValidNpciUtr("111111111111"))
        assertFalse(DirectUpiPaymentEngine.isValidNpciUtr("000000000000"))
        assertFalse(DirectUpiPaymentEngine.isValidNpciUtr("43281928"))
        assertFalse(DirectUpiPaymentEngine.isValidNpciUtr("4328ABCD3746"))
    }

    @Test
    fun defaultOwnerPayoutConfig_isConfiguredWithValidPaytmQrUpi() {
        val config = com.example.data.OwnerPayoutConfig()
        assertTrue(config.isConfigured)
        assertEquals("paytmqr28100505010111qrzf79b4h9@paytm", config.upiId)
        val uri = DirectUpiPaymentEngine.buildUpiPayUri(
            upiId = config.upiId,
            payeeName = config.payeeName,
            orderRef = "ASI03TEST001",
            note = "03 Global ASI - Creator Pro",
            amountInr = 499
        )
        assertEquals("paytmqr28100505010111qrzf79b4h9@paytm", uri.getQueryParameter("pa"))
        assertEquals("499.00", uri.getQueryParameter("am"))
    }

    @Test
    fun subscription28DayValidity_remainsActiveUntil28DaysAndRelocksOnExpiry() {
        val baseMillis = 1_760_000_000_000L
        val proof = com.example.data.PaymentProof(
            id = "proof_vip_1",
            itemType = com.example.data.PaymentItemType.VIP_PLAN.wireValue,
            itemKey = com.example.data.SubscriptionTier.SOVEREIGN_VIP.name,
            verificationStatus = com.example.data.PaymentVerificationStatus.AUTO_VERIFIED.wireValue,
            createdAt = com.google.firebase.Timestamp(java.util.Date(baseMillis))
        )

        // Day 0 -> active, 28 days left
        assertTrue(proof.isWithin28DayValidity(baseMillis))
        assertEquals(28, proof.remainingValidityDays(baseMillis))
        val day0 = com.example.data.SubscriptionEntitlementEvaluator.evaluate(listOf(proof), baseMillis)
        assertEquals(com.example.data.SubscriptionTier.SOVEREIGN_VIP, day0.activeVipTier)
        assertEquals(28, day0.activeVipDaysRemaining)
        assertFalse(day0.hasExpiredPaidPlan)

        // Day 27 (+12h) -> active, 1 day left
        val day27 = baseMillis + (27L * com.example.data.PaymentProof.DAY_MILLIS) + (12L * 60L * 60L * 1000L)
        assertTrue(proof.isWithin28DayValidity(day27))
        assertEquals(1, proof.remainingValidityDays(day27))

        // Day 28 exact boundary -> expired & re-locked back to FREE
        val day28 = baseMillis + com.example.data.PaymentProof.VALIDITY_MILLIS
        assertFalse(proof.isWithin28DayValidity(day28))
        assertTrue(proof.isExpiredAfter28Days(day28))
        assertEquals(0, proof.remainingValidityDays(day28))
        val expiredSnap = com.example.data.SubscriptionEntitlementEvaluator.evaluate(listOf(proof), day28)
        assertEquals(com.example.data.SubscriptionTier.FREE, expiredSnap.activeVipTier)
        assertNull(expiredSnap.activeVipDaysRemaining)
        assertTrue(expiredSnap.hasExpiredPaidPlan)
    }

    @Test
    fun isValidNpciUtr_rejectsRepeatingAndSequentialFraudPatterns() {
        assertFalse(DirectUpiPaymentEngine.isValidNpciUtr("121212121212"))
        assertFalse(DirectUpiPaymentEngine.isValidNpciUtr("123123123123"))
        assertFalse(DirectUpiPaymentEngine.isValidNpciUtr("012345678911"))
        assertFalse(DirectUpiPaymentEngine.isValidNpciUtr("998765432100"))
    }

    @Test
    fun monotonicTimeGuard_blocksDeviceClockRollbackBypassOn28DayExpiry() {
        val baseMillis = 1_760_000_000_000L
        val expiredProof = com.example.data.PaymentProof(
            id = "proof_rollback_test",
            itemType = com.example.data.PaymentItemType.VIP_PLAN.wireValue,
            itemKey = com.example.data.SubscriptionTier.SOVEREIGN_VIP.name,
            verificationStatus = com.example.data.PaymentVerificationStatus.AUTO_VERIFIED.wireValue,
            createdAt = com.google.firebase.Timestamp(java.util.Date(baseMillis))
        )

        val day30Millis = baseMillis + (30L * com.example.data.PaymentProof.DAY_MILLIS)
        val rolledBackWallClock = baseMillis + (5L * com.example.data.PaymentProof.DAY_MILLIS)
        val effectiveNow = com.example.util.MonotonicTimeGuard.computeEffectiveNowMillis(
            wallNowMillis = rolledBackWallClock,
            elapsedRealtimeMillis = 65_000L,
            storedMaxWallMillis = day30Millis,
            storedElapsedMillis = 5_000L,
            maxKnownServerMillis = day30Millis
        )

        assertTrue(effectiveNow >= day30Millis + 60_000L)
        val snap = com.example.data.SubscriptionEntitlementEvaluator.evaluate(listOf(expiredProof), effectiveNow)
        assertEquals(com.example.data.SubscriptionTier.FREE, snap.activeVipTier)
        assertTrue(snap.hasExpiredPaidPlan)
    }

    @Test
    fun proTool28DayValidity_expiresAndRelocksUntilRenewed() {
        val baseMillis = 1_760_000_000_000L
        val oldToolProof = com.example.data.PaymentProof(
            id = "proof_tool_old",
            itemType = com.example.data.PaymentItemType.PRO_TOOL.wireValue,
            itemKey = "TOOL_AI_VIDEO_IMAGE_GEN",
            verificationStatus = com.example.data.PaymentVerificationStatus.AUTO_VERIFIED.wireValue,
            createdAt = com.google.firebase.Timestamp(java.util.Date(baseMillis))
        )
        val after29Days = baseMillis + (29L * com.example.data.PaymentProof.DAY_MILLIS)
        val expiredSnap = com.example.data.SubscriptionEntitlementEvaluator.evaluate(listOf(oldToolProof), after29Days)
        assertFalse(expiredSnap.unlockedProToolKeys.contains("TOOL_AI_VIDEO_IMAGE_GEN"))
        assertTrue(expiredSnap.hasExpiredPaidPlan)

        // User pays again on day 29 -> active for fresh 28 days & expired flag clears
        val renewedProof = oldToolProof.copy(
            id = "proof_tool_new",
            createdAt = com.google.firebase.Timestamp(java.util.Date(after29Days))
        )
        val renewedSnap = com.example.data.SubscriptionEntitlementEvaluator.evaluate(
            listOf(oldToolProof, renewedProof),
            after29Days + com.example.data.PaymentProof.DAY_MILLIS
        )
        assertTrue(renewedSnap.unlockedProToolKeys.contains("TOOL_AI_VIDEO_IMAGE_GEN"))
        assertEquals(27, renewedSnap.proToolDaysRemaining["TOOL_AI_VIDEO_IMAGE_GEN"])
        assertFalse(renewedSnap.hasExpiredPaidPlan)
    }

    @Test
    fun approvedProofAnchorsOnApprovalTimeAndLifetimeNeverExpires() {
        val createdMillis = 1_760_000_000_000L
        val approvedMillis = createdMillis + (5L * com.example.data.PaymentProof.DAY_MILLIS)
        val approvedCreator = com.example.data.PaymentProof(
            id = "proof_approved",
            itemType = com.example.data.PaymentItemType.VIP_PLAN.wireValue,
            itemKey = com.example.data.SubscriptionTier.CREATOR_PRO.name,
            verificationStatus = com.example.data.PaymentVerificationStatus.APPROVED.wireValue,
            createdAt = com.google.firebase.Timestamp(java.util.Date(createdMillis)),
            updatedAt = com.google.firebase.Timestamp(java.util.Date(approvedMillis))
        )

        // 28 days after creation is only 23 days after approval -> still active with 5 days left!
        val checkAt28FromCreation = createdMillis + (28L * com.example.data.PaymentProof.DAY_MILLIS)
        assertTrue(approvedCreator.isWithin28DayValidity(checkAt28FromCreation))
        assertEquals(5, approvedCreator.remainingValidityDays(checkAt28FromCreation))

        val lifetime = com.example.data.PaymentProof(
            id = "proof_lifetime",
            itemType = com.example.data.PaymentItemType.VIP_PLAN.wireValue,
            itemKey = com.example.data.SubscriptionTier.LIFETIME_VIP.name,
            verificationStatus = com.example.data.PaymentVerificationStatus.AUTO_VERIFIED.wireValue,
            createdAt = com.google.firebase.Timestamp(java.util.Date(createdMillis))
        )
        val after400Days = createdMillis + (400L * com.example.data.PaymentProof.DAY_MILLIS)
        assertTrue(lifetime.isWithin28DayValidity(after400Days))
        assertFalse(lifetime.isExpiredAfter28Days(after400Days))
        assertEquals(Int.MAX_VALUE, lifetime.remainingValidityDays(after400Days))
    }

    @Test
    fun userProfileIdGenerator_producesDeterministicEightDigitIdsForUid() {
        val id1 = com.example.data.UserProfileIdGenerator.forUid("firebase_uid_alpha_123")
        val id1Repeat = com.example.data.UserProfileIdGenerator.forUid("firebase_uid_alpha_123")
        val id2 = com.example.data.UserProfileIdGenerator.forUid("firebase_uid_beta_456")

        assertTrue(id1.matches(Regex("^ASI03-[0-9]{8}$")))
        assertEquals(id1, id1Repeat)
        assertTrue(id2.matches(Regex("^ASI03-[0-9]{8}$")))
        assertFalse(id1 == id2)
        assertEquals("", com.example.data.UserProfileIdGenerator.forUid(null))
        assertEquals("", com.example.data.UserProfileIdGenerator.forUid("   "))
    }

    @Test
    fun ownerPayoutConfig_tracksPaytmMidAndGatewayReadiness() {
        val defaultConfig = com.example.data.OwnerPayoutConfig()
        assertEquals("sIuiDe59923479807212", defaultConfig.paytmMid)
        assertFalse(defaultConfig.isPaytmGatewayReady)

        val liveConfig = defaultConfig.copy(paytmGatewayUrl = "https://asi03-paytm-gateway-xyz.a.run.app")
        assertTrue(liveConfig.isPaytmGatewayReady)

        val insecureConfig = defaultConfig.copy(paytmGatewayUrl = "http://insecure.example.com")
        assertFalse(insecureConfig.isPaytmGatewayReady)
    }

    @Test
    fun paytmGatewayClient_parsesHealthInitiateAndVerifyResponses() {
        val health = PaytmGatewayClient.parseHealthResponse(
            """{"ok":true,"mid":"sIuiDe59923479807212","env":"PROD","merchantKeyConfigured":true}"""
        )
        assertTrue(health.ok)
        assertTrue(health.merchantKeyConfigured)
        assertEquals("sIuiDe59923479807212", health.mid)

        val initRes = PaytmGatewayClient.parseInitiateResponse(
            """{"ok":true,"mid":"sIuiDe59923479807212","orderId":"ASI03PG123","txnToken":"tok_abc","amountInr":999,"checkoutPageUrl":"https://pay.example.com/checkout"}"""
        )
        assertTrue(initRes.ok)
        assertEquals("ASI03PG123", initRes.orderId)
        assertEquals(999, initRes.amountInr)

        val verifyRes = PaytmGatewayClient.parseVerifyResponse(
            """{"ok":true,"unlocked":true,"verificationStatus":"APPROVED","txnId":"20261209001","message":"Payment Verified by Paytm! VIP unlocked automatically."}"""
        )
        assertTrue(verifyRes.ok)
        assertTrue(verifyRes.unlocked)
        assertEquals("APPROVED", verifyRes.verificationStatus)
        assertEquals("20261209001", verifyRes.txnId)
    }
}
