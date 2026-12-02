package com.example.components.photostudio

import android.graphics.Bitmap
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The 18 exact Pro Photo Studio tools from the reference screenshots
 */
enum class PhotoStudioTool(val id: String, val label: String, val icon: ImageVector) {
    CROP("crop", "Crop", Icons.Default.Crop),
    FILTER("filter", "Filter", Icons.Default.FilterVintage),
    ADJUST("adjust", "Adjust", Icons.Default.Tune),
    TOON_TAP("toontap", "ToonTap", Icons.Default.FaceRetouchingNatural),
    BEAUTIFY("beautify", "Beautify", Icons.Default.AutoFixHigh),
    REMOVE("remove", "Remove", Icons.Default.CleaningServices),
    ADD("add", "Add", Icons.Default.AddPhotoAlternate),
    FRAME("frame", "Frame", Icons.Default.FilterFrames),
    FIT("fit", "Fit", Icons.Default.AspectRatio),
    TEMPLATES("templates", "Templates", Icons.Default.AutoAwesomeMosaic),
    TEXT("text", "Text", Icons.Default.TextFields),
    STICKER("sticker", "Sticker", Icons.Default.EmojiEmotions),
    BLUR("blur", "Blur", Icons.Default.BlurOn),
    DRAW("draw", "Draw", Icons.Default.Brush),
    ENHANCER("enhancer", "Enhancer", Icons.Default.Hd),
    CUTOUT("cutout", "Cutout", Icons.Default.ContentCut),
    BODY("body", "Body", Icons.Default.AccessibilityNew),
    EFFECT("effect", "Effect", Icons.Default.AutoAwesome)
}

/**
 * All 17 Adjust sub-tools matching screenshots 4-7
 */
enum class AdjustSubTool(val id: String, val label: String, val icon: ImageVector, val min: Float = -1f, val max: Float = 1f) {
    PARTIAL("partial", "Partial", Icons.Default.Adjust, 0f, 1f),
    BRIGHTNESS("brightness", "Brightness", Icons.Default.WbSunny, -1f, 1f),
    CONTRAST("contrast", "Contrast", Icons.Default.Contrast, -1f, 1f),
    AUTO_ADJUST("auto_adjust", "Auto Adjust", Icons.Default.Tune, 0f, 1f),
    HSL("hsl", "HSL", Icons.Default.Palette, -1f, 1f),
    SHARPEN("sharpen", "Sharpen", Icons.Default.ChangeHistory, 0f, 1f),
    ENHANCE("enhance", "Enhance", Icons.Default.PhotoFilter, 0f, 1f),
    SATURATION("saturation", "Saturation", Icons.Default.InvertColors, -1f, 1f),
    WARMTH("warmth", "Warmth", Icons.Default.Thermostat, -1f, 1f),
    SHADOW("shadow", "Shadow", Icons.Default.Brightness4, -1f, 1f),
    HIGHLIGHT("highlight", "Highlight", Icons.Default.Flare, -1f, 1f),
    VIGNETTE("vignette", "Vignette", Icons.Default.Vignette, 0f, 1f),
    CURVE("curve", "Curve", Icons.Default.ShowChart, -1f, 1f),
    HUE("hue", "Hue", Icons.Default.ColorLens, -1f, 1f),
    GRAIN("grain", "Grain", Icons.Default.Grain, 0f, 1f),
    FADE("fade", "Fade", Icons.Default.Gradient, 0f, 1f),
    TINT("tint", "Tint", Icons.Default.Colorize, -1f, 1f)
}

data class PhotoFilterSpec(
    val id: String,
    val name: String,
    val category: String,
    val saturation: Float = 1f,
    val contrast: Float = 1f,
    val brightness: Float = 0f,
    val warmth: Float = 0f,
    val tint: Float = 0f,
    val hueDeg: Float = 0f,
    val fade: Float = 0f,
    val vignette: Float = 0f,
    val grain: Float = 0f,
    val specialMode: String = "" // "HDR", "SKETCH_1".."SKETCH_4", "GLITCH_RGB", "EMBOSS", "GLITCH_RG", "GLITCH_GB", "NEON", "VIDEO_GLITCH", "SEPIA"
)

