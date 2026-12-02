package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.example.components.photostudio.*
import java.io.File
import java.io.FileOutputStream
import kotlin.math.*
import kotlin.random.Random

enum class AiPreset(val displayName: String) {
    NONE("Original"),
    SUPER_RES_4K("Super Res 4K"),
    PORTRAIT_PRO("Portrait Pro"),
    CYBER_MATRIX("Cyber Matrix"),
    DENOISE_CLEAN("Denoise Clean"),
    HDR_VIVID("4K Ultra HDR"),
    PORTRAIT_STUDIO("Portrait Glow"),
    CYBERPUNK_NEON("Cyber Neon"),
    NOIR_MONOCHROME("Noir Cinema"),
    VINTAGE_FILM("1980s Film"),
    WARM_SUNSET("Golden Sunset"),
    COLD_STEEL("Obsidian Steel")
}

data class PhotoAdjustments(
    val partial: Float = 0f,          // 0f..1f
    val brightness: Float = 0f,       // -1f..1f
    val contrast: Float = 0f,         // -1f..1f (0 = 1.0x)
    val autoAdjust: Float = 0f,       // 0f..1f
    val hslHue: Float = 0f,           // -1f..1f
    val hslSat: Float = 0f,           // -1f..1f
    val hslLight: Float = 0f,         // -1f..1f
    val hslChannel: Int = 0,          // 0..7 (R, O, Y, G, C, B, P, M)
    val sharpness: Float = 0f,        // 0f..2f
    val enhance: Float = 0f,          // 0f..1f
    val saturation: Float = 0f,       // -1f..1f (0 = 1.0x)
    val warmth: Float = 0f,           // -1f..1f
    val shadow: Float = 0f,           // -1f..1f
    val highlight: Float = 0f,        // -1f..1f
    val vignette: Float = 0f,         // 0f..1f
    val curveShadow: Float = 0f,      // -1f..1f
    val curveMid: Float = 0f,         // -1f..1f
    val curveHighlight: Float = 0f,   // -1f..1f
    val curveChannel: Int = 0,        // 0=RGB, 1=R, 2=G, 3=B
    val hue: Float = 0f,              // -1f..1f (-180..180 deg)
    val grain: Float = 0f,            // 0f..1f
    val fade: Float = 0f,             // 0f..1f
    val tint: Float = 0f,             // -1f..1f
    val filterId: String = "none",
    val filterIntensity: Float = 1f,
    val preset: AiPreset = AiPreset.NONE
)

object PhotoEnhancerEngine {

    /**
     * Generates a rich photographic sample Sunset Sky & Horizon bitmap (matching the screenshots aesthetic)
     */
    fun createSunsetSampleBitmap(width: Int = 900, height: Int = 1000): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Evening sky gradient
        val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        skyPaint.shader = LinearGradient(
            0f, 0f, 0f, height * 0.72f,
            intArrayOf(
                0xFF4B6282.toInt(),
                0xFF7B859D.toInt(),
                0xFFC4A8A8.toInt(),
                0xFFFFD8A8.toInt(),
                0xFFFFE599.toInt()
            ),
            floatArrayOf(0f, 0.35f, 0.62f, 0.84f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        // Glowing golden cloud highlight on right horizon
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        glowPaint.shader = RadialGradient(
            width * 0.85f, height * 0.54f, width * 0.48f,
            intArrayOf(0xFFFFF59D.toInt(), 0xCCFFAB91.toInt(), 0x00FFAB91),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(width * 0.85f, height * 0.54f, width * 0.48f, glowPaint)

        // Soft purple/pink evening cloud layers
        val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cloudCoords = listOf(
            Triple(width * 0.42f, height * 0.48f, width * 0.25f),
            Triple(width * 0.58f, height * 0.50f, width * 0.22f),
            Triple(width * 0.26f, height * 0.53f, width * 0.18f),
            Triple(width * 0.70f, height * 0.53f, width * 0.20f)
        )
        for ((cx, cy, r) in cloudCoords) {
            cloudPaint.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(0x998C788C.toInt(), 0x55B89098.toInt(), 0x00000000),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.save()
            canvas.scale(1.6f, 0.55f, cx, cy)
            canvas.drawCircle(cx, cy, r, cloudPaint)
            canvas.restore()
        }

        // Foreground hills & lush dark treeline silhouette
        val hillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        hillPaint.shader = LinearGradient(
            0f, height * 0.56f, 0f, height.toFloat(),
            intArrayOf(0xFF1F2B1D.toInt(), 0xFF131C11.toInt(), 0xFF0A0F09.toInt()),
            null,
            Shader.TileMode.CLAMP
        )
        val path = Path().apply {
            moveTo(0f, height.toFloat())
            lineTo(0f, height * 0.52f)
            cubicTo(width * 0.16f, height * 0.56f, width * 0.28f, height * 0.65f, width * 0.45f, height * 0.63f)
            cubicTo(width * 0.62f, height * 0.61f, width * 0.72f, height * 0.54f, width * 0.85f, height * 0.58f)
            lineTo(width.toFloat(), height * 0.56f)
            lineTo(width.toFloat(), height.toFloat())
            close()
        }
        canvas.drawPath(path, hillPaint)

        // Subtle foliage texture dots for realism
        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(42)
        for (i in 0..220) {
            val lx = rng.nextFloat() * width
            val ly = height * 0.60f + rng.nextFloat() * height * 0.38f
            leafPaint.color = if (i % 3 == 0) 0x332D4228 else 0x220E140B
            canvas.drawCircle(lx, ly, 12f + rng.nextFloat() * 34f, leafPaint)
        }
        return bmp
    }

    /**
     * Generates a rich photographic studio portrait silhouette + neon backdrop sample
     */
    fun createPortraitSampleBitmap(width: Int = 900, height: Int = 1000): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF0D1B2A.toInt(), 0xFF1B263B.toInt(), 0xFF415A77.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)

        // Studio key light halo
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.5f, height * 0.38f, width * 0.52f,
                intArrayOf(0xAA38BDF8.toInt(), 0x44F472B6.toInt(), 0x00000000),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(width * 0.5f, height * 0.38f, width * 0.52f, halo)

        // Subject face & shoulders with warm natural skin tone shading
        val skinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.46f, height * 0.33f, width * 0.20f,
                intArrayOf(0xFFFAD4B8.toInt(), 0xFFE5A982.toInt(), 0xFFC6825D.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        val coatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, height * 0.52f, 0f, height.toFloat(),
                intArrayOf(0xFF1E293B.toInt(), 0xFF0F172A.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        // Shoulders
        val shoulders = Path().apply {
            moveTo(width * 0.14f, height.toFloat())
            cubicTo(width * 0.16f, height * 0.62f, width * 0.34f, height * 0.55f, width * 0.5f, height * 0.55f)
            cubicTo(width * 0.66f, height * 0.55f, width * 0.84f, height * 0.62f, width * 0.86f, height.toFloat())
            close()
        }
        canvas.drawPath(shoulders, coatPaint)
        // Neck & head
        canvas.drawRect(width * 0.43f, height * 0.44f, width * 0.57f, height * 0.59f, skinPaint)
        canvas.drawOval(width * 0.33f, height * 0.21f, width * 0.67f, height * 0.50f, skinPaint)

        // Hair & sunglasses stylish silhouette
        val hairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF141923.toInt() }
        canvas.drawArc(width * 0.32f, height * 0.18f, width * 0.68f, height * 0.40f, 180f, 180f, true, hairPaint)
        val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0F1A.toInt() }
        canvas.drawRoundRect(width * 0.37f, height * 0.31f, width * 0.485f, height * 0.37f, 12f, 12f, glassPaint)
        canvas.drawRoundRect(width * 0.515f, height * 0.31f, width * 0.63f, height * 0.37f, 12f, 12f, glassPaint)
        canvas.drawLine(width * 0.485f, height * 0.33f, width * 0.515f, height * 0.33f, glassPaint.apply { strokeWidth = 5f })

        return bmp
    }

