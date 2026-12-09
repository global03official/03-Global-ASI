package com.example.components.videostudio

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.components.photostudio.PhotoFilterSpec
import com.example.util.PhotoAdjustments

/**
 * All 19 main toolbar tools in Video Studio
 */
enum class VideoStudioTool(val id: String, val label: String, val icon: ImageVector) {
    TRIM("trim", "TRIM", Icons.Default.ContentCut),
    DELETE("delete", "DELETE", Icons.Default.Delete),
    MUSIC("music", "MUSIC", Icons.Default.MusicNote),
    FILTER("filter", "FILTER", Icons.Default.FilterTiltShift),
    EFFECT("effect", "EFFECT", Icons.Default.AutoFixHigh),
    TEXT("text", "TEXT", Icons.Default.Title),
    STICKER("sticker", "STICKER", Icons.Default.SentimentSatisfiedAlt),
    PIP("pip", "PIP", Icons.Default.PictureInPictureAlt),
    TEMPLATE("template", "TEMPLATE", Icons.Default.MovieFilter),
    SPEED("speed", "SPEED", Icons.Default.Speed),
    ENHANCE("enhance", "ENHANCE", Icons.Default.Hd),
    CAPTIONS("captions", "CAPTIONS", Icons.Default.ClosedCaption),
    BG("bg", "BG", Icons.Default.Texture),
    AI_TRIM("ai_trim", "AI TRIM", Icons.Default.AutoAwesome),
    RECORD("record", "RECORD", Icons.Default.Mic),
    VOLUME("volume", "VOLUME", Icons.AutoMirrored.Filled.VolumeUp),
    ROTATE("rotate", "ROTATE", Icons.AutoMirrored.Filled.RotateRight),
    FLIP("flip", "FLIP", Icons.Default.Flip),
    CROP("crop", "CROP", Icons.Default.Crop)
}

/**
 * All 16 Adjust sub-tools visible in the Video Studio ADJUST screenshots (in exact order)
 */
enum class VideoAdjustSubTool(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val min: Float = -1f,
    val max: Float = 1f
) {
    AUTO("auto", "AUTO", Icons.Default.AutoFixHigh, 0f, 1f),
    LIGHTNESS("lightness", "LIGHTNESS", Icons.Default.WbSunny, -1f, 1f),
    CONTRAST("contrast", "CONTRAST", Icons.Default.Contrast, -1f, 1f),
    WARMTH("warmth", "WARMTH", Icons.Default.Thermostat, -1f, 1f),
    TINT("tint", "TINT", Icons.Default.Waves, -1f, 1f),
    SATURATION("saturation", "SATURATION", Icons.Default.WaterDrop, -1f, 1f),
    CURVE("curve", "CURVE", Icons.Default.ShowChart, -1f, 1f),
    HSL("hsl", "HSL", Icons.Default.Palette, -1f, 1f),
    FADE("fade", "FADE", Icons.Default.Cloud, 0f, 1f),
    HIGHLIGHT("highlight", "HIGHLIGHT", Icons.Default.Flare, -1f, 1f),
    SHADOW("shadow", "SHADOW", Icons.Default.Brightness4, -1f, 1f),
    COLOR("color", "COLOR", Icons.Default.FormatColorFill, 0f, 1f),
    HUE("hue", "HUE", Icons.Default.ColorLens, -1f, 1f),
    VIGNETTE("vignette", "VIGNETTE", Icons.Default.Vignette, 0f, 1f),
    SHARPEN("sharpen", "SHARPEN", Icons.Default.ChangeHistory, 0f, 1f),
    GRAIN("grain", "GRAIN", Icons.Default.Grain, 0f, 1f)
}

data class VideoFilterEntry(
    val spec: PhotoFilterSpec,
    val tagColor: Long
)

