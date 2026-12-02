package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MasterToolsEngineTest {

    @Test
    fun synthesizeAiArtworkBitmap_respectsAspectRatiosAndDimensions() {
        val square = MasterToolsEngine.synthesizeAiArtworkBitmap("Cyber City 03", "Cyberpunk 03", "1:1")
        assertEquals(1024, square.width)
        assertEquals(1024, square.height)

        val wide = MasterToolsEngine.synthesizeAiArtworkBitmap("Ocean Sunset", "Sunset Realism", "16:9")
        assertEquals(1280, wide.width)
        assertEquals(720, wide.height)

        val portrait = MasterToolsEngine.synthesizeAiArtworkBitmap("Space Galaxy", "Anime Neon", "9:16")
        assertEquals(720, portrait.width)
        assertEquals(1280, portrait.height)
    }

    @Test
    fun generateAiVideoStoryboard_buildsCompleteTimedScenes() {
        val sb = MasterToolsEngine.generateAiVideoStoryboard("AI Productivity", "Reels / Shorts (9:16)", 30, "Hinglish")
        assertEquals(3, sb.scenes.size)
        assertEquals("30s", sb.durationLabel)
        assertTrue(sb.hashtags.contains("#03MasterTools"))
    }

    @Test
    fun generateMasterPrompt_outputsMasterAndNegativePrompts() {
        val res = MasterToolsEngine.generateMasterPrompt("AI Image", "Golden Lotus Temple", "8K Photorealistic", true)
        assertTrue(res.masterPrompt.contains("Golden Lotus Temple"))
        assertTrue(res.negativePrompt.isNotBlank())
        assertTrue(res.executionParams.contains("AI Image"))
    }

    @Test
    fun renderGraphicDesignBitmap_rendersExpectedTemplateSizes() {
        val thumb = MasterToolsEngine.renderGraphicDesignBitmap(
            templateType = "YouTube Thumbnail",
            headline = "03 MASTER TOOLS",
            subheadline = "25+ AI Tools",
            brandTag = "03 ASI",
            paletteName = "Crimson Red & Gold",
            showShapes = true
        )
        assertEquals(1280, thumb.width)
        assertEquals(720, thumb.height)
    }

    @Test
    fun generateAiCodeSolution_supportsMultipleLanguages() {
        val kt = MasterToolsEngine.generateAiCodeSolution("Kotlin (Compose)", "Order Card")
        assertTrue(kt.code.contains("@androidx.compose.runtime.Composable"))
        assertEquals("MasterFeatureCard.kt", kt.fileName)

        val py = MasterToolsEngine.generateAiCodeSolution("Python", "Task Runner")
        assertTrue(py.code.contains("def run_workflow"))

        val sql = MasterToolsEngine.generateAiCodeSolution("SQL", "Receipts Table")
        assertTrue(sql.code.contains("CREATE TABLE"))
    }
}