    fun decodeDrawableToBitmap(context: Context, resId: Int, targetSize: Int = 800): Bitmap {
        val drawable = ContextCompat.getDrawable(context, resId) ?: return createSunsetSampleBitmap()
        val w = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else targetSize
        val h = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else targetSize
        val scale = maxOf(targetSize.toFloat() / maxOf(w, 1), 1f)
        val outW = (w * scale).toInt().coerceIn(200, 1440)
        val outH = (h * scale).toInt().coerceIn(200, 1440)
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, outW, outH)
        drawable.draw(canvas)
        return bmp
    }

    /**
     * Full Pipeline: Applies Crop/Transform -> Filters & Adjustments -> Pro Tool Effects -> Bakes Text/Stickers/Draw
     */
    fun processFullPipeline(
        source: Bitmap,
        adjustments: PhotoAdjustments,
        proState: ProEditorState,
        bakeOverlaysOnResult: Boolean = false
    ): Bitmap {
        // 1. Base bitmap (use Magic Remove inpainted bitmap if active)
        var current = proState.removeAppliedBmp ?: source

        // 2. Crop / Rotate / Flip / Straighten
        current = applyCropAndTransform(
            current,
            proState.cropRatio,
            proState.rotationDeg,
            proState.flipH,
            proState.flipV,
            proState.straightenDeg
        )

        // 3. Body Tune
        if (proState.bodySlim != 0f || proState.bodyHeight != 0f || proState.bodyShoulder != 0f) {
            current = applyBodyTune(current, proState.bodySlim, proState.bodyHeight, proState.bodyShoulder)
        }

        // 4. Cutout (Background Removal / Replacement)
        if (proState.cutoutMode != "None") {
            current = applyCutout(current, proState.cutoutMode, proState.cutoutTolerance, proState.cutoutBgType)
        }

        // 5. Beautify
        if (proState.beautySmooth > 0f || proState.beautyBrighten > 0f || proState.beautyGlow > 0f || proState.beautyEyePop > 0f) {
            current = applyBeautify(current, proState.beautySmooth, proState.beautyBrighten, proState.beautyGlow, proState.beautyEyePop)
        }

        // 6. ToonTap Stylizer
        if (proState.toonStyle != "None") {
            current = applyToonTap(current, proState.toonStyle, proState.toonIntensity)
        }

        // 7. Enhancer Tool Preset (if set inside Enhancer tool)
        var effectiveAdj = adjustments
        if (proState.enhancePreset != "None") {
            val s = proState.enhanceStrength
            effectiveAdj = when (proState.enhancePreset) {
                "4K Super-Res" -> effectiveAdj.copy(
                    sharpness = maxOf(effectiveAdj.sharpness, 0.85f * s),
                    enhance = maxOf(effectiveAdj.enhance, 0.7f * s),
                    contrast = (effectiveAdj.contrast + 0.14f * s).coerceIn(-1f, 1f)
                )
                "HDR Pro" -> effectiveAdj.copy(
                    enhance = maxOf(effectiveAdj.enhance, 0.9f * s),
                    shadow = (effectiveAdj.shadow + 0.25f * s).coerceIn(-1f, 1f),
                    highlight = (effectiveAdj.highlight - 0.15f * s).coerceIn(-1f, 1f),
                    saturation = (effectiveAdj.saturation + 0.25f * s).coerceIn(-1f, 1f)
                )
                "Denoise" -> {
                    current = fastBoxBlur(current, (2 * s).roundToInt().coerceAtLeast(1), blendWithOriginal = 0.55f)
                    effectiveAdj.copy(sharpness = maxOf(effectiveAdj.sharpness, 0.25f * s))
                }
                "Ultra Sharp" -> effectiveAdj.copy(sharpness = maxOf(effectiveAdj.sharpness, 1.35f * s))
                else -> effectiveAdj
            }
        }

        // 8. Filter + All 17 Adjust Sliders
        current = processBitmap(current, effectiveAdj)

        // 9. Blur Tool (Radial / Linear / Full Bokeh)
        if (proState.blurMode != "None" && proState.blurIntensity > 0.02f) {
            current = applyBlur(current, proState.blurMode, proState.blurIntensity, proState.blurRadius)
        }

        // 10. Effect Tool (Light Leak, Neon Prism, Bokeh Orbs, VHS, Lens Flare, Mirror)
        if (proState.fxType != "None") {
            current = applyFxEffect(current, proState.fxType, proState.fxIntensity)
        }

        // 11. Add Overlay (Double Exposure / Picture-in-Picture)
        if (proState.overlay.bitmap != null) {
            current = applyDoubleExposureAdd(
                current,
                proState.overlay.bitmap,
                proState.overlay.xNorm,
                proState.overlay.yNorm,
                proState.overlay.scale,
                proState.overlay.opacity,
                proState.overlay.blendMode
            )
        }

        // 12. Bake Draw Strokes, Text Layers, Sticker Layers (when saving or previewing final composite)
        if (bakeOverlaysOnResult) {
            current = bakeOverlays(current, proState.textLayers, proState.stickerLayers, proState.drawStrokes)
        }

        // 13. Canvas Fit (Aspect Ratio Padding with Blur/Color/Gradient BG)
        if (proState.fitRatio != "Original") {
            current = applyCanvasFit(current, proState.fitRatio, proState.fitBgType, proState.fitBgColorArgb)
        }

        // 14. Frame & Template
        if (proState.frameStyle != "None") {
            current = applyFrame(current, proState.frameStyle, proState.frameThickness, proState.frameColorArgb)
        }
        if (proState.templateId != "None") {
            current = applyTemplate(current, proState.templateId, proState.templateCaption)
        }

        return current
    }

    /**
     * Backward-compatible processBitmap: handles Preset, FilterSpec, and all 17 Adjust fields!
     */
    fun processBitmap(bitmap: Bitmap, adjustments: PhotoAdjustments): Bitmap {
        var working = bitmap.copy(Bitmap.Config.ARGB_8888, true)

        // Map legacy AiPreset if selected without filterId
        val presetSaturationBoost = when (adjustments.preset) {
            AiPreset.HDR_VIVID -> 0.35f
            AiPreset.PORTRAIT_PRO, AiPreset.PORTRAIT_STUDIO -> 0.15f
            AiPreset.CYBER_MATRIX, AiPreset.CYBERPUNK_NEON -> 0.40f
            AiPreset.NOIR_MONOCHROME -> -1f
            AiPreset.VINTAGE_FILM -> -0.25f
            AiPreset.WARM_SUNSET -> 0.25f
            AiPreset.COLD_STEEL -> -0.3f
            else -> 0f
        }
        val presetContrastBoost = when (adjustments.preset) {
            AiPreset.SUPER_RES_4K -> 0.18f
            AiPreset.HDR_VIVID -> 0.32f
            AiPreset.CYBER_MATRIX, AiPreset.CYBERPUNK_NEON -> 0.25f
            AiPreset.NOIR_MONOCHROME -> 0.35f
            else -> 0f
        }
        val presetSharpen = when (adjustments.preset) {
            AiPreset.SUPER_RES_4K -> 0.85f
            AiPreset.HDR_VIVID -> 0.55f
            AiPreset.PORTRAIT_PRO -> 0.35f
            else -> 0f
        }

        // Resolve active FilterSpec
        val filterSpec = if (adjustments.filterId != "none") {
            PhotoFilterCatalog.allFilters.firstOrNull { it.id == adjustments.filterId }
        } else null

        val fi = adjustments.filterIntensity.coerceIn(0f, 1f)

        // Apply Special Mode Filters first if present (Sketch, Glitch, Emboss, Neon)
        if (filterSpec != null && filterSpec.specialMode.isNotEmpty() && fi > 0.01f) {
            working = applySpecialFilter(working, filterSpec.specialMode, fi)
        }

        // Auto Adjust: compute histogram bounds and stretch contrast & balance
        var autoGain = 1f
        var autoBias = 0f
        if (adjustments.autoAdjust > 0.01f) {
            val stats = computeMinMaxLuminance(working)
            val span = (stats.second - stats.first).coerceAtLeast(30)
            val idealGain = (255f / span).coerceIn(1f, 2.2f)
            val idealBias = -stats.first * idealGain
            autoGain = 1f + (idealGain - 1f) * adjustments.autoAdjust
            autoBias = idealBias * adjustments.autoAdjust
        }

        // Combined ColorMatrix adjustments
        val totalBrightness = (adjustments.brightness * 110f) + ((filterSpec?.brightness ?: 0f) * 140f * fi)
        val totalContrast = ((1f + adjustments.contrast * 0.85f + presetContrastBoost) *
                (1f + ((filterSpec?.contrast ?: 1f) - 1f) * fi) * autoGain).coerceIn(0.25f, 3.0f)
        val totalSat = ((1f + adjustments.saturation + presetSaturationBoost) *
                (1f + ((filterSpec?.saturation ?: 1f) - 1f) * fi)).coerceIn(0f, 2.6f)
        val totalWarmth = adjustments.warmth + ((filterSpec?.warmth ?: 0f) * fi) +
                (if (adjustments.preset == AiPreset.WARM_SUNSET) 0.35f else if (adjustments.preset == AiPreset.COLD_STEEL) -0.35f else 0f)
        val totalTint = adjustments.tint + ((filterSpec?.tint ?: 0f) * fi)
        val totalHueDeg = (adjustments.hue * 180f) + ((filterSpec?.hueDeg ?: 0f) * fi)

        val cm = ColorMatrix()

        // 1. Saturation
        val satMatrix = ColorMatrix().apply { setSaturation(totalSat) }
        cm.postConcat(satMatrix)

        // 2. Hue rotation
        if (abs(totalHueDeg) > 0.5f) {
            cm.postConcat(createHueMatrix(totalHueDeg))
        }

        // 3. Contrast & Brightness & Auto-Levels
        val translate = 128f * (1f - totalContrast) + totalBrightness + autoBias
        val cbMatrix = ColorMatrix(
            floatArrayOf(
                totalContrast, 0f, 0f, 0f, translate,
                0f, totalContrast, 0f, 0f, translate,
                0f, 0f, totalContrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(cbMatrix)

        // 4. Warmth & Tint
        if (abs(totalWarmth) > 0.005f || abs(totalTint) > 0.005f) {
            val rShift = totalWarmth * 42f + totalTint * 18f
            val gShift = -totalTint * 28f
            val bShift = -totalWarmth * 42f + totalTint * 18f
            val wtMatrix = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, rShift,
                    0f, 1f, 0f, 0f, gShift,
                    0f, 0f, 1f, 0f, bShift,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            cm.postConcat(wtMatrix)
        }

        val canvas = Canvas(working)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) }
        val filteredCopy = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
        Canvas(filteredCopy).drawBitmap(working, 0f, 0f, paint)
        working = filteredCopy

        // Pixel-level passes: Shadow, Highlight, Curve, Fade, Partial, HSL, Grain
        val totalFade = (adjustments.fade + (filterSpec?.fade ?: 0f) * fi).coerceIn(0f, 1f)
        val totalGrain = (adjustments.grain + (filterSpec?.grain ?: 0f) * fi).coerceIn(0f, 1f)
        val hasHsl = abs(adjustments.hslHue) > 0.01f || abs(adjustments.hslSat) > 0.01f || abs(adjustments.hslLight) > 0.01f
        val hasCurve = abs(adjustments.curveShadow) > 0.01f || abs(adjustments.curveMid) > 0.01f || abs(adjustments.curveHighlight) > 0.01f
        val needsPixelPass = abs(adjustments.shadow) > 0.01f ||
                abs(adjustments.highlight) > 0.01f ||
                totalFade > 0.01f ||
                totalGrain > 0.01f ||
                adjustments.partial > 0.01f ||
                adjustments.enhance > 0.01f ||
                hasHsl || hasCurve

        if (needsPixelPass) {
            applyPixelAdjustments(
                working,
                shadow = adjustments.shadow,
                highlight = adjustments.highlight,
                fade = totalFade,
                grain = totalGrain,
                partial = adjustments.partial,
                enhance = adjustments.enhance,
                curveShadow = adjustments.curveShadow,
                curveMid = adjustments.curveMid,
                curveHighlight = adjustments.curveHighlight,
                curveChannel = adjustments.curveChannel,
                hslChannel = adjustments.hslChannel,
                hslHue = adjustments.hslHue,
                hslSat = adjustments.hslSat,
                hslLight = adjustments.hslLight
            )
        }

        // Unsharp Mask / Sharpen Convolution
        val totalSharp = maxOf(adjustments.sharpness, presetSharpen) + (adjustments.enhance * 0.55f)
        if (totalSharp > 0.02f) {
            working = applySharpen(working, totalSharp.coerceIn(0f, 2f))
        }

        // Vignette overlay
        val totalVignette = (adjustments.vignette + (filterSpec?.vignette ?: 0f) * fi).coerceIn(0f, 1f)
        if (totalVignette > 0.01f) {
            applyVignetteOverlay(working, totalVignette)
        }

        return working
    }

    private fun createHueMatrix(degrees: Float): ColorMatrix {
        val rad = Math.toRadians(degrees.toDouble())
        val cosVal = cos(rad).toFloat()
        val sinVal = sin(rad).toFloat()
        val lumR = 0.213f
        val lumG = 0.715f
        val lumB = 0.072f
        return ColorMatrix(
            floatArrayOf(
                lumR + cosVal * (1 - lumR) + sinVal * (-lumR),
                lumG + cosVal * (-lumG) + sinVal * (-lumG),
                lumB + cosVal * (-lumB) + sinVal * (1 - lumB),
                0f, 0f,
                lumR + cosVal * (-lumR) + sinVal * 0.143f,
                lumG + cosVal * (1 - lumG) + sinVal * 0.140f,
                lumB + cosVal * (-lumB) + sinVal * (-0.283f),
                0f, 0f,
                lumR + cosVal * (-lumR) + sinVal * (-(1 - lumR)),
                lumG + cosVal * (-lumG) + sinVal * lumG,
                lumB + cosVal * (1 - lumB) + sinVal * lumB,
                0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    private fun computeMinMaxLuminance(bmp: Bitmap): Pair<Int, Int> {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        var minL = 255
        var maxL = 0
        val step = maxOf(1, pixels.size / 4000)
        var i = 0
        while (i < pixels.size) {
            val c = pixels[i]
            val l = (((c shr 16) and 0xFF) * 77 + ((c shr 8) and 0xFF) * 150 + (c and 0xFF) * 29) shr 8
            if (l < minL) minL = l
            if (l > maxL) maxL = l
            i += step
        }
        return minL to maxL
    }

    private fun applyPixelAdjustments(
        bmp: Bitmap,
        shadow: Float,
        highlight: Float,
        fade: Float,
        grain: Float,
        partial: Float,
        enhance: Float,
        curveShadow: Float,
        curveMid: Float,
        curveHighlight: Float,
        curveChannel: Int,
        hslChannel: Int,
        hslHue: Float,
        hslSat: Float,
        hslLight: Float
    ) {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        // Precompute 256-entry Tone LUT for Shadow, Highlight, Fade, Enhance S-curve, Curve
        val lutR = IntArray(256)
        val lutG = IntArray(256)
        val lutB = IntArray(256)
        for (v in 0..255) {
            val x = v / 255f
            // Base tonal shift
            var y = x
            // Shadow lift/crush applies strongest when x < 0.5
            if (shadow != 0f) {
                val weight = (1f - x).pow(2f)
                y += shadow * 0.38f * weight
            }
            // Highlight recover/boost applies strongest when x > 0.5
            if (highlight != 0f) {
                val weight = x.pow(2f)
                y += highlight * 0.38f * weight
            }
            // Enhance micro S-curve
            if (enhance > 0f) {
                val sCurve = x - 0.14f * enhance * sin(2f * Math.PI.toFloat() * x)
                y = y * (1f - enhance * 0.45f) + sCurve * (enhance * 0.45f)
            }
            // Fade lifts black point
            if (fade > 0f) {
                val lift = fade * 0.22f
                y = lift + y * (1f - lift * 0.7f)
            }
            val clampedBase = (y * 255f).roundToInt().coerceIn(0, 255)

            // Apply Curve per channel
            fun evalCurve(inVal: Int): Int {
                val cx = inVal / 255f
                val wSh = (1f - cx).pow(2f)
                val wMid = 2f * cx * (1f - cx)
                val wHi = cx.pow(2f)
                val cy = cx + curveShadow * 0.35f * wSh + curveMid * 0.35f * wMid + curveHighlight * 0.35f * wHi
                return (cy * 255f).roundToInt().coerceIn(0, 255)
            }

            val curved = evalCurve(clampedBase)
            lutR[v] = if (curveChannel == 0 || curveChannel == 1) curved else clampedBase
            lutG[v] = if (curveChannel == 0 || curveChannel == 2) curved else clampedBase
            lutB[v] = if (curveChannel == 0 || curveChannel == 3) curved else clampedBase
        }

        val hasHsl = abs(hslHue) > 0.01f || abs(hslSat) > 0.01f || abs(hslLight) > 0.01f
        val targetHueCenter = hslChannel * 45f // 8 channels across 360 deg
        val hsv = FloatArray(3)
        val cxCenter = w / 2f
        val cyCenter = h / 2f
        val maxRad = hypot(cxCenter, cyCenter).coerceAtLeast(1f)
        val rng = Random(1337)

        for (y in 0 until h) {
            val rowOffset = y * w
            val dy = (y - cyCenter)
            for (x in 0 until w) {
                val idx = rowOffset + x
                val c = pixels[idx]
                val a = c ushr 24
                var r = lutR[(c shr 16) and 0xFF]
                var g = lutG[(c shr 8) and 0xFF]
                var b = lutB[c and 0xFF]

                // Partial radial spotlight boost
                if (partial > 0.01f) {
                    val dist = hypot((x - cxCenter), dy) / (maxRad * 0.65f)
                    if (dist < 1f) {
                        val boost = ((1f - dist).pow(1.6f) * partial * 65f).toInt()
                        r = (r + boost).coerceAtMost(255)
                        g = (g + boost).coerceAtMost(255)
                        b = (b + boost).coerceAtMost(255)
                    }
                }

                // Selective HSL channel adjustment
                if (hasHsl) {
                    android.graphics.Color.RGBToHSV(r, g, b, hsv)
                    var dHue = abs(hsv[0] - targetHueCenter)
                    if (dHue > 180f) dHue = 360f - dHue
                    if (dHue < 45f && hsv[1] > 0.08f) {
                        val wMask = 1f - (dHue / 45f)
                        hsv[0] = (hsv[0] + hslHue * 40f * wMask + 360f) % 360f
                        hsv[1] = (hsv[1] + hslSat * 0.6f * wMask).coerceIn(0f, 1f)
                        hsv[2] = (hsv[2] + hslLight * 0.35f * wMask).coerceIn(0f, 1f)
                        val outCol = android.graphics.Color.HSVToColor(a, hsv)
                        r = (outCol shr 16) and 0xFF
                        g = (outCol shr 8) and 0xFF
                        b = outCol and 0xFF
                    }
                }

                // 35mm Film Grain synthesis
                if (grain > 0.01f) {
                    val noise = ((rng.nextFloat() - 0.5f) * grain * 70f).toInt()
                    r = (r + noise).coerceIn(0, 255)
                    g = (g + noise).coerceIn(0, 255)
                    b = (b + noise).coerceIn(0, 255)
                }

                pixels[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun applySharpen(bmp: Bitmap, amount: Float): Bitmap {
        val w = bmp.width
        val h = bmp.height
        val src = IntArray(w * h)
        val dst = IntArray(w * h)
        bmp.getPixels(src, 0, w, 0, 0, w, h)
        System.arraycopy(src, 0, dst, 0, src.size)

        val strength = (amount * 0.65f).coerceIn(0f, 1.4f)
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = src[idx]
                val up = src[idx - w]
                val down = src[idx + w]
                val left = src[idx - 1]
                val right = src[idx + 1]

                val a = c ushr 24
                val cR = (c shr 16) and 0xFF
                val cG = (c shr 8) and 0xFF
                val cB = c and 0xFF

                val avgR = (((up shr 16) and 0xFF) + ((down shr 16) and 0xFF) + ((left shr 16) and 0xFF) + ((right shr 16) and 0xFF)) shr 2
                val avgG = (((up shr 8) and 0xFF) + ((down shr 8) and 0xFF) + ((left shr 8) and 0xFF) + ((right shr 8) and 0xFF)) shr 2
                val avgB = ((up and 0xFF) + (down and 0xFF) + (left and 0xFF) + (right and 0xFF)) shr 2

                val outR = (cR + ((cR - avgR) * strength).toInt()).coerceIn(0, 255)
                val outG = (cG + ((cG - avgG) * strength).toInt()).coerceIn(0, 255)
                val outB = (cB + ((cB - avgB) * strength).toInt()).coerceIn(0, 255)
                dst[idx] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
            }
        }
        return Bitmap.createBitmap(dst, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyVignetteOverlay(bmp: Bitmap, amount: Float) {
        val canvas = Canvas(bmp)
        val cx = bmp.width / 2f
        val cy = bmp.height / 2f
        val radius = hypot(cx, cy) * 0.98f
        val alpha = (amount * 210).toInt().coerceIn(0, 230)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(0x00000000, 0x00000000, (alpha shl 24)),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat(), paint)
    }

    /**
     * Special convolution/channel filters: Sketch SK-1..SK-4, Glitch RGB/RG/GB/Video, Emboss, Neon
     */
    private fun applySpecialFilter(bmp: Bitmap, mode: String, intensity: Float): Bitmap {
        val w = bmp.width
        val h = bmp.height
        val src = IntArray(w * h)
        val dst = IntArray(w * h)
        bmp.getPixels(src, 0, w, 0, 0, w, h)
        System.arraycopy(src, 0, dst, 0, src.size)

        when (mode) {
            "HDR" -> {
                // Boost local saturation and micro-contrast
                for (i in src.indices) {
                    val c = src[i]
                    val a = c ushr 24
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    val lum = (r * 77 + g * 150 + b * 29) shr 8
                    val boost = 1f + 0.28f * intensity
                    val nr = (lum + (r - lum) * boost).toInt().coerceIn(0, 255)
                    val ng = (lum + (g - lum) * boost).toInt().coerceIn(0, 255)
                    val nb = (lum + (b - lum) * boost).toInt().coerceIn(0, 255)
                    dst[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
            "SKETCH_1", "SKETCH_2", "SKETCH_3", "SKETCH_4" -> {
                val thresh = when (mode) {
                    "SKETCH_2" -> 18
                    "SKETCH_3" -> 28
                    else -> 36
                }
                for (y in 1 until h - 1) {
                    val row = y * w
                    for (x in 1 until w - 1) {
                        val idx = row + x
                        val c = src[idx]
                        val right = src[idx + 1]
                        val down = src[idx + w]
                        val l1 = (((c shr 16) and 0xFF) * 77 + ((c shr 8) and 0xFF) * 150 + (c and 0xFF) * 29) shr 8
                        val l2 = (((right shr 16) and 0xFF) * 77 + ((right shr 8) and 0xFF) * 150 + (right and 0xFF) * 29) shr 8
                        val l3 = (((down shr 16) and 0xFF) * 77 + ((down shr 8) and 0xFF) * 150 + (down and 0xFF) * 29) shr 8
                        val edge = abs(l1 - l2) + abs(l1 - l3)
                        val ink = (255 - edge * 4).coerceIn(0, 255)
                        val paper = if (mode == "SKETCH_2") (if (ink < 140 || l1 < 75) 20 else 245) else ((ink * 0.7f + l1 * 0.3f).toInt()).coerceIn(0, 255)
                        val r = if (mode == "SKETCH_4") (paper * 1.04f).toInt().coerceAtMost(255) else paper
                        val g = if (mode == "SKETCH_4") (paper * 0.96f).toInt() else paper
                        val b = if (mode == "SKETCH_4") (paper * 0.84f).toInt() else paper
                        val origR = (c shr 16) and 0xFF
                        val origG = (c shr 8) and 0xFF
                        val origB = c and 0xFF
                        val fr = (origR * (1f - intensity) + r * intensity).toInt()
                        val fg = (origG * (1f - intensity) + g * intensity).toInt()
                        val fb = (origB * (1f - intensity) + b * intensity).toInt()
                        dst[idx] = (c and 0xFF000000.toInt()) or (fr shl 16) or (fg shl 8) or fb
                    }
                }
            }
            "EMBOSS" -> {
                for (y in 1 until h - 1) {
                    val row = y * w
                    for (x in 1 until w - 1) {
                        val idx = row + x
                        val tl = src[idx - w - 1]
                        val br = src[idx + w + 1]
                        val dr = (((br shr 16) and 0xFF) - ((tl shr 16) and 0xFF))
                        val dg = (((br shr 8) and 0xFF) - ((tl shr 8) and 0xFF))
                        val db = ((br and 0xFF) - (tl and 0xFF))
                        val diff = ((dr + dg + db) / 3 + 128).coerceIn(0, 255)
                        dst[idx] = (src[idx] and 0xFF000000.toInt()) or (diff shl 16) or (diff shl 8) or diff
                    }
                }
            }
            "GLITCH_RGB", "GLITCH_RG", "GLITCH_GB", "VIDEO_GLITCH" -> {
                val shift = (maxOf(6, w / 45) * intensity).toInt()
                for (y in 0 until h) {
                    val row = y * w
                    val sliceJitter = if (mode == "VIDEO_GLITCH" && (y / 14) % 5 == 0) (shift * 1.6f).toInt() else 0
                    for (x in 0 until w) {
                        val rx = (x - shift + sliceJitter).coerceIn(0, w - 1)
                        val bx = (x + shift + sliceJitter).coerceIn(0, w - 1)
                        val gx = (x + sliceJitter).coerceIn(0, w - 1)
                        val r = (src[row + rx] shr 16) and 0xFF
                        val g = (src[row + if (mode == "GLITCH_RG") bx else gx] shr 8) and 0xFF
                        val b = (src[row + if (mode == "GLITCH_RG") gx else bx]) and 0xFF
                        val scanDim = if (mode == "VIDEO_GLITCH" && y % 4 == 0) 0.82f else 1f
                        dst[row + x] = (src[row + x] and 0xFF000000.toInt()) or
                                ((r * scanDim).toInt() shl 16) or
                                ((g * scanDim).toInt() shl 8) or
                                (b * scanDim).toInt()
                    }
                }
            }
            "NEON" -> {
                for (y in 1 until h - 1) {
                    val row = y * w
                    for (x in 1 until w - 1) {
                        val idx = row + x
                        val c = src[idx]
                        val right = src[idx + 1]
                        val down = src[idx + w]
                        val er = minOf(255, (abs(((c shr 16) and 0xFF) - ((right shr 16) and 0xFF)) + abs(((c shr 16) and 0xFF) - ((down shr 16) and 0xFF))) * 3)
                        val eg = minOf(255, (abs(((c shr 8) and 0xFF) - ((right shr 8) and 0xFF)) + abs(((c shr 8) and 0xFF) - ((down shr 8) and 0xFF))) * 4)
                        val eb = minOf(255, (abs((c and 0xFF) - (right and 0xFF)) + abs((c and 0xFF) - (down and 0xFF))) * 5)
                        dst[idx] = (c and 0xFF000000.toInt()) or (er shl 16) or (eg shl 8) or eb
                    }
                }
            }
        }
        return Bitmap.createBitmap(dst, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Tool 1: Real Crop, Rotate, Flip, and Straighten
     */
    fun applyCropAndTransform(
        bmp: Bitmap,
        aspectRatio: String,
        rotationDeg: Int,
        flipH: Boolean,
        flipV: Boolean,
        straightenDeg: Float
    ): Bitmap {
        if (aspectRatio == "Free" && rotationDeg == 0 && !flipH && !flipV && abs(straightenDeg) < 0.2f) {
            return bmp
        }
        var working = bmp
        if (rotationDeg != 0 || flipH || flipV || abs(straightenDeg) >= 0.2f) {
            val matrix = Matrix()
            val scaleFactor = if (abs(straightenDeg) >= 0.2f) {
                1f + abs(sin(Math.toRadians(straightenDeg.toDouble())).toFloat()) * 0.65f
            } else 1f
            matrix.postScale(if (flipH) -scaleFactor else scaleFactor, if (flipV) -scaleFactor else scaleFactor)
            matrix.postRotate(rotationDeg.toFloat() + straightenDeg)
            val rotated = Bitmap.createBitmap(working, 0, 0, working.width, working.height, matrix, true)
            if (abs(straightenDeg) >= 0.2f) {
                val cw = working.width.coerceAtMost(rotated.width)
                val ch = working.height.coerceAtMost(rotated.height)
                working = Bitmap.createBitmap(
                    rotated,
                    ((rotated.width - cw) / 2).coerceAtLeast(0),
                    ((rotated.height - ch) / 2).coerceAtLeast(0),
                    cw,
                    ch
                )
            } else {
                working = rotated
            }
        }

        val targetRatio = when (aspectRatio) {
            "1:1" -> 1f
            "4:3" -> 4f / 3f
            "3:4" -> 3f / 4f
            "16:9" -> 16f / 9f
            "9:16" -> 9f / 16f
            "4:5" -> 4f / 5f
            else -> return working
        }

        val curRatio = working.width.toFloat() / working.height.toFloat()
        val cropW: Int
        val cropH: Int
        if (curRatio > targetRatio) {
            cropH = working.height
            cropW = (cropH * targetRatio).toInt().coerceIn(1, working.width)
        } else {
            cropW = working.width
            cropH = (cropW / targetRatio).toInt().coerceIn(1, working.height)
        }
        val startX = ((working.width - cropW) / 2).coerceAtLeast(0)
        val startY = ((working.height - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(working, startX, startY, cropW, cropH)
    }

    /**
     * Tool 4: Real ToonTap Cartoonizer (Quantization + Sobel Ink Contour + Pop Vibrance)
     */
    fun applyToonTap(bmp: Bitmap, style: String, intensity: Float): Bitmap {
        if (style == "None" || intensity <= 0.02f) return bmp
        // Smooth flat areas first via downscale/upscale
        val smoothed = fastBoxBlur(bmp, 2, blendWithOriginal = 0.2f)
        val w = smoothed.width
        val h = smoothed.height
        val src = IntArray(w * h)
        val dst = IntArray(w * h)
        smoothed.getPixels(src, 0, w, 0, 0, w, h)
        val orig = IntArray(w * h)
        bmp.getPixels(orig, 0, w, 0, 0, w, h)

        val step = when (style) {
            "Comic Pop" -> 56
            "3D Cartoon" -> 34
            "Anime Ink" -> 42
            "Oil Paint" -> 28
            else -> 38 // Cyber Toon
        }

        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = src[idx]
                val right = src[idx + 1]
                val down = src[idx + w]
                val l1 = (((c shr 16) and 0xFF) + ((c shr 8) and 0xFF) + (c and 0xFF)) / 3
                val l2 = (((right shr 16) and 0xFF) + ((right shr 8) and 0xFF) + (right and 0xFF)) / 3
                val l3 = (((down shr 16) and 0xFF) + ((down shr 8) and 0xFF) + (down and 0xFF)) / 3
                val isEdge = (abs(l1 - l2) + abs(l1 - l3)) > (if (style == "Anime Ink") 24 else 32)

                var r = (((c shr 16) and 0xFF) / step) * step + step / 2
                var g = (((c shr 8) and 0xFF) / step) * step + step / 2
                var b = ((c and 0xFF) / step) * step + step / 2

                if (style == "Cyber Toon") {
                    b = minOf(255, (b * 1.25f).toInt())
                    g = minOf(255, (g * 1.12f).toInt())
                } else if (style == "Comic Pop" || style == "3D Cartoon") {
                    r = minOf(255, (r * 1.08f).toInt())
                    g = minOf(255, (g * 1.06f).toInt())
                }

                if (isEdge && style != "Oil Paint") {
                    val edgeTint = if (style == "Cyber Toon") 0xFF00E5FF.toInt() else 0xFF101218.toInt()
                    r = (edgeTint shr 16) and 0xFF
                    g = (edgeTint shr 8) and 0xFF
                    b = edgeTint and 0xFF
                }

                val oc = orig[idx]
                val fr = (((oc shr 16) and 0xFF) * (1f - intensity) + r.coerceIn(0, 255) * intensity).toInt()
                val fg = (((oc shr 8) and 0xFF) * (1f - intensity) + g.coerceIn(0, 255) * intensity).toInt()
                val fb = ((oc and 0xFF) * (1f - intensity) + b.coerceIn(0, 255) * intensity).toInt()
                dst[idx] = (oc and 0xFF000000.toInt()) or (fr shl 16) or (fg shl 8) or fb
            }
        }
        return Bitmap.createBitmap(dst, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Tool 5: Real Beautify (Skin Softening + Luminance Brighten + Warm Glow + Contrast Eye-Pop)
     */
    fun applyBeautify(bmp: Bitmap, smooth: Float, brighten: Float, glow: Float, eyePop: Float): Bitmap {
        var working = bmp
        if (smooth > 0.02f) {
            working = fastBoxBlur(working, radius = 3, blendWithOriginal = (1f - smooth * 0.68f).coerceIn(0.25f, 1f))
        }
        val adj = PhotoAdjustments(
            brightness = brighten * 0.25f + glow * 0.12f,
            warmth = glow * 0.25f,
            saturation = glow * 0.18f,
            contrast = eyePop * 0.18f,
            sharpness = eyePop * 0.85f
        )
        return processBitmap(working, adj)
    }

    /**
     * Tool 6: Real Magic Object Remover / Inpainting along painted user strokes
     */
    fun applyInpaintRemove(
        bmp: Bitmap,
        strokes: List<List<Pair<Float, Float>>>,
        brushRadiusNorm: Float
    ): Bitmap {
        if (strokes.isEmpty()) return bmp
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        val mask = BooleanArray(w * h)
        val radiusPx = (minOf(w, h) * brushRadiusNorm).toInt().coerceIn(8, 90)
        val r2 = radiusPx * radiusPx

        for (stroke in strokes) {
            for (pt in stroke) {
                val cx = (pt.first * w).toInt().coerceIn(0, w - 1)
                val cy = (pt.second * h).toInt().coerceIn(0, h - 1)
                val minY = (cy - radiusPx).coerceAtLeast(0)
                val maxY = (cy + radiusPx).coerceAtMost(h - 1)
                val minX = (cx - radiusPx).coerceAtLeast(0)
                val maxX = (cx + radiusPx).coerceAtMost(w - 1)
                for (y in minY..maxY) {
                    val dy = y - cy
                    for (x in minX..maxX) {
                        val dx = x - cx
                        if (dx * dx + dy * dy <= r2) {
                            mask[y * w + x] = true
                        }
                    }
                }
            }
        }

        // Multi-pass diffusion inward from unmasked perimeter pixels
        val out = pixels.clone()
        val ringDist = (radiusPx * 1.4f).toInt().coerceAtLeast(12)
        for (pass in 0 until 4) {
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val idx = y * w + x
                    if (!mask[idx]) continue
                    var sumR = 0
                    var sumG = 0
                    var sumB = 0
                    var count = 0
                    val dirs = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1, 1 to 1, -1 to -1, 1 to -1, -1 to 1)
                    for ((dx, dy) in dirs) {
                        var sx = x + dx
                        var sy = y + dy
                        var steps = 1
                        while (sx in 0 until w && sy in 0 until h && steps <= ringDist) {
                            val sIdx = sy * w + sx
                            if (!mask[sIdx] || pass > 0) {
                                val c = out[sIdx]
                                sumR += (c shr 16) and 0xFF
                                sumG += (c shr 8) and 0xFF
                                sumB += c and 0xFF
                                count++
                                break
                            }
                            sx += dx * 2
                            sy += dy * 2
                            steps += 2
                        }
                    }
                    if (count > 0) {
                        out[idx] = (0xFF shl 24) or ((sumR / count) shl 16) or ((sumG / count) shl 8) or (sumB / count)
                    }
                }
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Tool 7: Real Add Photo / Double Exposure Layer
     */
    fun applyDoubleExposureAdd(
        base: Bitmap,
        overlay: Bitmap,
        xNorm: Float,
        yNorm: Float,
        scale: Float,
        opacity: Float,
        blendMode: String
    ): Bitmap {
        val res = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(res)
        val targetW = (res.width * scale).toInt().coerceAtLeast(32)
        val targetH = (targetW * overlay.height.toFloat() / maxOf(1, overlay.width)).toInt().coerceAtLeast(32)
        val scaledOverlay = Bitmap.createScaledBitmap(overlay, targetW, targetH, true)
        val left = res.width * xNorm - targetW / 2f
        val top = res.height * yNorm - targetH / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = (opacity * 255).toInt().coerceIn(0, 255)
            xfermode = when (blendMode) {
                "Screen" -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                "Multiply" -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                "Overlay" -> PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
                else -> null
            }
        }
        canvas.drawBitmap(scaledOverlay, left, top, paint)
        return res
    }

    /**
     * Tool 8: Real Photo Frames (Polaroid, Classic, Dark, Neon Cyber, Gold Sovereign, Film Strip)
     */
    fun applyFrame(bmp: Bitmap, style: String, thickness: Float, frameColorArgb: Int): Bitmap {
        if (style == "None") return bmp
        val pad = (minOf(bmp.width, bmp.height) * (0.03f + thickness * 0.08f)).toInt().coerceAtLeast(12)
        val bottomExtra = if (style == "Polaroid") pad * 3 else pad
        val outW = bmp.width + pad * 2
        val outH = bmp.height + pad + bottomExtra
        val res = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(res)

        when (style) {
            "Neon" -> {
                canvas.drawColor(0xFF040812.toInt())
                val neonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, 0f, outW.toFloat(), outH.toFloat(), intArrayOf(0xFF00E5FF.toInt(), 0xFFFF2A85.toInt(), 0xFF00FF9D.toInt()), null, Shader.TileMode.CLAMP)
                    this.style = Paint.Style.STROKE
                    strokeWidth = pad * 0.45f
                }
                canvas.drawRect(pad * 0.5f, pad * 0.5f, outW - pad * 0.5f, outH - pad * 0.5f, neonPaint)
            }
            "Gold" -> {
                val gPaint = Paint().apply {
                    shader = LinearGradient(0f, 0f, outW.toFloat(), outH.toFloat(), intArrayOf(0xFFFDE68A.toInt(), 0xFFD97706.toInt(), 0xFFF59E0B.toInt()), null, Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), gPaint)
            }
            "Dark" -> canvas.drawColor(0xFF0D1117.toInt())
            "Film" -> {
                canvas.drawColor(0xFF111111.toInt())
                val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE2E8F0.toInt() }
                val step = maxOf(28, outH / 12)
                for (y in step / 2 until outH step step) {
                    canvas.drawRoundRect(pad * 0.2f, y.toFloat(), pad * 0.75f, y + step * 0.45f, 4f, 4f, holePaint)
                    canvas.drawRoundRect(outW - pad * 0.75f, y.toFloat(), outW - pad * 0.2f, y + step * 0.45f, 4f, 4f, holePaint)
                }
            }
            else -> canvas.drawColor(frameColorArgb)
        }

        canvas.drawBitmap(bmp, pad.toFloat(), pad.toFloat(), null)
        if (style == "Polaroid") {
            val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF334155.toInt()
                textSize = pad * 1.1f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }
            canvas.drawText("03 ASI • Sovereign Moment", outW / 2f, outH - pad * 1.1f, txtPaint)
        }
        return res
    }

    /**
     * Tool 9: Real Aspect Ratio Fit (Blur / Solid Color / Gradient background)
     */
    fun applyCanvasFit(bmp: Bitmap, ratioStr: String, bgType: String, bgColorArgb: Int): Bitmap {
        val ratio = when (ratioStr) {
            "1:1" -> 1f
            "4:5" -> 4f / 5f
            "9:16" -> 9f / 16f
            "16:9" -> 16f / 9f
            "3:4" -> 3f / 4f
            else -> return bmp
        }
        val baseDim = maxOf(bmp.width, bmp.height).coerceAtLeast(600)
        val outW: Int
        val outH: Int
        if (ratio >= 1f) {
            outW = baseDim
            outH = (baseDim / ratio).toInt()
        } else {
            outH = baseDim
            outW = (baseDim * ratio).toInt()
        }

        val res = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(res)

        when (bgType) {
            "Blur" -> {
                val bgScaled = Bitmap.createScaledBitmap(bmp, outW, outH, true)
                val blurredBg = fastBoxBlur(bgScaled, 14, blendWithOriginal = 0f)
                canvas.drawBitmap(blurredBg, 0f, 0f, null)
            }
            "Gradient" -> {
                val gp = Paint().apply {
                    shader = LinearGradient(0f, 0f, outW.toFloat(), outH.toFloat(), intArrayOf(0xFF041428.toInt(), 0xFF0A2E4D.toInt(), 0xFF1D1038.toInt()), null, Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), gp)
            }
            else -> canvas.drawColor(bgColorArgb)
        }

        val fitScale = minOf(outW.toFloat() / bmp.width, outH.toFloat() / bmp.height)
        val dw = (bmp.width * fitScale).toInt()
        val dh = (bmp.height * fitScale).toInt()
        val drawBmp = Bitmap.createScaledBitmap(bmp, dw, dh, true)
        canvas.drawBitmap(drawBmp, (outW - dw) / 2f, (outH - dh) / 2f, null)
        return res
    }

    /**
     * Tool 10: Real Pro Templates
     */
    fun applyTemplate(bmp: Bitmap, templateId: String, caption: String): Bitmap {
        if (templateId == "None") return bmp
        val res = bmp.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(res)
        val w = res.width.toFloat()
        val h = res.height.toFloat()

        when (templateId) {
            "Magazine" -> {
                val topBand = Paint().apply { color = 0x55000000 }
                canvas.drawRect(0f, 0f, w, h * 0.18f, topBand)
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFFFFF.toInt()
                    textSize = w * 0.11f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    letterSpacing = 0.14f
                }
                canvas.drawText("VOGUE 03", w / 2f, h * 0.12f, titlePaint)
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFBBF24.toInt()
                    textSize = w * 0.042f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.LEFT
                }
                canvas.drawText(caption.ifBlank { "SOVEREIGN EDITION" }, w * 0.06f, h * 0.88f, subPaint)
            }
            "Cyber03" -> {
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF00E5FF.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = w * 0.015f
                }
                canvas.drawRect(w * 0.04f, h * 0.04f, w * 0.96f, h * 0.96f, border)
                val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC041222.toInt() }
                canvas.drawRoundRect(w * 0.08f, h * 0.83f, w * 0.92f, h * 0.93f, 18f, 18f, badgeBg)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF00E5FF.toInt()
                    textSize = w * 0.042f
                    typeface = Typeface.MONOSPACE
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("[ 03 GLOBAL ASI • ${caption.take(20)} ]", w / 2f, h * 0.895f, txt)
            }
            "Travel" -> {
                val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFFFFF.toInt()
                    textSize = w * 0.065f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    setShadowLayer(12f, 0f, 4f, 0xAA000000.toInt())
                }
                canvas.drawText(caption.ifBlank { "EXPLORE THE WORLD" }, w / 2f, h * 0.52f, stampPaint)
            }
            else -> {
                // Minimal / Exhibition
                val frame = applyFrame(res, "Classic", 0.7f, 0xFFFFFFFF.toInt())
                return frame
            }
        }
        return res
    }

    /**
     * Tool 13: Real DSLR Bokeh Blur (Radial Focus / Linear Tilt-Shift / Full Blur)
     */
    fun applyBlur(bmp: Bitmap, mode: String, intensity: Float, focusRadiusNorm: Float): Bitmap {
        if (mode == "None" || intensity <= 0.02f) return bmp
        val blurRadius = (2 + intensity * 16).roundToInt().coerceIn(2, 22)
        val blurred = fastBoxBlur(bmp, blurRadius, blendWithOriginal = 0f)
        if (mode == "Full") return blurred

        val w = bmp.width
        val h = bmp.height
        val sharpPx = IntArray(w * h)
        val blurPx = IntArray(w * h)
        bmp.getPixels(sharpPx, 0, w, 0, 0, w, h)
        blurred.getPixels(blurPx, 0, w, 0, 0, w, h)

        val cx = w / 2f
        val cy = h / 2f
        val maxR = minOf(w, h) * focusRadiusNorm.coerceIn(0.15f, 0.85f)

        for (y in 0 until h) {
            val row = y * w
            val dy = y - cy
            for (x in 0 until w) {
                val idx = row + x
                val distNorm = if (mode == "Radial") {
                    hypot(x - cx, dy) / maxR
                } else {
                    abs(dy) / (h * focusRadiusNorm * 0.5f).coerceAtLeast(20f)
                }
                val blendBlur = ((distNorm - 0.55f) / 0.55f).coerceIn(0f, 1f)
                if (blendBlur > 0.02f) {
                    val sc = sharpPx[idx]
                    val bc = blurPx[idx]
                    val r = (((sc shr 16) and 0xFF) * (1f - blendBlur) + ((bc shr 16) and 0xFF) * blendBlur).toInt()
                    val g = (((sc shr 8) and 0xFF) * (1f - blendBlur) + ((bc shr 8) and 0xFF) * blendBlur).toInt()
                    val b = ((sc and 0xFF) * (1f - blendBlur) + (bc and 0xFF) * blendBlur).toInt()
                    sharpPx[idx] = (sc and 0xFF000000.toInt()) or (r shl 16) or (g shl 8) or b
                }
            }
        }
        return Bitmap.createBitmap(sharpPx, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Tool 16: Real Subject/Sky Background Cutout + Background Replacement
     */
    fun applyCutout(bmp: Bitmap, mode: String, tolerance: Float, bgType: String): Bitmap {
        if (mode == "None") return bmp
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)

        // Sample average border color (top-left, top-right, center-top)
        val c1 = px[0]
        val c2 = px[w - 1]
        val c3 = px[w / 2]
        val bgR = (((c1 shr 16) and 0xFF) + ((c2 shr 16) and 0xFF) + ((c3 shr 16) and 0xFF)) / 3
        val bgG = (((c1 shr 8) and 0xFF) + ((c2 shr 8) and 0xFF) + ((c3 shr 8) and 0xFF)) / 3
        val bgB = ((c1 and 0xFF) + (c2 and 0xFF) + (c3 and 0xFF)) / 3
        val thresh = (35f + tolerance * 155f)

        val res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(res)

        when (bgType) {
            "White" -> canvas.drawColor(0xFFFFFFFF.toInt())
            "Cyber" -> {
                val p = Paint().apply {
                    shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), intArrayOf(0xFF020B18.toInt(), 0xFF004E92.toInt(), 0xFF00E5FF.toInt()), null, Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            "Sunset" -> {
                val p = Paint().apply {
                    shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(0xFF6A0572.toInt(), 0xFFFF6B6B.toInt(), 0xFFFFD93D.toInt()), null, Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            else -> {
                // Draw subtle checkerboard for Transparent mode
                val chk = Paint().apply { color = 0xFF1E293B.toInt() }
                canvas.drawColor(0xFF0F172A.toInt())
                val cell = maxOf(16, w / 24)
                for (yy in 0 until h step cell) {
                    for (xx in 0 until w step cell) {
                        if (((xx / cell) + (yy / cell)) % 2 == 0) {
                            canvas.drawRect(xx.toFloat(), yy.toFloat(), (xx + cell).toFloat(), (yy + cell).toFloat(), chk)
                        }
                    }
                }
            }
        }

        val cx = w / 2f
        val cy = h / 2f
        val cutPx = IntArray(w * h)
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val idx = row + x
                val c = px[idx]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val colorDist = sqrt(((r - bgR) * (r - bgR) + (g - bgG) * (g - bgG) + (b - bgB) * (b - bgB)).toFloat())
                val radialProtect = hypot((x - cx) / (w * 0.34f), (y - cy) / (h * 0.38f))
                val isSubject = when (mode) {
                    "Sky Cutout" -> y > h * 0.48f || colorDist > thresh
                    else -> radialProtect < 0.78f || colorDist > thresh
                }
                cutPx[idx] = if (isSubject) {
                    (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                } else {
                    0x00000000
                }
            }
        }
        val fgBmp = Bitmap.createBitmap(cutPx, w, h, Bitmap.Config.ARGB_8888)
        canvas.drawBitmap(fgBmp, 0f, 0f, null)
        return res
    }

    /**
     * Tool 17: Real Body Tune (Waist Pinch / Height Proportion / Shoulder Balance)
     */
    fun applyBodyTune(bmp: Bitmap, slimAmount: Float, heightScale: Float, shoulderBalance: Float): Bitmap {
        val w = bmp.width
        val h = bmp.height
        val targetH = (h * (1f + heightScale * 0.18f)).toInt().coerceIn((h * 0.8f).toInt(), (h * 1.25f).toInt())
        val base = if (targetH != h) Bitmap.createScaledBitmap(bmp, w, targetH, true) else bmp
        if (abs(slimAmount) < 0.02f && abs(shoulderBalance) < 0.02f) return base

        val bw = base.width
        val bh = base.height
        val src = IntArray(bw * bh)
        val dst = IntArray(bw * bh)
        base.getPixels(src, 0, bw, 0, 0, bw, bh)

        val cx = bw / 2f
        val waistY = bh * 0.62f
        val shoulderY = bh * 0.44f
        for (y in 0 until bh) {
            val row = y * bw
            val waistInfluence = exp(-((y - waistY) / (bh * 0.18f)).pow(2f))
            val shoulderInfluence = exp(-((y - shoulderY) / (bh * 0.14f)).pow(2f))
            for (x in 0 until bw) {
                val dx = (x - cx) / (bw * 0.5f)
                val radial = exp(-(dx * dx) * 2.2f)
                val shift = (slimAmount * 0.18f * waistInfluence * radial - shoulderBalance * 0.14f * shoulderInfluence * radial)
                val srcX = (cx + (x - cx) * (1f + shift)).toInt().coerceIn(0, bw - 1)
                dst[row + x] = src[row + srcX]
            }
        }
        return Bitmap.createBitmap(dst, bw, bh, Bitmap.Config.ARGB_8888)
    }

    /**
     * Tool 18: Real Light & FX Overlays (Light Leak, Neon Prism, Bokeh Orbs, VHS, Lens Flare, Mirror)
     */
    fun applyFxEffect(bmp: Bitmap, fxType: String, intensity: Float): Bitmap {
        if (fxType == "None" || intensity <= 0.02f) return bmp
        val w = bmp.width
        val h = bmp.height
        if (fxType == "Mirror") {
            val res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(res)
            val leftHalf = Bitmap.createBitmap(bmp, 0, 0, w / 2, h)
            canvas.drawBitmap(leftHalf, 0f, 0f, null)
            val m = Matrix().apply { preScale(-1f, 1f) }
            val mirrored = Bitmap.createBitmap(leftHalf, 0, 0, leftHalf.width, leftHalf.height, m, false)
            canvas.drawBitmap(mirrored, (w / 2).toFloat(), 0f, null)
            return res
        }

        val res = bmp.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(res)
        val alpha = (intensity * 190).toInt().coerceIn(20, 230)

        when (fxType) {
            "Light Leak" -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, w * 0.7f, h * 0.8f,
                        intArrayOf((alpha shl 24) or 0xFF512F, (alpha / 2 shl 24) or 0xFFB300, 0x00000000),
                        null, Shader.TileMode.CLAMP
                    )
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            "Neon Prism" -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, h.toFloat(), w.toFloat(), 0f,
                        intArrayOf((alpha shl 24) or 0x00E5FF, 0x00000000, (alpha shl 24) or 0xFF2A85),
                        floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                    )
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            "Bokeh Orbs" -> {
                val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                }
                val rng = Random(99)
                for (i in 0..24) {
                    val ox = rng.nextFloat() * w
                    val oy = rng.nextFloat() * h
                    val orad = minOf(w, h) * (0.04f + rng.nextFloat() * 0.08f)
                    val col = if (i % 3 == 0) 0x00E5FF else if (i % 3 == 1) 0xFFAB40 else 0xF472B6
                    orbPaint.color = ((alpha / 2) shl 24) or col
                    canvas.drawCircle(ox, oy, orad, orbPaint)
                }
            }
            "VHS" -> {
                val linePaint = Paint().apply { color = (alpha / 2 shl 24) or 0x000000 }
                for (y in 0 until h step 5) {
                    canvas.drawLine(0f, y.toFloat(), w.toFloat(), y.toFloat(), linePaint)
                }
                val tsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = (alpha shl 24) or 0xFFFF88
                    textSize = w * 0.04f
                    typeface = Typeface.MONOSPACE
                }
                canvas.drawText("PLAY ► 03:48:00", w * 0.06f, h * 0.93f, tsPaint)
            }
            "Lens Flare" -> {
                val flare = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w * 0.8f, h * 0.2f, w * 0.55f,
                        intArrayOf((alpha shl 24) or 0xFFFFFF, (alpha / 2 shl 24) or 0xFFDF80, 0x00000000),
                        null, Shader.TileMode.CLAMP
                    )
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                }
                canvas.drawCircle(w * 0.8f, h * 0.2f, w * 0.55f, flare)
            }
        }
        return res
    }

    /**
     * Bakes freehand DrawStrokes, TextLayers, and StickerLayers permanently onto the output Bitmap
     */
    fun bakeOverlays(
        bmp: Bitmap,
        textLayers: List<TextLayerItem>,
        stickerLayers: List<StickerLayerItem>,
        drawStrokes: List<DrawStroke>
    ): Bitmap {
        if (textLayers.isEmpty() && stickerLayers.isEmpty() && drawStrokes.isEmpty()) return bmp
        val res = bmp.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(res)
        val w = res.width.toFloat()
        val h = res.height.toFloat()

        // 1. Freehand Draw Strokes
        for (stroke in drawStrokes) {
            if (stroke.points.size < 2) continue
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stroke.colorArgb
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = maxOf(3f, minOf(w, h) * stroke.strokeWidthNorm)
                if (stroke.isNeon) {
                    setShadowLayer(strokeWidth * 1.4f, 0f, 0f, stroke.colorArgb)
                }
            }
            val path = Path()
            path.moveTo(stroke.points[0].first * w, stroke.points[0].second * h)
            for (i in 1 until stroke.points.size) {
                path.lineTo(stroke.points[i].first * w, stroke.points[i].second * h)
            }
            canvas.drawPath(path, p)
        }

        // 2. Sticker Layers
        for (sticker in stickerLayers) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = minOf(w, h) * 0.14f * sticker.scale
                textAlign = Paint.Align.CENTER
            }
            val cx = sticker.xNorm * w
            val cy = sticker.yNorm * h + sp.textSize * 0.35f
            canvas.drawText(sticker.emoji, cx, cy, sp)
        }

        // 3. Text Layers
        for (txt in textLayers) {
            val scaledTextSize = (w * (txt.fontSizeSp / 360f)).coerceAtLeast(18f)
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = txt.colorArgb
                textSize = scaledTextSize
                textAlign = Paint.Align.CENTER
                typeface = when (txt.styleType) {
                    "Serif" -> Typeface.create(Typeface.SERIF, if (txt.isBold) Typeface.BOLD else Typeface.NORMAL)
                    "Mono" -> Typeface.create(Typeface.MONOSPACE, if (txt.isBold) Typeface.BOLD else Typeface.NORMAL)
                    else -> Typeface.create(Typeface.SANS_SERIF, if (txt.isBold) Typeface.BOLD else Typeface.NORMAL)
                }
                if (txt.styleType == "Neon") {
                    setShadowLayer(16f, 0f, 0f, txt.colorArgb)
                } else {
                    setShadowLayer(6f, 0f, 2f, 0xAA000000.toInt())
                }
            }
            val cx = txt.xNorm * w
            val cy = txt.yNorm * h
            if (txt.bgArgb != null) {
                val tw = tp.measureText(txt.text)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = txt.bgArgb }
                canvas.drawRoundRect(
                    cx - tw / 2f - 22f,
                    cy - scaledTextSize * 0.85f,
                    cx + tw / 2f + 22f,
                    cy + scaledTextSize * 0.3f,
                    16f, 16f, bgPaint
                )
            }
            canvas.drawText(txt.text, cx, cy, tp)
        }
        return res
    }

    /**
     * Fast two-pass separable box blur
     */
    fun fastBoxBlur(bmp: Bitmap, radius: Int, blendWithOriginal: Float = 0f): Bitmap {
        if (radius < 1) return bmp
        val w = bmp.width
        val h = bmp.height
        val pix = IntArray(w * h)
        bmp.getPixels(pix, 0, w, 0, 0, w, h)
        val orig = if (blendWithOriginal > 0f) pix.clone() else null

        val div = radius * 2 + 1
        val temp = IntArray(w * h)

        // Horizontal pass
        for (y in 0 until h) {
            val row = y * w
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -radius..radius) {
                val c = pix[row + k.coerceIn(0, w - 1)]
                rSum += (c shr 16) and 0xFF
                gSum += (c shr 8) and 0xFF
                bSum += c and 0xFF
            }
            for (x in 0 until w) {
                temp[row + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val addC = pix[row + (x + radius + 1).coerceIn(0, w - 1)]
                val remC = pix[row + (x - radius).coerceIn(0, w - 1)]
                rSum += ((addC shr 16) and 0xFF) - ((remC shr 16) and 0xFF)
                gSum += ((addC shr 8) and 0xFF) - ((remC shr 8) and 0xFF)
                bSum += (addC and 0xFF) - (remC and 0xFF)
            }
        }

        // Vertical pass
        for (x in 0 until w) {
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -radius..radius) {
                val c = temp[k.coerceIn(0, h - 1) * w + x]
                rSum += (c shr 16) and 0xFF
                gSum += (c shr 8) and 0xFF
                bSum += c and 0xFF
            }
            for (y in 0 until h) {
                val idx = y * w + x
                var r = rSum / div
                var g = gSum / div
                var b = bSum / div
                if (orig != null && blendWithOriginal > 0f) {
                    val oc = orig[idx]
                    r = (r * (1f - blendWithOriginal) + ((oc shr 16) and 0xFF) * blendWithOriginal).toInt()
                    g = (g * (1f - blendWithOriginal) + ((oc shr 8) and 0xFF) * blendWithOriginal).toInt()
                    b = (b * (1f - blendWithOriginal) + (oc and 0xFF) * blendWithOriginal).toInt()
                }
                pix[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                val addC = temp[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                val remC = temp[(y - radius).coerceIn(0, h - 1) * w + x]
                rSum += ((addC shr 16) and 0xFF) - ((remC shr 16) and 0xFF)
                gSum += ((addC shr 8) and 0xFF) - ((remC shr 8) and 0xFF)
                bSum += (addC and 0xFF) - (remC and 0xFF)
            }
        }
        return Bitmap.createBitmap(pix, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Zero-permission Gallery Save using Android MediaStore
     */
    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, title: String = "03_ASI_Photo"): String? {
        val fileName = "${title}_${System.currentTimeMillis()}.jpg"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/03GlobalASI")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return saveInternalFallback(context, bitmap, fileName)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 96, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                uri.toString()
            } else {
                saveInternalFallback(context, bitmap, fileName)
            }
        } catch (e: Exception) {
            saveInternalFallback(context, bitmap, fileName)
        }
    }

    private fun saveInternalFallback(context: Context, bitmap: Bitmap, fileName: String): String? {
        return try {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "03GlobalASI")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 96, out)
            }
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }
}