object VideoFilterCatalog {
    val allFilters: List<VideoFilterEntry> = listOf(
        VideoFilterEntry(PhotoFilterSpec("original", "ORIGINAL", "Base"), 0xFF18181B),
        VideoFilterEntry(PhotoFilterSpec("bright", "BRIGHT", "Base", saturation = 1.15f, contrast = 1.08f, brightness = 0.14f), 0xFF18181B),
        VideoFilterEntry(PhotoFilterSpec("story", "STORY", "Base", saturation = 0.92f, contrast = 1.12f, warmth = 0.15f, fade = 0.12f), 0xFF18181B),
        VideoFilterEntry(PhotoFilterSpec("natural", "NATURAL", "Base", saturation = 1.08f, contrast = 1.05f, brightness = 0.04f), 0xFF18181B),
        VideoFilterEntry(PhotoFilterSpec("warm", "WARM", "Base", saturation = 1.1f, contrast = 1.04f, warmth = 0.35f), 0xFF18181B),
        VideoFilterEntry(PhotoFilterSpec("dark", "DARK", "Base", saturation = 0f, contrast = 1.32f, brightness = -0.05f), 0xFF18181B),
        VideoFilterEntry(PhotoFilterSpec("dew", "DEW", "Base", saturation = 1.05f, contrast = 0.96f, brightness = 0.08f, warmth = -0.15f), 0xFF18181B),
        VideoFilterEntry(PhotoFilterSpec("pink", "PINK", "Base", saturation = 1.12f, contrast = 1.02f, tint = 0.38f, brightness = 0.06f), 0xFF18181B),
        VideoFilterEntry(PhotoFilterSpec("ginkgo", "GINKGO", "Base", saturation = 1.25f, contrast = 1.1f, warmth = 0.42f, brightness = 0.05f), 0xFF18181B),
        VideoFilterEntry(PhotoFilterSpec("vintage", "VINTAGE", "Base", saturation = 0.78f, contrast = 1.14f, warmth = 0.3f, grain = 0.2f, fade = 0.16f), 0xFF18181B),
        VideoFilterEntry(PhotoFilterSpec("memo", "MEMO", "Base", saturation = 0f, contrast = 1.18f, grain = 0.25f), 0xFF18181B),

        // URBAN-01..05 (Magenta/Pink tag bar)
        VideoFilterEntry(PhotoFilterSpec("urban_01", "URBAN-01", "Urban", saturation = 1.2f, contrast = 1.16f, warmth = -0.18f, tint = 0.14f), 0xFFC054A3),
        VideoFilterEntry(PhotoFilterSpec("urban_02", "URBAN-02", "Urban", saturation = 1.05f, contrast = 1.22f, warmth = 0.18f, fade = 0.1f), 0xFFC054A3),
        VideoFilterEntry(PhotoFilterSpec("urban_03", "URBAN-03", "Urban", saturation = 1.18f, contrast = 1.2f, warmth = -0.24f, tint = -0.08f), 0xFFC054A3),
        VideoFilterEntry(PhotoFilterSpec("urban_04", "URBAN-04", "Urban", saturation = 0.88f, contrast = 1.28f, tint = 0.26f, vignette = 0.25f), 0xFFC054A3),
        VideoFilterEntry(PhotoFilterSpec("urban_05", "URBAN-05", "Urban", saturation = 1.15f, contrast = 1.18f, warmth = -0.28f, brightness = 0.04f), 0xFFC054A3),

        // VINTAGE-01..06 (Warm Amber/Orange tag bar)
        VideoFilterEntry(PhotoFilterSpec("vintage_01", "VINTAGE-01", "Vintage", saturation = 0.82f, contrast = 1.14f, warmth = 0.26f, fade = 0.18f), 0xFFD99546),
        VideoFilterEntry(PhotoFilterSpec("vintage_02", "VINTAGE-02", "Vintage", saturation = 0.92f, contrast = 1.12f, warmth = -0.16f, fade = 0.14f, grain = 0.2f), 0xFFD99546),
        VideoFilterEntry(PhotoFilterSpec("vintage_03", "VINTAGE-03", "Vintage", saturation = 1.08f, contrast = 1.18f, warmth = 0.24f, fade = 0.12f), 0xFFD99546),
        VideoFilterEntry(PhotoFilterSpec("vintage_04", "VINTAGE-04", "Vintage", saturation = 0.78f, contrast = 1.24f, warmth = 0.34f, vignette = 0.2f), 0xFFD99546),
        VideoFilterEntry(PhotoFilterSpec("vintage_05", "VINTAGE-05", "Vintage", saturation = 0.86f, contrast = 1.16f, brightness = 0.08f, warmth = 0.18f, grain = 0.24f), 0xFFD99546),
        VideoFilterEntry(PhotoFilterSpec("vintage_06", "VINTAGE-06", "Vintage", saturation = 0.7f, contrast = 1.08f, warmth = 0.36f, fade = 0.25f), 0xFFD99546),

        // FOOD-01..05 (Golden Yellow tag bar)
        VideoFilterEntry(PhotoFilterSpec("food_01", "FOOD-01", "Food", saturation = 1.28f, contrast = 1.12f, warmth = 0.22f, brightness = 0.08f), 0xFFD4AC3B),
        VideoFilterEntry(PhotoFilterSpec("food_02", "FOOD-02", "Food", saturation = 1.35f, contrast = 1.16f, warmth = 0.32f, tint = 0.06f), 0xFFD4AC3B),
        VideoFilterEntry(PhotoFilterSpec("food_03", "FOOD-03", "Food", saturation = 1.22f, contrast = 1.08f, brightness = 0.12f, warmth = 0.16f), 0xFFD4AC3B),
        VideoFilterEntry(PhotoFilterSpec("food_04", "FOOD-04", "Food", saturation = 1.32f, contrast = 1.18f, warmth = 0.1f, tint = -0.05f), 0xFFD4AC3B),
        VideoFilterEntry(PhotoFilterSpec("food_05", "FOOD-05", "Food", saturation = 1.4f, contrast = 1.2f, warmth = 0.28f), 0xFFD4AC3B),

        // STYLE-01..05 (Orange-tan tag bar)
        VideoFilterEntry(PhotoFilterSpec("style_01", "STYLE-01", "Style", saturation = 1.25f, contrast = 1.22f, hueDeg = -18f, tint = 0.18f), 0xFFD3984B),
        VideoFilterEntry(PhotoFilterSpec("style_02", "STYLE-02", "Style", saturation = 1.18f, contrast = 1.26f, warmth = 0.35f, tint = 0.22f), 0xFFD3984B),
        VideoFilterEntry(PhotoFilterSpec("style_03", "STYLE-03", "Style", saturation = 1.3f, contrast = 1.15f, warmth = -0.35f, tint = -0.18f), 0xFFD3984B),
        VideoFilterEntry(PhotoFilterSpec("style_04", "STYLE-04", "Style", saturation = 1.1f, contrast = 1.28f, warmth = 0.45f, brightness = -0.05f), 0xFFD3984B),
        VideoFilterEntry(PhotoFilterSpec("style_05", "STYLE-05", "Style", saturation = 1.22f, contrast = 1.18f, warmth = 0.38f, hueDeg = 18f), 0xFFD3984B),

        // AMBER / GRAPE / CITRUS / CORAL (Violet tag bar)
        VideoFilterEntry(PhotoFilterSpec("amber", "AMBER", "Juice", saturation = 1.26f, contrast = 1.14f, warmth = 0.42f, brightness = 0.05f), 0xFFA26FD1),
        VideoFilterEntry(PhotoFilterSpec("grape", "GRAPE", "Juice", saturation = 1.18f, contrast = 1.12f, tint = 0.34f, warmth = -0.18f), 0xFFA26FD1),
        VideoFilterEntry(PhotoFilterSpec("citrus", "CITRUS", "Juice", saturation = 1.34f, contrast = 1.1f, brightness = 0.1f, warmth = 0.18f, tint = -0.12f), 0xFFA26FD1),
        VideoFilterEntry(PhotoFilterSpec("coral", "CORAL", "Juice", saturation = 1.24f, contrast = 1.08f, warmth = 0.25f, tint = 0.28f), 0xFFA26FD1),

        // BRIGHT-01..05 (Sky Cyan tag bar)
        VideoFilterEntry(PhotoFilterSpec("bright_01", "BRIGHT-01", "Bright", saturation = 1.15f, contrast = 1.08f, brightness = 0.18f), 0xFF4FB6D6),
        VideoFilterEntry(PhotoFilterSpec("bright_02", "BRIGHT-02", "Bright", saturation = 1.22f, contrast = 1.1f, brightness = 0.16f, warmth = -0.12f), 0xFF4FB6D6),
        VideoFilterEntry(PhotoFilterSpec("bright_03", "BRIGHT-03", "Bright", saturation = 1.12f, contrast = 1.05f, brightness = 0.22f, tint = 0.08f), 0xFF4FB6D6),
        VideoFilterEntry(PhotoFilterSpec("bright_04", "BRIGHT-04", "Bright", saturation = 1.26f, contrast = 1.12f, brightness = 0.14f, warmth = 0.14f), 0xFF4FB6D6),
        VideoFilterEntry(PhotoFilterSpec("bright_05", "BRIGHT-05", "Bright", saturation = 1.18f, contrast = 1.14f, brightness = 0.2f), 0xFF4FB6D6),

        // ST-01..05 (Bronze/Olive tag bar)
        VideoFilterEntry(PhotoFilterSpec("st_01", "ST-01", "Studio", saturation = 1.08f, contrast = 1.16f, warmth = 0.15f), 0xFF9C7235),
        VideoFilterEntry(PhotoFilterSpec("st_02", "ST-02", "Studio", saturation = 0.92f, contrast = 1.2f, warmth = 0.2f, fade = 0.1f), 0xFF9C7235),
        VideoFilterEntry(PhotoFilterSpec("st_03", "ST-03", "Studio", saturation = 0.85f, contrast = 1.24f, warmth = 0.28f), 0xFF9C7235),
        VideoFilterEntry(PhotoFilterSpec("st_04", "ST-04", "Studio", saturation = 1.14f, contrast = 1.18f, warmth = -0.12f), 0xFF9C7235),
        VideoFilterEntry(PhotoFilterSpec("st_05", "ST-05", "Studio", saturation = 1.02f, contrast = 1.28f, vignette = 0.3f), 0xFF9C7235),

        // FILM-01..05 (Emerald Green tag bar)
        VideoFilterEntry(PhotoFilterSpec("film_01", "FILM-01", "Film", saturation = 0.96f, contrast = 1.22f, warmth = 0.16f, grain = 0.22f, fade = 0.14f), 0xFF45A049),
        VideoFilterEntry(PhotoFilterSpec("film_02", "FILM-02", "Film", saturation = 1.12f, contrast = 1.2f, tint = -0.14f, warmth = 0.18f, grain = 0.2f), 0xFF45A049),
        VideoFilterEntry(PhotoFilterSpec("film_03", "FILM-03", "Film", saturation = 0.88f, contrast = 1.25f, warmth = 0.28f, grain = 0.28f, fade = 0.16f), 0xFF45A049),
        VideoFilterEntry(PhotoFilterSpec("film_04", "FILM-04", "Film", saturation = 1.05f, contrast = 1.18f, warmth = -0.16f, tint = -0.1f, grain = 0.22f), 0xFF45A049),
        VideoFilterEntry(PhotoFilterSpec("film_05", "FILM-05", "Film", saturation = 0.8f, contrast = 1.3f, grain = 0.3f, fade = 0.18f), 0xFF45A049)
    )
}

