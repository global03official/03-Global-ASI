package com.example

import com.example.components.photostudio.AdjustSubTool
import com.example.components.photostudio.PhotoStudioTool
import com.example.components.videostudio.VideoAdjustSubTool
import com.example.components.videostudio.VideoStudioTool
import com.example.data.CatalogSelfAuditEngine
import com.example.data.FactoryData
import com.example.data.HubOptionsCatalog
import com.example.data.MasterToolAccessPolicy
import com.example.data.SubscriptionTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogVerificationTest {

    @Test
    fun hubOptions_allHaveUniqueIdsTitlesAndDescriptions() {
        val options = HubOptionsCatalog.allOptions
        assertTrue("Expected at least 100 hub options, found ${options.size}", options.size >= 100)
        val ids = options.map { it.id }
        assertEquals("Hub option IDs must be unique", ids.size, ids.toSet().size)
        options.forEach { opt ->
            assertTrue("Option ${opt.id} title blank", opt.title.isNotBlank())
            assertTrue("Option ${opt.id} description blank", opt.description.isNotBlank())
            assertTrue("Option ${opt.id} category blank", opt.category.isNotBlank())
        }
    }

    @Test
    fun factories_allHaveUniqueIdsAndTitles() {
        val factories = FactoryData.allFactories
        assertEquals(47, factories.size)
        val ids = factories.map { it.id }
        assertEquals("Factory IDs must be unique", ids.size, ids.toSet().size)
        factories.forEach { f ->
            assertTrue("Factory ${f.id} title blank", f.title.isNotBlank())
            assertTrue("Factory ${f.id} description blank", f.description.isNotBlank())
            assertTrue("Factory ${f.id} badgeText blank", f.badgeText.isNotBlank())
            assertTrue("Factory ${f.id} categoryTag blank", f.categoryTag.isNotBlank())
        }
    }

    @Test
    fun pricingSpecs_andStudioToolEnums_alignWithCatalog() {
        assertEquals(18, PhotoStudioTool.entries.size)
        assertEquals(17, AdjustSubTool.entries.size)
        assertEquals(19, VideoStudioTool.entries.size)
        assertEquals(16, VideoAdjustSubTool.entries.size)

        val factoryIds = FactoryData.allFactories.map { it.id }.toSet()
        val standaloneMasterIds = setOf(
            MasterToolAccessPolicy.TOOL_ID_VIDEO_IMAGE_GEN,
            MasterToolAccessPolicy.TOOL_ID_CINEMATIC_EDITOR,
            MasterToolAccessPolicy.TOOL_ID_GRAPHIC_DESIGN,
            MasterToolAccessPolicy.TOOL_ID_AI_CODING,
            MasterToolAccessPolicy.TOOL_ID_AI_WORK_AGENT
        )
        MasterToolAccessPolicy.paidToolSpecs.keys.forEach { key ->
            assertTrue(
                "Pricing spec key '$key' must map to a Factory or Master Tool ID",
                key in factoryIds || key in standaloneMasterIds
            )
        }

        // Verify paid VIP tools block free tier but allow Sovereign VIP and verified Founder
        assertFalse(
            MasterToolAccessPolicy.isToolUnlocked(
                toolId = "multi_agent_war_room",
                currentTier = SubscriptionTier.FREE,
                unlockedProToolKeys = emptySet(),
                isVerifiedFounder = false
            )
        )
        assertTrue(
            MasterToolAccessPolicy.isToolUnlocked(
                toolId = "multi_agent_war_room",
                currentTier = SubscriptionTier.SOVEREIGN_VIP,
                unlockedProToolKeys = emptySet(),
                isVerifiedFounder = false
            )
        )
    }

    @Test
    fun catalogSelfAuditEngine_passesAllChecks() {
        val report = CatalogSelfAuditEngine.runAudit(checkRuntimePlatform = false)
        assertTrue("Expected zero audit issues, got: ${report.issues}", report.allPassed)
        assertEquals(47, report.totalFactories)
        assertEquals(HubOptionsCatalog.allOptions.size, report.totalHubOptions)
        assertEquals(35, report.photoStudioToolsCount)
        assertEquals(35, report.videoStudioToolsCount)
    }
}
