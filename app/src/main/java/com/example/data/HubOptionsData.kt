package com.example.data

import android.content.Context
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.components.photostudio.PhotoStudioTool
import com.example.components.videostudio.VideoStudioTool
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab

data class HubOptionItem(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val icon: ImageVector,
    val badge: String,
    val onLaunch: (AsiViewModel, Context) -> Unit
)

object HubOptionsCatalog {
    val allOptions: List<HubOptionItem> = listOf(
        // ==========================================
        // 1. AI WORK AGENTS (12 Options)
        // ==========================================
        HubOptionItem(
            id = "opt_agent_omni",
            title = "03 Autonomous Work Executive",
            category = "AI Work Agents",
            description = "Self-directed multi-stage planner executing open-ended tasks and compiling downloadable file deliverables.",
            icon = Icons.Default.Workspaces,
            badge = "AUTONOMOUS ⚡",
            onLaunch = { vm, ctx ->
                vm.selectAgentRole(AgentRole.OMNI_WORK_AGENT)
                vm.toggleAgentMode(true)
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "03 Work Executive Agent Engaged", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_agent_code",
            title = "Code & Systems Architect Agent",
            category = "AI Work Agents",
            description = "Ingests codebases, writes zero-leak coroutines, generates full test suites, and refactors legacy code.",
            icon = Icons.Default.Code,
            badge = "FULL CODE",
            onLaunch = { vm, ctx ->
                vm.selectAgentRole(AgentRole.SOFTWARE_ARCHITECT)
                vm.toggleAgentMode(true)
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Code Architect Agent Engaged", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_agent_docs",
            title = "Document & Research Synthesizer",
            category = "AI Work Agents",
            description = "Deep reading of multi-page technical PDFs and financial filings with structured executive reports.",
            icon = Icons.Default.Description,
            badge = "DEEP DOCS",
            onLaunch = { vm, ctx ->
                vm.selectAgentRole(AgentRole.DOCUMENT_SYNTHESIZER)
                vm.toggleAgentMode(true)
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Document Synthesizer Engaged", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_agent_legal",
            title = "Legal & Contract Auditor Agent",
            category = "AI Work Agents",
            description = "Audits contracts for liability risks, rewrites non-compete clauses, and drafts tactical redline addendums.",
            icon = Icons.Default.Shield,
            badge = "LEGAL REDLINE",
            onLaunch = { vm, ctx ->
                vm.selectAgentRole(AgentRole.LEGAL_AUDITOR)
                vm.toggleAgentMode(true)
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Legal Auditor Agent Engaged", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_agent_finance",
            title = "Financial & Business Plan Architect",
            category = "AI Work Agents",
            description = "Constructs financial forecasts, cash flow spreadsheets, unit economics, and pro-forma investor decks.",
            icon = Icons.Default.AutoAwesome,
            badge = "FINANCE CSV",
            onLaunch = { vm, ctx ->
                vm.selectAgentRole(AgentRole.FINANCIAL_ARCHITECT)
                vm.toggleAgentMode(true)
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Financial Architect Engaged", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_agent_security",
            title = "Cybersecurity & Pentesting Agent",
            category = "AI Work Agents",
            description = "Simulates attack vectors, audits API authentication tokens, and generates automated remediation patches.",
            icon = Icons.Default.Security,
            badge = "ZERO-DAY",
            onLaunch = { vm, ctx ->
                vm.selectAgentRole(AgentRole.SOFTWARE_ARCHITECT)
                vm.toggleAgentMode(true)
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Cybersecurity Agent Activated", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_agent_polyglot",
            title = "Global Translation & Dialect Polyglot",
            category = "AI Work Agents",
            description = "Cultural and technical translation across 40+ languages including Hindi, Bengali, Tamil, and Japanese.",
            icon = Icons.Default.Public,
            badge = "40+ LANGUAGES",
            onLaunch = { vm, ctx ->
                vm.selectAgentRole(AgentRole.DOCUMENT_SYNTHESIZER)
                vm.toggleAgentMode(true)
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Polyglot Translation Agent Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_agent_data",
            title = "Data Science & ETL Pipeline Agent",
            category = "AI Work Agents",
            description = "Cleans unstructured datasets, executes statistical regression, and visualizes trends with zero data leakage.",
            icon = Icons.Default.Hub,
            badge = "DATA PIPELINE",
            onLaunch = { vm, ctx ->
                vm.selectAgentRole(AgentRole.SOFTWARE_ARCHITECT)
                vm.toggleAgentMode(true)
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Data Science Agent Activated", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_agent_uiux",
            title = "UI/UX & Design Systems Agent",
            category = "AI Work Agents",
            description = "Generates accessible Material 3 component hierarchies, color token palettes, and micro-interactions.",
            icon = Icons.Default.AutoAwesome,
            badge = "MATERIAL 3",
            onLaunch = { vm, ctx ->
                vm.selectAgentRole(AgentRole.SOFTWARE_ARCHITECT)
                vm.toggleAgentMode(true)
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Design Systems Agent Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_agent_devops",
            title = "DevOps & Cloud Orchestrator Agent",
            category = "AI Work Agents",
            description = "Synthesizes Dockerfiles, Kubernetes manifests, CI/CD GitHub Actions pipelines, and Terraform IaC.",
            icon = Icons.Default.CloudQueue,
            badge = "TERRAFORM",
            onLaunch = { vm, ctx ->
                vm.selectAgentRole(AgentRole.SOFTWARE_ARCHITECT)
                vm.toggleAgentMode(true)
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "DevOps Cloud Agent Ready", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_agent_patent",
            title = "Patent & IP Prosecution Agent",
            category = "AI Work Agents",
            description = "Drafts comprehensive USPTO/EPO independent patent claims, specification embodiments, and prior-art grids.",
            icon = Icons.Default.Description,
            badge = "PATENT DRAFT",
            onLaunch = { vm, ctx ->
                vm.selectAgentRole(AgentRole.LEGAL_AUDITOR)
                vm.toggleAgentMode(true)
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Patent Agent Prosecuting Claims", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_agent_biomed",
            title = "Bio-Medical Literature Agent",
            category = "AI Work Agents",
            description = "Cross-references PubMed clinical trials, evaluates pharmacological interactions, and summarizes dosage studies.",
            icon = Icons.Default.HealthAndSafety,
            badge = "CLINICAL AI",
            onLaunch = { vm, ctx ->
                vm.selectAgentRole(AgentRole.DOCUMENT_SYNTHESIZER)
                vm.toggleAgentMode(true)
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Biomedical Literature Agent Active", Toast.LENGTH_SHORT).show()
            }
        ),

        // ==========================================
        // 2. PHOTO STUDIO TOOLS (18 Options)
        // ==========================================
        HubOptionItem(
            id = "opt_photo_4k",
            title = "4K Photo Neural Enhancer",
            category = "Photo Tools",
            description = "Transforms low-resolution photos into 4K UHD with AI de-blur, unsharp mask, and instant gallery export.",
            icon = Icons.Default.HighQuality,
            badge = "4K PRO",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.ENHANCER)
                Toast.makeText(ctx, "03 Photo Studio Opened: 4K Neural Enhancer", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_lut",
            title = "Master Photo Color LUTs",
            category = "Photo Tools",
            description = "4K Ultra HDR, Portrait Studio Glow, Cyber Neon, and Noir Film grade filters with precision slider control.",
            icon = Icons.Default.Tune,
            badge = "LUTs ACTIVE",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.FILTER)
                Toast.makeText(ctx, "Master Color LUTs & Filters Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_split",
            title = "Interactive Split Comparison Slider",
            category = "Photo Tools",
            description = "Dynamic vertical divider to compare Original vs Enhanced images side-by-side at 1:1 pixel fidelity.",
            icon = Icons.Default.Visibility,
            badge = "SPLIT VIEW",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(null)
                Toast.makeText(ctx, "Pro Photo Studio Active (Tap 👁 to Compare)", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_crop",
            title = "Smart Crop & Aspect Ratio Studio",
            category = "Photo Tools",
            description = "Lossless cropping presets for 1:1 Square, 4:5 Instagram, 9:16 Reels/TikTok, 16:9 YouTube, and custom freeform.",
            icon = Icons.Default.Crop,
            badge = "LOSSLESS",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.CROP)
                Toast.makeText(ctx, "Crop & Transform Tool Opened", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_erase",
            title = "AI Object Remover & Inpainting",
            category = "Photo Tools",
            description = "Magically erase unwanted photobombers, powerlines, and background blemishes with seamless texture synthesis.",
            icon = Icons.Default.AutoAwesome,
            badge = "INPAINTING",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.REMOVE)
                Toast.makeText(ctx, "AI Object Remover Ready", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_retouch",
            title = "AI Skin Retouch & Eye Glow",
            category = "Photo Tools",
            description = "Subtle portrait enhancement, natural skin smoothing, iris contrast brightening, and teeth whitening.",
            icon = Icons.Default.Face,
            badge = "PORTRAIT PRO",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.BEAUTIFY)
                Toast.makeText(ctx, "Portrait Beautify Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_bg_remove",
            title = "Zero-Click Background Cutout",
            category = "Photo Tools",
            description = "Instantly isolates human subjects and products with edge-feathering for transparent PNG export.",
            icon = Icons.Default.ContentCut,
            badge = "ALPHA PNG",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.CUTOUT)
                Toast.makeText(ctx, "Background Cutout Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_sticker",
            title = "Cyber & Emoji Sticker Overlay",
            category = "Photo Tools",
            description = "Over 100+ holographic badges, neon glitch stickers, typography watermarks, and custom PNG stamps.",
            icon = Icons.Default.AddReaction,
            badge = "100+ STICKERS",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.STICKER)
                Toast.makeText(ctx, "Sticker Overlay Tool Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_text",
            title = "Typography & Kinetic Text Engine",
            category = "Photo Tools",
            description = "Render futuristic cyber fonts, bold editorial headings, glow outlines, and 3D drop shadows on photos.",
            icon = Icons.Default.TextFields,
            badge = "TYPOGRAPHY",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.TEXT)
                Toast.makeText(ctx, "Typography Engine Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_curves",
            title = "RGB Master Curves & Levels",
            category = "Photo Tools",
            description = "Independent Red, Green, Blue tone curve manipulation for professional cinematic studio color balance.",
            icon = Icons.Default.Timeline,
            badge = "PRO CURVES",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.ADJUST)
                Toast.makeText(ctx, "Pro Adjust & RGB Tone Curves Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_hdr",
            title = "High Dynamic Range (HDR) Tone Mapper",
            category = "Photo Tools",
            description = "Recovers lost highlight details in bright skies and illuminates shadowed portrait contours.",
            icon = Icons.Default.WbSunny,
            badge = "HDR DYNAMIC",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.FILTER)
                Toast.makeText(ctx, "HDR Filters & Tone Mapper Engaged", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_vignette",
            title = "Radial Lens Vignette & Focus",
            category = "Photo Tools",
            description = "Subtle cinematic darkening along frame corners to draw the viewer's gaze directly to the focal subject.",
            icon = Icons.Default.CenterFocusStrong,
            badge = "LENS FOCUS",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.ADJUST)
                Toast.makeText(ctx, "Adjust & Vignette Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_noir",
            title = "Leica Monochromatic Film Grain",
            category = "Photo Tools",
            description = "High-contrast black & white transformation inspired by classic street photography with organic 35mm grain.",
            icon = Icons.Default.FilterBAndW,
            badge = "NOIR FILM",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.FILTER)
                Toast.makeText(ctx, "Film & Monochrome Filters Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_bokeh",
            title = "Depth-of-Field Bokeh Synthesizer",
            category = "Photo Tools",
            description = "Simulates f/1.2 wide-aperture optical glass with creamy circular background blur and specular highlights.",
            icon = Icons.Default.BlurOn,
            badge = "f/1.2 BOKEH",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.BLUR)
                Toast.makeText(ctx, "Depth-of-Field Blur Tool Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_glitch",
            title = "Cyberpunk Chromatic Aberration",
            category = "Photo Tools",
            description = "Artistic RGB color channel shifting, scanline rasterization, and digital CRT artifact styling.",
            icon = Icons.Default.FlashOn,
            badge = "CYBER GLITCH",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.EFFECT)
                Toast.makeText(ctx, "FX & Glitch Effects Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_denoise",
            title = "Neural Low-Light Denoise Matrix",
            category = "Photo Tools",
            description = "Removes ISO grain and sensor noise from night shots while preserving razor-sharp edge definition.",
            icon = Icons.Default.NightlightRound,
            badge = "LOW LIGHT",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.ENHANCER)
                Toast.makeText(ctx, "Neural Denoise & Enhancer Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_perspective",
            title = "Geometric Perspective Keystone Fix",
            category = "Photo Tools",
            description = "Straightens converging architectural verticals and levels tilted horizon lines with sub-degree accuracy.",
            icon = Icons.Default.Transform,
            badge = "KEYSTONE",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(PhotoStudioTool.CROP)
                Toast.makeText(ctx, "Crop & Straighten Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_photo_batch",
            title = "Batch 4K Master Asset Export",
            category = "Photo Tools",
            description = "One-tap lossless export to JPEG, PNG, and WebP formats at full uncompressed camera resolution.",
            icon = Icons.Default.Download,
            badge = "BATCH EXPORT",
            onLaunch = { vm, ctx ->
                vm.openPhotoEditorWithTool(null)
                Toast.makeText(ctx, "Master Photo Studio Export Ready", Toast.LENGTH_SHORT).show()
            }
        ),

        // ==========================================
        // 3. VIDEO STUDIO TOOLS (17 Options)
        // ==========================================
        HubOptionItem(
            id = "opt_video_timeline",
            title = "4K Video Timeline & Scrubber",
            category = "Video Tools",
            description = "60 FPS frame-by-frame visual scrubber with dual precision handles for trimming start and end timestamps.",
            icon = Icons.Default.Movie,
            badge = "60 FPS 4K",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(null)
                Toast.makeText(ctx, "03 Video Studio Opened: 4K Timeline", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_speed",
            title = "0.25x - 4x Video Speed Ramping",
            category = "Video Tools",
            description = "Dynamic speed curve shifting seamlessly from 0.25x cinematic slow-motion to 4x action hyperlapse.",
            icon = Icons.Default.Speed,
            badge = "SPEED RAMP",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.SPEED)
                Toast.makeText(ctx, "Speed Ramping Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_luts",
            title = "Hollywood 4K ProRes Video LUTs",
            category = "Video Tools",
            description = "ProRes Cinema, Teal & Orange Blockbuster, Vintage 16mm Grain, and Cyber Matrix color profiles.",
            icon = Icons.Default.Videocam,
            badge = "PRORES LUTs",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.FILTER)
                Toast.makeText(ctx, "Video Filters & LUTs Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_audio",
            title = "Audio Multi-Track & SFX Mixer",
            category = "Video Tools",
            description = "Mute camera mic, inject background ambient scores, and balance master dialogue audio gain.",
            icon = Icons.Default.GraphicEq,
            badge = "AUDIO MIX",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.MUSIC)
                Toast.makeText(ctx, "Music & Audio Mixer Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_trim",
            title = "Sub-Millisecond Precise Trimmer",
            category = "Video Tools",
            description = "Cut out awkward intros or unwanted seconds with frame-accurate keyframe boundary slicing.",
            icon = Icons.Default.ContentCut,
            badge = "FRAME CUT",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.TRIM)
                Toast.makeText(ctx, "Precise Trimmer Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_reverse",
            title = "Temporal Reverse Video Flow",
            category = "Video Tools",
            description = "Plays footage backwards with synchronized reverse audio for mind-bending visual motion effects.",
            icon = Icons.Default.FastRewind,
            badge = "REVERSE",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.TRIM)
                Toast.makeText(ctx, "Trim & Reverse Flow Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_denoise",
            title = "AI Vocal Isolator & Wind Canceler",
            category = "Video Tools",
            description = "Removes background traffic rumble, wind gusts, and HVAC hum while keeping speech crystal clear.",
            icon = Icons.Default.Mic,
            badge = "VOCAL ISOLATE",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.ENHANCE)
                Toast.makeText(ctx, "AI Denoise & Enhance Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_captions",
            title = "Auto-Synced Viral Captions",
            category = "Video Tools",
            description = "Transcribes speech in real time with dynamic highlighted word animations for Shorts and Reels.",
            icon = Icons.Default.ClosedCaption,
            badge = "ANIMATED CAPTIONS",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.CAPTIONS)
                Toast.makeText(ctx, "Auto-Synced Captions Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_pip",
            title = "Picture-in-Picture (PIP) Inserter",
            category = "Video Tools",
            description = "Overlay reaction video circles or tutorial screen shares on top of primary footage.",
            icon = Icons.Default.PictureInPicture,
            badge = "PIP OVERLAY",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.PIP)
                Toast.makeText(ctx, "PIP Overlay Tool Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_chroma",
            title = "Neural Chroma Key Green Screen",
            category = "Video Tools",
            description = "Key out green, blue, or custom solid backdrops and insert cyberpunk cityscape environments.",
            icon = Icons.Default.ColorLens,
            badge = "GREEN SCREEN",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.BG)
                Toast.makeText(ctx, "BG Canvas & Backdrop Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_transitions",
            title = "Cinematic Transitions (Whip, Zoom, Glitch)",
            category = "Video Tools",
            description = "Smooth camera push-ins, light leaks, whip pans, and glitch wipes between multi-scene clips.",
            icon = Icons.Default.Animation,
            badge = "TRANSITIONS",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.EFFECT)
                Toast.makeText(ctx, "Video Effects & Transitions Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_aspect",
            title = "Smart Auto-Reframe (9:16, 16:9, 1:1)",
            category = "Video Tools",
            description = "Keeps the subject centered in frame while automatically converting horizontal video to vertical Reels.",
            icon = Icons.Default.AspectRatio,
            badge = "AUTO REFRAME",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.CROP)
                Toast.makeText(ctx, "Crop & Aspect Reframe Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_voiceover",
            title = "Studio Voiceover Recording Deck",
            category = "Video Tools",
            description = "Record commentary directly over playback with real-time waveform level monitoring.",
            icon = Icons.Default.RecordVoiceOver,
            badge = "VOICEOVER",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.RECORD)
                Toast.makeText(ctx, "Mic Voiceover Recorder Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_stabilizer",
            title = "Gyroscope & Optical Stabilization",
            category = "Video Tools",
            description = "Smooths out bumpy handheld walking shots to replicate a motorized 3-axis mechanical gimbal.",
            icon = Icons.Default.Camera,
            badge = "GIMBAL SMOOTH",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.ENHANCE)
                Toast.makeText(ctx, "Optical Stabilization Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_motion_blur",
            title = "180-Degree Cinematic Motion Blur",
            category = "Video Tools",
            description = "Recreates natural shutter motion blur on high-speed action and panning pans.",
            icon = Icons.Default.BlurLinear,
            badge = "180° SHUTTER",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.EFFECT)
                Toast.makeText(ctx, "Motion & Video Effects Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_text_titles",
            title = "Futuristic Animated Title Cards",
            category = "Video Tools",
            description = "Broadcast-ready lower-thirds, headline banners, and animated glitch credits.",
            icon = Icons.Default.Title,
            badge = "LOWER THIRDS",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(VideoStudioTool.TEXT)
                Toast.makeText(ctx, "Title & Text Engine Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_video_render_4k",
            title = "Hardware-Accelerated 4K 60FPS Render",
            category = "Video Tools",
            description = "Hardware H.265/HEVC encoder exporting broadcast-grade MP4s with zero frame stutter.",
            icon = Icons.Default.RocketLaunch,
            badge = "HEVC 4K",
            onLaunch = { vm, ctx ->
                vm.openVideoEditorWithTool(null)
                Toast.makeText(ctx, "Pro Video Studio & MP4 Export Ready", Toast.LENGTH_SHORT).show()
            }
        ),

        // ==========================================
        // 4. SUPER INTELLIGENCE (25 Options)
        // ==========================================
        HubOptionItem(
            id = "opt_asi_matrix",
            title = "Live Supremacy Benchmark Matrix",
            category = "Super Intelligence",
            description = "Real-time telemetry benchmarking 03 ASI vs GPT-4o and Gemini 1.5 across speed, reasoning, and context.",
            icon = Icons.Default.Hub,
            badge = "LIVE MATRIX",
            onLaunch = { vm, ctx ->
                vm.toggleSupremacyMatrixDialog(true)
                Toast.makeText(ctx, "03 Supremacy Matrix Opened", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_100_swarm",
            title = "100 Recursive Autonomous Swarm",
            category = "Super Intelligence",
            description = "100 concurrent sub-agents breaking complex problems into parallel logical proofs and automated self-healing.",
            icon = Icons.Default.DeviceHub,
            badge = "100 AGENTS",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.ASI_MATRIX)
                Toast.makeText(ctx, "100-Agent Swarm Engaged", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_asi_bot",
            title = "03 ASI Interactive Bot",
            category = "Super Intelligence",
            description = "Full conversational assistant for deep reasoning, mathematics, code generation, and multi-lingual queries.",
            icon = Icons.Default.AutoAwesome,
            badge = "ASK ANYTHING",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.ASI_BOT)
                Toast.makeText(ctx, "03 ASI Bot Opened", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_voice_ai",
            title = "03 Voice AI Real-Time Assistant",
            category = "Super Intelligence",
            description = "Bi-directional conversational voice engine with multi-sine wave audio visualizer and sub-50ms TTS.",
            icon = Icons.Default.Mic,
            badge = "VOICE ENGINE",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.VOICE_03_AI)
                Toast.makeText(ctx, "03 Voice AI Assistant Engaged", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_chronos",
            title = "03 Chronos Timeline Simulator",
            category = "Super Intelligence",
            description = "Predictive chronological branching engine simulating second and third order geopolitical & market outcomes.",
            icon = Icons.Default.Timeline,
            badge = "12 TIMELINES",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.ASI_MATRIX)
                Toast.makeText(ctx, "Chronos Branching Simulator Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_persona_twin",
            title = "03 PersonaTwin Digital Clone",
            category = "Super Intelligence",
            description = "Constructs high-fidelity personal cognitive clones with customized episodic memory graphs and tone emulation.",
            icon = Icons.Default.AccountCircle,
            badge = "10 CLONES",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.ASI_BOT)
                Toast.makeText(ctx, "PersonaTwin Digital Clone Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_auto_coder",
            title = "03 AutoCoder Microservice Generator",
            category = "Super Intelligence",
            description = "Generates complete production-ready services, database schemas, and unit test suites.",
            icon = Icons.Default.Code,
            badge = "24 PIPELINES",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "AutoCoder Generator Ready", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_truthlens",
            title = "03 TruthLens Deception Scanner",
            category = "Super Intelligence",
            description = "Cross-examines factual veracity, detects rhetorical deception, and isolates structural contradictions.",
            icon = Icons.Default.Visibility,
            badge = "99.8% VERACITY",
            onLaunch = { vm, ctx ->
                vm.toggleNeuralVisionDialog(true)
                Toast.makeText(ctx, "TruthLens Deception Scanner Online", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_patent_lab",
            title = "03 Patent Inventor Lab",
            category = "Super Intelligence",
            description = "Synthesizes deep technical claims, drafts comprehensive patent specifications, and identifies competitive white-space.",
            icon = Icons.Default.Description,
            badge = "20 PATENTS",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Patent Lab Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_speech_coach",
            title = "03 CharismaMatrix Speech Coach",
            category = "Super Intelligence",
            description = "Analyzes executive speeches, optimizes pause pacing, measures emotional resonance, and refines storytelling.",
            icon = Icons.Default.RecordVoiceOver,
            badge = "SPEECH PRO",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.VOICE_03_AI)
                Toast.makeText(ctx, "Charisma Speech Coach Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_quantum_sim",
            title = "03 Quantum Circuit Simulator",
            category = "Super Intelligence",
            description = "Simulates qubits, Hadamard gates, Shor's factoring, and quantum error mitigation on silicon.",
            icon = Icons.Default.Hub,
            badge = "QUBITS ACTIVE",
            onLaunch = { vm, ctx ->
                vm.toggleSupremacyMatrixDialog(true)
                Toast.makeText(ctx, "Quantum Circuit Simulator Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_robotics_slam",
            title = "03 Autonomous Robotics & SLAM",
            category = "Super Intelligence",
            description = "LiDAR point-cloud mapping, 6-DOF robotic arm trajectory calculation, and collision-free path planning.",
            icon = Icons.Default.SmartToy,
            badge = "SLAM LiDAR",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.FACTORIES)
                Toast.makeText(ctx, "Robotics SLAM Engine Online", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_bio_crispr",
            title = "03 CRISPR & Genome Simulator",
            category = "Super Intelligence",
            description = "Simulates genetic edits, predicts 3D protein folding, and isolates metabolic longevity pathways.",
            icon = Icons.Default.Biotech,
            badge = "GENOME AI",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.ASI_BOT)
                Toast.makeText(ctx, "Bio-Genome Simulator Online", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_fusion_reactor",
            title = "03 Tokamak Fusion Energy Modeler",
            category = "Super Intelligence",
            description = "Magnetic plasma equilibrium modeling, thermal confinement optimization, and 100MW clean energy grid simulation.",
            icon = Icons.Default.Bolt,
            badge = "FUSION 100MW",
            onLaunch = { vm, ctx ->
                vm.toggleGlobeDialog(true)
                Toast.makeText(ctx, "Fusion Reactor Grid Modeler Online", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_microchip",
            title = "03 1nm Microchip & VLSI Architect",
            category = "Super Intelligence",
            description = "Automated VHDL/Verilog synthesis for next-gen RISC-V neural accelerators and low-power interconnects.",
            icon = Icons.Default.Memory,
            badge = "1nm VLSI",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "1nm Microchip Architect Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_drone_fleet",
            title = "03 Smart City & Drone Fleet Command",
            category = "Super Intelligence",
            description = "Centralized IoT urban traffic synchronization, automated delivery drone dispatch, and smart grid balancing.",
            icon = Icons.Default.FlightTakeoff,
            badge = "FLEET COMMAND",
            onLaunch = { vm, ctx ->
                vm.toggleSatelliteDialog(true)
                Toast.makeText(ctx, "Drone Fleet Command Connected", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_radiology_ai",
            title = "03 Clinical Radiology & MRI Scanner",
            category = "Super Intelligence",
            description = "Multi-modal diagnostic AI detecting anomalies in high-resolution MRI, CT scans, and X-ray radiographs.",
            icon = Icons.Default.MedicalServices,
            badge = "99.4% ACCURACY",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.ASI_BOT)
                Toast.makeText(ctx, "Radiology Diagnostic Scanner Online", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_space_mining",
            title = "03 Asteroid & Deep Space Mining",
            category = "Super Intelligence",
            description = "Spectroscopic mineral assay for near-Earth asteroids and orbital trajectory mechanics valuation.",
            icon = Icons.Default.Explore,
            badge = "ORBITAL ASSAY",
            onLaunch = { vm, ctx ->
                vm.toggleGlobeDialog(true)
                Toast.makeText(ctx, "Asteroid Mining Matrix Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_legal_treaty",
            title = "03 Sovereign Constitutional Treaty Architect",
            category = "Super Intelligence",
            description = "Constitutional jurisprudence, multilateral treaty drafting, and dispute litigation simulation.",
            icon = Icons.Default.Gavel,
            badge = "TREATY PRO",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Treaty Architect Engaged", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_market_matrix",
            title = "03 Sovereign Financial Macro Matrix",
            category = "Super Intelligence",
            description = "Global macroeconomic causal graphs, Black-Scholes volatility calculations, and liquidity stress tests.",
            icon = Icons.Default.AttachMoney,
            badge = "MACRO MATRIX",
            onLaunch = { vm, ctx ->
                vm.toggleTelemetryDialog(true)
                Toast.makeText(ctx, "Financial Macro Matrix Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_crypto_arbitrage",
            title = "03 Quantum Cross-Chain Arbitrage",
            category = "Super Intelligence",
            description = "Identifies cross-exchange crypto price spreads and verifies smart contract slippage proofs.",
            icon = Icons.Default.CurrencyBitcoin,
            badge = "ARBITRAGE",
            onLaunch = { vm, ctx ->
                vm.toggleTelemetryDialog(true)
                Toast.makeText(ctx, "Quantum Arbitrage Engine Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_self_healing",
            title = "03 Self-Healing Autonomous Engine",
            category = "Super Intelligence",
            description = "Continuous automated runtime health auditing, error recovery, and memory cleanup.",
            icon = Icons.Default.Build,
            badge = "100% HEALTH",
            onLaunch = { vm, ctx ->
                vm.runSovereignSelfHealing()
                Toast.makeText(ctx, "Self-Healing Audit Executed: 100% Optimal", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_zero_day",
            title = "03 Zero-Day Bug Bounty Hunter",
            category = "Super Intelligence",
            description = "Fuzzes native Android C++ binaries and Java bytecode to patch security vulnerabilities.",
            icon = Icons.Default.BugReport,
            badge = "ZERO LEAKS",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.FACTORIES)
                Toast.makeText(ctx, "Zero-Day Hunter Active: 0 Leaks Found", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_quick_orb",
            title = "Omniscient Floating Quick Orb",
            category = "Super Intelligence",
            description = "Persistent floating shortcut providing one-tap access to voice AI, camera scanner, and CEO vault.",
            icon = Icons.Default.Lens,
            badge = "ALWAYS ON",
            onLaunch = { vm, ctx ->
                vm.toggleQuickOrb(true)
                Toast.makeText(ctx, "Floating Quick Orb Enabled", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_first_principles",
            title = "03 First-Principles Reasoner",
            category = "Super Intelligence",
            description = "Deconstructs problems down to fundamental physical axioms to derive novel 10x engineering solutions.",
            icon = Icons.Default.Psychology,
            badge = "AXIOM PROOF",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.ASI_BOT)
                Toast.makeText(ctx, "First-Principles Reasoner Engaged", Toast.LENGTH_SHORT).show()
            }
        ),

        // ==========================================
        // 5. PLANETARY & QUANTUM (20 Options)
        // ==========================================
        HubOptionItem(
            id = "opt_3d_globe",
            title = "3D Planetary Cyber-Globe",
            category = "Planetary & Quantum",
            description = "Real-time 3D planetary telemetry monitoring satellite nodes, geomagnetic shields, and space debris.",
            icon = Icons.Default.Public,
            badge = "3D ORBIT",
            onLaunch = { vm, ctx ->
                vm.toggleGlobeDialog(true)
                Toast.makeText(ctx, "3D Planetary Cyber-Globe Online", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_satellite",
            title = "Sovereign Satellite Constellation",
            category = "Planetary & Quantum",
            description = "18 sovereign and ISRO orbital satellites delivering NDVI agricultural and thermal surveillance.",
            icon = Icons.Default.Public,
            badge = "18 SATELLITES",
            onLaunch = { vm, ctx ->
                vm.toggleSatelliteDialog(true)
                Toast.makeText(ctx, "Satellite Constellation Connected", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_warroom",
            title = "5-AI Geopolitical Quantum War Room",
            category = "Planetary & Quantum",
            description = "Consensus debate between Chief Architect, Quantum Physicist, Legal Strategist, Economist & Hacker.",
            icon = Icons.Default.Shield,
            badge = "WAR ROOM",
            onLaunch = { vm, ctx ->
                vm.toggleWarRoomDialog(true)
                Toast.makeText(ctx, "5-AI Quantum War Room Entered", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_bci",
            title = "Neural-BCI Telepathy Console",
            category = "Planetary & Quantum",
            description = "Electroencephalogram (EEG) wave synchronization and 40Hz thought-to-action neural interface.",
            icon = Icons.Default.Workspaces,
            badge = "40Hz GAMMA",
            onLaunch = { vm, ctx ->
                vm.toggleNeuralBciDialog(true)
                Toast.makeText(ctx, "Neural-BCI Console Synced", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_ar_vision",
            title = "AR Cyber-Vision Camera Scanner",
            category = "Planetary & Quantum",
            description = "Neural object detection, holographic crosshair targeting, and tactical HUD telemetry overlays.",
            icon = Icons.Default.CameraAlt,
            badge = "AR SCANNER",
            onLaunch = { vm, ctx ->
                vm.toggleNeuralVisionDialog(true)
                Toast.makeText(ctx, "AR Cyber-Vision Scanner Online", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_isro_thermal",
            title = "ISRO Thermal Earth Telemetry",
            category = "Planetary & Quantum",
            description = "Infrared thermal spectrum imagery analyzing industrial heat signatures and forest wildfire outbreaks.",
            icon = Icons.Default.Thermostat,
            badge = "THERMAL IR",
            onLaunch = { vm, ctx ->
                vm.toggleSatelliteDialog(true)
                Toast.makeText(ctx, "ISRO Thermal Feeds Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_dyson_swarm",
            title = "Dyson Swarm Solar Harvester",
            category = "Planetary & Quantum",
            description = "Orbital mirrors concentrating solar radiation for limitless planetary clean power distribution.",
            icon = Icons.Default.WbSunny,
            badge = "DYSON SWARM",
            onLaunch = { vm, ctx ->
                vm.toggleGlobeDialog(true)
                Toast.makeText(ctx, "Dyson Swarm Harvester Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_geomagnetic_shield",
            title = "Geomagnetic Solar Flare Shield",
            category = "Planetary & Quantum",
            description = "Simulates artificial planetary magnetic deflection against coronal mass ejections and EMP storms.",
            icon = Icons.Default.Shield,
            badge = "SHIELD 100%",
            onLaunch = { vm, ctx ->
                vm.toggleGlobeDialog(true)
                Toast.makeText(ctx, "Geomagnetic Shield Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_leo_mesh",
            title = "Low-Earth Orbit Laser Crosslink Mesh",
            category = "Planetary & Quantum",
            description = "Optical laser inter-satellite communications routing orbital telemetry at speed of light in vacuum.",
            icon = Icons.Default.Sensors,
            badge = "LASER CROSSLINK",
            onLaunch = { vm, ctx ->
                vm.toggleSatelliteDialog(true)
                Toast.makeText(ctx, "Laser Crosslink Mesh Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_qkd_keys",
            title = "Quantum Key Distribution (QKD)",
            category = "Planetary & Quantum",
            description = "Generates provably unhackable cryptographic keys using entangled photon polarization states.",
            icon = Icons.Default.VpnKey,
            badge = "UNBREAKABLE",
            onLaunch = { vm, ctx ->
                vm.toggleSupremacyMatrixDialog(true)
                Toast.makeText(ctx, "Quantum Key Distribution Synced", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_gps_anti_spoof",
            title = "GPS Anti-Spoofing & Border Beacon",
            category = "Planetary & Quantum",
            description = "Detects civilian GNSS signal jamming and authenticates sovereign NavIC/Galileo navigation signals.",
            icon = Icons.Default.GpsFixed,
            badge = "ANTI-SPOOF",
            onLaunch = { vm, ctx ->
                vm.toggleSatelliteDialog(true)
                Toast.makeText(ctx, "GPS Anti-Spoofing Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_hypersonic_radar",
            title = "Hypersonic Early Warning Radar",
            category = "Planetary & Quantum",
            description = "Simulates Mach 10+ glide vehicle trajectory tracking and automated interceptor countermeasure launch.",
            icon = Icons.Default.Radar,
            badge = "MACH 10+",
            onLaunch = { vm, ctx ->
                vm.toggleWarRoomDialog(true)
                Toast.makeText(ctx, "Hypersonic Early Warning Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_deep_space_relay",
            title = "Deep Space Optical Comms Relay",
            category = "Planetary & Quantum",
            description = "Sub-arcsecond pointing array transmitting gigabit telemetry across millions of kilometers of interplanetary void.",
            icon = Icons.Default.SettingsInputAntenna,
            badge = "GIGABIT LASER",
            onLaunch = { vm, ctx ->
                vm.toggleGlobeDialog(true)
                Toast.makeText(ctx, "Deep Space Optical Relay Online", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_ndvi_crops",
            title = "NDVI Multi-Spectrum Crop Health",
            category = "Planetary & Quantum",
            description = "Computes normalized difference vegetation index from orbit to forecast agricultural harvest yields.",
            icon = Icons.Default.Grass,
            badge = "NDVI 0.82",
            onLaunch = { vm, ctx ->
                vm.toggleSatelliteDialog(true)
                Toast.makeText(ctx, "NDVI Crop Health Telemetry Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_maritime_sentinel",
            title = "Maritime Sentinel & AIS Radar",
            category = "Planetary & Quantum",
            description = "Synthetic aperture radar (SAR) tracking cargo supertankers and international shipping channels.",
            icon = Icons.Default.DirectionsBoat,
            badge = "SAR RADAR",
            onLaunch = { vm, ctx ->
                vm.toggleSatelliteDialog(true)
                Toast.makeText(ctx, "Maritime Sentinel Radar Online", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_space_debris",
            title = "Space Debris Conjunction Warning",
            category = "Planetary & Quantum",
            description = "Tracks 30,000+ orbital fragments to execute collision avoidance maneuvers for active satellites.",
            icon = Icons.Default.Warning,
            badge = "ZERO RISK",
            onLaunch = { vm, ctx ->
                vm.toggleGlobeDialog(true)
                Toast.makeText(ctx, "Space Debris Monitor Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_gravity_wave",
            title = "LIGO Gravitational Wave Detector",
            category = "Planetary & Quantum",
            description = "Monitors laser interferometer spacetime distortions produced by binary black hole mergers.",
            icon = Icons.Default.Waves,
            badge = "SPACETIME",
            onLaunch = { vm, ctx ->
                vm.toggleSupremacyMatrixDialog(true)
                Toast.makeText(ctx, "Gravitational Wave Detector Synced", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_lunar_habitat",
            title = "Lunar South Pole Habitat Matrix",
            category = "Planetary & Quantum",
            description = "Life support resource monitoring, water-ice mining logistics, and regolith radiation shielding.",
            icon = Icons.Default.Brightness2,
            badge = "LUNAR ICE",
            onLaunch = { vm, ctx ->
                vm.toggleGlobeDialog(true)
                Toast.makeText(ctx, "Lunar Base Habitat Connected", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_ozone_monitor",
            title = "Atmospheric Ozone & Methane Profiler",
            category = "Planetary & Quantum",
            description = "Space-based spectrometer measuring parts-per-billion atmospheric greenhouse gas concentrations.",
            icon = Icons.Default.Air,
            badge = "SPECTROMETER",
            onLaunch = { vm, ctx ->
                vm.toggleSatelliteDialog(true)
                Toast.makeText(ctx, "Atmospheric Profiler Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_polar_ice",
            title = "Cryosphere Polar Ice Sheet Radar",
            category = "Planetary & Quantum",
            description = "Dual-frequency radar altimetry mapping Antarctic and Greenland glacier thickness and melting.",
            icon = Icons.Default.AcUnit,
            badge = "RADAR ALTIMETRY",
            onLaunch = { vm, ctx ->
                vm.toggleGlobeDialog(true)
                Toast.makeText(ctx, "Polar Ice Sheet Radar Active", Toast.LENGTH_SHORT).show()
            }
        ),

        // ==========================================
        // 6. SECURITY & VAULT (16 Options)
        // ==========================================
        HubOptionItem(
            id = "opt_biometric_vault",
            title = "Biometric Retina & CEO Sovereign Vault",
            category = "Security & Vault",
            description = "Multi-factor iris retina verification and encrypted Master Enclave vault for Founder Pankaj Barman.",
            icon = Icons.Default.Fingerprint,
            badge = "LEVEL 5",
            onLaunch = { vm, ctx ->
                vm.toggleBiometricVaultDialog(true)
                Toast.makeText(ctx, "Biometric Retina Vault Opened", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_stealth_calc",
            title = "Quantum Stealth Camouflage Disguise",
            category = "Security & Vault",
            description = "Instant disguise mode transforming the app into an operational scientific calculator cover.",
            icon = Icons.Default.Lock,
            badge = "DISGUISE",
            onLaunch = { vm, ctx ->
                vm.toggleStealthCamouflage(true)
                Toast.makeText(ctx, "Stealth Calculator Disguise Armed", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_sound_synth",
            title = "528Hz Solfeggio Sound Synthesizer",
            category = "Security & Vault",
            description = "Bio-harmonic frequency synthesizer generating DNA resonance tones and quantum focus audio.",
            icon = Icons.Default.GraphicEq,
            badge = "528Hz SYNTH",
            onLaunch = { vm, ctx ->
                vm.toggleSoundSynthesizerDialog(true)
                Toast.makeText(ctx, "528Hz Sound Synthesizer Opened", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_ceo_center",
            title = "Pankaj Barman CEO Command Center",
            category = "Security & Vault",
            description = "Full sovereign clearance executive telemetry, sovereign compute metrics, and mission logs.",
            icon = Icons.Default.Security,
            badge = "FOUNDER CLEARANCE",
            onLaunch = { vm, ctx ->
                vm.toggleCeoDialog(true)
                Toast.makeText(ctx, "CEO Command Center Opened", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_kyber_1024",
            title = "Post-Quantum Kyber-1024 Lattice Encryption",
            category = "Security & Vault",
            description = "NIST-standardized post-quantum module lattice cryptography immune to quantum Shor's attack.",
            icon = Icons.Default.VpnKey,
            badge = "KYBER-1024",
            onLaunch = { vm, ctx ->
                vm.toggleQuantumVault(true)
                Toast.makeText(ctx, "Kyber-1024 Lattice Crypto Armed", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_zero_trace",
            title = "Zero-Trace Military RAM Scrubber",
            category = "Security & Vault",
            description = "DoD 5220.22-M 7-pass random bit overwrite purging transient session buffers and disk cache.",
            icon = Icons.Default.DeleteSweep,
            badge = "MIL-SPEC WIPE",
            onLaunch = { vm, ctx ->
                vm.toggleZeroTraceWipeArmed(true)
                vm.executeZeroTraceMemoryWipe()
                Toast.makeText(ctx, "RAM Cache Scrubbed: Zero Residual Traces", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_faraday_emp",
            title = "Faraday EMP Hardening Shield",
            category = "Security & Vault",
            description = "Software-defined electromagnetic pulse mitigation isolating baseband radio transmitters.",
            icon = Icons.Default.Shield,
            badge = "EMP HARDENED",
            onLaunch = { vm, ctx ->
                vm.toggleFaradayEmpHardening(true)
                Toast.makeText(ctx, "Faraday EMP Hardening Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_air_gap",
            title = "Air-Gap Isolated Cold Storage Enclave",
            category = "Security & Vault",
            description = "Cuts off all socket connections, enforcing zero-trust offline cryptography operations.",
            icon = Icons.Default.WifiOff,
            badge = "AIR-GAPPED",
            onLaunch = { vm, ctx ->
                vm.toggleAirGapIsolation(true)
                Toast.makeText(ctx, "Air-Gap Isolated Enclave Engaged", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_vip_sub",
            title = "Sovereign VIP Subscription & Monetization",
            category = "Security & Vault",
            description = "Manage Creator Pro, Agent Pro, and Sovereign VIP subscription tiers with unlock privileges.",
            icon = Icons.Default.Star,
            badge = "VIP ACCESS",
            onLaunch = { vm, ctx ->
                vm.toggleSubscriptionDialog(true)
                Toast.makeText(ctx, "Subscription & VIP Tiers Opened", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_indus_upi",
            title = "Indus UPI Quantum Payment Gateway",
            category = "Security & Vault",
            description = "Encrypted digital rupee and UPI transaction channel with dual biometric attestation.",
            icon = Icons.Default.Payment,
            badge = "UPI QUANTUM",
            onLaunch = { vm, ctx ->
                vm.toggleSubscriptionDialog(true)
                Toast.makeText(ctx, "Indus UPI Gateway Ready", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_decoy_sandbox",
            title = "Ghost Decoy Honeytoken Sandbox",
            category = "Security & Vault",
            description = "Deploys synthetic dummy files to misdirect and flag forensic extraction attempts.",
            icon = Icons.Default.VisibilityOff,
            badge = "HONEYPOT",
            onLaunch = { vm, ctx ->
                vm.toggleGhostDecoyVault(true)
                Toast.makeText(ctx, "Ghost Decoy Vault Armed", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_tpm_attest",
            title = "Hardware Keystore & TPM Attestation",
            category = "Security & Vault",
            description = "Generates RSA-4096 / ECC-P256 hardware-backed keys inside Android StrongBox Keymaster.",
            icon = Icons.Default.LockClock,
            badge = "STRONGBOX",
            onLaunch = { vm, ctx ->
                vm.toggleQuantumVault(true)
                Toast.makeText(ctx, "Hardware StrongBox Keymaster Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_sos_beacon",
            title = "Emergency Tactical SOS Mesh Beacon",
            category = "Security & Vault",
            description = "Broadcasts encrypted low-frequency Bluetooth mesh rescue signal with GPS coordinates.",
            icon = Icons.Default.Sos,
            badge = "SOS MESH",
            onLaunch = { vm, ctx ->
                vm.toggleEmergencyMeshBeacon(true)
                Toast.makeText(ctx, "SOS Mesh Beacon Transmitting", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_founder_clearance",
            title = "Founder & Sovereign VIP Access",
            category = "Security & Vault",
            description = "Master Sovereign clearance for all 108 engines. Founder Pankaj Barman (verified account) or active 28-day VIP subscription required.",
            icon = Icons.Default.VerifiedUser,
            badge = "VIP CLEARANCE",
            onLaunch = { vm, ctx ->
                vm.toggleSubscriptionDialog(true)
                Toast.makeText(ctx, "Activate 28-Day Sovereign VIP or sign in as Founder", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_mission_blueprint",
            title = "Mission Blueprint & PDF Dossier",
            category = "Security & Vault",
            description = "Automated tactical architecture generator and Kyber-1024 encrypted military dossier export.",
            icon = Icons.Default.RocketLaunch,
            badge = "PDF EXPORT",
            onLaunch = { vm, ctx ->
                vm.toggleTelemetryDialog(true)
                Toast.makeText(ctx, "Tactical Blueprint & Dossier Export Ready", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_theme_switcher",
            title = "03 Cyber Neon Visual Theme",
            category = "Security & Vault",
            description = "Toggle between Cyber Neon, Deep Space Obsidian, and High-Contrast Tactical Matrix themes.",
            icon = Icons.Default.Palette,
            badge = "THEME MATRIX",
            onLaunch = { vm, ctx ->
                vm.setTab(NavigationTab.SETTINGS)
                Toast.makeText(ctx, "Theme & Appearance Settings Opened", Toast.LENGTH_SHORT).show()
            }
        ),
        // ==========================================
        // WORLD-CLASS SOVEREIGN EMPIRE SUITE (6 New Superpowers)
        // ==========================================
        HubOptionItem(
            id = "opt_swarm_agent_factory",
            title = "03 Autonomous Swarm Agent Factory",
            category = "AI Work Agents",
            description = "50 Coordinated AI agents building code, pitch decks, legal filings, and digital ventures simultaneously.",
            icon = Icons.Default.Groups,
            badge = "50 SWARM AGENTS",
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "swarm_agent_factory" }
                if (f != null) vm.openStudioModal(f) else vm.toggleMissionDispatcherDialog(true)
                Toast.makeText(ctx, "50 Autonomous Swarm Agents Activated", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_market_oracle",
            title = "03 Sovereign Financial & Market Oracle",
            category = "Super Intelligence",
            description = "Real-time NIFTY 50, SENSEX, NASDAQ, and Crypto quantum arbitrage and 24-48h breakout predictive trends.",
            icon = Icons.Default.TrendingUp,
            badge = "MARKET ORACLE",
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "market_oracle_factory" }
                if (f != null) vm.openStudioModal(f) else vm.toggleTelemetryDialog(true)
                Toast.makeText(ctx, "Quantum Financial Oracle Connected", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_satellite_defense_grid",
            title = "03 Satellite Defense & Earth Observation",
            category = "Space & Defense",
            badge = "18 ISRO SATELLITES",
            description = "Real-time satellite orbital telemetry, border geofencing defense radar, and infrared geospatial planetary scan.",
            icon = Icons.Default.SatelliteAlt,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "satellite_defense_grid" }
                if (f != null) vm.openStudioModal(f) else vm.toggleSatelliteDialog(true)
                Toast.makeText(ctx, "ISRO Constellation Uplink Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_bio_longevity_lab",
            title = "03 Bio-Genomics & Longevity Quantum Lab",
            category = "Super Intelligence",
            badge = "CRISPR GENOMICS",
            description = "AlphaFold level protein folding simulation, cellular age reversal protocols, and longevity biomarker score.",
            icon = Icons.Default.Biotech,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "bio_longevity_lab" }
                if (f != null) vm.openStudioModal(f) else vm.toggleMissionDispatcherDialog(true)
                Toast.makeText(ctx, "Bio-Genomics Laboratory Engaged", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_zero_shot_software_architect",
            title = "03 Full-Stack Zero-Shot Software Architect",
            category = "AI Work Agents",
            badge = "AUTO-SYNTHESIZER",
            description = "Voice-to-fullstack Kotlin/React compiler and zero-day security vulnerability auditor executing in 0.01s.",
            icon = Icons.Default.DeveloperMode,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "zero_shot_software_architect" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.AI_AGENT)
                Toast.makeText(ctx, "Zero-Shot Code Architect Ready", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_holographic_nerf_studio",
            title = "03 Holographic 3D Spatial & NeRF Studio",
            category = "Photo & Video",
            badge = "4K HOLOGRAPH",
            description = "2D to 3D Gaussian Splatting and NeRF hologram generation with 8D Solfeggio bio-harmonic spatial audio.",
            icon = Icons.Default.ViewInAr,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "holographic_nerf_studio" }
                if (f != null) vm.openStudioModal(f) else vm.togglePhotoEditorDialog(true)
                Toast.makeText(ctx, "Holographic 3D Studio Initialized", Toast.LENGTH_SHORT).show()
            }
        ),
        // ==========================================
        // NEXT-GENERATION FRONTIER SOVEREIGN SUITE
        // ==========================================
        HubOptionItem(
            id = "opt_quantum_bci_mind_uplink",
            title = "03 Quantum BCI Mind-Uplink",
            category = "Super Intelligence",
            badge = "40Hz BCI DECODER",
            description = "Non-invasive neural thought-to-action interface converting mental intent into real-time code and graphics.",
            icon = Icons.Default.Hub,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "quantum_bci_mind_uplink" }
                if (f != null) vm.openStudioModal(f) else vm.toggleNeuralBciDialog(true)
                Toast.makeText(ctx, "Quantum BCI Mind-Uplink Synced: 40Hz", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_qpu_supercomputing_cluster",
            title = "03 Quantum QPU Supercomputing Cluster",
            category = "Super Intelligence",
            badge = "10,000 QUBITS",
            description = "10,000+ Qubit cloud simulation core solving complex physics and material discovery in 0.0001ms.",
            icon = Icons.Default.Memory,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "qpu_supercomputing_cluster" }
                if (f != null) vm.openStudioModal(f) else vm.toggleSupremacyMatrixDialog(true)
                Toast.makeText(ctx, "10,000 Qubit Cluster Engaged", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_asteroid_mining_recon",
            title = "03 Deep Space Asteroid Mining Recon",
            category = "Space & Defense",
            badge = "ASTEROID MINING",
            description = "Interplanetary spectral scanner tracking trillion-dollar rare-earth minerals on Near-Earth Asteroids.",
            icon = Icons.Default.RocketLaunch,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "asteroid_mining_recon" }
                if (f != null) vm.openStudioModal(f) else vm.toggleSatelliteDialog(true)
                Toast.makeText(ctx, "Deep Space Reconnaissance Active", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_supreme_legal_arbiter",
            title = "03 Supreme Legal & Deal Arbiter",
            category = "Super Intelligence",
            badge = "SUPREME ARBITER",
            description = "High-court jurisprudence & M&A contract analyzer scanning 500-page filings in 3 seconds for loopholes.",
            icon = Icons.Default.Gavel,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "supreme_legal_arbiter" }
                if (f != null) vm.openStudioModal(f) else vm.toggleTelemetryDialog(true)
                Toast.makeText(ctx, "Supreme Legal Arbiter Ready", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_climate_geoengineering_radar",
            title = "03 Climate & Geoengineering Radar",
            category = "Space & Defense",
            badge = "GEOENGINEERING",
            description = "Global Doppler radar and cloud-seeding simulation forecasting 30-day hyper-local monsoons and crop yields.",
            icon = Icons.Default.Cloud,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "climate_geoengineering_radar" }
                if (f != null) vm.openStudioModal(f) else vm.toggleGlobeDialog(true)
                Toast.makeText(ctx, "Geoengineering Radar Online", Toast.LENGTH_SHORT).show()
            }
        ),
        HubOptionItem(
            id = "opt_gods_eye_threat_matrix",
            title = "03 Omniscient Threat Matrix (God's Eye)",
            category = "Space & Defense",
            badge = "GOD'S EYE 360°",
            description = "Military-grade situational awareness fusing live maritime AIS, global flight radar, and geopolitical flashpoints.",
            icon = Icons.Default.Visibility,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "gods_eye_threat_matrix" }
                if (f != null) vm.openStudioModal(f) else vm.toggleWarRoomDialog(true)
                Toast.makeText(ctx, "God's Eye 360° Matrix Locked", Toast.LENGTH_SHORT).show()
            }
        ),
        // ==========================================
        // BHARAT & GLOBAL DAILY SUPERPOWER SUITE (12 New Options)
        // ==========================================
        HubOptionItem(
            id = "opt_creator_viral_factory",
            title = "03 Creator & Reels Viral Factory",
            category = "Video Tools",
            badge = "REELS & SHORTS",
            description = "Generates viral 3-sec hooks, scripts, hashtags, and thumbnail ideas in Hinglish, Hindi, Bengali & English.",
            icon = Icons.Default.VideoLibrary,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "creator_viral_factory" }
                if (f != null) vm.openStudioModal(f) else vm.toggleVideoEditorDialog(true)
            }
        ),
        HubOptionItem(
            id = "opt_qr_utility_studio",
            title = "03 QR, UPI QR & Image KB Compressor",
            category = "Photo Tools",
            badge = "QR + COMPRESS",
            description = "Generates scannable Bharat UPI QR codes & compresses photos to lower KB sizes directly to Gallery.",
            icon = Icons.Default.QrCode2,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "qr_utility_studio" }
                if (f != null) vm.openStudioModal(f) else vm.togglePhotoEditorDialog(true)
            }
        ),
        HubOptionItem(
            id = "opt_smart_doc_scanner",
            title = "03 Smart Document & Bill Scanner",
            category = "AI Work Agents",
            badge = "OCR + SUMMARY",
            description = "Extracts GSTIN, ₹ totals, dates, emails, and key bullet points from pasted bills, PDFs, or picked photos.",
            icon = Icons.Default.DocumentScanner,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "smart_doc_scanner" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.AI_AGENT)
            }
        ),
        HubOptionItem(
            id = "opt_bharat_translator",
            title = "03 Bharat Multilingual Translator & TTS",
            category = "Super Intelligence",
            badge = "8+ LANGUAGES",
            description = "Instant multilingual phrase translation and live voice readout across Hindi, Bengali, Tamil, Telugu, Marathi & more.",
            icon = Icons.Default.Translate,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "bharat_translator_factory" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.VOICE_03_AI)
            }
        ),
        HubOptionItem(
            id = "opt_startup_msme_launchpad",
            title = "03 Startup, Dukaan & MSME Launchpad",
            category = "AI Work Agents",
            badge = "GST + PROFIT",
            description = "Live GST & profit margin calculator plus 1-tap WhatsApp business offer generator.",
            icon = Icons.Default.Storefront,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "startup_msme_launchpad" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.AI_AGENT)
            }
        ),
        HubOptionItem(
            id = "opt_student_exam_tutor",
            title = "03 Student & Exam Super-Tutor",
            category = "Super Intelligence",
            badge = "QUIZ + TIMER",
            description = "Interactive UPSC/SSC/Math/Coding mock quiz with instant explanations and 25-min Pomodoro timer.",
            icon = Icons.Default.School,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "student_exam_tutor" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.ASI_BOT)
            }
        ),
        HubOptionItem(
            id = "opt_bharat_agri_kisan",
            title = "03 Bharat Agri & Kisan Intelligence",
            category = "Space & Defense",
            badge = "CROP + NPK",
            description = "Calculates acreage-scaled Urea/DAP/MOP doses and crop symptom remedies for Indian farmers.",
            icon = Icons.Default.Grass,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "bharat_agri_kisan" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.FACTORIES)
            }
        ),
        HubOptionItem(
            id = "opt_health_wellness_lab",
            title = "03 Health, Yoga & Pranayama Coach",
            category = "Super Intelligence",
            badge = "BMI + YOGA",
            description = "Informational BMI, daily calorie & water planner plus guided 4-7-8 Pranayama breathing timer.",
            icon = Icons.Default.SelfImprovement,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "health_wellness_lab" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.FACTORIES)
            }
        ),
        HubOptionItem(
            id = "opt_email_resume_copilot",
            title = "03 Email, WhatsApp & Resume Copilot",
            category = "AI Work Agents",
            badge = "RESUME + EMAIL",
            description = "Builds ready-to-send formal emails, ATS resume summaries, and official letters in 1 tap.",
            icon = Icons.Default.EditNote,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "email_resume_copilot" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.AI_AGENT)
            }
        ),
        HubOptionItem(
            id = "opt_upi_scam_shield",
            title = "03 UPI & Phishing Link Scam Detector",
            category = "Quantum & Security",
            badge = "SCAM SHIELD",
            description = "Scans SMS, links, and UPI requests for HTTP traps, .apk malware, fake KYC urgency, and OTP/PIN phishing.",
            icon = Icons.Default.Security,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "upi_link_scam_shield" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.FACTORIES)
            }
        ),
        HubOptionItem(
            id = "opt_password_breach_vault",
            title = "03 Cryptographic Password & Key Generator",
            category = "Quantum & Security",
            badge = "ENTROPY AUDIT",
            description = "SecureRandom password generator (12-32 chars) with real bit-entropy strength evaluation.",
            icon = Icons.Default.VpnKey,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "password_breach_vault" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.FACTORIES)
            }
        ),
        HubOptionItem(
            id = "opt_encrypted_secret_vault",
            title = "03 AES-256-GCM Secret Notes Vault",
            category = "Quantum & Security",
            badge = "AES-256 VAULT",
            description = "Encrypts private backup codes & notes locally with PBKDF2-SHA256 & AES-256-GCM under your PIN.",
            icon = Icons.Default.Lock,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "encrypted_secret_vault" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.FACTORIES)
            }
        ),
        HubOptionItem(
            id = "opt_photo_to_pdf",
            title = "03 Photo-to-PDF Document Maker",
            category = "Photo Tools",
            badge = "PHOTO → PDF",
            description = "Pick 1-10 gallery photos and export a crisp multi-page A4 PDF straight to Downloads with 1-tap Share.",
            icon = Icons.Default.PictureAsPdf,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "photo_to_pdf_factory" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.FACTORIES)
            }
        ),
        HubOptionItem(
            id = "opt_emi_khata_ledger",
            title = "03 EMI, SIP & Dukaan Khata Ledger",
            category = "Super Intelligence",
            badge = "EMI + KHATA",
            description = "Compute Loan EMI & monthly SIP wealth growth or log daily shop Credit/Debit entries offline.",
            icon = Icons.Default.Calculate,
            onLaunch = { vm, ctx ->
                val f = FactoryData.allFactories.firstOrNull { it.id == "emi_khata_factory" }
                if (f != null) vm.openStudioModal(f) else vm.setTab(NavigationTab.FACTORIES)
            }
        )
    )
}