data class VideoClipItem(
    val id: String,
    val title: String,
    val uri: Uri? = null,
    val sampleType: String = "Welcome3D", // "Welcome3D", "Hypersonic", "Cyberpunk"
    val isPhotoClip: Boolean = false,
    val photoBitmap: Bitmap? = null,
    val rawDurationMs: Long = 15000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 15000L,
    val speed: Float = 1.0f,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val isReversed: Boolean = false,
    val rotationDeg: Int = 0,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val cropRatio: String = "Original",
    val transitionAfter: String = "Dissolve", // "None", "Dissolve", "Slide", "Zoom", "Glitch", "Wipe"
    val thumbnails: List<Bitmap> = emptyList()
) {
    val effectiveDurationMs: Long
        get() = ((trimEndMs - trimStartMs).coerceAtLeast(500L) / speed.coerceIn(0.25f, 4f)).toLong()
}

data class VideoTextLayer(
    val id: String,
    val text: String,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.45f,
    val fontSizeSp: Float = 24f,
    val colorArgb: Int = android.graphics.Color.WHITE,
    val bgArgb: Int? = 0xCC000000.toInt(),
    val styleType: String = "Sans",
    val startMs: Long = 0L,
    val endMs: Long = 60000L
)

data class VideoStickerLayer(
    val id: String,
    val emoji: String,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f,
    val scale: Float = 1f,
    val startMs: Long = 0L,
    val endMs: Long = 60000L
)

