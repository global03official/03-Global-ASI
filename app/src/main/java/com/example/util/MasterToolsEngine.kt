package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class VideoStoryboardScene(
    val timeRange: String,
    val title: String,
    val visualDirection: String,
    val voiceover: String
)

data class VideoStoryboardResult(
    val title: String,
    val format: String,
    val durationLabel: String,
    val bpmNote: String,
    val scenes: List<VideoStoryboardScene>,
    val hashtags: String
)

data class MasterPromptResult(
    val masterPrompt: String,
    val negativePrompt: String,
    val executionParams: String
)

data class AiCodeResult(
    val language: String,
    val fileName: String,
    val code: String,
    val checklist: List<String>
)

object MasterToolsEngine {

    fun synthesizeAiArtworkBitmap(
        prompt: String,
        style: String,
        aspectRatio: String
    ): Bitmap {
        val (width, height) = when (aspectRatio) {
            "16:9" -> 1280 to 720
            "9:16" -> 720 to 1280
            "4:5" -> 960 to 1200
            else -> 1024 to 1024
        }
        val cleanPrompt = prompt.trim().ifEmpty { "Futuristic 03 Cyber Core" }
        val seed = (cleanPrompt.lowercase() + "|" + style).hashCode().toLong()
        val rng = Random(seed)
        val lower = cleanPrompt.lowercase()

        val palette = when (style) {
            "Cinematic Gold" -> intArrayOf(0xFF0A0D18.toInt(), 0xFF1E1B38.toInt(), 0xFFD97706.toInt(), 0xFFFDE047.toInt())
            "Anime Neon" -> intArrayOf(0xFF0F0728.toInt(), 0xFF4C1D95.toInt(), 0xFFEC4899.toInt(), 0xFF22D3EE.toInt())
            "Abstract Quantum" -> intArrayOf(0xFF020617.toInt(), 0xFF064E3B.toInt(), 0xFF06B6D4.toInt(), 0xFF34D399.toInt())
            "Sunset Realism" -> intArrayOf(0xFF1A0B2E.toInt(), 0xFF9D174D.toInt(), 0xFFF97316.toInt(), 0xFFFACC15.toInt())
            else -> intArrayOf(0xFF040D1A.toInt(), 0xFF0B2545.toInt(), 0xFF00E5FF.toInt(), 0xFFE11D48.toInt())
        }

        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // 1. Atmospheric Sky / Backdrop Gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(palette[0], palette[1], palette[2]),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Volumetric Sun / Energy Orb
        val orbX = width * (0.35f + rng.nextFloat() * 0.3f)
        val orbY = height * (0.28f + rng.nextFloat() * 0.22f)
        val orbRadius = minOf(width, height) * 0.28f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                orbX, orbY, orbRadius * 1.9f,
                intArrayOf(palette[3], Color.argb(140, Color.red(palette[2]), Color.green(palette[2]), Color.blue(palette[2])), Color.TRANSPARENT),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(orbX, orbY, orbRadius * 1.9f, glowPaint)

        val coreDiscPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette[3]
            alpha = 215
        }
        canvas.drawCircle(orbX, orbY, orbRadius * 0.42f, coreDiscPaint)

        // 3. Stars / Neural Particles
        val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val particleCount = if (lower.contains("space") || lower.contains("galaxy") || lower.contains("star")) 120 else 65
        repeat(particleCount) { idx ->
            particlePaint.color = if (idx % 3 == 0) palette[3] else Color.WHITE
            particlePaint.alpha = rng.nextInt(90, 235)
            val px = rng.nextFloat() * width
            val py = rng.nextFloat() * height * 0.72f
            val pr = 1.2f + rng.nextFloat() * 3.4f
            canvas.drawCircle(px, py, pr, particlePaint)
        }

        // 4. Contextual Scene Layer: Mountains / City / Waves / Quantum Rings
        val isCity = lower.contains("city") || lower.contains("cyber") || lower.contains("tech") || lower.contains("robot")
        val isWater = lower.contains("ocean") || lower.contains("water") || lower.contains("lake") || lower.contains("river")