data class DrawStroke(
    val points: List<Pair<Float, Float>>, // Normalized 0..1 coordinates on image
    val colorArgb: Int,
    val strokeWidthNorm: Float,
    val isNeon: Boolean = false,
    val isEraser: Boolean = false
)

data class TextLayerItem(
    val id: String,
    val text: String,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f,
    val fontSizeSp: Float = 26f,
    val colorArgb: Int = android.graphics.Color.WHITE,
    val bgArgb: Int? = null,
    val isBold: Boolean = true,
    val styleType: String = "Sans" // "Sans", "Serif", "Mono", "Neon"
)

data class StickerLayerItem(
    val id: String,
    val emoji: String,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f,
    val scale: Float = 1f
)

data class OverlayLayerState(
    val bitmap: Bitmap? = null,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f,
    val scale: Float = 0.55f,
    val opacity: Float = 0.85f,
    val blendMode: String = "Normal" // "Normal", "Screen", "Multiply", "Overlay"
)

data class ProEditorState(
    // Crop / Transform
    val cropRatio: String = "Free",
    val rotationDeg: Int = 0,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val straightenDeg: Float = 0f,

    // ToonTap
    val toonStyle: String = "None", // "None", "3D Cartoon", "Anime Ink", "Comic Pop", "Oil Paint", "Cyber Toon"
    val toonIntensity: Float = 0.8f,

    // Beautify
    val beautySmooth: Float = 0f,
    val beautyBrighten: Float = 0f,
    val beautyGlow: Float = 0f,
    val beautyEyePop: Float = 0f,

    // Remove (Magic Eraser)
    val removeStrokes: List<List<Pair<Float, Float>>> = emptyList(),
    val removeBrushNorm: Float = 0.045f,
    val removeAppliedBmp: Bitmap? = null,

    // Add Overlay
    val overlay: OverlayLayerState = OverlayLayerState(),

    // Frame
    val frameStyle: String = "None", // "None", "Polaroid", "Classic", "Dark", "Neon", "Gold", "Film"
    val frameThickness: Float = 0.5f,
    val frameColorArgb: Int = android.graphics.Color.WHITE,

    // Fit
    val fitRatio: String = "Original", // "Original", "1:1", "4:5", "9:16", "16:9", "3:4"
    val fitBgType: String = "Blur", // "Blur", "Color", "Gradient"
    val fitBgColorArgb: Int = 0xFF0A1422.toInt(),

    // Templates
    val templateId: String = "None", // "None", "Magazine", "Polaroid", "Cyber03", "Minimal", "Travel"
    val templateCaption: String = "03 SOVEREIGN STUDIO",

    // Blur
    val blurMode: String = "None", // "None", "Radial", "Linear", "Full"
    val blurIntensity: Float = 0.6f,
    val blurRadius: Float = 0.45f,

    // Draw
    val drawStrokes: List<DrawStroke> = emptyList(),

    // Enhancer
    val enhancePreset: String = "None", // "None", "4K Super-Res", "HDR Pro", "Denoise", "Ultra Sharp"
    val enhanceStrength: Float = 0.7f,

    // Cutout
    val cutoutMode: String = "None", // "None", "Auto Subject", "Sky Cutout", "Neon Glow Cut"
    val cutoutTolerance: Float = 0.35f,
    val cutoutBgType: String = "Transparent", // "Transparent", "White", "Cyber", "Sunset"

    // Body
    val bodySlim: Float = 0f,
    val bodyHeight: Float = 0f,
    val bodyShoulder: Float = 0f,

    // Effect
    val fxType: String = "None", // "None", "Light Leak", "Neon Prism", "Bokeh Orbs", "VHS", "Lens Flare", "Mirror"
    val fxIntensity: Float = 0.7f,

    // Text & Stickers
    val textLayers: List<TextLayerItem> = emptyList(),
    val stickerLayers: List<StickerLayerItem> = emptyList()
)

object PhotoFilterCatalog {
    val categories = listOf(
        "Like", "Hot", "HDR", "Clean Hue", "Spooky", "Vintage", "CCD",
        "Autumn", "Romance", "Sporting Life", "Spring Day", "Lofi",
        "Sketch", "Glitch", "Scenery", "K-pop"
    )

