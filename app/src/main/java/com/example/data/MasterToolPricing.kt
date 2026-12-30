package com.example.data

data class MasterToolPricingSpec(
    val toolId: String,
    val displayTitle: String,
    val badgeText: String,
    val tierLabel: String,
    val priceInr: Int,
    val passItemType: PaymentItemType,
    val passItemKey: String,
    val includedVipTier: SubscriptionTier?,
    val upgradeVipTier: SubscriptionTier = SubscriptionTier.SOVEREIGN_VIP,
    val upgradeVipPriceInr: Int = 999,
    val highlightFeatures: List<String>
)

object MasterToolAccessPolicy {

    const val TOOL_ID_VIDEO_IMAGE_GEN = "ai_video_image_gen"
    const val TOOL_ID_CINEMATIC_EDITOR = "cinematic_photo_video_editor"
    const val TOOL_ID_GRAPHIC_DESIGN = "ai_graphic_design"
    const val TOOL_ID_AI_CODING = "ai_coding"
    const val TOOL_ID_AI_WORK_AGENT = "ai_work_agent"

    private fun creatorProFactory(
        id: String,
        title: String,
        features: List<String>
    ): Pair<String, MasterToolPricingSpec> = id to MasterToolPricingSpec(
        toolId = id,
        displayTitle = title,
        badgeText = "Creator Pro • ₹299",
        tierLabel = "Creator Pro",
        priceInr = 299,
        passItemType = PaymentItemType.VIP_PLAN,
        passItemKey = SubscriptionTier.CREATOR_PRO.name,
        includedVipTier = SubscriptionTier.CREATOR_PRO,
        upgradeVipTier = SubscriptionTier.SOVEREIGN_VIP,
        upgradeVipPriceInr = 999,
        highlightFeatures = features + "28-Day Validity • Fair Daily AI Limits Active"
    )

    private fun agentProFactory(
        id: String,
        title: String,
        features: List<String>
    ): Pair<String, MasterToolPricingSpec> = id to MasterToolPricingSpec(
        toolId = id,
        displayTitle = title,
        badgeText = "Agent Pro • ₹599",
        tierLabel = "Agent Pro",
        priceInr = 599,
        passItemType = PaymentItemType.VIP_PLAN,
        passItemKey = SubscriptionTier.AGENT_PRO.name,
        includedVipTier = SubscriptionTier.AGENT_PRO,
        upgradeVipTier = SubscriptionTier.SOVEREIGN_VIP,
        upgradeVipPriceInr = 999,
        highlightFeatures = features + "28-Day Validity • Fair Daily AI Limits Active"
    )

    private fun sovereignVipFactory(
        id: String,
        title: String,
        features: List<String>
    ): Pair<String, MasterToolPricingSpec> = id to MasterToolPricingSpec(
        toolId = id,
        displayTitle = title,
        badgeText = "Sovereign VIP • ₹999",
        tierLabel = "Sovereign VIP",
        priceInr = 999,
        passItemType = PaymentItemType.VIP_PLAN,
        passItemKey = SubscriptionTier.SOVEREIGN_VIP.name,
        includedVipTier = SubscriptionTier.SOVEREIGN_VIP,
        upgradeVipTier = SubscriptionTier.SOVEREIGN_VIP,
        upgradeVipPriceInr = 999,
        highlightFeatures = features + "28-Day Validity • Fair Daily AI Limits Active"
    )

