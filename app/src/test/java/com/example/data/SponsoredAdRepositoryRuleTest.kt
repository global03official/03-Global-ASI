package com.example.data

import com.example.base.FirestoreEmulatorTestBase
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID
import kotlin.test.assertFailsWith

class SponsoredAdRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun createAd_validPaidPackages_createsDocumentAndObservesLive(): Unit = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = SponsoredAdRepository(firestore, auth)
        val uniqueId = "ad_${UUID.randomUUID().toString().replace("-", "").take(12)}"

        val createResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.createAd(
                advertiserName = "Metro Shopping Mall",
                category = AdCategory.SHOPPING_MALL,
                headline = "Weekend Electronics Sale 40% Off",
                description = "Flat discounts across all fashion & electronics outlets this weekend.",
                actionUrl = "https://example.com/metro-mall",
                ctaLabel = "Visit Mall",
                packageTier = AdPackageTier.STARTER_24H,
                playOrderId = "GPA.1111-2222-3333-44444",
                customAdId = uniqueId
            )
        }
        assertTrue("Expected createAd to succeed: ${createResult.exceptionOrNull()}", createResult.isSuccess)
        assertEquals(uniqueId, createResult.getOrThrow())

        val activeAds = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeActiveAds().first { list -> list.any { it.id == uniqueId } }
        }
        assertTrue(activeAds.any { it.id == uniqueId && it.userId == aliceUid })

        val myAds = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeMyAds(aliceUid).first { list -> list.any { it.id == uniqueId } }
        }
        assertTrue(myAds.any { it.id == uniqueId })

        withTimeout(DEFAULT_TIMEOUT_MS) { repository.deleteAd(uniqueId) }
    }

    @Test
    fun createAd_nonFounderRequestingFounderShowcase_failsWithPermissionDenied(): Unit = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repository = SponsoredAdRepository(firestore, auth)
        val uniqueId = "ad_${UUID.randomUUID().toString().replace("-", "").take(12)}"

        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.createAd(
                advertiserName = "Unauthorized Free Ad",
                category = AdCategory.BUSINESS_SHOP,
                headline = "Trying Free Showcase",
                description = "Regular user trying to bypass paid tier.",
                actionUrl = "https://example.com",
                ctaLabel = "Visit",
                packageTier = AdPackageTier.FOUNDER_SHOWCASE,
                playOrderId = "BYPASS",
                customAdId = uniqueId
            )
        }
        assertTrue(result.isFailure)
        val firestoreEx = checkNotNull(result.exceptionOrNull()?.unwrapFirestoreException())
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx.code)
    }

    @Test
    fun recordAdClick_viewerIncrementsByOne_crossUserEditAndDeleteDenied(): Unit = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val aliceRepo = SponsoredAdRepository(firestore, auth)
        val uniqueId = "ad_${UUID.randomUUID().toString().replace("-", "").take(12)}"

        val createResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.createAd(
                advertiserName = "CarePlus Medical Clinic",
                category = AdCategory.MEDICAL,
                headline = "24x7 Health Checkup Camp",
                description = "Full body diagnostic package at 30% discount.",
                actionUrl = "https://example.com/careplus",
                ctaLabel = "Book Now",
                packageTier = AdPackageTier.CREATOR_7D,
                playOrderId = "GPA.9999-8888-7777-66666",
                customAdId = uniqueId
            )
        }
        assertTrue(createResult.isSuccess)

        // Viewer Bob records a legitimate click (+1) and impression (+1)
        signInTestUser(BOB_EMAIL)
        val bobRepo = SponsoredAdRepository(firestore, auth)
        val clickResult = withTimeout(DEFAULT_TIMEOUT_MS) { bobRepo.recordAdClick(uniqueId) }
        assertTrue("Expected click increment to succeed: ${clickResult.exceptionOrNull()}", clickResult.isSuccess)
        val impressionResult = withTimeout(DEFAULT_TIMEOUT_MS) { bobRepo.recordAdImpression(uniqueId) }
        assertTrue("Expected impression increment to succeed: ${impressionResult.exceptionOrNull()}", impressionResult.isSuccess)

        // Bob CANNOT edit Alice's headline or pause or delete her ad
        val editResult = withTimeout(DEFAULT_TIMEOUT_MS) { bobRepo.setAdStatus(uniqueId, isActive = false) }
        assertTrue(editResult.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            editResult.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        val deleteResult = withTimeout(DEFAULT_TIMEOUT_MS) { bobRepo.deleteAd(uniqueId) }
        assertTrue(deleteResult.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            deleteResult.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        // Clean up as owner Alice
        signInTestUser(ALICE_EMAIL)
        assertTrue(withTimeout(DEFAULT_TIMEOUT_MS) { aliceRepo.deleteAd(uniqueId) }.isSuccess)
    }

    @Test
    fun observeActiveAds_unauthenticatedUser_failsWithPermissionDenied(): Unit = runBlocking {
        auth.signOut()
        val repository = SponsoredAdRepository(firestore, auth)

        val exception = assertFailsWith<Exception> {
            withTimeout(FLOW_TIMEOUT_MS) { repository.observeActiveAds().first() }
        }
        val firestoreEx = checkNotNull(exception.unwrapFirestoreException()) {
            "Expected nested FirebaseFirestoreException, got $exception"
        }
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx.code)
    }

    private companion object {
        const val ALICE_EMAIL = "alice.ad@test.com"
        const val BOB_EMAIL = "bob.viewer@test.com"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
