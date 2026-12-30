package com.example.data

enum class AgentRole(
    val title: String,
    val subtitle: String,
    val iconEmoji: String,
    val capabilities: List<String>,
    val defaultPromptPlaceholder: String
) {
    SOFTWARE_ARCHITECT(
        title = "Code & Systems Architect",
        subtitle = "Full-stack code generation, refactoring, bug fixing, test suite generation",
        iconEmoji = "💻",
        capabilities = listOf("Complete Codebases", "Zero-Bug Guarantee", "API Integrations", "Refactoring"),
        defaultPromptPlaceholder = "e.g., Refactor this Kotlin/Python service to use modern async patterns, add unit tests and error handling..."
    ),
    DOCUMENT_SYNTHESIZER(
        title = "Document & Research Synthesizer",
        subtitle = "Deep reading of multi-page docs/PDFs, executive summary, analytical synthesis",
        iconEmoji = "📑",
        capabilities = listOf("Multi-page Synthesis", "Data Extraction", "Actionable Roadmaps", "Fact-Checking"),
        defaultPromptPlaceholder = "e.g., Read this attached document, extract all key metrics, identify risks, and write a polished executive report..."
    ),
    LEGAL_AUDITOR(
        title = "Legal & Contract Auditor",
        subtitle = "Clause analysis, liability risk spotting, renegotiation points, addendum drafts",
        iconEmoji = "⚖️",
        capabilities = listOf("Risk Scoring", "Clause Rewrites", "Compliance Check", "NDA & SLA Audits"),
        defaultPromptPlaceholder = "e.g., Audit this contract for high-risk indemnity/liability clauses, highlight missing protections, and draft revisions..."
    ),
    FINANCIAL_ARCHITECT(
        title = "Financial & Business Plan Architect",
        subtitle = "Financial modelling, unit economics, market expansion roadmap, pitch decks",
        iconEmoji = "📈",
        capabilities = listOf("P&L Forecasting", "Unit Economics", "Pitch Decks", "TAM/SAM Sizing"),
        defaultPromptPlaceholder = "e.g., Analyze this financial dataset, build a 3-year cash flow projection, and summarize strategic milestones..."
    ),
    OMNI_WORK_AGENT(
        title = "03 Autonomous Work Executive",
        subtitle = "Self-directed multi-stage execution of any open-ended project or task",
        iconEmoji = "⚡",
        capabilities = listOf("Autonomous Planning", "Self-Correction", "Multi-file Packaging", "Production Deliverables"),
        defaultPromptPlaceholder = "e.g., Here are the project files. Analyze the requirements, build the complete architecture, and package the final deliverable..."
    )
}

data class AttachedFile(
    val id: String,
    val name: String,
    val sizeFormatted: String,
    val extension: String,
    val mimeType: String,
    val contentSnippet: String,
    val fullContent: String
)

enum class AgentStepStatus {
    WAITING,
    RUNNING,
    COMPLETED,
    FAILED
}

data class AgentExecutionStep(
    val id: String,
    val stepNumber: Int,
    val title: String,
    val description: String,
    var status: AgentStepStatus = AgentStepStatus.WAITING,
    var outputLog: String = "",
    var isDone: Boolean = false
)

enum class SubscriptionTier(
    val title: String,
    val priceDisplay: String,
    val period: String,
    val description: String,
    val productId: String? = null,
    val isSubscription: Boolean = true,
    val rank: Int = 0
) {
    FREE(
        title = "Citizen Free",
        priceDisplay = "₹0",
        period = "Forever",
        description = "Core Photo/Video Studio • 40 Chat/Voice AI, 5 AI Studio, 4 AI Images & 3 Agent/day + 3-4 VIP Tests",
        productId = null,
        isSubscription = false,
        rank = 0
    ),
    CREATOR_PRO(
        title = "Creator Pro",
        priceDisplay = "₹299",
        period = "28 days (1 month)",
        description = "Cinematic Photo+Video Editor, Reels AI & Vault • 150 Chat/Voice, 25 AI Studios, 6 AI Images & 5 Agent/day",
        productId = "creator_pro_monthly",
        isSubscription = true,
        rank = 1
    ),
    AGENT_PRO(
        title = "AI Agent Pro",
        priceDisplay = "₹599",
        period = "28 days (1 month)",
        description = "03 AI Coding + Autonomous Work Agent • 250 Chat/Voice, 45 AI Studios, 8 AI Images & 20 Agent/Code/day",
        productId = "agent_pro_monthly",
        isSubscription = true,
        rank = 2
    ),
    SOVEREIGN_VIP(
        title = "Master Sovereign VIP",
        priceDisplay = "₹999",
        period = "28 days (1 month)",
        description = "All Master Tools & Labs • 400 Chat/Voice, 60 AI Studios, 35 Agent/Code & 10 AI Images/day",
        productId = "sovereign_vip_monthly",
        isSubscription = true,
        rank = 3
    ),
    LIFETIME_VIP(
        title = "Lifetime Sovereign VIP",
        priceDisplay = "₹2,499",
        period = "one-time",
        description = "Permanent VIP across all 47 factories • 600 Chat/Voice, 80 AI Studios, 45 Agent & 12 AI Images/day",
        productId = "lifetime_vip_unlock",
        isSubscription = false,
        rank = 4
    )
}

data class AgentDeliverable(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val fileName: String,
    val fileExtension: String,
    val summary: String,
    val rawContent: String,
    val contentType: String = "text/plain",
    val metrics: Map<String, String> = emptyMap(),
    val timestamp: String = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
)

data class AgentWorkTask(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String = "",
    val userGoal: String = "",
    val role: AgentRole = AgentRole.OMNI_WORK_AGENT,
    var attachedFiles: List<AttachedFile> = emptyList(),
    var steps: List<AgentExecutionStep> = emptyList(),
    var isCompleted: Boolean = false,
    var currentStepIndex: Int = 0
)

object SampleProjectFiles {
    fun getSamples(role: AgentRole): List<AttachedFile> {
        return listOf(
            AttachedFile(
                id = "sample_1",
                name = "architecture_spec.md",
                sizeFormatted = "14.2 KB",
                extension = "md",
                mimeType = "text/markdown",
                contentSnippet = "# Microservice Spec\n- Idempotency\n- Kyber-1024 encryption",
                fullContent = "# Microservice Specification\n\n## Requirements\n- Idempotency guarantees\n- Kyber-1024 post-quantum signature\n- 0.4ms latency SLA\n- Automated failover and circuit breaker"
            ),
            AttachedFile(
                id = "sample_2",
                name = "financial_model.csv",
                sizeFormatted = "8.6 KB",
                extension = "csv",
                mimeType = "text/csv",
                contentSnippet = "Month,Revenue,Cost,EBITDA\nM1,120000,45000,75000",
                fullContent = "Month,Revenue,Cost,EBITDA\nM1,120000,45000,75000\nM2,185000,52000,133000\nM3,290000,68000,222000"
            )
        )
    }

    val sampleFiles: List<AttachedFile> = getSamples(AgentRole.OMNI_WORK_AGENT)
}