    val paidToolSpecs: Map<String, MasterToolPricingSpec> = mapOf(
        // 4 Custom-Priced Master Tools
        TOOL_ID_VIDEO_IMAGE_GEN to MasterToolPricingSpec(
            toolId = TOOL_ID_VIDEO_IMAGE_GEN,
            displayTitle = "03 Ai Video + Ai Image Generator",
            badgeText = "Creator Pro • ₹499",
            tierLabel = "Creator Pro",
            priceInr = 499,
            passItemType = PaymentItemType.PRO_TOOL,
            passItemKey = "TOOL_AI_VIDEO_IMAGE_GEN",
            includedVipTier = null,
            upgradeVipTier = SubscriptionTier.SOVEREIGN_VIP,
            upgradeVipPriceInr = 999,
            highlightFeatures = listOf(
                "8 HD AI Artworks/Day (Upgraded from 4/day Free)",
                "15 AI Video Storyboards & Reels Scripts/Day",
                "Local Gallery Export at Zero Cloud Cost"
            )
        ),
        TOOL_ID_CINEMATIC_EDITOR to MasterToolPricingSpec(
            toolId = TOOL_ID_CINEMATIC_EDITOR,
            displayTitle = "Cinematic Photo + Video Editor",
            badgeText = "Creator Pro • ₹299",
            tierLabel = "Creator Pro",
            priceInr = 299,
            passItemType = PaymentItemType.VIP_PLAN,
            passItemKey = SubscriptionTier.CREATOR_PRO.name,
            includedVipTier = SubscriptionTier.CREATOR_PRO,
            upgradeVipTier = SubscriptionTier.SOVEREIGN_VIP,
            upgradeVipPriceInr = 999,
            highlightFeatures = listOf(
                "18 Pro Photo Edit Tools + 17 Adjust Controls & Curves",
                "19 Pro Video Studio Tools + 16 Grading Controls & Speed Ramp",
                "Unlocks Master Cinematic Editor Suite (28 Days)"
            )
        ),
        TOOL_ID_GRAPHIC_DESIGN to MasterToolPricingSpec(
            toolId = TOOL_ID_GRAPHIC_DESIGN,
            displayTitle = "03 Ai Graphic Design (Thumbnails & Posters)",
            badgeText = "Creator Pro • ₹699",
            tierLabel = "Creator Pro",
            priceInr = 699,
            passItemType = PaymentItemType.PRO_TOOL,
            passItemKey = "TOOL_AI_GRAPHIC_DESIGN",
            includedVipTier = null,
            upgradeVipTier = SubscriptionTier.SOVEREIGN_VIP,
            upgradeVipPriceInr = 999,
            highlightFeatures = listOf(
                "15 AI Copywriter Headline Runs/Day",
                "High-CTR YouTube Thumbnails, Logos & Banners",
                "Instant Local HD PNG Rendering & Export"
            )
        ),
        TOOL_ID_AI_CODING to MasterToolPricingSpec(
            toolId = TOOL_ID_AI_CODING,
            displayTitle = "03 Ai Coding (Kotlin / Python / HTML)",
            badgeText = "Agent Pro ₹599 • VIP ₹999",
            tierLabel = "Agent Pro",
            priceInr = 599,
            passItemType = PaymentItemType.VIP_PLAN,
            passItemKey = SubscriptionTier.AGENT_PRO.name,
            includedVipTier = SubscriptionTier.AGENT_PRO,
            upgradeVipTier = SubscriptionTier.SOVEREIGN_VIP,
            upgradeVipPriceInr = 999,
            highlightFeatures = listOf(
                "Full Kotlin Compose, Python, HTML & SQL Generator",
                "Unlocks AI Agent Pro (₹599/mo) & Multi-file Outputs",
                "Also included in Master Sovereign VIP (₹999/mo)"
            )
        ),

        // Autonomous AI Work Agent (1 free task/day; fair daily cap on Agent Pro ₹599 / VIP ₹999)
        TOOL_ID_AI_WORK_AGENT to MasterToolPricingSpec(
            toolId = TOOL_ID_AI_WORK_AGENT,
            displayTitle = "03 Autonomous AI Work Agent",
            badgeText = "Agent Pro ₹599 • VIP ₹999",
            tierLabel = "Agent Pro",
            priceInr = 599,
            passItemType = PaymentItemType.VIP_PLAN,
            passItemKey = SubscriptionTier.AGENT_PRO.name,
            includedVipTier = SubscriptionTier.AGENT_PRO,
            upgradeVipTier = SubscriptionTier.SOVEREIGN_VIP,
            upgradeVipPriceInr = 999,
            highlightFeatures = listOf(
                "20 Autonomous Multi-File Agent Runs/Day (35/day on VIP)",
                "Full Codebase, Legal, Financial & Document Deliverables",
                "Also unlocks 03 Ai Coding & MSME Business Launchpad"
            )
        ),

        // Creator Pro (₹299) Creator & Privacy Pro Tools (Photo Studio & Video Studio are FREE)
        creatorProFactory(
            "creator_viral_factory",
            "03 Creator & Reels Viral Factory",
            listOf(
                "3-Second Viral Hooks, Scripts & SEO Titles",
                "Hinglish, Hindi, Bengali & English Hashtag Kits",
                "Included in Creator Pro (₹299) & Sovereign VIP (₹999)"
            )
        ),
        creatorProFactory(
            "email_resume_copilot",
            "03 Email, WhatsApp & Resume Copilot",
            listOf(
                "ATS-Ready Resumes & Executive Email Drafter",
                "Formal Business Proposals & 1-Tap Export",
                "Included in Creator Pro (₹299) & Sovereign VIP (₹999)"
            )
        ),
        creatorProFactory(
            "password_breach_vault",
            "03 Password Strength & Key Generator",
            listOf(
                "Cryptographic 32-Char SecureRandom Key Generator",
                "Shannon Entropy Audit & Breach Hardness Check",
                "Included in Creator Pro (₹299) & Sovereign VIP (₹999)"
            )
        ),
        creatorProFactory(
            "encrypted_secret_vault",
            "03 AES-256 Local Secret Notes Vault",
            listOf(
                "On-Device PBKDF2 + AES-256-GCM Encrypted Vault",
                "Private PINs, Recovery Keys & Secure Locker",
                "Included in Creator Pro (₹299) & Sovereign VIP (₹999)"
            )
        ),

        // Agent Pro (₹599) Business & Software Engineering Factories
        agentProFactory(
            "startup_msme_launchpad",
            "03 Startup, Dukaan & MSME Launchpad",
            listOf(
                "GST Billing, Net Profit Margin & Pricing Engine",
                "WhatsApp Festival Promo Kit for Indian Businesses",
                "Included in Agent Pro (₹599) & Sovereign VIP (₹999)"
            )
        ),
        agentProFactory(
            "autocoder_saas",
            "03 AutoCoder SaaS & Architecture",
            listOf(
                "Production Microservices, DB Migrations & Tests",
                "Unlocks AI Agent Pro & 03 Ai Coding",
                "Included in Agent Pro (₹599) & Sovereign VIP (₹999)"
            )
        ),
        agentProFactory(
            "autonomous_code_builder",
            "03 Autonomous Code & App Builder",
            listOf(
                "Kotlin, Python, React & Solidity Code Synthesizer",
                "Unlocks AI Agent Pro & Autonomous Work Agents",
                "Included in Agent Pro (₹599) & Sovereign VIP (₹999)"
            )
        ),
        agentProFactory(
            "zero_shot_software_architect",
            "03 Full-Stack Zero-Shot Software Architect",
            listOf(
                "Complete App & Backend Architecture Blueprints",
                "Automated Security & Scalability Audit",
                "Included in Agent Pro (₹599) & Sovereign VIP (₹999)"
            )
        ),

        // Sovereign VIP (₹999) Super-Intelligence, Quantum, Legal & Financial Labs
        sovereignVipFactory(
            "recursive_reasoner",
            "03 Recursive Reasoner Swarm",
            listOf(
                "36-Engine Deep Logic & Mathematical Proof Swarm",
                "Unlocks ALL Pro Master Tools & 47 Factories",
                "Instant Activation via Direct UPI / 12-Digit UTR"
            )
        ),
        sovereignVipFactory(
            "chronos_timeline",
            "03 Chronos Timeline Simulator",
            listOf(
                "12 Predictive Cause-and-Effect Scenario Timelines",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "personatwin_clone",
            "03 PersonaTwin Digital Clone",
            listOf(
                "10 Custom Cognitive & Communication Clones",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "truthlens_lie",
            "03 TruthLens Lie Detector",
            listOf(
                "16 Forensic Statement & Bias Detectors",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "patent_lab",
            "03 Patent Inventor Lab",
            listOf(
                "Technical Claim Synthesizer & Patent Spec Drafter",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "charisma_coach",
            "03 CharismaMatrix Speech Coach",
            listOf(
                "Executive Speech Pacing & Persuasion Matrix",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "quantum_intelligence",
            "03 Quantum Intelligence Factory",
            listOf(
                "Quantum Circuit Modeling & Lattice Cryptography",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "autonomous_robotics",
            "03 Autonomous Robotics & Drone Factory",
            listOf(
                "SLAM LiDAR, 6-DOF Kinematics & Drone Navigation",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "bio_neural_genome",
            "03 Bio-Neural & Genome Laboratory",
            listOf(
                "Protein Structural Modeling & Metabolic Analytics",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "cyber_warfare",
            "03 Global Cyber Warfare & Defense Shield",
            listOf(
                "Zero-Day Vulnerability & Smart Contract Auditor",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "sovereign_financial",
            "03 Sovereign Financial & Market Matrix",
            listOf(
                "Volatility Modeling, Liquidity & Arbitrage Matrix",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "voice_cloning",
            "03 Voice Cloning & Audio Speech Factory",
            listOf(
                "Cross-Lingual Voice Lab, Studio Denoise & Spatial Audio",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "neural_web_scanner",
            "03 Real-Time Neural Web Scanner",
            listOf(
                "Deep Web Intelligence & Automated Research Dossiers",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "multi_agent_war_room",
            "03 Multi-Agent War Room (5-AI Debate)",
            listOf(
                "5 Specialist AI Personas Debating High-Stakes Decisions",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "live_conversational_voice",
            "03 Live Conversational Voice (ASI Jarvis)",
            listOf(
                "Real-Time Voice Command & Acoustic Calibration Studio",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "bci_memory_graph",
            "03 BCI & Neural Memory Graph",
            listOf(
                "Persistent 3D Associative Knowledge & Decision Map",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "truthlens_pro",
            "03 TruthLens Pro Deepfake Scanner",
            listOf(
                "Multi-Spectrum Synthetic Media & GAN Verification",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "swarm_agent_factory",
            "03 Autonomous Swarm Agent Factory",
            listOf(
                "50 Coordinated Autonomous Agents Execution Pipeline",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "market_oracle_factory",
            "03 Sovereign Financial Arbitrage Oracle",
            listOf(
                "NIFTY 50, SENSEX, NASDAQ & Macro Trend Forecasting",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "satellite_defense_grid",
            "03 Satellite Defense & Observation Grid",
            listOf(
                "18-Satellite Constellation & Geospatial Telemetry",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "bio_longevity_lab",
            "03 Bio-Genomics & Longevity Quantum Lab",
            listOf(
                "Protein Folding & Longevity Biomarker Modeling",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "holographic_nerf_studio",
            "03 Holographic 3D Spatial & NeRF Studio",
            listOf(
                "Gaussian Splatting, 3D Assets & 8D Spatial Audio",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "quantum_bci_mind_uplink",
            "03 Sovereign Quantum BCI Mind-Uplink",
            listOf(
                "40Hz Gamma Neural Intent & Command Interface",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "qpu_supercomputing_cluster",
            "03 Quantum QPU Supercomputing Cluster",
            listOf(
                "10,000 Qubit Simulation & Molecular Physics Node",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "asteroid_mining_recon",
            "03 Deep Space & Asteroid Mining Recon",
            listOf(
                "Rare-Earth Spectral Analysis & Orbital Fleet Planner",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "supreme_legal_arbiter",
            "03 Supreme Legal Arbiter & Deal Architect",
            listOf(
                "M&A Contract Loophole Audit & Legal Strategy Drafter",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "climate_geoengineering_radar",
            "03 Climate Radar & Geoengineering Modulator",
            listOf(
                "30-Day Monsoon, Doppler & Crop Yield Modulator",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        ),
        sovereignVipFactory(
            "gods_eye_threat_matrix",
            "03 Omniscient Global Threat Matrix",
            listOf(
                "360° Global Threat, Maritime & Cyber Heatmap",
                "Unlocks ALL Pro Master Tools & Sovereign Labs"
            )
        )
    )

    fun specForTool(toolId: String): MasterToolPricingSpec? = paidToolSpecs[toolId]

    fun isToolUnlocked(
        toolId: String,
        currentTier: SubscriptionTier,
        unlockedProToolKeys: Set<String>,
        isVerifiedFounder: Boolean
    ): Boolean {
        if (isVerifiedFounder) return true
        val spec = specForTool(toolId) ?: return true
        if (currentTier.rank >= SubscriptionTier.SOVEREIGN_VIP.rank) return true
        if (spec.includedVipTier != null && currentTier.rank >= spec.includedVipTier.rank) return true
        return unlockedProToolKeys.contains(spec.passItemKey)
    }
}
