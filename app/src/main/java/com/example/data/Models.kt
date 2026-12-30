package com.example.data

enum class FactoryCategory(val displayName: String) {
    ALL("All"),
    PHOTO_VIDEO("Photo & Video"),
    SUPER_INTELLIGENCE("Super Intelligence"),
    QUANTUM_SECURITY("Quantum & Security"),
    SPACE_DEFENSE("Space & Defense")
}

data class FactoryItem(
    val id: String,
    val title: String,
    val categoryTag: String,
    val badgeText: String,
    val description: String,
    val iconType: String
)

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: String,
    val text: String,
    val timestamp: String = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date()),
    val isUser: Boolean = false,
    val latencyMs: Long = 0,
    val isThinking: Boolean = false
)

object FactoryData {
    val allFactories = listOf(
        FactoryItem(
            id = "photo_studio",
            title = "03 Photo Studio",
            categoryTag = "Photo & Video",
            badgeText = "18+17 TOOLS",
            description = "Studio photo editor with 18 main tools (Crop, Filter, Adjust, ToonTap, Beautify, Remove, Add, Frame, Fit, Templates, Text, Sticker, Blur, Draw, Enhancer, Cutout, Body, Effect) + 17 Adjust sub-tools.",
            iconType = "photo"
        ),
        FactoryItem(
            id = "video_studio",
            title = "03 Video Studio",
            categoryTag = "Photo & Video",
            badgeText = "19+16 TOOLS",
            description = "High-speed 4K temporal video editor with 19 main tools (Trim, Delete, Music, Filter, Effect, Text, Sticker, PIP, Template, Speed, Enhance, Captions, BG, AI Trim, Record, Volume, Rotate, Flip, Crop) + 16 Adjust sub-tools.",
            iconType = "video"
        ),
        FactoryItem(
            id = "recursive_reasoner",
            title = "03 Recursive Reasoner Swarm",
            categoryTag = "Super Intelligence",
            badgeText = "36 ENGINES",
            description = "Multi-agent cognitive swarm resolving first-principles logic, mathematical proofs, and automated 10x code self-optimization.",
            iconType = "swarm"
        ),
        FactoryItem(
            id = "chronos_timeline",
            title = "03 Chronos Timeline Simulator",
            categoryTag = "Super Intelligence",
            badgeText = "12 TIMELINES",
            description = "Predictive chronological branching engine simulating secondary and tertiary cause-and-effect geopolitical & technological outcomes.",
            iconType = "trend"
        ),
        FactoryItem(
            id = "personatwin_clone",
            title = "03 PersonaTwin Digital Clone",
            categoryTag = "Super Intelligence",
            badgeText = "10 CLONES",
            description = "Constructs high-fidelity personal cognitive clones with customized episodic memory graphs, decision heuristics, and tone emulation.",
            iconType = "fingerprint"
        ),
        FactoryItem(
            id = "autocoder_saas",
            title = "03 AutoCoder SaaS & Architecture",
            categoryTag = "Super Intelligence",
            badgeText = "24 PIPELINES",
            description = "Generates complete production-ready microservices, automated database migrations, self-healing unit tests, and OpenAPI endpoints.",
            iconType = "brackets"
        ),
        FactoryItem(
            id = "truthlens_lie",
            title = "03 TruthLens Lie Detector",
            categoryTag = "Super Intelligence",
            badgeText = "16 DETECTORS",
            description = "Cross-examines factual veracity, detects rhetorical deception, spots cognitive biases, and isolates structural contradictions.",
            iconType = "shield"
        ),
        FactoryItem(
            id = "patent_lab",
            title = "03 Patent Inventor Lab",
            categoryTag = "Super Intelligence",
            badgeText = "20 PATENTS",
            description = "Synthesizes deep technical claims, drafts comprehensive patent specifications, and identifies competitive white-space.",
            iconType = "doc"
        ),
        FactoryItem(
            id = "charisma_coach",
            title = "03 CharismaMatrix Speech Coach",
            categoryTag = "Super Intelligence",
            badgeText = "14 TOOLS",
            description = "Analyzes executive speeches, optimizes pause pacing, measures emotional resonance, and refines persuasive storytelling frameworks.",
            iconType = "speech"
        ),
        FactoryItem(
            id = "quantum_intelligence",
            title = "03 Quantum Intelligence Factory",
            categoryTag = "Super Intelligence",
            badgeText = "12 TOOLS",
            description = "Quantum circuit modeling, Shor's factorization simulation, quantum error correction, and cryptographic lattice encryption analysis.",
            iconType = "quantum"
        ),
        FactoryItem(
            id = "autonomous_robotics",
            title = "03 Autonomous Robotics & Drone Factory",
            categoryTag = "Super Intelligence",
            badgeText = "16 TOOLS",
            description = "Autonomous drone navigation algorithms, SLAM LiDAR simulation, 6-DOF robotic arm kinematics, and multi-sensor obstacle fusion.",
            iconType = "robot"
        ),
        FactoryItem(
            id = "bio_neural_genome",
            title = "03 Bio-Neural & Genome Laboratory",
            categoryTag = "Super Intelligence",
            badgeText = "14 TOOLS",
            description = "CRISPR mutation targeting simulation, 3D protein structural folding prediction, longevity biomarker optimization, and metabolic pathway modeling.",
            iconType = "heart"
        ),
        FactoryItem(
            id = "cyber_warfare",
            title = "03 Global Cyber Warfare & Defense Shield",
            categoryTag = "Super Intelligence",
            badgeText = "20 TOOLS",
            description = "Zero-day vulnerability scanner, smart contract bytecode auditor, neural firewall shielding, and anti-deepfake multi-spectrum verification.",
            iconType = "shield"
        ),
        FactoryItem(
            id = "sovereign_financial",
            title = "03 Sovereign Financial & Market Matrix",
            categoryTag = "Super Intelligence",
            badgeText = "18 TOOLS",
            description = "Global macroeconomic causal simulation, Black-Scholes implied volatility modeling, crypto liquidity stress test, and multi-asset arbitrage matrices.",
            iconType = "chart"
        ),
        FactoryItem(
            id = "voice_cloning",
            title = "03 Voice Cloning & Audio Speech Factory",
            categoryTag = "Photo & Video",
            badgeText = "15 TOOLS",
            description = "Zero-shot voice clone & 3D audio synthesis, cross-lingual voice translation, studio noise removal, and spatial audio rendering.",
            iconType = "voice"
        ),
        FactoryItem(
            id = "neural_web_scanner",
            title = "03 Real-Time Neural Web Scanner",
            categoryTag = "Super Intelligence",
            badgeText = "LIVE 40+ FEEDS",
            description = "Real-time web intelligence, live Google/Brave search scraping, market news analysis, and automated web research dossiers.",
            iconType = "globe"
        ),
        FactoryItem(
            id = "multi_agent_war_room",
            title = "03 Multi-Agent War Room (5-AI Debate)",
            categoryTag = "Super Intelligence",
            badgeText = "5-AI PERSONAS",
            description = "Chief Architect, Quantum Physicist, Legal Strategist, Economist & White-Hat Hacker debating in parallel to solve high-stakes challenges.",
            iconType = "people"
        ),
        FactoryItem(
            id = "live_conversational_voice",
            title = "03 Live Conversational Voice (ASI Jarvis)",
            categoryTag = "Super Intelligence",
            badgeText = "ULTRA-LOW LATENCY",
            description = "Two-way real-time voice communication, neural acoustic speech synthesis, emotional tone calibration, and hands-free voice commands.",
            iconType = "speech"
        ),
        FactoryItem(
            id = "autonomous_code_builder",
            title = "03 Autonomous Code & App Builder",
            categoryTag = "Super Intelligence",
            badgeText = "MULTI-STACK COMPILER",
            description = "Natural language to production-grade Kotlin, Python, React, Solidity, with real-time AST linting and instant export.",
            iconType = "code"
        ),
        FactoryItem(
            id = "bci_memory_graph",
            title = "03 BCI & Neural Memory Graph",
            categoryTag = "Super Intelligence",
            badgeText = "3D KNOWLEDGE MAP",
            description = "Dynamic memory vector database creating persistent associative mind maps across all past user queries, research, and decisions.",
            iconType = "graph"
        ),
        FactoryItem(
            id = "truthlens_pro",
            title = "03 TruthLens Pro (Deepfake & AI Deception Scanner)",
            categoryTag = "Photo & Video",
            badgeText = "99.8% PRECISION",
            description = "Multi-spectrum forensic scanner verifying synthetic media, voice clones, face swaps, GAN artifacts, and diffusion hallucination.",
            iconType = "check_shield"
        ),
        FactoryItem(
            id = "swarm_agent_factory",
            title = "03 Autonomous Swarm Agent Factory",
            categoryTag = "Super Intelligence",
            badgeText = "50 AUTONOMOUS SWARM AGENTS",
            description = "Deploys 50 coordinated autonomous AI agents working in unison to build companies, legal filings, codebases, market strategies, and digital empires.",
            iconType = "swarm"
        ),
        FactoryItem(
            id = "market_oracle_factory",
            title = "03 Sovereign Financial Arbitrage & Market Oracle",
            categoryTag = "Super Intelligence",
            badgeText = "QUANTUM FINANCIAL ORACLE",
            description = "Real-time Indian (NIFTY 50, SENSEX) and Global (NASDAQ, Crypto, Forex) quantum predictive arbitrage engine forecasting 24-48h macro trends and breakout equities.",
            iconType = "chart"
        ),
        FactoryItem(
            id = "satellite_defense_grid",
            title = "03 Satellite Defense & Earth Observation Grid",
            categoryTag = "Space & Defense",
            badgeText = "18 ISRO SATELLITE MESH",
            description = "Live ISRO and global constellation telemetry, real-time geospatial infrared scanning, border geo-fencing defense radar, and planetary disaster alerts.",
            iconType = "satellite"
        ),
        FactoryItem(
            id = "bio_longevity_lab",
            title = "03 Bio-Genomics & Longevity Quantum Lab",
            categoryTag = "Super Intelligence",
            badgeText = "BIO-QUANTUM CRISPR",
            description = "AlphaFold level protein folding simulation, cellular age reversal protocols, CRISPR gene targeting sequences, and personalized longevity biomarker optimization.",
            iconType = "heart"
        ),
        FactoryItem(
            id = "zero_shot_software_architect",
            title = "03 Full-Stack Zero-Shot Software Architect",
            categoryTag = "Super Intelligence",
            badgeText = "AUTO-SYNTHESIZER 100X",
            description = "Instant voice-to-code compiler generating complete Android apps, microservice backends, reactive UI layouts, and automated zero-day security audits in 0.01 seconds.",
            iconType = "code"
        ),
        FactoryItem(
            id = "holographic_nerf_studio",
            title = "03 Holographic 3D Spatial & NeRF Studio",
            categoryTag = "Photo & Video",
            badgeText = "4K SPATIAL HOLOGRAPHY",
            description = "Instant 2D-to-3D Gaussian Splatting and NeRF hologram generation, 3D Metaverse asset export, and 8D Solfeggio bio-tuned spatial audio (432Hz, 528Hz, 963Hz).",
            iconType = "photo"
        ),
        FactoryItem(
            id = "quantum_bci_mind_uplink",
            title = "03 Sovereign Quantum BCI Mind-Uplink",
            categoryTag = "Super Intelligence",
            badgeText = "40Hz GAMMA BCI DECODER",
            description = "Non-invasive neural thought-to-action interface converting mental intent into real-time code, 4K imagery, and system commands.",
            iconType = "graph"
        ),
        FactoryItem(
            id = "qpu_supercomputing_cluster",
            title = "03 Quantum QPU Supercomputing Cluster",
            categoryTag = "Super Intelligence",
            badgeText = "10,000 QUBIT QUANTUM CORE",
            description = "10,000+ Qubit cloud simulation node for room-temperature superconductors, molecular design, and microsecond physics.",
            iconType = "quantum"
        ),
        FactoryItem(
            id = "asteroid_mining_recon",
            title = "03 Deep Space & Asteroid Mining Recon",
            categoryTag = "Space & Defense",
            badgeText = "DEEP SPACE ASTEROID MINING",
            description = "Interplanetary spectral analysis tracking trillion-dollar rare-earth minerals on Near-Earth Asteroids and autonomous space mining fleets.",
            iconType = "satellite"
        ),
        FactoryItem(
            id = "supreme_legal_arbiter",
            title = "03 Supreme Legal Arbiter & Deal Architect",
            categoryTag = "Super Intelligence",
            badgeText = "SUPREME LEGAL ARBITER",
            description = "High-court jurisprudence & M&A contract analyzer scanning 500-page filings in 3 seconds to expose hidden loopholes and draft winning strategies.",
            iconType = "doc"
        ),
        FactoryItem(
            id = "climate_geoengineering_radar",
            title = "03 Climate Radar & Geoengineering Modulator",
            categoryTag = "Space & Defense",
            badgeText = "GEOENGINEERING CLIMATE RADAR",
            description = "Global atmospheric Doppler radar and cloud-seeding simulator forecasting 30-day hyper-local weather, monsoons, and crop yields.",
            iconType = "globe"
        ),
        FactoryItem(
            id = "gods_eye_threat_matrix",
            title = "03 Omniscient Global Threat Matrix (God's Eye)",
            categoryTag = "Space & Defense",
            badgeText = "GOD'S EYE 360° RADAR",
            description = "Military-grade situational awareness fusing live maritime AIS, global flight radar, cyber zero-day heatmaps, and geopolitical flashpoints.",
            iconType = "shield"
        ),
        FactoryItem(
            id = "creator_viral_factory",
            title = "03 Creator & Reels Viral Factory",
            categoryTag = "Photo & Video",
            badgeText = "REELS & YT SHORTS",
            description = "Generates 3-second viral hooks, 30-sec video scripts, SEO titles, thumbnail text, and trending hashtags in Hinglish, Hindi, Bengali & English.",
            iconType = "reels"
        ),
        FactoryItem(
            id = "qr_utility_studio",
            title = "03 QR, UPI QR & Image Compressor",
            categoryTag = "Photo & Video",
            badgeText = "QR + KB REDUCER",
            description = "Creates scannable Bharat UPI QR & Website QR codes with Gallery save, plus zero-permission Image KB size compressor for forms & KYC.",
            iconType = "qr"
        ),
        FactoryItem(
            id = "smart_doc_scanner",
            title = "03 Smart Document & Bill Scanner",
            categoryTag = "Super Intelligence",
            badgeText = "OCR + SUMMARY",
            description = "Extracts ₹ invoice amounts, GSTIN numbers, dates, emails, and executive bullet points from pasted bills, notes, contracts, or picked pages.",
            iconType = "scanner"
        ),
        FactoryItem(
            id = "bharat_translator_factory",
            title = "03 Bharat Multilingual Translator & Dubber",
            categoryTag = "Super Intelligence",
            badgeText = "8+ LANGUAGES + TTS",
            description = "Instant Indian multilingual phrasebook & voice audio synthesizer across Hindi, Bengali, Tamil, Telugu, Marathi, Gujarati, Punjabi & English.",
            iconType = "translate"
        ),
        FactoryItem(
            id = "startup_msme_launchpad",
            title = "03 Startup, Dukaan & MSME Launchpad",
            categoryTag = "Super Intelligence",
            badgeText = "GST + PROFIT LAB",
            description = "Real-time GST billing, net profit margin calculator, and instant WhatsApp festive & promotional offer sharer for Indian shopkeepers & founders.",
            iconType = "business"
        ),
        FactoryItem(
            id = "student_exam_tutor",
            title = "03 Student & Exam Super-Tutor",
            categoryTag = "Super Intelligence",
            badgeText = "MOCK QUIZ + TIMER",
            description = "Interactive competitive exam MCQ mock tests (UPSC/SSC/Science/Math/Coding) with explanations plus live 25-minute Pomodoro focus timer.",
            iconType = "school"
        ),
        FactoryItem(
            id = "bharat_agri_kisan",
            title = "03 Bharat Agri & Kisan Intelligence",
            categoryTag = "Space & Defense",
            badgeText = "CROP + NPK AI",
            description = "Calculates acreage-scaled Urea, DAP, and MOP schedules, irrigation frequency, and leaf-symptom remedies for Wheat, Paddy, Mustard, Potato & Tomato.",
            iconType = "agri"
        ),
        FactoryItem(
            id = "health_wellness_lab",
            title = "03 Health, Yoga & Wellness Coach",
            categoryTag = "Super Intelligence",
            badgeText = "BMI + PRANAYAMA",
            description = "Informational BMI, daily calorie & hydration estimator paired with a guided 4-7-8 Pranayama breathing timer and 528Hz chime.",
            iconType = "wellness"
        ),
        FactoryItem(
            id = "email_resume_copilot",
            title = "03 Email, WhatsApp & Resume Copilot",
            categoryTag = "Super Intelligence",
            badgeText = "RESUME + EMAIL",
            description = "Generates polished business emails, ATS-ready resume bios, and formal official application letters with 1-tap copy and share.",
            iconType = "mail"
        ),
        FactoryItem(
            id = "upi_link_scam_shield",
            title = "03 UPI & Phishing Link Scam Detector",
            categoryTag = "Quantum & Security",
            badgeText = "SCAM SHIELD",
            description = "Audits suspicious SMS messages, URLs, and UPI requests for HTTP traps, .apk malware links, shortened URLs, and OTP/PIN phishing triggers.",
            iconType = "scam_shield"
        ),
        FactoryItem(
            id = "password_breach_vault",
            title = "03 Password Strength & Key Generator",
            categoryTag = "Quantum & Security",
            badgeText = "ENTROPY AUDIT",
            description = "Generates cryptographically random passwords up to 32 chars via SecureRandom and computes Shannon bit-entropy strength audits.",
            iconType = "key"
        ),
        FactoryItem(
            id = "encrypted_secret_vault",
            title = "03 AES-256 Local Secret Notes Vault",
            categoryTag = "Quantum & Security",
            badgeText = "AES-256 VAULT",
            description = "Locks private backup codes, PINs, and recovery notes strictly on-device using PBKDF2-SHA256 key derivation and AES-256-GCM cipher.",
            iconType = "vault"
        ),
        FactoryItem(
            id = "photo_to_pdf_factory",
            title = "03 Photo-to-PDF Document Maker",
            categoryTag = "Photo & Video",
            badgeText = "PHOTO → PDF",
            description = "Pick 1-10 gallery photos and compile an A4 multi-page PDF into Downloads with 1-tap Share.",
            iconType = "pdf"
        ),
        FactoryItem(
            id = "emi_khata_factory",
            title = "03 EMI, SIP & Dukaan Khata",
            categoryTag = "Super Intelligence",
            badgeText = "EMI + KHATA LAB",
            description = "Loan EMI & monthly SIP wealth calculator plus offline persisted Credit/Debit Dukaan Khata ledger.",
            iconType = "emi"
        )
    )

    val quickStarters: List<String> = listOf(
        "\"Hello 03, mujhe ek problem hai solve karo\"",
        "\"Hello 03, kaise ho aur kya kya kar sakte ho?\"",
        "\"Hello 03, photo aur video kaise banaye?\"",
        "\"Hello 03, Bengali me ek shundor kotha bolo\"",
        "\"Hello 03, business aur technology tips do\""
    )
}