    val allFilters: List<PhotoFilterSpec> = listOf(
        // HOT (Screenshots 8, 9, 10, 13, 14, 15, 18)
        PhotoFilterSpec("bright", "Bright", "Hot", saturation = 1.15f, contrast = 1.08f, brightness = 0.14f),
        PhotoFilterSpec("hdr_1", "HDR-1", "Hot", saturation = 1.35f, contrast = 1.25f, specialMode = "HDR"),
        PhotoFilterSpec("story", "Story", "Hot", saturation = 0.92f, contrast = 1.12f, warmth = 0.15f, fade = 0.12f),
        PhotoFilterSpec("natural", "Natural", "Hot", saturation = 1.08f, contrast = 1.05f, brightness = 0.04f),
        PhotoFilterSpec("tr_3", "TR-3", "Hot", saturation = 1.12f, contrast = 1.18f, warmth = 0.28f, tint = -0.05f),
        PhotoFilterSpec("warm", "Warm", "Hot", saturation = 1.1f, contrast = 1.04f, warmth = 0.35f),
        PhotoFilterSpec("dark", "Dark", "Hot", saturation = 0f, contrast = 1.32f, brightness = -0.05f),
        PhotoFilterSpec("dew", "Dew", "Hot", saturation = 1.05f, contrast = 0.96f, brightness = 0.08f, warmth = -0.15f),
        PhotoFilterSpec("vi_1", "VI-1", "Hot", saturation = 0.85f, contrast = 1.15f, warmth = 0.22f, fade = 0.18f),
        PhotoFilterSpec("ginkgo", "Ginkgo", "Hot", saturation = 1.25f, contrast = 1.1f, warmth = 0.42f, brightness = 0.05f),
        PhotoFilterSpec("antique", "Antique", "Hot", saturation = 0.2f, contrast = 1.22f, warmth = 0.25f, vignette = 0.25f),
        PhotoFilterSpec("mi_6", "MI-6", "Hot", saturation = 1.18f, contrast = 1.1f, warmth = 0.12f, fade = 0.1f),
        PhotoFilterSpec("latte", "Latte", "Hot", saturation = 0.8f, contrast = 1.02f, warmth = 0.3f, fade = 0.22f),
        PhotoFilterSpec("circus", "Circus", "Hot", saturation = 1.38f, contrast = 1.2f, hueDeg = -8f),
        PhotoFilterSpec("gold", "Gold", "Hot", saturation = 1.2f, contrast = 1.12f, warmth = 0.48f),
        PhotoFilterSpec("de_5", "DE-5", "Hot", saturation = 0.95f, contrast = 1.16f, tint = 0.15f, fade = 0.15f),
        PhotoFilterSpec("memo", "Memo", "Hot", saturation = 0f, contrast = 1.18f, grain = 0.25f),
        PhotoFilterSpec("dream", "Dream", "Hot", saturation = 1.1f, contrast = 0.92f, brightness = 0.1f, tint = 0.28f),
        PhotoFilterSpec("to_1", "TO-1", "Hot", saturation = 1.15f, contrast = 1.15f, warmth = 0.35f, vignette = 0.2f),
        PhotoFilterSpec("cocoa", "Cocoa", "Hot", saturation = 0.72f, contrast = 1.12f, warmth = 0.28f, fade = 0.14f),
        PhotoFilterSpec("harvest", "Harvest", "Hot", saturation = 1.22f, contrast = 1.1f, warmth = 0.32f, tint = -0.1f),
        PhotoFilterSpec("pink", "Pink", "Hot", saturation = 1.12f, contrast = 1.02f, tint = 0.38f, brightness = 0.06f),
        PhotoFilterSpec("time", "Time", "Hot", saturation = 0.75f, contrast = 1.08f, tint = 0.12f, fade = 0.24f),
        PhotoFilterSpec("lomo", "Lomo", "Hot", saturation = 1.3f, contrast = 1.35f, vignette = 0.45f),
        PhotoFilterSpec("grape", "Grape", "Hot", saturation = 1.15f, contrast = 1.12f, tint = 0.32f, warmth = -0.18f),
        PhotoFilterSpec("vintage", "Vintage", "Hot", saturation = 0.78f, contrast = 1.14f, warmth = 0.3f, grain = 0.2f, fade = 0.16f),
        PhotoFilterSpec("hdr_2", "HDR-2", "Hot", saturation = 1.45f, contrast = 1.32f, specialMode = "HDR"),
        PhotoFilterSpec("hdr_3", "HDR-3", "Hot", saturation = 1.25f, contrast = 1.4f, warmth = -0.1f, specialMode = "HDR"),

        // HDR
        PhotoFilterSpec("hdr_cat_1", "HDR-1", "HDR", saturation = 1.35f, contrast = 1.25f, specialMode = "HDR"),
        PhotoFilterSpec("hdr_cat_2", "HDR-2", "HDR", saturation = 1.48f, contrast = 1.34f, specialMode = "HDR"),
        PhotoFilterSpec("hdr_cat_3", "HDR-3", "HDR", saturation = 1.3f, contrast = 1.42f, warmth = -0.1f, specialMode = "HDR"),
        PhotoFilterSpec("hdr_ultra", "Ultra HDR", "HDR", saturation = 1.55f, contrast = 1.38f, brightness = 0.05f, specialMode = "HDR"),
        PhotoFilterSpec("hdr_vivid", "Vivid HDR", "HDR", saturation = 1.6f, contrast = 1.28f, warmth = 0.15f, specialMode = "HDR"),

        // CLEAN HUE (Screenshot 19)
        PhotoFilterSpec("cl_1", "CL-1", "Clean Hue", saturation = 1.05f, contrast = 1.06f, brightness = 0.12f, warmth = -0.14f),
        PhotoFilterSpec("cl_2", "CL-2", "Clean Hue", saturation = 1.18f, contrast = 1.12f, warmth = -0.28f, tint = -0.06f),
        PhotoFilterSpec("cl_3", "CL-3", "Clean Hue", saturation = 0.95f, contrast = 1.04f, brightness = 0.15f, warmth = -0.1f),
        PhotoFilterSpec("cl_4", "CL-4", "Clean Hue", saturation = 1.22f, contrast = 1.1f, warmth = -0.2f, brightness = 0.08f),
        PhotoFilterSpec("cl_5", "CL-5", "Clean Hue", saturation = 1.1f, contrast = 1.15f, warmth = -0.35f),

        // SPOOKY (Screenshot 12)
        PhotoFilterSpec("spooky_1", "SP-1", "Spooky", saturation = 0.45f, contrast = 1.25f, tint = -0.28f, brightness = -0.06f),
        PhotoFilterSpec("spooky_2", "SP-2", "Spooky", saturation = 0.5f, contrast = 1.32f, warmth = -0.45f, brightness = -0.08f),
        PhotoFilterSpec("spooky_3", "SP-3", "Spooky", saturation = 1.35f, contrast = 1.38f, warmth = 0.5f, vignette = 0.4f),
        PhotoFilterSpec("spooky_4", "SP-4", "Spooky", saturation = 1.2f, contrast = 1.28f, tint = 0.5f, brightness = -0.04f),
        PhotoFilterSpec("spooky_5", "SP-5", "Spooky", saturation = 0.9f, contrast = 1.25f, warmth = -0.4f, tint = -0.2f),

        // VINTAGE (Screenshot 20)
        PhotoFilterSpec("vin_1", "VI-1", "Vintage", saturation = 0.85f, contrast = 1.15f, warmth = 0.22f, fade = 0.18f),
        PhotoFilterSpec("vin_2", "VI-2", "Vintage", saturation = 0.95f, contrast = 1.12f, warmth = -0.18f, fade = 0.14f, grain = 0.2f),
        PhotoFilterSpec("vin_3", "VI-3", "Vintage", saturation = 1.1f, contrast = 1.18f, warmth = 0.25f, fade = 0.12f),
        PhotoFilterSpec("vin_4", "VI-4", "Vintage", saturation = 1.2f, contrast = 1.24f, warmth = -0.22f, tint = -0.1f),
        PhotoFilterSpec("vin_5", "VI-5", "Vintage", saturation = 0.9f, contrast = 1.2f, brightness = 0.08f, warmth = 0.15f, grain = 0.25f),
        PhotoFilterSpec("vin_6", "VI-6", "Vintage", saturation = 0.72f, contrast = 1.08f, warmth = 0.35f, fade = 0.25f),

        // CCD (Screenshots 11, 17)
        PhotoFilterSpec("ccd_1", "CCD-1", "CCD", saturation = 1.15f, contrast = 1.16f, warmth = -0.12f, grain = 0.18f),
        PhotoFilterSpec("ccd_2", "CCD-2", "CCD", saturation = 1.05f, contrast = 1.12f, warmth = 0.26f, grain = 0.2f),
        PhotoFilterSpec("ccd_3", "CCD-3", "CCD", saturation = 1.22f, contrast = 1.25f, tint = 0.2f, warmth = -0.2f),
        PhotoFilterSpec("ccd_4", "CCD-4", "CCD", saturation = 1.18f, contrast = 1.1f, warmth = -0.24f, tint = -0.08f),
        PhotoFilterSpec("ccd_5", "CCD-5", "CCD", saturation = 1.1f, contrast = 1.22f, warmth = 0.3f, brightness = -0.04f),
        PhotoFilterSpec("ccd_6", "CCD-6", "CCD", saturation = 1.05f, contrast = 1.08f, warmth = 0.18f, fade = 0.15f),
        PhotoFilterSpec("ccd_7", "CCD-7", "CCD", saturation = 1.2f, contrast = 1.15f, tint = 0.22f, fade = 0.12f),

        // AUTUMN (Screenshot 11)
        PhotoFilterSpec("au_1", "AU-1", "Autumn", saturation = 1.1f, contrast = 1.16f, warmth = 0.32f, brightness = -0.05f),
        PhotoFilterSpec("au_2", "AU-2", "Autumn", saturation = 0.95f, contrast = 1.08f, warmth = 0.38f, fade = 0.15f),
        PhotoFilterSpec("au_3", "AU-3", "Autumn", saturation = 0.82f, contrast = 1.22f, warmth = 0.25f, brightness = -0.08f),

        // ROMANCE (Screenshot 17)
        PhotoFilterSpec("ro_1", "RO-1", "Romance", saturation = 1.12f, contrast = 1.04f, tint = 0.32f, brightness = 0.08f),
        PhotoFilterSpec("ro_2", "RO-2", "Romance", saturation = 1.05f, contrast = 0.96f, warmth = 0.22f, tint = 0.22f, fade = 0.12f),
        PhotoFilterSpec("ro_3", "RO-3", "Romance", saturation = 1.2f, contrast = 1.08f, tint = 0.36f, warmth = 0.1f),
        PhotoFilterSpec("ro_4", "RO-4", "Romance", saturation = 0.92f, contrast = 1.02f, tint = 0.25f, fade = 0.18f),

        // SPORTING LIFE (Screenshot 23)
        PhotoFilterSpec("sl_1", "SP-1", "Sporting Life", saturation = 1.28f, contrast = 1.22f, warmth = -0.1f, brightness = 0.06f),
        PhotoFilterSpec("sl_2", "SP-2", "Sporting Life", saturation = 1.18f, contrast = 1.14f, brightness = 0.14f, warmth = -0.18f),
        PhotoFilterSpec("sl_3", "SP-3", "Sporting Life", saturation = 1.32f, contrast = 1.18f, tint = -0.12f),
        PhotoFilterSpec("sl_4", "SP-4", "Sporting Life", saturation = 1.22f, contrast = 1.26f, warmth = 0.12f),

        // SPRING DAY (Screenshots 22, 26)
        PhotoFilterSpec("sd_1", "SP-1", "Spring Day", saturation = 1.22f, contrast = 1.06f, brightness = 0.08f, tint = -0.08f),
        PhotoFilterSpec("sd_2", "SP-2", "Spring Day", saturation = 1.25f, contrast = 1.04f, warmth = 0.22f, brightness = 0.08f),
        PhotoFilterSpec("sd_3", "SP-3", "Spring Day", saturation = 0.92f, contrast = 1.02f, brightness = 0.1f, fade = 0.2f),
        PhotoFilterSpec("sd_4", "SP-4", "Spring Day", saturation = 1.35f, contrast = 1.15f, warmth = 0.18f, tint = -0.1f),
        PhotoFilterSpec("sd_5", "SP-5", "Spring Day", saturation = 1.12f, contrast = 1.05f, brightness = 0.14f, fade = 0.12f),
        PhotoFilterSpec("sd_6", "SP-6", "Spring Day", saturation = 1.28f, contrast = 1.1f, warmth = 0.28f),
        PhotoFilterSpec("sd_7", "SP-7", "Spring Day", saturation = 1.18f, contrast = 1.06f, warmth = -0.12f, tint = 0.18f),
        PhotoFilterSpec("sd_8", "SP-8", "Spring Day", saturation = 1.08f, contrast = 1.02f, brightness = 0.12f, tint = 0.22f),
        PhotoFilterSpec("sd_9", "SP-9", "Spring Day", saturation = 1.26f, contrast = 1.12f, warmth = -0.22f, brightness = 0.1f),

        // LOFI (Screenshots 22, 25)
        PhotoFilterSpec("lo_1", "LO-1", "Lofi", saturation = 1.18f, contrast = 1.12f, tint = 0.3f, warmth = -0.2f, fade = 0.15f),
        PhotoFilterSpec("lo_2", "LO-2", "Lofi", saturation = 1.3f, contrast = 1.22f, warmth = 0.35f, tint = 0.25f),
        PhotoFilterSpec("lo_3", "LO-3", "Lofi", saturation = 1.25f, contrast = 1.14f, tint = 0.42f, warmth = -0.25f),
        PhotoFilterSpec("lo_4", "LO-4", "Lofi", saturation = 1.15f, contrast = 1.2f, tint = 0.45f, warmth = -0.35f),
        PhotoFilterSpec("lo_5", "LO-5", "Lofi", saturation = 1.05f, contrast = 1.18f, warmth = -0.4f, fade = 0.12f),
        PhotoFilterSpec("lo_6", "LO-6", "Lofi", saturation = 0.95f, contrast = 1.1f, tint = 0.35f, fade = 0.22f),

        // SKETCH (Screenshot 27)
        PhotoFilterSpec("sk_1", "SK-1", "Sketch", specialMode = "SKETCH_1"),
        PhotoFilterSpec("sk_2", "SK-2", "Sketch", specialMode = "SKETCH_2"),
        PhotoFilterSpec("sk_3", "SK-3", "Sketch", specialMode = "SKETCH_3"),
        PhotoFilterSpec("sk_4", "SK-4", "Sketch", specialMode = "SKETCH_4"),

        // GLITCH (Screenshot 24)
        PhotoFilterSpec("gl_video", "Glitch Video", "Glitch", specialMode = "VIDEO_GLITCH"),
        PhotoFilterSpec("gl_rgb", "RGB", "Glitch", specialMode = "GLITCH_RGB"),
        PhotoFilterSpec("gl_emboss", "Emboss", "Glitch", specialMode = "EMBOSS"),
        PhotoFilterSpec("gl_rg", "RG", "Glitch", specialMode = "GLITCH_RG"),
        PhotoFilterSpec("gl_gb", "GB", "Glitch", specialMode = "GLITCH_GB"),
        PhotoFilterSpec("gl_neon", "Neon", "Glitch", specialMode = "NEON"),

        // SCENERY (Screenshot 16)
        PhotoFilterSpec("sc_1", "S-1", "Scenery", saturation = 1.32f, contrast = 1.18f, tint = -0.14f, brightness = 0.04f),
        PhotoFilterSpec("sc_2", "S-2", "Scenery", saturation = 1.38f, contrast = 1.15f, warmth = 0.22f),
        PhotoFilterSpec("sc_3", "S-3", "Scenery", saturation = 1.08f, contrast = 1.05f, fade = 0.18f, warmth = -0.08f),
        PhotoFilterSpec("sc_4", "S-4", "Scenery", saturation = 1.24f, contrast = 1.22f, brightness = 0.08f),

        // K-POP (Screenshot 16)
        PhotoFilterSpec("kp_1", "K-1", "K-pop", saturation = 1.15f, contrast = 1.12f, brightness = 0.12f, warmth = 0.1f),
        PhotoFilterSpec("kp_2", "K-2", "K-pop", saturation = 1.2f, contrast = 1.16f, warmth = -0.16f, brightness = 0.1f),
        PhotoFilterSpec("kp_3", "K-3", "K-pop", saturation = 1.26f, contrast = 1.1f, tint = 0.24f, brightness = 0.12f)
    )
}
