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
}
