package com.example.util

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.media.*
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import com.example.components.photostudio.PhotoFilterSpec
import com.example.components.videostudio.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.*

object VideoStudioEngine {

    // Thread-safe LRU cache of MediaMetadataRetriever instances keyed by URI string
    private val retrieverLock = Any()
    private val retrieverCache = object : LinkedHashMap<String, MediaMetadataRetriever>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, MediaMetadataRetriever>?): Boolean {
            if (size > 3) {
                eldest?.value?.let { mmr -> runCatching { mmr.release() } }
                return true
            }
            return false
        }
    }
    private val frameCache = object : LruCache<String, Bitmap>(32) {}
    private val lastClipFrameCache = object : LruCache<String, Bitmap>(16) {}

    private fun openMediaMetadataRetriever(
        context: Context,
        mmr: MediaMetadataRetriever,
        uri: Uri
    ): Boolean {
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            val fileOk = runCatching {
                mmr.setDataSource(uri.path)
                true
            }.getOrDefault(false)
            if (fileOk) return true
        }
        return runCatching {
            mmr.setDataSource(context, uri)
            true
        }.getOrElse {
            runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    mmr.setDataSource(pfd.fileDescriptor)
                } ?: throw IllegalStateException("Null ParcelFileDescriptor")
                true
            }.getOrDefault(false)
        }
    }

    private fun openRetrieverLocked(context: Context, uri: Uri): MediaMetadataRetriever? {
        val key = uri.toString()
        retrieverCache[key]?.let { return it }

        val mmr = MediaMetadataRetriever()
        return if (openMediaMetadataRetriever(context, mmr, uri)) {
            retrieverCache[key] = mmr
            mmr
        } else {
            runCatching { mmr.release() }
            null
        }
    }

    private fun decodeVideoFrameLocked(
        context: Context,
        uri: Uri,
        timeUs: Long,
        exactVideoFrames: Boolean
    ): Bitmap? = synchronized(retrieverLock) {
        val key = uri.toString()
        var mmr = openRetrieverLocked(context, uri) ?: return@synchronized null

        fun queryFrame(retriever: MediaMetadataRetriever): Bitmap? {
            val safeUs = timeUs.coerceAtLeast(0L)
            return if (exactVideoFrames) {
                runCatching { retriever.getFrameAtTime(safeUs, MediaMetadataRetriever.OPTION_CLOSEST) }.getOrNull()
                    ?: runCatching { retriever.getFrameAtTime(safeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) }.getOrNull()
                    ?: runCatching { retriever.getFrameAtTime(safeUs, MediaMetadataRetriever.OPTION_PREVIOUS_SYNC) }.getOrNull()
                    ?: runCatching { retriever.getFrameAtTime(-1L) }.getOrNull()
            } else {
                runCatching { retriever.getFrameAtTime(safeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) }.getOrNull()
                    ?: runCatching { retriever.getFrameAtTime(safeUs, MediaMetadataRetriever.OPTION_PREVIOUS_SYNC) }.getOrNull()
                    ?: runCatching { retriever.getFrameAtTime(-1L) }.getOrNull()
            }
        }

        val firstTry = queryFrame(mmr)
        if (firstTry != null) return@synchronized firstTry

        // Re-open retriever once in case native decoder state was invalidated
        retrieverCache.remove(key)?.let { stale -> runCatching { stale.release() } }
        mmr = openRetrieverLocked(context, uri) ?: return@synchronized null
        return@synchronized queryFrame(mmr)
    }

    private fun copyUriToLocalCacheFile(context: Context, uri: Uri): File? {
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            val existing = File(uri.path!!)
            if (existing.exists() && existing.length() > 0L) return existing
        }
        val cacheDir = File(context.cacheDir, "video_studio_clips").apply { mkdirs() }
        // Evict stale cached clips to keep app cache lean
        runCatching {
            val existingFiles = cacheDir.listFiles()?.sortedBy { it.lastModified() }.orEmpty()
            if (existingFiles.size > 16) {
                existingFiles.take(existingFiles.size - 12).forEach { it.delete() }
            }
        }
        val outFile = File(cacheDir, "clip_${UUID.randomUUID()}.mp4")
        val maxCopyBytes = 300L * 1024L * 1024L
        return try {
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                var total = 0L
                val buf = ByteArray(64 * 1024)
                FileOutputStream(outFile).use { output ->
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        total += read
                        if (total > maxCopyBytes) {
                            return@use false
                        }
                        output.write(buf, 0, read)
                    }
                }
                total > 0L
            } ?: false
            if (copied) outFile else {
                outFile.delete()
                null
            }
        } catch (_: Exception) {
            outFile.delete()
            null
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        val queried = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
        val raw = queried ?: uri.lastPathSegment?.substringAfterLast('/')
        return raw?.takeIf { it.isNotBlank() }?.take(18) ?: "Gallery Video"
    }

    fun buildDefaultSampleClips(): List<VideoClipItem> = emptyList()

    fun buildDemoClip(sampleType: String = "Welcome3D", durationMs: Long = 10_000L): VideoClipItem {
        val safeDur = durationMs.coerceIn(3000L, 60_000L)
        val thumbs = (0 until 4).map { i ->
            createSampleVideoFrame(sampleType, (safeDur * i) / 4L, 120, 160)
        }
        val title = when (sampleType) {
            "Hypersonic" -> "Hypersonic 3D Clip"
            "Cyberpunk" -> "Cyberpunk 3D Clip"
            else -> "03 Hologram Demo"
        }
        return VideoClipItem(
            id = UUID.randomUUID().toString(),
            title = title,
            sampleType = sampleType,
            rawDurationMs = safeDur,
            trimStartMs = 0L,
            trimEndMs = safeDur,
            thumbnails = thumbs
        )
    }

    fun createSampleVideoFrame(
        sampleType: String,
        timeMs: Long,
        width: Int = 540,
        height: Int = 780
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val t = timeMs / 1000f

        when (sampleType) {
            "Hypersonic" -> {
                val bg = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, height.toFloat(),
                        intArrayOf(0xFF040B16.toInt(), 0xFF0B2239.toInt(), 0xFF1D1030.toInt()),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)

                val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x5500E5FF
                    strokeWidth = width * 0.004f
                }
                val cx = width / 2f
                val hy = height * 0.44f
                for (i in -5..5) {
                    canvas.drawLine(cx + i * width * 0.06f, hy, cx + i * width * 0.28f, height.toFloat(), gridPaint)
                }
                val scroll = ((t * 0.6f) % 1f)
                for (r in 1..6) {
                    val f = ((r / 6f + scroll) % 1f)
                    val y = hy + (height - hy) * (f * f)
                    canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
                }

                // Sun glow
                val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx, hy, width * 0.32f,
                        intArrayOf(0xFFFBBF24.toInt(), 0x99F97316.toInt(), 0x00000000),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(cx, hy, width * 0.32f, sunPaint)

                // Wireframe craft oscillating smoothly
                val cy = hy + sin(t * 2.8f) * height * 0.04f
                val wing = width * 0.14f
                val craftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    strokeWidth = width * 0.009f
                    style = Paint.Style.STROKE
                }
                val path = Path().apply {
                    moveTo(cx, cy - wing * 0.65f)
                    lineTo(cx - wing, cy + wing * 0.45f)
                    lineTo(cx + wing, cy + wing * 0.45f)
                    close()
                }
                canvas.drawPath(path, craftPaint)

                val hudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF00E5FF.toInt()
                    textSize = width * 0.042f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("03 HYPERSONIC • MACH 7.4", cx, height * 0.14f, hudPaint)
            }

            "Cyberpunk" -> {
                val bg = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, width.toFloat(), height.toFloat(),
                        intArrayOf(0xFF0B0518.toInt(), 0xFF1A0A2E.toInt(), 0xFF091B2D.toInt()),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)

                val bPaint = Paint()
                val colors = intArrayOf(0xFF14182B.toInt(), 0xFF1A1036.toInt(), 0xFF0F2438.toInt())
                for (i in 0..7) {
                    val bw = width / 8f
                    val bh = height * (0.35f + ((i * 37) % 35) / 100f)
                    bPaint.color = colors[i % colors.size]
                    canvas.drawRect(i * bw, height - bh, (i + 1) * bw - 4f, height.toFloat(), bPaint)
                    val neon = Paint().apply {
                        color = if (i % 2 == 0) 0xFFEC4899.toInt() else 0xFF00E5FF.toInt()
                    }
                    canvas.drawRect(i * bw + 8f, height - bh + 18f, (i + 1) * bw - 12f, height - bh + 25f, neon)
                }

                // Moving neon scan ring
                val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF00E5FF.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = width * 0.01f
                }
                val rad = width * (0.14f + 0.03f * sin(t * 3f))
                canvas.drawCircle(width / 2f, height * 0.34f, rad, ringPaint)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = width * 0.048f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("MUMBAI 2099 • 03 MATRIX", width / 2f, height * 0.14f, txt)
            }

            else -> {
                return createWelcome3DFrame(timeMs, width, height)
            }
        }
        return bmp
    }

    fun createWelcome3DFrame(
        timeMs: Long,
        width: Int = 540,
        height: Int = 780
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val t = timeMs / 1000f
        val cx = width / 2f
        val cy = height * 0.45f

        // Deep cyber gradient background
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF030712.toInt(), 0xFF0A1428.toInt(), 0xFF140D29.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 3D vanishing-point perspective floor grid
        val hy = height * 0.56f
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x4400E5FF
            strokeWidth = maxOf(1f, width * 0.003f)
        }
        for (i in -6..6) {
            canvas.drawLine(cx + i * width * 0.05f, hy, cx + i * width * 0.34f, height.toFloat(), gridPaint)
        }
        val scroll = (t * 0.55f) % 1f
        for (r in 1..7) {
            val f = ((r / 7f + scroll) % 1f)
            val y = hy + (height - hy) * (f * f)
            canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
        }

        // Ambient 3D halo behind text
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, width * 0.42f,
                intArrayOf(0x5500E5FF, 0x33FF5722, 0x00000000),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, width * 0.42f, glowPaint)

        // Orbiting 3D tilted holographic rings
        val ringR = width * 0.28f
        val ring1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xAA00E5FF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.5f, width * 0.006f)
        }
        val ring2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xAAFF5722.toInt()
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.5f, width * 0.006f)
        }
        canvas.save()
        canvas.rotate(-14f + sin(t * 1.4f) * 6f, cx, cy)
        canvas.drawOval(RectF(cx - ringR, cy - ringR * 0.36f, cx + ringR, cy + ringR * 0.36f), ring1)
        canvas.rotate(28f + cos(t * 1.1f) * 6f, cx, cy)
        canvas.drawOval(RectF(cx - ringR * 0.92f, cy - ringR * 0.32f, cx + ringR * 0.92f, cy + ringR * 0.32f), ring2)
        canvas.restore()

        // 3D Extruded "WELCOME TO"
        val welcomeSize = width * 0.078f
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = welcomeSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        for (depth in 6 downTo 1) {
            subPaint.color = if (depth > 3) 0xFF0F172A.toInt() else 0xFF1E3A8A.toInt()
            canvas.drawText("WELCOME TO", cx + depth * 1.4f, cy - height * 0.06f + depth * 1.4f, subPaint)
        }
        subPaint.color = 0xFFE0F2FE.toInt()
        canvas.drawText("WELCOME TO", cx, cy - height * 0.06f, subPaint)

        // 3D Extruded Hero "03"
        val heroSize = width * 0.24f
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = heroSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        for (depth in 12 downTo 1) {
            heroPaint.color = when {
                depth > 8 -> 0xFF090D1A.toInt()
                depth > 4 -> 0xFF9A3412.toInt()
                else -> 0xFF0284C7.toInt()
            }
            canvas.drawText("03", cx + depth * 1.8f, cy + height * 0.13f + depth * 1.8f, heroPaint)
        }
        heroPaint.shader = LinearGradient(
            cx - width * 0.15f, cy, cx + width * 0.15f, cy + height * 0.14f,
            intArrayOf(0xFF00E5FF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFF7043.toInt()),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawText("03", cx, cy + height * 0.13f, heroPaint)
        return bmp
    }

    suspend fun loadClipFromVideoUri(context: Context, uri: Uri): VideoClipItem? = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(context, uri)
        val cachedFile = copyUriToLocalCacheFile(context, uri)
        val effectiveUri = cachedFile?.let { Uri.fromFile(it) } ?: uri

        val mmr = MediaMetadataRetriever()
        try {
            if (!openMediaMetadataRetriever(context, mmr, effectiveUri)) return@withContext null

            val durStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            var durationMs = durStr?.toLongOrNull() ?: 0L
            if (durationMs <= 0L) {
                val ext = MediaExtractor()
                try {
                    val extOk = if (effectiveUri.scheme == "file" && !effectiveUri.path.isNullOrBlank()) {
                        runCatching { ext.setDataSource(effectiveUri.path!!); true }.getOrDefault(false)
                    } else false
                    if (!extOk) {
                        runCatching { ext.setDataSource(context, effectiveUri, null) }.onFailure {
                            context.contentResolver.openFileDescriptor(effectiveUri, "r")?.use { pfd ->
                                ext.setDataSource(pfd.fileDescriptor)
                            }
                        }
                    }
                    for (i in 0 until ext.trackCount) {
                        val fmt = ext.getTrackFormat(i)
                        if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                            val us = fmt.getLong(MediaFormat.KEY_DURATION)
                            if (us > 0L) {
                                durationMs = (us / 1000L)
                                break
                            }
                        }
                    }
                } catch (_: Exception) {
                } finally {
                    runCatching { ext.release() }
                }
            }
            val safeDurationMs = durationMs.coerceAtLeast(1000L)

            val thumbs = mutableListOf<Bitmap>()
            val count = 6
            for (i in 0 until count) {
                val us = ((safeDurationMs - 40L).coerceAtLeast(0L) * 1000L * i / count).coerceAtLeast(0L)
                val rawFrame = runCatching {
                    mmr.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }.getOrNull() ?: runCatching {
                    mmr.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST)
                }.getOrNull()
                if (rawFrame != null) {
                    thumbs.add(Bitmap.createScaledBitmap(rawFrame, 120, 160, true))
                }
            }
            if (thumbs.isEmpty()) {
                val fallbackFrame = runCatching { mmr.getFrameAtTime(-1L) }.getOrNull()
                if (fallbackFrame != null) {
                    val tb = Bitmap.createScaledBitmap(fallbackFrame, 120, 160, true)
                    repeat(4) { thumbs.add(tb) }
                }
            }
            val finalThumbs = if (thumbs.isNotEmpty()) {
                thumbs
            } else {
                listOf(
                    Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888).apply {
                        eraseColor(0xFF1E293B.toInt())
                    }
                )
            }
            VideoClipItem(
                id = UUID.randomUUID().toString(),
                title = displayName,
                uri = effectiveUri,
                rawDurationMs = safeDurationMs,
                trimStartMs = 0L,
                trimEndMs = safeDurationMs,
                thumbnails = finalThumbs
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { mmr.release() }
        }
    }

    suspend fun loadClipFromPhotoUri(context: Context, uri: Uri): VideoClipItem? = withContext(Dispatchers.IO) {
        try {
            val loaded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { d, _, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            val scale = minOf(960f / maxOf(loaded.width, 1), 960f / maxOf(loaded.height, 1), 1f)
            val scaled = Bitmap.createScaledBitmap(
                loaded,
                maxOf(16, (loaded.width * scale).toInt()),
                maxOf(16, (loaded.height * scale).toInt()),
                true
            )
            val thumb = Bitmap.createScaledBitmap(scaled, 120, 160, true)
            VideoClipItem(
                id = UUID.randomUUID().toString(),
                title = "Photo Clip (5s)",
                isPhotoClip = true,
                photoBitmap = scaled,
                rawDurationMs = 5000L,
                trimStartMs = 0L,
                trimEndMs = 5000L,
                thumbnails = listOf(thumb, thumb, thumb, thumb)
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Resolves active clip and local timestamp, extracts frame, and renders full edit pipeline
     */
    fun renderFrameAtTimelineMs(
        context: Context,
        project: VideoProjectState,
        timelineMs: Long,
        targetW: Int = 540,
        targetH: Int = 780,
        bypassFiltersAndAdjust: Boolean = false,
        exactVideoFrames: Boolean = false
    ): Bitmap {
        val clips = project.clips
        var baseFrame: Bitmap
        if (clips.isEmpty()) {
            baseFrame = createWelcome3DFrame(timelineMs, targetW, targetH)
        } else {
            // Locate clip on timeline
            var acc = 0L
            var activeIdx = clips.lastIndex
            var localTimelineMs = 0L
            for (i in clips.indices) {
                val d = clips[i].effectiveDurationMs
                if (timelineMs < acc + d || i == clips.lastIndex) {
                    activeIdx = i
                    localTimelineMs = (timelineMs - acc).coerceIn(0L, d)
                    break
                }
                acc += d
            }

            val clip = clips[activeIdx]
            baseFrame = extractClipFrame(context, clip, localTimelineMs, targetW, targetH, exactVideoFrames)

            // Check transition blend at start of clip (>0)
            if (activeIdx > 0 && localTimelineMs < 550L) {
                val prevClip = clips[activeIdx - 1]
                val trans = prevClip.transitionAfter
                if (trans != "None") {
                    val progress = (localTimelineMs / 550f).coerceIn(0f, 1f)
                    val prevEndFrame = extractClipFrame(
                        context,
                        prevClip,
                        prevClip.effectiveDurationMs,
                        baseFrame.width,
                        baseFrame.height,
                        exactVideoFrames
                    )
                    baseFrame = applyTransitionBlend(prevEndFrame, baseFrame, trans, progress)
                }
            }

            // Per-clip transform: Rotate / Flip / Crop
            if (clip.rotationDeg != 0 || clip.flipH || clip.flipV || clip.cropRatio != "Original") {
                baseFrame = PhotoEnhancerEngine.applyCropAndTransform(
                    baseFrame,
                    clip.cropRatio,
                    clip.rotationDeg,
                    clip.flipH,
                    clip.flipV,
                    0f
                )
            }
        }

        if (!bypassFiltersAndAdjust) {
            // Enhance preset
            var effAdj = project.adjustments
            if (project.enhancePreset != "None") {
                val s = project.enhanceStrength
                effAdj = when (project.enhancePreset) {
                    "4K Super-Res" -> effAdj.copy(
                        sharpness = maxOf(effAdj.sharpness, 0.85f * s),
                        enhance = maxOf(effAdj.enhance, 0.7f * s),
                        contrast = (effAdj.contrast + 0.14f * s).coerceIn(-1f, 1f)
                    )
                    "HDR Pro" -> effAdj.copy(
                        enhance = maxOf(effAdj.enhance, 0.9f * s),
                        shadow = (effAdj.shadow + 0.25f * s).coerceIn(-1f, 1f),
                        saturation = (effAdj.saturation + 0.25f * s).coerceIn(-1f, 1f)
                    )
                    "Denoise" -> {
                        baseFrame = PhotoEnhancerEngine.fastBoxBlur(baseFrame, 1, 0.55f)
                        effAdj.copy(sharpness = maxOf(effAdj.sharpness, 0.2f * s))
                    }
                    "Stabilize" -> {
                        // Center 92% optical stabilization crop
                        val mw = (baseFrame.width * 0.04f).toInt()
                        val mh = (baseFrame.height * 0.04f).toInt()
                        if (baseFrame.width > mw * 2 + 16 && baseFrame.height > mh * 2 + 16) {
                            baseFrame = Bitmap.createBitmap(baseFrame, mw, mh, baseFrame.width - mw * 2, baseFrame.height - mh * 2)
                        }
                        effAdj
                    }
                    else -> effAdj
                }
            }

            // Video Filter spec -> PhotoAdjustments merge
            val filterSpec = VideoFilterCatalog.allFilters.firstOrNull { it.spec.id == project.filterId }?.spec
            baseFrame = applyVideoFilterAndAdjust(baseFrame, filterSpec, project.filterIntensity, effAdj, project.colorOverlayAmount, project.colorOverlayHue)

            // Video Effect
            if (project.videoEffect != "None") {
                baseFrame = applyVideoEffect(baseFrame, project.videoEffect, project.videoEffectIntensity, timelineMs)
            }
        }

        // BG Canvas Aspect Ratio Fit
        if (project.bgRatio != "Original") {
            baseFrame = PhotoEnhancerEngine.applyCanvasFit(
                baseFrame,
                project.bgRatio,
                project.bgMode,
                project.bgColorArgb
            )
        }

        // PiP Layer
        project.pipLayer?.let { pip ->
            baseFrame = drawPipOverlay(baseFrame, pip)
        }

        // Template Frame
        if (project.templateId != "None") {
            baseFrame = drawVideoTemplate(baseFrame, project.templateId, project.templateCaption)
        }

        // Timed Stickers, Texts, and Captions
        baseFrame = drawTimeSyncedOverlays(baseFrame, project, timelineMs)

        return baseFrame
    }

    private fun extractClipFrame(
        context: Context,
        clip: VideoClipItem,
        localTimelineMs: Long,
        targetW: Int,
        targetH: Int,
        exactVideoFrames: Boolean = false
    ): Bitmap {
        val rawSpan = (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(100L)
        val scaledOffset = (localTimelineMs * clip.speed).toLong().coerceIn(0L, rawSpan)
        val mediaMs = if (clip.isReversed) {
            (clip.trimEndMs - scaledOffset).coerceIn(clip.trimStartMs, clip.trimEndMs)
        } else {
            (clip.trimStartMs + scaledOffset).coerceIn(clip.trimStartMs, clip.trimEndMs)
        }

        if (clip.isPhotoClip) {
            val src = clip.photoBitmap ?: clip.thumbnails.firstOrNull()
            if (src != null) {
                // Subtle Ken Burns gentle zoom over photo clip
                val frac = (localTimelineMs / clip.effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
                val zoom = 1f + frac * 0.08f
                val cropW = (src.width / zoom).toInt().coerceAtLeast(16)
                val cropH = (src.height / zoom).toInt().coerceAtLeast(16)
                val sx = ((src.width - cropW) / 2).coerceAtLeast(0)
                val sy = ((src.height - cropH) / 2).coerceAtLeast(0)
                val cropped = Bitmap.createBitmap(src, sx, sy, cropW, cropH)
                return Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
            }
            return Bitmap.createBitmap(targetW.coerceAtLeast(16), targetH.coerceAtLeast(16), Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.BLACK)
            }
        }

        if (clip.uri != null) {
            val stepMs = if (exactVideoFrames) 40L else 100L
            val maxSeekMs = (clip.rawDurationMs - 40L).coerceAtLeast(0L)
            val safeMediaMs = mediaMs.coerceIn(0L, maxSeekMs)
            val bucketMs = (safeMediaMs / stepMs) * stepMs
            val cacheKey = "${clip.id}_${bucketMs}_${targetW}x${targetH}_${if (exactVideoFrames) 1 else 0}"
            frameCache.get(cacheKey)?.let { cached ->
                lastClipFrameCache.put(clip.id, cached)
                return cached
            }
            val extracted = decodeVideoFrameLocked(context, clip.uri, safeMediaMs * 1000L, exactVideoFrames)
            if (extracted != null) {
                val scale = minOf(targetW.toFloat() / maxOf(extracted.width, 1), targetH.toFloat() / maxOf(extracted.height, 1), 1.5f)
                val outW = maxOf(16, (extracted.width * scale).toInt())
                val outH = maxOf(16, (extracted.height * scale).toInt())
                val scaled = Bitmap.createScaledBitmap(extracted, outW, outH, true)
                frameCache.put(cacheKey, scaled)
                lastClipFrameCache.put(clip.id, scaled)
                return scaled
            }

            // Real video clip fallback: never render synthetic "WELCOME TO 03" graphic
            lastClipFrameCache.get(clip.id)?.let { prevGood ->
                val sc = minOf(targetW.toFloat() / maxOf(prevGood.width, 1), targetH.toFloat() / maxOf(prevGood.height, 1), 1.5f)
                return Bitmap.createScaledBitmap(prevGood, maxOf(16, (prevGood.width * sc).toInt()), maxOf(16, (prevGood.height * sc).toInt()), true)
            }
            if (clip.thumbnails.isNotEmpty()) {
                val frac = (localTimelineMs.toFloat() / clip.effectiveDurationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                val thumbIdx = ((clip.thumbnails.size - 1) * frac).roundToInt().coerceIn(0, clip.thumbnails.lastIndex)
                val tb = clip.thumbnails[thumbIdx]
                val sc = minOf(targetW.toFloat() / maxOf(tb.width, 1), targetH.toFloat() / maxOf(tb.height, 1))
                val outW = maxOf(16, (tb.width * sc).toInt())
                val outH = maxOf(16, (tb.height * sc).toInt())
                return Bitmap.createScaledBitmap(tb, outW, outH, true)
            }
            return Bitmap.createBitmap(targetW.coerceAtLeast(16), targetH.coerceAtLeast(16), Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.BLACK)
            }
        }

        return createSampleVideoFrame(clip.sampleType, mediaMs, targetW, targetH)
    }

    fun applyVideoFilterAndAdjust(
        source: Bitmap,
        filterSpec: PhotoFilterSpec?,
        filterIntensity: Float,
        adj: PhotoAdjustments,
        colorOverlayAmount: Float = 0f,
        colorOverlayHue: Float = 0f
    ): Bitmap {
        val fi = if (filterSpec == null || filterSpec.id == "original") 0f else filterIntensity.coerceIn(0f, 1f)
        val merged = if (filterSpec != null && fi > 0.01f) {
            adj.copy(
                filterId = "none",
                hue = (adj.hue + (filterSpec.hueDeg / 180f) * fi).coerceIn(-1f, 1f),
                fade = (adj.fade + filterSpec.fade * fi).coerceIn(0f, 1f),
                grain = (adj.grain + filterSpec.grain * fi).coerceIn(0f, 1f),
                vignette = (adj.vignette + filterSpec.vignette * fi).coerceIn(0f, 1f)
            )
        } else {
            adj.copy(filterId = "none")
        }
        var working = PhotoEnhancerEngine.processBitmap(source, merged)

        if (filterSpec != null && fi > 0.01f) {
            val cm = ColorMatrix()
            val sat = 1f + (filterSpec.saturation - 1f) * fi
            val con = 1f + (filterSpec.contrast - 1f) * fi
            val bri = filterSpec.brightness * 120f * fi
            cm.postConcat(ColorMatrix().apply { setSaturation(sat) })
            val t = 128f * (1f - con) + bri
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        con, 0f, 0f, 0f, t,
                        0f, con, 0f, 0f, t,
                        0f, 0f, con, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            if (abs(filterSpec.warmth) > 0.01f || abs(filterSpec.tint) > 0.01f) {
                val rS = (filterSpec.warmth * 38f + filterSpec.tint * 18f) * fi
                val gS = -filterSpec.tint * 24f * fi
                val bS = (-filterSpec.warmth * 38f + filterSpec.tint * 18f) * fi
                cm.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1f, 0f, 0f, 0f, rS,
                            0f, 1f, 0f, 0f, gS,
                            0f, 0f, 1f, 0f, bS,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            val out = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) }
            Canvas(out).drawBitmap(working, 0f, 0f, paint)
            working = out
        }

        if (colorOverlayAmount > 0.02f) {
            val res = working.copy(Bitmap.Config.ARGB_8888, true)
            val c = Canvas(res)
            val hsv = floatArrayOf((colorOverlayHue * 360f).coerceIn(0f, 360f), 0.7f, 1f)
            val tintColor = Color.HSVToColor((colorOverlayAmount * 110).toInt().coerceIn(0, 140), hsv)
            c.drawColor(tintColor, PorterDuff.Mode.SRC_ATOP)
            working = res
        }

        return working
    }

    private fun applyTransitionBlend(prev: Bitmap, curr: Bitmap, type: String, progress: Float): Bitmap {
        val w = curr.width
        val h = curr.height
        val res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(res)
        val prevScaled = if (prev.width == w && prev.height == h) prev else Bitmap.createScaledBitmap(prev, w, h, true)

        when (type) {
            "Slide" -> {
                val dx = w * (1f - progress)
                canvas.drawBitmap(prevScaled, dx - w, 0f, null)
                canvas.drawBitmap(curr, dx, 0f, null)
            }
            "Wipe" -> {
                canvas.drawBitmap(prevScaled, 0f, 0f, null)
                canvas.save()
                canvas.clipRect(0f, 0f, w * progress, h.toFloat())
                canvas.drawBitmap(curr, 0f, 0f, null)
                canvas.restore()
            }
            "Zoom" -> {
                canvas.drawBitmap(prevScaled, 0f, 0f, null)
                val s = 0.5f + 0.5f * progress
                canvas.save()
                canvas.scale(s, s, w / 2f, h / 2f)
                val p = Paint().apply { alpha = (progress * 255).toInt() }
                canvas.drawBitmap(curr, 0f, 0f, p)
                canvas.restore()
            }
            "Glitch" -> {
                canvas.drawBitmap(curr, 0f, 0f, null)
                if (progress < 0.7f) {
                    val gp = Paint().apply { alpha = ((1f - progress) * 180).toInt() }
                    canvas.drawBitmap(prevScaled, (sin(progress * 40f) * 28f), 0f, gp)
                }
            }
            else -> {
                // Dissolve
                canvas.drawBitmap(prevScaled, 0f, 0f, null)
                val p = Paint().apply { alpha = (progress * 255).toInt() }
                canvas.drawBitmap(curr, 0f, 0f, p)
            }
        }
        return res
    }

    private fun applyVideoEffect(bmp: Bitmap, effect: String, intensity: Float, timeMs: Long): Bitmap {
        val w = bmp.width
        val h = bmp.height
        val t = timeMs / 1000f
        return when (effect) {
            "Glitch", "RGB Split" -> {
                val res = PhotoEnhancerEngine.processBitmap(
                    bmp,
                    PhotoAdjustments(filterId = if (effect == "RGB Split") "gl_rgb" else "gl_video", filterIntensity = intensity)
                )
                if (effect == "Glitch") {
                    val c = Canvas(res)
                    val bandY = ((t * 140f) % h)
                    val p = Paint().apply { color = 0x5500E5FF }
                    c.drawRect(0f, bandY, w.toFloat(), bandY + h * 0.04f, p)
                }
                res
            }
            "VHS" -> PhotoEnhancerEngine.applyFxEffect(bmp, "VHS", intensity)
            "Mirror" -> PhotoEnhancerEngine.applyFxEffect(bmp, "Mirror", 1f)
            "Zoom Pulse" -> {
                val pulse = 1f + (0.04f + 0.14f * intensity) * abs(sin(t * 4f))
                val res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val c = Canvas(res)
                c.save()
                c.scale(pulse, pulse, w / 2f, h / 2f)
                c.drawBitmap(bmp, 0f, 0f, null)
                c.restore()
                res
            }
            "Shake" -> {
                val dx = sin(t * 36f) * 18f * intensity
                val dy = cos(t * 28f) * 12f * intensity
                val res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val c = Canvas(res)
                c.drawColor(Color.BLACK)
                c.drawBitmap(bmp, dx, dy, null)
                res
            }
            "Cinema Bars" -> {
                val res = bmp.copy(Bitmap.Config.ARGB_8888, true)
                val c = Canvas(res)
                val barH = h * (0.08f + 0.08f * intensity)
                val p = Paint().apply { color = Color.BLACK }
                c.drawRect(0f, 0f, w.toFloat(), barH, p)
                c.drawRect(0f, h - barH, w.toFloat(), h.toFloat(), p)
                res
            }
            "Sparkle" -> PhotoEnhancerEngine.applyFxEffect(bmp, "Bokeh Orbs", intensity)
            "Neon Edge" -> PhotoEnhancerEngine.applyFxEffect(bmp, "Neon Prism", intensity)
            else -> bmp
        }
    }

    private fun drawPipOverlay(base: Bitmap, pip: VideoPipLayer): Bitmap {
        val res = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(res)
        val w = res.width.toFloat()
        val h = res.height.toFloat()

        val pipW = w * pip.scale
        val aspect = pip.bitmap.height.toFloat() / maxOf(pip.bitmap.width, 1)
        val pipH = pipW * aspect
        val cx = pip.xNorm * w
        val cy = pip.yNorm * h
        val rect = RectF(cx - pipW / 2f, cy - pipH / 2f, cx + pipW / 2f, cy + pipH / 2f)

        canvas.save()
        val clipPath = Path()
        when (pip.shape) {
            "Circle" -> {
                val rad = minOf(pipW, pipH) / 2f
                clipPath.addCircle(cx, cy, rad, Path.Direction.CW)
            }
            "Rounded" -> clipPath.addRoundRect(rect, pipW * 0.12f, pipW * 0.12f, Path.Direction.CW)
            else -> clipPath.addRect(rect, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = (pip.opacity * 255).toInt().coerceIn(0, 255) }
        canvas.drawBitmap(pip.bitmap, null, rect, p)
        canvas.restore()

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = maxOf(2f, w * 0.005f)
        }
        canvas.drawPath(clipPath, border)
        return res
    }

    private fun drawVideoTemplate(base: Bitmap, templateId: String, caption: String): Bitmap {
        val res = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(res)
        val w = res.width.toFloat()
        val h = res.height.toFloat()

        when (templateId) {
            "03 Reel Intro" -> {
                val bar = Paint().apply { color = 0xAA0A0F1D.toInt() }
                canvas.drawRect(0f, 0f, w, h * 0.10f, bar)
                canvas.drawRect(0f, h * 0.88f, w, h, bar)
                val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFF5722.toInt()
                    textSize = w * 0.045f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(caption, w / 2f, h * 0.945f, tPaint)
            }
            "Tech Review" -> {
                val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC00E5FF.toInt() }
                canvas.drawRoundRect(RectF(w * 0.05f, h * 0.04f, w * 0.56f, h * 0.095f), 14f, 14f, badge)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = w * 0.032f
                    typeface = Typeface.DEFAULT_BOLD
                }
                canvas.drawText("03 TECH BENCHMARK", w * 0.08f, h * 0.075f, txt)
            }
            "Cyber Vlog" -> {
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFEC4899.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = w * 0.014f
                }
                canvas.drawRect(w * 0.02f, h * 0.02f, w * 0.98f, h * 0.98f, border)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = w * 0.036f
                    typeface = Typeface.MONOSPACE
                }
                canvas.drawText("REC ● $caption", w * 0.06f, h * 0.075f, txt)
            }
            "Cinematic" -> {
                val black = Paint().apply { color = Color.BLACK }
                canvas.drawRect(0f, 0f, w, h * 0.11f, black)
                canvas.drawRect(0f, h * 0.89f, w, h, black)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFE5E7EB.toInt()
                    textSize = w * 0.034f
                    letterSpacing = 0.25f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(caption.uppercase(), w / 2f, h * 0.95f, txt)
            }
        }
        return res
    }

    private fun drawTimeSyncedOverlays(base: Bitmap, project: VideoProjectState, timelineMs: Long): Bitmap {
        val activeTexts = project.textLayers.filter { timelineMs in it.startMs..it.endMs }
        val activeStickers = project.stickerLayers.filter { timelineMs in it.startMs..it.endMs }
        val activeCaptions = project.captions.filter { timelineMs in it.startMs..it.endMs }
        if (activeTexts.isEmpty() && activeStickers.isEmpty() && activeCaptions.isEmpty()) return base

        val res = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(res)
        val w = res.width.toFloat()
        val h = res.height.toFloat()

        for (st in activeStickers) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = minOf(w, h) * 0.13f * st.scale
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(st.emoji, st.xNorm * w, st.yNorm * h + sp.textSize * 0.35f, sp)
        }

        for (txt in activeTexts) {
            val sizePx = (w * (txt.fontSizeSp / 340f)).coerceAtLeast(18f)
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = txt.colorArgb
                textSize = sizePx
                textAlign = Paint.Align.CENTER
                typeface = when (txt.styleType) {
                    "Serif" -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    "Mono" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    else -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                setShadowLayer(6f, 0f, 2f, 0xAA000000.toInt())
            }
            val cx = txt.xNorm * w
            val cy = txt.yNorm * h
            if (txt.bgArgb != null) {
                val tw = tp.measureText(txt.text)
                val bgP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = txt.bgArgb }
                canvas.drawRoundRect(
                    cx - tw / 2f - 18f, cy - sizePx * 0.85f,
                    cx + tw / 2f + 18f, cy + sizePx * 0.3f,
                    14f, 14f, bgP
                )
            }
            canvas.drawText(txt.text, cx, cy, tp)
        }

        for (cap in activeCaptions) {
            val sizePx = (w * 0.05f).coerceAtLeast(18f)
            val cp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cap.colorArgb
                textSize = sizePx
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val tw = cp.measureText(cap.text)
            val cx = w / 2f
            val cy = h * 0.84f
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC000000.toInt() }
            canvas.drawRoundRect(
                cx - tw / 2f - 20f, cy - sizePx * 0.9f,
                cx + tw / 2f + 20f, cy + sizePx * 0.35f,
                16f, 16f, bg
            )
            canvas.drawText(cap.text, cx, cy, cp)
        }

        return res
    }

    /**
     * AI TRIM: Analyzes luminance motion deltas across clip frames and trims static/silent lead-in/out
     */
    suspend fun runAiSmartTrim(context: Context, clip: VideoClipItem): Pair<Long, Long> = withContext(Dispatchers.Default) {
        val rawDur = clip.rawDurationMs.coerceAtLeast(2000L)
        if (clip.uri == null) {
            // Trim intro/outro cleanly on sample clip
            val s = (rawDur * 0.12f).toLong()
            val e = (rawDur * 0.88f).toLong().coerceAtLeast(s + 1000L)
            return@withContext s to e
        }

        val samples = 10
        val scores = FloatArray(samples)
        var prevLuma = -1f
        for (i in 0 until samples) {
            val tMs = (rawDur * i) / samples
            val f = decodeVideoFrameLocked(context, clip.uri, tMs * 1000L, exactVideoFrames = false)
            if (f != null) {
                val tiny = Bitmap.createScaledBitmap(f, 32, 32, false)
                val pix = IntArray(32 * 32)
                tiny.getPixels(pix, 0, 32, 0, 0, 32, 32)
                var sum = 0f
                for (p in pix) {
                    val r = (p shr 16) and 0xFF
                    val g = (p shr 8) and 0xFF
                    val b = p and 0xFF
                    sum += 0.299f * r + 0.587f * g + 0.114f * b
                }
                val avg = sum / pix.size
                scores[i] = if (prevLuma >= 0f) abs(avg - prevLuma) else 5f
                prevLuma = avg
            }
        }
        val avgMotion = scores.average().toFloat()
        var firstActive = 0
        var lastActive = samples - 1
        while (firstActive < samples - 2 && scores[firstActive] < avgMotion * 0.5f) firstActive++
        while (lastActive > firstActive + 1 && scores[lastActive] < avgMotion * 0.5f) lastActive--
        val startMs = (rawDur * firstActive / samples).coerceIn(0L, rawDur - 1000L)
        val endMs = (rawDur * (lastActive + 1) / samples).coerceIn(startMs + 1000L, rawDur)
        startMs to endMs
    }

    /**
     * Generates a real playable 16-bit PCM .wav studio beat in app filesDir for MUSIC tracks
     */
    suspend fun generateStudioTrackWav(context: Context, trackName: String, durationSec: Int = 12): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "studio_music")
            if (!dir.exists()) dir.mkdirs()
            val safeName = trackName.replace(Regex("[^A-Za-z0-9]"), "_")
            val file = File(dir, "$safeName.wav")
            if (file.exists() && file.length() > 1000) return@withContext file.absolutePath

            val sampleRate = 22050
            val totalSamples = sampleRate * durationSec
            val pcm = ByteArray(totalSamples * 2)

            val chordFreqs = when {
                trackName.contains("Cyber", true) -> floatArrayOf(110f, 164.8f, 220f, 261.6f)
                trackName.contains("Epic", true) -> floatArrayOf(130.8f, 196f, 261.6f, 329.6f)
                trackName.contains("Chill", true) -> floatArrayOf(174.6f, 220f, 261.6f, 349.2f)
                else -> floatArrayOf(146.8f, 220f, 293.7f, 369.99f)
            }

            for (i in 0 until totalSamples) {
                val t = i.toFloat() / sampleRate
                val beatPos = (t * 2f) % 1f
                val stepIdx = ((t * 2f).toInt()) % chordFreqs.size
                val freq = chordFreqs[stepIdx]
                // Warm synth chord + kick pulse
                val pad = sin(2.0 * PI * freq * t) * 0.35 + sin(2.0 * PI * (freq * 1.5) * t) * 0.2
                val kickEnv = exp(-beatPos * 14f)
                val kick = sin(2.0 * PI * (55f + 90f * kickEnv) * t) * kickEnv * 0.45
                val sample = ((pad + kick) * 14000.0).toInt().coerceIn(-32767, 32767)
                pcm[i * 2] = (sample and 0xFF).toByte()
                pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
            }

            FileOutputStream(file).use { out ->
                writeWavHeader(out, totalSamples * 2L, sampleRate, 1, 16)
                out.write(pcm)
            }
            file.absolutePath
        }

    fun writeWavHeader(out: FileOutputStream, totalAudioLen: Long, sampleRate: Int, channels: Int, bitsPerSample: Int) {
        val totalDataLen = totalAudioLen + 36
        val byteRate = sampleRate * channels * bitsPerSample / 8L
        val header = ByteArray(44)
        header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte(); header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
        header[4] = (totalDataLen and 0xff).toByte()
        header[5] = ((totalDataLen shr 8) and 0xff).toByte()
        header[6] = ((totalDataLen shr 16) and 0xff).toByte()
        header[7] = ((totalDataLen shr 24) and 0xff).toByte()
        header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte(); header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte(); header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
        header[16] = 16; header[17] = 0; header[18] = 0; header[19] = 0
        header[20] = 1; header[21] = 0
        header[22] = channels.toByte(); header[23] = 0
        header[24] = (sampleRate and 0xff).toByte()
        header[25] = ((sampleRate shr 8) and 0xff).toByte()
        header[26] = ((sampleRate shr 16) and 0xff).toByte()
        header[27] = ((sampleRate shr 24) and 0xff).toByte()
        header[28] = (byteRate and 0xff).toByte()
        header[29] = ((byteRate shr 8) and 0xff).toByte()
        header[30] = ((byteRate shr 16) and 0xff).toByte()
        header[31] = ((byteRate shr 24) and 0xff).toByte()
        header[32] = (channels * bitsPerSample / 8).toByte(); header[33] = 0
        header[34] = bitsPerSample.toByte(); header[35] = 0
        header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte(); header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
        header[40] = (totalAudioLen and 0xff).toByte()
        header[41] = ((totalAudioLen shr 8) and 0xff).toByte()
        header[42] = ((totalAudioLen shr 16) and 0xff).toByte()
        header[43] = ((totalAudioLen shr 24) and 0xff).toByte()
        out.write(header, 0, 44)
    }

    /**
     * Real Microphone Voiceover Recorder using Android AudioRecord -> standard WAV file
     */
    class MicWavRecorder {
        private var isRecordingFlag = false
        private var audioRecord: AudioRecord? = null
        private var outputFile: File? = null

        @SuppressLint("MissingPermission")
        suspend fun recordToWav(
            context: Context,
            onLevel: (Float) -> Unit
        ): String? = withContext(Dispatchers.IO) {
            val sampleRate = 22050
            val bufSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val dir = File(context.filesDir, "voiceovers")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "vo_${System.currentTimeMillis()}.wav")
            outputFile = file

            return@withContext try {
                val rec = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufSize
                )
                if (rec.state != AudioRecord.STATE_INITIALIZED) {
                    rec.release()
                    return@withContext null
                }
                audioRecord = rec
                isRecordingFlag = true
                rec.startRecording()

                var totalBytes = 0L
                val shortBuf = ShortArray(bufSize / 2)
                val byteBuf = ByteArray(shortBuf.size * 2)

                FileOutputStream(file).use { out ->
                    writeWavHeader(out, 0L, sampleRate, 1, 16)
                    while (isActive && isRecordingFlag) {
                        val read = rec.read(shortBuf, 0, shortBuf.size)
                        if (read > 0) {
                            var maxAmp = 0
                            for (i in 0 until read) {
                                val s = shortBuf[i]
                                if (abs(s.toInt()) > maxAmp) maxAmp = abs(s.toInt())
                                byteBuf[i * 2] = (s.toInt() and 0xFF).toByte()
                                byteBuf[i * 2 + 1] = ((s.toInt() shr 8) and 0xFF).toByte()
                            }
                            out.write(byteBuf, 0, read * 2)
                            totalBytes += read * 2L
                            onLevel((maxAmp / 18000f).coerceIn(0f, 1f))
                        } else if (read < 0) {
                            break
                        }
                    }
                }

                // Patch WAV header sizes
                RandomAccessFile(file, "rw").use { raf ->
                    val dataLen = totalBytes
                    val totalLen = dataLen + 36L
                    raf.seek(4)
                    raf.write(
                        byteArrayOf(
                            (totalLen and 0xff).toByte(),
                            ((totalLen shr 8) and 0xff).toByte(),
                            ((totalLen shr 16) and 0xff).toByte(),
                            ((totalLen shr 24) and 0xff).toByte()
                        )
                    )
                    raf.seek(40)
                    raf.write(
                        byteArrayOf(
                            (dataLen and 0xff).toByte(),
                            ((dataLen shr 8) and 0xff).toByte(),
                            ((dataLen shr 16) and 0xff).toByte(),
                            ((dataLen shr 24) and 0xff).toByte()
                        )
                    )
                }

                try {
                    rec.stop()
                    rec.release()
                } catch (_: Exception) {}
                audioRecord = null
                if (totalBytes > 0) file.absolutePath else null
            } catch (_: Exception) {
                try {
                    audioRecord?.release()
                } catch (_: Exception) {}
                audioRecord = null
                null
            }
        }

        fun stop() {
            isRecordingFlag = false
        }
    }

    fun resolveExportDimensions(bgRatio: String, is1080p: Boolean): Pair<Int, Int> {
        val raw = when (bgRatio) {
            "16:9" -> if (is1080p) 1920 to 1088 else 1280 to 720
            "1:1" -> if (is1080p) 1088 to 1088 else 720 to 720
            "4:5" -> if (is1080p) 1088 to 1360 else 720 to 896
            "3:4" -> if (is1080p) 1088 to 1440 else 720 to 960
            else -> if (is1080p) 1088 to 1920 else 720 to 1280
        }
        return ((raw.first / 16) * 16).coerceAtLeast(320) to ((raw.second / 16) * 16).coerceAtLeast(320)
    }

    /**
     * Real H.264 MP4 (+ AAC Audio when clip audio/music/voiceover tracks exist) Exporter using MediaCodec + MediaMuxer + MediaStore.Video
     */
    suspend fun exportProjectToMp4(
        context: Context,
        project: VideoProjectState,
        width: Int = 720,
        height: Int = 1280,
        fps: Int = 24,
        onProgress: (Float) -> Unit
    ): String? = withContext(Dispatchers.Default) {
        val reqW = ((width / 16) * 16).coerceAtLeast(320)
        val reqH = ((height / 16) * 16).coerceAtLeast(320)

        fun align16(v: Int): Int = ((v / 16) * 16).coerceAtLeast(320)
        val scale720 = minOf(720f / reqW, 1280f / reqH, 1f)
        val scale480 = minOf(480f / reqW, 848f / reqH, 1f)
        val attemptConfigs = listOf(
            Triple(reqW, reqH, 3_500_000),
            Triple(align16((reqW * scale720).toInt()), align16((reqH * scale720).toInt()), 2_000_000),
            Triple(align16((reqW * scale480).toInt()), align16((reqH * scale480).toInt()), 1_200_000)
        ).distinctBy { it.first to it.second }

        val tempVideoFile = File(context.cacheDir, "03_video_only_${System.currentTimeMillis()}.mp4")
        val finalMuxFile = File(context.cacheDir, "03_video_export_${System.currentTimeMillis()}.mp4")
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var inputSurface: android.view.Surface? = null
        var muxerStarted = false

        try {
            var activeEncoder: MediaCodec? = null
            var activeSurface: android.view.Surface? = null
            var alignedW = reqW
            var alignedH = reqH

            for ((candW, candH, candBitrate) in attemptConfigs) {
                var candidate: MediaCodec? = null
                try {
                    val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, candW, candH).apply {
                        setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                        setInteger(MediaFormat.KEY_BIT_RATE, candBitrate)
                        setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                    }
                    candidate = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
                    candidate.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                    activeSurface = candidate.createInputSurface()
                    candidate.start()
                    activeEncoder = candidate
                    alignedW = candW
                    alignedH = candH
                    break
                } catch (_: Exception) {
                    runCatching { candidate?.release() }
                    runCatching { activeSurface?.release() }
                    activeSurface = null
                    activeEncoder = null
                }
            }

            val enc = activeEncoder ?: return@withContext null
            val surf = activeSurface ?: return@withContext null
            encoder = enc
            inputSurface = surf

            val activeMuxer = MediaMuxer(tempVideoFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = activeMuxer
            var trackIndex = -1
            val bufferInfo = MediaCodec.BufferInfo()

            val totalMs = project.totalDurationMs.coerceIn(1000L, 45_000L)
            val totalFrames = ((totalMs / 1000f) * fps).toInt().coerceAtLeast(24)

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    runCatching { enc.signalEndOfInputStream() }
                }
                var eosRetries = 0
                while (true) {
                    val outIdx = enc.dequeueOutputBuffer(bufferInfo, 10_000L)
                    if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (!endOfStream) break
                        eosRetries++
                        if (eosRetries >= 250) break
                    } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!muxerStarted) {
                            trackIndex = activeMuxer.addTrack(enc.outputFormat)
                            activeMuxer.start()
                            muxerStarted = true
                        }
                    } else if (outIdx >= 0) {
                        val encodedData: ByteBuffer? = enc.getOutputBuffer(outIdx)
                        if (encodedData != null && bufferInfo.size > 0 && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            activeMuxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                        }
                        enc.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }

            for (frameIdx in 0 until totalFrames) {
                if (!isActive) return@withContext null
                val timeMs = (frameIdx * 1000L) / fps
                val frameBmp = renderFrameAtTimelineMs(
                    context = context,
                    project = project,
                    timelineMs = timeMs,
                    targetW = alignedW,
                    targetH = alignedH,
                    exactVideoFrames = true
                )
                val canvas = surf.lockCanvas(null)
                canvas.drawColor(Color.BLACK)
                val scale = minOf(alignedW.toFloat() / maxOf(frameBmp.width, 1), alignedH.toFloat() / maxOf(frameBmp.height, 1))
                val dw = frameBmp.width * scale
                val dh = frameBmp.height * scale
                val left = (alignedW - dw) / 2f
                val top = (alignedH - dh) / 2f
                canvas.drawBitmap(frameBmp, null, RectF(left, top, left + dw, top + dh), Paint(Paint.FILTER_BITMAP_FLAG))
                surf.unlockCanvasAndPost(canvas)
                drainEncoder(false)
                onProgress(((frameIdx + 1).toFloat() / totalFrames * 0.90f).coerceIn(0f, 0.90f))
            }
            drainEncoder(true)

            try { enc.stop(); enc.release() } catch (_: Exception) {}
            encoder = null
            try { surf.release() } catch (_: Exception) {}
            inputSurface = null
            if (muxerStarted) activeMuxer.stop()
            activeMuxer.release()
            muxer = null

            // Mix clip video audio + WAV/URI music + voiceovers into AAC and mux into finalMp4 if present
            val hasAudioSources = (project.musicTracks + project.voiceovers).any {
                it.uri != null || (it.filePath != null && File(it.filePath).exists())
            } || project.clips.any { it.uri != null && !it.isMuted && it.volume > 0.01f }
            val fileToSave = if (hasAudioSources && muxMixedAudioIntoMp4(context, tempVideoFile, finalMuxFile, project, totalMs)) {
                finalMuxFile
            } else {
                tempVideoFile
            }
            onProgress(0.96f)

            val savedPath = saveVideoFileToGallery(context, fileToSave)
            onProgress(1f)
            tempVideoFile.delete()
            finalMuxFile.delete()
            savedPath
        } catch (_: Exception) {
            try { encoder?.stop(); encoder?.release() } catch (_: Exception) {}
            try { inputSurface?.release() } catch (_: Exception) {}
            try { if (muxerStarted) muxer?.stop(); muxer?.release() } catch (_: Exception) {}
            tempVideoFile.delete()
            finalMuxFile.delete()
            null
        }
    }

    private fun decodeAudioUriToMonoPcm(
        context: Context,
        uri: Uri,
        trimStartMs: Long,
        maxDurationMs: Long,
        targetSampleRate: Int = 22050
    ): FloatArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            val extOk = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                runCatching { extractor.setDataSource(uri.path!!); true }.getOrDefault(false)
            } else {
                false
            } || runCatching {
                extractor.setDataSource(context, uri, null)
                true
            }.getOrElse {
                runCatching {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        extractor.setDataSource(pfd.fileDescriptor)
                    } ?: throw IllegalStateException("Null ParcelFileDescriptor")
                    true
                }.getOrDefault(false)
            }
            if (!extOk) return null
            var audioTrackIdx = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val tf = extractor.getTrackFormat(i)
                val mime = tf.getString(MediaFormat.KEY_MIME)
                if (mime != null && mime.startsWith("audio/")) {
                    audioTrackIdx = i
                    format = tf
                    break
                }
            }
            if (audioTrackIdx < 0 || format == null) return null
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val srcRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else targetSampleRate
            val srcChannels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1) else 1

            extractor.selectTrack(audioTrackIdx)
            if (trimStartMs > 0L) {
                extractor.seekTo(trimStartMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            val dec = MediaCodec.createDecoderByType(mime)
            codec = dec
            dec.configure(format, null, null, 0)
            dec.start()

            val targetCount = ((maxDurationMs / 1000.0) * targetSampleRate).toInt().coerceAtLeast(1)
            val collected = ArrayList<Float>(minOf(targetCount, targetSampleRate * 30))
            val ratio = srcRate.toDouble() / targetSampleRate.toDouble()
            var srcSamplePos = 0.0
            var totalSrcFrames = 0L

            val bufInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var curChannels = srcChannels
            var idleCycles = 0

            while (!outputDone && collected.size < targetCount && idleCycles < 500) {
                if (!inputDone) {
                    val inIdx = dec.dequeueInputBuffer(5000L)
                    if (inIdx >= 0) {
                        val inBuf = dec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sz = extractor.readSampleData(inBuf, 0)
                            if (sz < 0) {
                                dec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                dec.queueInputBuffer(inIdx, 0, sz, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }
                val outIdx = dec.dequeueOutputBuffer(bufInfo, 5000L)
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (inputDone) idleCycles++
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    idleCycles = 0
                    val of = dec.outputFormat
                    if (of.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        curChannels = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                    }
                } else if (outIdx >= 0) {
                    idleCycles = 0
                    val outBuf = dec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufInfo.size > 0) {
                        outBuf.position(bufInfo.offset)
                        outBuf.limit(bufInfo.offset + bufInfo.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val shorts = ShortArray(shortBuf.remaining())
                        shortBuf.get(shorts)
                        val frames = shorts.size / curChannels
                        while (srcSamplePos < totalSrcFrames + frames && collected.size < targetCount) {
                            val localFrame = (srcSamplePos - totalSrcFrames).toInt().coerceIn(0, (frames - 1).coerceAtLeast(0))
                            var mono = 0f
                            for (ch in 0 until curChannels) {
                                mono += shorts[localFrame * curChannels + ch] / 32768f
                            }
                            collected.add(mono / curChannels)
                            srcSamplePos += ratio
                        }
                        totalSrcFrames += frames
                    }
                    dec.releaseOutputBuffer(outIdx, false)
                    if ((bufInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }

            if (collected.isEmpty()) null else collected.toFloatArray()
        } catch (_: Exception) {
            null
        } finally {
            try { codec?.stop(); codec?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    private fun muxMixedAudioIntoMp4(
        context: Context,
        videoOnlyMp4: File,
        outMp4: File,
        project: VideoProjectState,
        totalMs: Long
    ): Boolean {
        val sampleRate = 22050
        val totalSamples = ((totalMs / 1000.0) * sampleRate).toInt().coerceAtLeast(sampleRate)
        val mixBuffer = FloatArray(totalSamples)
        var anyAudioLoaded = false

        // 1) Mix original clip audio tracks (for unmuted gallery clips)
        var clipCursorMs = 0L
        for (clip in project.clips) {
            val clipDur = clip.effectiveDurationMs
            if (clip.uri != null && !clip.isMuted && clip.volume > 0.01f) {
                val pcm = decodeAudioUriToMonoPcm(context, clip.uri, clip.trimStartMs, clipDur, sampleRate)
                if (pcm != null && pcm.isNotEmpty()) {
                    anyAudioLoaded = true
                    val startSample = ((clipCursorMs / 1000.0) * sampleRate).toInt().coerceIn(0, totalSamples - 1)
                    val vol = (clip.volume * project.masterVolume).coerceIn(0f, 2f)
                    val len = minOf(pcm.size, totalSamples - startSample)
                    for (i in 0 until len) {
                        mixBuffer[startSample + i] += pcm[i] * vol
                    }
                }
            }
            clipCursorMs += clipDur
        }

        // 2) Mix studio WAV music, picked phone audio URIs, and mic voiceovers
        val allTracks = project.musicTracks + project.voiceovers
        for (tr in allTracks) {
            val vol = (tr.volume * project.masterVolume).coerceIn(0f, 2f)
            val startSample = ((tr.startMs / 1000.0) * sampleRate).toInt().coerceIn(0, totalSamples - 1)
            val fadeSamples = (sampleRate * 0.6f).toInt().coerceAtLeast(1)
            val isMusic = tr in project.musicTracks

            if (tr.filePath != null) {
                val f = File(tr.filePath)
                if (!f.exists() || f.length() <= 44L) continue
                try {
                    val bytes = f.readBytes()
                    val pcmCount = (bytes.size - 44) / 2
                    if (pcmCount <= 0) continue
                    anyAudioLoaded = true
                    for (i in 0 until (totalSamples - startSample)) {
                        val srcIdx = if (isMusic) (i % pcmCount) else i
                        if (srcIdx >= pcmCount) break
                        val off = 44 + srcIdx * 2
                        val lo = bytes[off].toInt() and 0xFF
                        val hi = bytes[off + 1].toInt()
                        val sample = ((hi shl 8) or lo).toShort() / 32768f
                        var env = 1f
                        if (tr.fadeIn && i < fadeSamples) env *= (i.toFloat() / fadeSamples)
                        if (tr.fadeOut && (totalSamples - startSample - i) < fadeSamples) {
                            env *= ((totalSamples - startSample - i).coerceAtLeast(0).toFloat() / fadeSamples)
                        }
                        mixBuffer[startSample + i] += sample * vol * env
                    }
                } catch (_: Exception) {}
            } else if (tr.uri != null) {
                val pcm = decodeAudioUriToMonoPcm(context, tr.uri, 0L, totalMs, sampleRate)
                if (pcm != null && pcm.isNotEmpty()) {
                    anyAudioLoaded = true
                    val pcmCount = pcm.size
                    for (i in 0 until (totalSamples - startSample)) {
                        val srcIdx = if (isMusic) (i % pcmCount) else i
                        if (srcIdx >= pcmCount) break
                        var env = 1f
                        if (tr.fadeIn && i < fadeSamples) env *= (i.toFloat() / fadeSamples)
                        if (tr.fadeOut && (totalSamples - startSample - i) < fadeSamples) {
                            env *= ((totalSamples - startSample - i).coerceAtLeast(0).toFloat() / fadeSamples)
                        }
                        mixBuffer[startSample + i] += pcm[srcIdx] * vol * env
                    }
                }
            }
        }
        if (!anyAudioLoaded) return false

        var audioEncoder: MediaCodec? = null
        var videoExtractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        return try {
            val aacFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            audioEncoder = enc
            enc.configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            enc.start()

            val ext = MediaExtractor()
            videoExtractor = ext
            ext.setDataSource(videoOnlyMp4.absolutePath)
            var vTrackIn = -1
            var vFormat: MediaFormat? = null
            for (i in 0 until ext.trackCount) {
                val tf = ext.getTrackFormat(i)
                if (tf.getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true) {
                    vTrackIn = i
                    vFormat = tf
                    break
                }
            }
            if (vTrackIn < 0 || vFormat == null) return false

            val mx = MediaMuxer(outMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = mx
            val vTrackOut = mx.addTrack(vFormat)
            var aTrackOut = -1

            // Encode PCM to AAC first into memory chunks so muxer starts cleanly with both tracks
            val aacPackets = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()
            var outputAudioFormat: MediaFormat? = null
            val info = MediaCodec.BufferInfo()
            var sampleCursor = 0
            var inputDone = false
            var outputDone = false
            val chunkSamples = 1024
            var audioIdleCycles = 0

            while (!outputDone && audioIdleCycles < 400) {
                if (!inputDone) {
                    val inIdx = enc.dequeueInputBuffer(5000L)
                    if (inIdx >= 0) {
                        val inBuf = enc.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            if (sampleCursor >= totalSamples) {
                                enc.queueInputBuffer(inIdx, 0, 0, (sampleCursor * 1_000_000L) / sampleRate, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val count = minOf(chunkSamples, totalSamples - sampleCursor, inBuf.remaining() / 2)
                                inBuf.order(ByteOrder.LITTLE_ENDIAN)
                                for (k in 0 until count) {
                                    val s = (mixBuffer[sampleCursor + k].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                                    inBuf.putShort(s)
                                }
                                val ptsUs = (sampleCursor * 1_000_000L) / sampleRate
                                enc.queueInputBuffer(inIdx, 0, count * 2, ptsUs, 0)
                                sampleCursor += count
                            }
                        }
                    }
                }
                val outIdx = enc.dequeueOutputBuffer(info, 5000L)
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (inputDone) audioIdleCycles++
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    audioIdleCycles = 0
                    outputAudioFormat = enc.outputFormat
                } else if (outIdx >= 0) {
                    audioIdleCycles = 0
                    val outBuf = enc.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        val copy = ByteArray(info.size)
                        outBuf.position(info.offset)
                        outBuf.get(copy)
                        val cpInfo = MediaCodec.BufferInfo().apply {
                            set(0, info.size, info.presentationTimeUs, info.flags)
                        }
                        aacPackets.add(copy to cpInfo)
                    }
                    enc.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                }
            }

            if (outputAudioFormat == null) return false
            aTrackOut = mx.addTrack(outputAudioFormat)
            mx.start()
            muxerStarted = true

            // Write video track
            ext.selectTrack(vTrackIn)
            val vBuf = ByteBuffer.allocate(512 * 1024)
            val vInfo = MediaCodec.BufferInfo()
            while (true) {
                val sz = ext.readSampleData(vBuf, 0)
                if (sz < 0) break
                vInfo.set(0, sz, ext.sampleTime, ext.sampleFlags)
                mx.writeSampleData(vTrackOut, vBuf, vInfo)
                ext.advance()
            }

            // Write audio packets
            for ((pkt, pInfo) in aacPackets) {
                mx.writeSampleData(aTrackOut, ByteBuffer.wrap(pkt), pInfo)
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            try { audioEncoder?.stop(); audioEncoder?.release() } catch (_: Exception) {}
            try { videoExtractor?.release() } catch (_: Exception) {}
            try { if (muxerStarted) muxer?.stop(); muxer?.release() } catch (_: Exception) {}
        }
    }

    private fun saveVideoFileToGallery(context: Context, mp4File: File): String? {
        if (!mp4File.exists() || mp4File.length() == 0L) return null
        val fileName = "03_Video_${System.currentTimeMillis()}.mp4"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/03GlobalASI")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return saveInternalMp4Fallback(context, mp4File, fileName)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(mp4File).use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                uri.toString()
            } else {
                saveInternalMp4Fallback(context, mp4File, fileName)
            }
        } catch (_: Exception) {
            saveInternalMp4Fallback(context, mp4File, fileName)
        }
    }

    private fun saveInternalMp4Fallback(context: Context, mp4File: File, fileName: String): String? {
        return try {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "03GlobalASI")
            if (!dir.exists()) dir.mkdirs()
            val dest = File(dir, fileName)
            FileInputStream(mp4File).use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            }
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