data class VideoCaptionItem(
    val id: String,
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val colorArgb: Int = android.graphics.Color.YELLOW
)

data class VideoPipLayer(
    val id: String,
    val bitmap: Bitmap,
    val xNorm: Float = 0.72f,
    val yNorm: Float = 0.25f,
    val scale: Float = 0.34f,
    val opacity: Float = 0.95f,
    val shape: String = "Rounded" // "Rect", "Rounded", "Circle"
)

data class VideoAudioTrack(
    val id: String,
    val title: String,
    val filePath: String? = null,
    val uri: Uri? = null,
    val volume: Float = 0.8f,
    val fadeIn: Boolean = true,
    val fadeOut: Boolean = true,
    val startMs: Long = 0L,
    val durationMs: Long = 15000L
)

data class VideoProjectState(
    val clips: List<VideoClipItem> = emptyList(),
    val filterId: String = "original",
    val filterIntensity: Float = 1f,
    val adjustments: PhotoAdjustments = PhotoAdjustments(),
    val colorOverlayAmount: Float = 0f,
    val colorOverlayHue: Float = 0f,
    val videoEffect: String = "None", // "None", "Glitch", "RGB Split", "VHS", "Zoom Pulse", "Shake", "Mirror", "Cinema Bars", "Sparkle", "Neon Edge"
    val videoEffectIntensity: Float = 0.7f,
    val enhancePreset: String = "None", // "None", "4K Super-Res", "HDR Pro", "Denoise", "Stabilize"
    val enhanceStrength: Float = 0.7f,
    val templateId: String = "None", // "None", "03 Reel Intro", "Tech Review", "Cyber Vlog", "Cinematic"
    val templateCaption: String = "03 GLOBAL ASI STUDIO",
    val bgRatio: String = "Original", // "Original", "9:16", "1:1", "4:5", "16:9", "3:4"
    val bgMode: String = "Blur", // "Blur", "Color", "Gradient"
    val bgColorArgb: Int = 0xFF0A0E17.toInt(),
    val textLayers: List<VideoTextLayer> = emptyList(),
    val stickerLayers: List<VideoStickerLayer> = emptyList(),
    val captions: List<VideoCaptionItem> = emptyList(),
    val pipLayer: VideoPipLayer? = null,
    val musicTracks: List<VideoAudioTrack> = emptyList(),
    val voiceovers: List<VideoAudioTrack> = emptyList(),
    val masterVolume: Float = 1f
) {
    val totalDurationMs: Long
        get() = clips.sumOf { it.effectiveDurationMs }.coerceAtLeast(1000L)
}

val VideoStudioAccent = Color(0xFFFF5722)
