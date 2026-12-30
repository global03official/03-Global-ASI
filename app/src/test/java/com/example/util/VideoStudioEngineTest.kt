package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.components.videostudio.VideoClipItem
import com.example.components.videostudio.VideoProjectState
import com.example.components.videostudio.VideoTextLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VideoStudioEngineTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun buildDemoClip_createsValidClipAndThumbnails() {
        val clip = VideoStudioEngine.buildDemoClip("Welcome3D", 10_000L)
        assertEquals(10_000L, clip.rawDurationMs)
        assertEquals(0L, clip.trimStartMs)
        assertEquals(10_000L, clip.trimEndMs)
        assertEquals(10_000L, clip.effectiveDurationMs)
        assertEquals(4, clip.thumbnails.size)
    }

    @Test
    fun resolveExportDimensions_alwaysReturns16AlignedDimensions() {
        val ratios = listOf("16:9", "1:1", "4:5", "3:4", "9:16")
        for (ratio in ratios) {
            for (is1080p in listOf(false, true)) {
                val (w, h) = VideoStudioEngine.resolveExportDimensions(ratio, is1080p)
                assertTrue("Width $w not aligned for $ratio", w >= 320 && w % 16 == 0)
                assertTrue("Height $h not aligned for $ratio", h >= 320 && h % 16 == 0)
            }
        }
    }

    @Test
    fun renderFrameAtTimelineMs_rendersFilteredAndCroppedDemoClip() {
        val clip = VideoStudioEngine.buildDemoClip("Cyberpunk", 6_000L).copy(
            rotationDeg = 90,
            cropRatio = "1:1"
        )
        val project = VideoProjectState(
            clips = listOf(clip),
            filterId = "style_01",
            filterIntensity = 0.8f,
            textLayers = listOf(
                VideoTextLayer(
                    id = "txt1",
                    text = "03 PRO STUDIO",
                    colorArgb = Color.WHITE
                )
            )
        )
        val frame = VideoStudioEngine.renderFrameAtTimelineMs(
            context = context,
            project = project,
            timelineMs = 1_500L,
            targetW = 320,
            targetH = 320,
            exactVideoFrames = true
        )
        assertTrue(frame.width > 0 && frame.height > 0)
    }

    @Test
    fun renderFrameAtTimelineMs_appliesOverlaysEvenWhenClipsEmpty() {
        val plain = VideoStudioEngine.renderFrameAtTimelineMs(
            context = context,
            project = VideoProjectState(clips = emptyList()),
            timelineMs = 1_000L,
            targetW = 240,
            targetH = 320
        )
        val edited = VideoStudioEngine.renderFrameAtTimelineMs(
            context = context,
            project = VideoProjectState(
                clips = emptyList(),
                filterId = "dark",
                filterIntensity = 1.0f,
                bgRatio = "16:9",
                textLayers = listOf(
                    VideoTextLayer(
                        id = "overlay_1",
                        text = "03 EDIT TEST",
                        colorArgb = Color.YELLOW,
                        fontSizeSp = 32f
                    )
                )
            ),
            timelineMs = 1_000L,
            targetW = 240,
            targetH = 320
        )
        assertEquals(240, plain.width)
        assertEquals(320, plain.height)
        assertTrue(
            "Empty-clip edit pipeline must run BG aspect transform and overlays (got ${edited.width}x${edited.height})",
            edited.width > edited.height
        )
    }

    @Test
    fun renderFrameAtTimelineMs_rendersPhotoClipWithKenBurns() {
        val photo = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.CYAN)
        }
        val photoClip = VideoClipItem(
            id = "photo_1",
            title = "Photo",
            isPhotoClip = true,
            photoBitmap = photo,
            rawDurationMs = 5_000L,
            trimStartMs = 0L,
            trimEndMs = 5_000L
        )
        val frame = VideoStudioEngine.renderFrameAtTimelineMs(
            context = context,
            project = VideoProjectState(clips = listOf(photoClip)),
            timelineMs = 2_500L,
            targetW = 300,
            targetH = 300,
            exactVideoFrames = true
        )
        assertEquals(300, frame.width)
        assertEquals(300, frame.height)
    }

    @Test
    fun renderFrameAtTimelineMs_realUriClipNeverFallsBackToWelcome3D() {
        val thumbRed = Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.RED)
        }
        val thumbGreen = Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.GREEN)
        }
        val clip1 = VideoClipItem(
            id = "real_video_1",
            title = "Clip 1",
            uri = Uri.parse("file:///nonexistent_video_1.mp4"),
            rawDurationMs = 15_000L,
            trimStartMs = 0L,
            trimEndMs = 15_000L,
            thumbnails = listOf(thumbRed, thumbRed)
        )
        val clip2 = VideoClipItem(
            id = "real_video_2",
            title = "Clip 2",
            uri = Uri.parse("file:///nonexistent_video_2.mp4"),
            rawDurationMs = 18_500L,
            trimStartMs = 0L,
            trimEndMs = 18_500L,
            thumbnails = listOf(thumbGreen, thumbGreen)
        )
        val project = VideoProjectState(clips = listOf(clip1, clip2))

        val frameClip1 = VideoStudioEngine.renderFrameAtTimelineMs(
            context = context,
            project = project,
            timelineMs = 11_700L,
            targetW = 240,
            targetH = 320,
            bypassFiltersAndAdjust = true,
            exactVideoFrames = false
        )
        val centerClip1 = frameClip1.getPixel(frameClip1.width / 2, frameClip1.height / 2)
        assertEquals(Color.RED, centerClip1)

        val frameClip2 = VideoStudioEngine.renderFrameAtTimelineMs(
            context = context,
            project = project,
            timelineMs = 20_000L,
            targetW = 240,
            targetH = 320,
            bypassFiltersAndAdjust = true,
            exactVideoFrames = false
        )
        val centerClip2 = frameClip2.getPixel(frameClip2.width / 2, frameClip2.height / 2)
        assertEquals(Color.GREEN, centerClip2)
    }

    @Test
    fun renderFrameAtTimelineMs_realUriClipWithoutThumbnailsRendersBlackNotWelcome3D() {
        val clip = VideoClipItem(
            id = "real_video_no_thumbs",
            title = "Clip Empty",
            uri = Uri.parse("file:///nonexistent_video_empty.mp4"),
            rawDurationMs = 10_000L,
            trimStartMs = 0L,
            trimEndMs = 10_000L,
            thumbnails = emptyList()
        )
        val frame = VideoStudioEngine.renderFrameAtTimelineMs(
            context = context,
            project = VideoProjectState(clips = listOf(clip)),
            timelineMs = 2_000L,
            targetW = 200,
            targetH = 260,
            bypassFiltersAndAdjust = true
        )
        assertEquals(Color.BLACK, frame.getPixel(frame.width / 2, frame.height / 2))
    }
}