        if (isCity) {
            val buildingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(230, 6, 14, 28) }
            val windowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette[2] }
            var x = 0f
            while (x < width) {
                val bw = (width * (0.055f + rng.nextFloat() * 0.06f))
                val bh = height * (0.22f + rng.nextFloat() * 0.36f)
                val top = height * 0.85f - bh
                canvas.drawRect(x, top, x + bw - 4f, height * 0.88f, buildingPaint)
                var wy = top + 14f
                while (wy < height * 0.82f) {
                    if (rng.nextFloat() > 0.35f) {
                        windowPaint.alpha = rng.nextInt(120, 230)
                        canvas.drawRect(x + 8f, wy, x + bw - 12f, wy + 5f, windowPaint)
                    }
                    wy += 16f
                }
                x += bw
            }
        } else {
            // Layered Mountain Silhouettes
            val layerColors = intArrayOf(
                Color.argb(170, 12, 24, 44),
                Color.argb(220, 7, 16, 30)
            )
            layerColors.forEachIndexed { layerIdx, layerColor ->
                val path = Path()
                val baseLine = height * (0.64f + layerIdx * 0.11f)
                path.moveTo(0f, height.toFloat())
                path.lineTo(0f, baseLine)
                val steps = 9
                for (i in 1..steps) {
                    val px = (width.toFloat() / steps) * i
                    val py = baseLine - rng.nextFloat() * (height * (0.22f - layerIdx * 0.06f))
                    path.lineTo(px, py)
                }
                path.lineTo(width.toFloat(), height.toFloat())
                path.close()
                canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = layerColor })
            }
        }

        // 5. Perspective Grid / Water Reflection Horizon
        val horizonY = height * 0.78f
        val floorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, horizonY, 0f, height.toFloat(),
                Color.argb(225, 4, 10, 22),
                Color.argb(255, 2, 6, 14),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, horizonY, width.toFloat(), height.toFloat(), floorPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette[2]
            strokeWidth = 2f
            alpha = if (isWater) 140 else 105
        }
        for (i in 1..10) {
            val t = i / 10f
            val y = horizonY + (height - horizonY) * (t * t)
            canvas.drawLine(0f, y, width.toFloat(), y, linePaint)
        }
        if (!isWater) {
            for (i in -6..6) {
                val topX = width / 2f + i * (width * 0.04f)
                val botX = width / 2f + i * (width * 0.17f)
                canvas.drawLine(topX, horizonY, botX, height.toFloat(), linePaint)
            }
        }

        // 6. Sacred Geometry / Hologram Ring Overlay if Quantum / Tech / Logo
        if (lower.contains("03") || lower.contains("logo") || lower.contains("quantum") || style == "Abstract Quantum" || style == "Cyberpunk 03") {
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 4f
                color = palette[3]
                alpha = 150
            }
            canvas.drawCircle(orbX, orbY, orbRadius * 0.75f, ringPaint)
            ringPaint.color = palette[2]
            ringPaint.strokeWidth = 2.5f
            canvas.drawCircle(orbX, orbY, orbRadius * 1.05f, ringPaint)
        }

        // 7. Subtle Signature Badge in Corner
        val tagBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(165, 5, 12, 24)
        }
        val tagRect = RectF(24f, height - 66f, 250f, height - 22f)
        canvas.drawRoundRect(tagRect, 14f, 14f, tagBgPaint)
        val tagTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("03 AI RENDER", 44f, height - 37f, tagTextPaint)

        return bmp
    }

    fun generateAiVideoStoryboard(
        prompt: String,
        format: String,
        durationSec: Int,
        language: String
    ): VideoStoryboardResult {
        val topic = prompt.trim().ifEmpty { "03 Global ASI Super App Launch" }
        val hookVo = when (language) {
            "Hindi" -> "रुकिए! $topic के बारे में यह स्मार्ट तरीका 99% लोग नहीं जानते।"
            "English" -> "Stop scrolling! Here is the fastest way to master $topic in seconds."
            else -> "Ruko! $topic ka yeh smart workflow 99% log miss kar dete hain!"
        }
        val bodyVo = when (language) {
            "Hindi" -> "स्टेप 1: क्लीयर प्लान बनाएं। स्टेप 2: 03 Master Tools से ऑटोमेशन चलाएं और 10 गुना तेजी से आउटपुट पाएं।"
            "English" -> "Step 1: Lock your creative hook. Step 2: Render high-contrast visuals and sync crisp voiceover."
            else -> "Step 1: Strong 3-second hook lagao. Step 2: High-contrast visuals aur crisp voiceover sync karke publish karo."
        }
        val ctaVo = when (language) {
            "Hindi" -> "वीडियो सेव करें और 03 Global ASI के साथ अभी शुरुआत करें!"
            "English" -> "Save this reel and build your next project with 03 Global ASI today!"
            else -> "Abhi save karo aur comment me '03' likho agar part 2 chahiye!"
        }

        val midEnd = (durationSec * 0.72f).toInt().coerceAtLeast(8)
        return VideoStoryboardResult(
            title = topic.take(64),
            format = format,
            durationLabel = "${durationSec}s",
            bpmNote = if (durationSec <= 20) "128 BPM High-Energy Synth Cut" else "110 BPM Cinematic Pulse",
            scenes = listOf(
                VideoStoryboardScene(
                    timeRange = "0:00 - 0:03",
                    title = "Viral Hook & Motion Zoom",
                    visualDirection = "Fast 1.2x punch-in zoom on hero graphic + glowing cyan title flash",
                    voiceover = hookVo
                ),
                VideoStoryboardScene(
                    timeRange = "0:03 - 0:${midEnd.toString().padStart(2, '0')}",
                    title = "Core Value Breakdown",
                    visualDirection = "Split-screen demo + animated captions + smooth 0.3s whip transition",
                    voiceover = bodyVo
                ),
                VideoStoryboardScene(
                    timeRange = "0:${midEnd.toString().padStart(2, '0')} - 0:${durationSec.toString().padStart(2, '0')}",
                    title = "Final Payoff & CTA Card",
                    visualDirection = "Logo reveal with golden glow + Subscribe/Follow overlay banner",
                    voiceover = ctaVo
                )
            ),
            hashtags = "#03GlobalASI #03MasterTools #AIVideo #CreatorsIndia #ReelsIndia #YouTubeShorts"
        )
    }

    fun generateMasterPrompt(
        category: String,
        topic: String,
        style: String,
        detailed: Boolean
    ): MasterPromptResult {
        val cleanTopic = topic.trim().ifEmpty { "Futuristic AI productivity powerhouse" }
        val master = when (category) {
            "AI Video" -> buildString {
                append("Create a $style vertical/cinematic video about \"$cleanTopic\". ")
                append("Opening 0-3s dynamic push-in camera shot, dramatic rim lighting, smooth gimbal tracking, volumetric cyan-gold atmosphere. ")
                if (detailed) {
                    append("Include crisp subtitles, beat-synced B-roll cuts every 2.5 seconds, high-contrast color grading, 60fps fluid motion, and a clean call-to-action outro.")
                }
            }
            "AI Image" -> buildString {
                append("Ultra-detailed $style artwork depicting $cleanTopic, masterwork composition, volumetric god rays, crisp focal depth, rich color harmony, rim light separation. ")
                if (detailed) {
                    append("Shot on 35mm f/1.4 lens, hyper-clean textures, balanced negative space, studio-grade global illumination, 8K clarity.")
                }
            }
            "App & Coding" -> buildString {
                append("Act as a Senior Software Architect. Build a production-ready implementation for: \"$cleanTopic\" using $style standards. ")
                append("Include modular folder structure, error handling, input validation, zero hardcoded secrets, and clean comments.")
                if (detailed) append(" Provide complete runnable code plus edge-case unit tests.")
            }
            "Business & Ads" -> buildString {
                append("Write a high-converting ad campaign & landing page pitch for \"$cleanTopic\" in $style tone. ")
                append("Structure: 1) Attention-grabbing headline, 2) 3 customer pain points solved, 3) Social proof & offer, 4) Urgent CTA button copy.")
            }
            else -> buildString {
                append("Generate a structured, high-impact response on \"$cleanTopic\" using $style style. ")
                append("Include an engaging hook, 3 actionable steps with real examples, and a crisp summary takeaway.")
            }
        }

        val negative = when (category) {
            "AI Image", "AI Video" -> "blurry, low-res, watermark clutter, distorted anatomy, overexposed highlights, washed out contrast, jittery frames"
            "App & Coding" -> "deprecated APIs, hardcoded API keys, infinite loops, unhandled null pointers, mock placeholders"
            else -> "generic filler fluff, confusing jargon, repetitive sentences, passive tone"
        }

        val params = "Category: $category | Style: $style | Mode: ${if (detailed) "Pro Mega-Prompt" else "Compact"} | Latency: 0.4ms On-Device"
        return MasterPromptResult(masterPrompt = master, negativePrompt = negative, executionParams = params)
    }

    fun renderGraphicDesignBitmap(
        templateType: String,
        headline: String,
        subheadline: String,
        brandTag: String,
        paletteName: String,
        showShapes: Boolean
    ): Bitmap {
        val (w, h) = when (templateType) {
            "YouTube Thumbnail" -> 1280 to 720
            "Promo Offer Banner" -> 1200 to 675
            "Business Poster" -> 1080 to 1350
            else -> 1080 to 1080
        }

        val (c1, c2, accent) = when (paletteName) {
            "Crimson Red & Gold" -> Triple(0xFF1F0812.toInt(), 0xFF7F1D1D.toInt(), 0xFFFACC15.toInt())
            "Emerald & Dark" -> Triple(0xFF041C16.toInt(), 0xFF065F46.toInt(), 0xFF34D399.toInt())
            "Royal Purple" -> Triple(0xFF140B29.toInt(), 0xFF5B21B6.toInt(), 0xFFF472B6.toInt())
            "Clean Studio" -> Triple(0xFF0F172A.toInt(), 0xFF334155.toInt(), 0xFF38BDF8.toInt())
            else -> Triple(0xFF041022.toInt(), 0xFF073B66.toInt(), 0xFF00E5FF.toInt())
        }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        canvas.drawRect(
            0f, 0f, w.toFloat(), h.toFloat(),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), c1, c2, Shader.TileMode.CLAMP)
            }
        )

        if (showShapes) {
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w * 0.82f, h * 0.25f, w * 0.55f,
                    intArrayOf(Color.argb(120, Color.red(accent), Color.green(accent), Color.blue(accent)), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(w * 0.82f, h * 0.25f, w * 0.55f, glow)

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                color = accent
                alpha = 90
            }
            canvas.drawCircle(w * 0.85f, h * 0.24f, minOf(w, h) * 0.24f, ringPaint)
            canvas.drawCircle(w * 0.14f, h * 0.86f, minOf(w, h) * 0.18f, ringPaint)

            // Corner Accent Bar
            canvas.drawRoundRect(
                RectF(42f, 42f, w - 42f, h - 42f),
                36f, 36f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                    color = accent
                    alpha = 110
                }
            )
        }

        // Brand Badge Top-Left
        val badgeText = brandTag.ifBlank { "03 GLOBAL ASI" }.uppercase()
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = (w * 0.026f).coerceIn(24f, 34f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val badgeW = badgeTextPaint.measureText(badgeText) + 56f
        canvas.drawRoundRect(RectF(72f, 76f, 72f + badgeW, 134f), 28f, 28f, badgePaint)
        canvas.drawText(badgeText, 100f, 114f, badgeTextPaint)

        // Headline Text (wrapped nicely)
        val cleanHead = headline.ifBlank { "CREATE FASTER WITH 03 AI" }
        val headSize = (w * 0.068f).coerceIn(50f, 84f)
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = headSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(12f, 0f, 6f, Color.argb(180, 0, 0, 0))
        }
        val words = cleanHead.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        val maxLineWidth = w - 160f
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (headPaint.measureText(candidate) <= maxLineWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)

        var textY = h * 0.44f - ((lines.size - 1) * headSize * 0.52f)
        for (line in lines.take(4)) {
            canvas.drawText(line, 76f, textY, headPaint)
            textY += headSize * 1.18f
        }

        // Subheadline
        val cleanSub = subheadline.ifBlank { "All-in-One Creator Suite • Instant HD Export" }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 226, 232, 240)
            textSize = (w * 0.032f).coerceIn(26f, 40f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(cleanSub.take(58), 76f, textY + 26f, subPaint)

        // Bottom Accent Ribbon
        val footerRect = RectF(72f, h - 130f, w - 72f, h - 68f)
        canvas.drawRoundRect(
            footerRect, 18f, 18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(175, 0, 0, 0) }
        )
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("$templateType • Designed in 03 Master Tools", 100f, h - 90f, footPaint)

        return bmp
    }

    fun generateAiCodeSolution(
        language: String,
        requirement: String
    ): AiCodeResult {
        val goal = requirement.trim().ifEmpty { "Smart Data Card with Action Button" }
        return when (language) {
            "Python" -> AiCodeResult(
                language = language,
                fileName = "master_tool_worker.py",
                code = """
                    # 03 AI Coding — Clean Python Implementation
                    # Goal: $goal
                    from dataclasses import dataclass
                    from datetime import datetime

                    @dataclass
                    class TaskResult:
                        title: str
                        status: str
                        timestamp: str

                    def run_workflow(topic: str) -> TaskResult:
                        clean = topic.strip() or "$goal"
                        return TaskResult(
                            title=clean,
                            status="COMPLETED",
                            timestamp=datetime.utcnow().isoformat()
                        )

                    if __name__ == "__main__":
                        output = run_workflow("$goal")
                        print(f"[03 AI] {output.title} -> {output.status}")
                """.trimIndent(),
                checklist = listOf(
                    "Uses Python dataclasses & type hints",
                    "Handles blank input safely",
                    "Zero external paid API dependencies"
                )
            )
            "HTML / CSS / JS" -> AiCodeResult(
                language = language,
                fileName = "index.html",
                code = """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>03 Global ASI — $goal</title>
                      <style>
                        body { font-family: system-ui, sans-serif; background: #061322; color: #f8fafc; margin: 0; padding: 32px; }
                        .card { max-width: 640px; margin: auto; padding: 24px; border-radius: 16px; border: 1px solid #00e5ff55; background: #0b1e36; }
                        button { background: #00e5ff; color: #020617; border: 0; padding: 12px 20px; border-radius: 10px; font-weight: 700; cursor: pointer; }
                      </style>
                    </head>
                    <body>
                      <div class="card">
                        <h2>$goal</h2>
                        <p id="status">Ready to execute cleanly in browser.</p>
                        <button onclick="document.getElementById('status').textContent='Executed successfully!'">Run Action</button>
                      </div>
                    </body>
                    </html>
                """.trimIndent(),
                checklist = listOf(
                    "Mobile-responsive viewport meta tag",
                    "Single-file zero-dependency HTML5 + CSS",
                    "Ready for GitHub Pages / Firebase Hosting"
                )
            )
            "JavaScript (Node)" -> AiCodeResult(
                language = language,
                fileName = "server.mjs",
                code = """
                    // 03 AI Coding — Node.js Handler
                    // Goal: $goal
                    import http from "node:http";

                    const server = http.createServer((req, res) => {
                      if (req.url === "/health") {
                        res.writeHead(200, { "Content-Type": "application/json" });
                        res.end(JSON.stringify({ ok: true, feature: "$goal" }));
                        return;
                      }
                      res.writeHead(404, { "Content-Type": "application/json" });
                      res.end(JSON.stringify({ error: "Not found" }));
                    });

                    server.listen(3000, () => console.log("Listening on :3000"));
                """.trimIndent(),
                checklist = listOf(
                    "Uses built-in node:http with zero bloat",
                    "Proper JSON headers & 404 handling",
                    "Clean ES module syntax"
                )
            )
            "SQL" -> AiCodeResult(
                language = language,
                fileName = "schema.sql",
                code = """
                    -- 03 AI Coding — Production SQL Schema
                    -- Goal: $goal
                    CREATE TABLE IF NOT EXISTS app_records (
                        id          INTEGER PRIMARY KEY AUTOINCREMENT,
                        owner_uid   TEXT NOT NULL,
                        title       TEXT NOT NULL,
                        amount_inr  INTEGER NOT NULL DEFAULT 0,
                        status      TEXT NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
                        created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    );

                    CREATE INDEX IF NOT EXISTS idx_records_owner_status
                        ON app_records (owner_uid, status);
                """.trimIndent(),
                checklist = listOf(
                    "Enforces NOT NULL & CHECK status constraints",
                    "Composite index for fast owner queries",
                    "Idempotent IF NOT EXISTS migration"
                )
            )
            else -> AiCodeResult(
                language = "Kotlin (Compose)",
                fileName = "MasterFeatureCard.kt",
                code = """
                    // 03 AI Coding — Jetpack Compose M3 Component
                    // Goal: $goal
                    @androidx.compose.runtime.Composable
                    fun MasterFeatureCard(
                        title: String = "$goal",
                        onExecute: () -> Unit
                    ) {
                        androidx.compose.material3.Card(
                            modifier = androidx.compose.ui.Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            androidx.compose.foundation.layout.Column(
                                modifier = androidx.compose.ui.Modifier.padding(16.dp)
                            ) {
                                androidx.compose.material3.Text(
                                    text = title,
                                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                                )
                                androidx.compose.foundation.layout.Spacer(
                                    modifier = androidx.compose.ui.Modifier.height(10.dp)
                                )
                                androidx.compose.material3.Button(onClick = onExecute) {
                                    androidx.compose.material3.Text("Launch")
                                }
                            }
                        }
                    }
                """.trimIndent(),
                checklist = listOf(
                    "Uses Material 3 Card & Typography tokens",
                    "48dp+ accessible Button touch target",
                    "Zero hardcoded network keys"
                )
            )
        }
    }
}
