package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MasterToolPricingTest {

    @Test
    fun exactPricesAndTiersMatchFounderRequirements() {
        val videoImageSpec = MasterToolAccessPolicy.specForTool(MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN)
        assertNotNull(videoImageSpec)
        assertEquals(499, videoImageSpec!!.priceInr)
        assertEquals("Creator Pro", videoImageSpec.tierLabel)

        val editorSpec = MasterToolAccessPolicy.specForTool(MasterToolAccessPolicy.TOOL_ID_CINEMATIC_EDITOR)
        assertNotNull(editorSpec)
        assertEquals(299, editorSpec!!.priceInr)
        assertEquals("Creator Pro", editorSpec.tierLabel)

        val graphicSpec = MasterToolAccessPolicy.specForTool(MasterToolAccessPolicy.TOOL_ID_GRAPHIC_DESIGN)
        assertNotNull(graphicSpec)
        assertEquals(699, graphicSpec!!.priceInr)
        assertEquals("Creator Pro", graphicSpec.tierLabel)

        val codingSpec = MasterToolAccessPolicy.specForTool(MasterToolAccessPolicy.TOOL_ID_AI_CODING)
        assertNotNull(codingSpec)
        assertEquals(599, codingSpec!!.priceInr)
        assertEquals("Agent Pro", codingSpec.tierLabel)
        assertEquals(999, codingSpec.upgradeVipPriceInr)

        assertNull(MasterToolAccessPolicy.specForTool("ai_prompt_generator"))
        assertNull(MasterToolAccessPolicy.specForTool("smart_ai_assistant"))
    }

    @Test
    fun accessPolicyEnforcesLocksAndUnlocksProperly() {
        // Free user cannot access the 4 paid tools, can access free tools
        assertFalse(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN, SubscriptionTier.FREE, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_CINEMATIC_EDITOR, SubscriptionTier.FREE, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_GRAPHIC_DESIGN, SubscriptionTier.FREE, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_AI_CODING, SubscriptionTier.FREE, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("ai_prompt_generator", SubscriptionTier.FREE, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("smart_ai_assistant", SubscriptionTier.FREE, emptySet(), false))

        // Creator Pro (₹299) unlocks Editor, does not bypass ₹499 / ₹699 / ₹599 tools
        assertTrue(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_CINEMATIC_EDITOR, SubscriptionTier.CREATOR_PRO, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN, SubscriptionTier.CREATOR_PRO, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_GRAPHIC_DESIGN, SubscriptionTier.CREATOR_PRO, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_AI_CODING, SubscriptionTier.CREATOR_PRO, emptySet(), false))

        // Individual ₹499 / ₹699 tool pass unlocks only that tool
        assertTrue(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN, SubscriptionTier.FREE, setOf("TOOL_AI_VIDEO_IMAGE_GEN"), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_GRAPHIC_DESIGN, SubscriptionTier.FREE, setOf("TOOL_AI_VIDEO_IMAGE_GEN"), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_GRAPHIC_DESIGN, SubscriptionTier.FREE, setOf("TOOL_AI_GRAPHIC_DESIGN"), false))

        // Agent Pro (₹599) unlocks 03 Ai Coding
        assertTrue(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_AI_CODING, SubscriptionTier.AGENT_PRO, emptySet(), false))

        // Sovereign VIP (₹999) unlocks ALL 4 paid tools
        assertTrue(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN, SubscriptionTier.SOVEREIGN_VIP, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_CINEMATIC_EDITOR, SubscriptionTier.SOVEREIGN_VIP, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_GRAPHIC_DESIGN, SubscriptionTier.SOVEREIGN_VIP, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_AI_CODING, SubscriptionTier.SOVEREIGN_VIP, emptySet(), false))

        // Verified Founder always unlocked
        assertTrue(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_GRAPHIC_DESIGN, SubscriptionTier.FREE, emptySet(), true))
    }

    @Test
    fun expandedAppWideVipGatingRespectsTiersAndKeepsBharatUtilitiesFree() {
        // Free Bharat daily utilities remain free
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("qr_utility_studio", SubscriptionTier.FREE, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("photo_to_pdf_factory", SubscriptionTier.FREE, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("upi_link_scam_shield", SubscriptionTier.FREE, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("bharat_translator_factory", SubscriptionTier.FREE, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("student_exam_tutor", SubscriptionTier.FREE, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("bharat_agri_kisan", SubscriptionTier.FREE, emptySet(), false))

        // Photo Studio & Video Studio are FREE; Reels Viral Kit & AES Vault lock on FREE, unlock on Creator Pro ₹299
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("photo_studio", SubscriptionTier.FREE, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("video_studio", SubscriptionTier.FREE, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked("creator_viral_factory", SubscriptionTier.FREE, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked("encrypted_secret_vault", SubscriptionTier.FREE, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("creator_viral_factory", SubscriptionTier.CREATOR_PRO, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("encrypted_secret_vault", SubscriptionTier.CREATOR_PRO, emptySet(), false))

        // Work Agent, MSME Launchpad, AutoCoder lock on Creator Pro, unlock on Agent Pro ₹599
        assertFalse(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_AI_WORK_AGENT, SubscriptionTier.CREATOR_PRO, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked("startup_msme_launchpad", SubscriptionTier.CREATOR_PRO, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked("autocoder_saas", SubscriptionTier.CREATOR_PRO, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_AI_WORK_AGENT, SubscriptionTier.AGENT_PRO, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("startup_msme_launchpad", SubscriptionTier.AGENT_PRO, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("autocoder_saas", SubscriptionTier.AGENT_PRO, emptySet(), false))

        // Sovereign Labs lock on Agent Pro, unlock on Sovereign VIP ₹999
        assertFalse(MasterToolAccessPolicy.isToolUnlocked("quantum_intelligence", SubscriptionTier.AGENT_PRO, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked("supreme_legal_arbiter", SubscriptionTier.AGENT_PRO, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked("market_oracle_factory", SubscriptionTier.AGENT_PRO, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("quantum_intelligence", SubscriptionTier.SOVEREIGN_VIP, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("supreme_legal_arbiter", SubscriptionTier.SOVEREIGN_VIP, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("market_oracle_factory", SubscriptionTier.SOVEREIGN_VIP, emptySet(), false))
    }

    @Test
    fun allVipCommandPanelsLockOnFreeAndRelockAfter28Days() {
        val sovereignPanelTools = listOf(
            "multi_agent_war_room",
            "satellite_defense_grid",
            "quantum_bci_mind_uplink",
            "climate_geoengineering_radar",
            "quantum_intelligence",
            "sovereign_financial",
            "truthlens_pro",
            "truthlens_lie"
        )
        sovereignPanelTools.forEach { toolId ->
            assertNotNull("Spec must exist for $toolId", MasterToolAccessPolicy.specForTool(toolId))
            assertFalse("$toolId must lock on FREE", MasterToolAccessPolicy.isToolUnlocked(toolId, SubscriptionTier.FREE, emptySet(), false))
            assertFalse("$toolId must lock on AGENT_PRO", MasterToolAccessPolicy.isToolUnlocked(toolId, SubscriptionTier.AGENT_PRO, emptySet(), false))
            assertTrue("$toolId unlocks on SOVEREIGN_VIP", MasterToolAccessPolicy.isToolUnlocked(toolId, SubscriptionTier.SOVEREIGN_VIP, emptySet(), false))
        }

        // Biometric Vault locks on FREE, unlocks on CREATOR_PRO; Mission Dispatcher locks on CREATOR_PRO, unlocks on AGENT_PRO
        assertFalse(MasterToolAccessPolicy.isToolUnlocked("encrypted_secret_vault", SubscriptionTier.FREE, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked("encrypted_secret_vault", SubscriptionTier.CREATOR_PRO, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_AI_WORK_AGENT, SubscriptionTier.CREATOR_PRO, emptySet(), false))
        assertTrue(MasterToolAccessPolicy.isToolUnlocked(MasterToolAccessPolicy.TOOL_ID_AI_WORK_AGENT, SubscriptionTier.AGENT_PRO, emptySet(), false))

        // Proof-driven 28-day expiry re-locks VIP command panels cleanly
        val paidAt = 1_700_000_000_000L
        val ts = com.google.firebase.Timestamp(java.util.Date(paidAt))
        val proof = PaymentProof(
            id = "proof_vip_1",
            userId = "user_1",
            itemType = PaymentItemType.VIP_PLAN.wireValue,
            itemKey = SubscriptionTier.SOVEREIGN_VIP.name,
            verificationStatus = PaymentVerificationStatus.AUTO_VERIFIED.wireValue,
            createdAt = ts,
            updatedAt = ts
        )
        val day27 = paidAt + (27L * 24L * 60L * 60L * 1000L)
        val day28 = paidAt + PaymentProof.VALIDITY_MILLIS
        assertTrue(proof.isWithin28DayValidity(day27))
        assertFalse(proof.isWithin28DayValidity(day28))
        assertTrue(proof.isExpiredAfter28Days(day28))
        val effectiveTierDay28 = if (proof.isWithin28DayValidity(day28)) SubscriptionTier.SOVEREIGN_VIP else SubscriptionTier.FREE
        assertFalse(MasterToolAccessPolicy.isToolUnlocked("multi_agent_war_room", effectiveTierDay28, emptySet(), false))
        assertFalse(MasterToolAccessPolicy.isToolUnlocked("sovereign_financial", effectiveTierDay28, emptySet(), false))
    }
}
