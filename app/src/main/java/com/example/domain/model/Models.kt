package com.example.domain.model

enum class EngineType(val label: String, val badge: String) {
    LOCAL_DEMO("Instant Local Demo Engine", "Local Demo"),
    HINDSIGHT_CLOUD("Hindsight Cloud", "Cloud"),
    SELF_HOSTED("Self-Hosted Hindsight", "Self-Hosted")
}

enum class ConnectionStatus(val label: String) {
    ACTIVE_LOCAL("Local Memory Active"),
    CONNECTED("Connected"),
    DISCONNECTED("Not Configured"),
    ERROR("Connection Error")
}

enum class SourceType(val label: String) {
    CALL_TRANSCRIPT("Call Transcript"),
    SLACK_NOTES("Slack Notes"),
    EMAIL_THREAD("Email Thread"),
    MEETING_SUMMARY("Meeting Summary")
}

enum class DealStage(val label: String) {
    DISCOVERY("Discovery"),
    TECHNICAL_EVALUATION("Technical Evaluation"),
    PROPOSAL_NEGOTIATION("Proposal / Negotiation"),
    NEGOTIATION_CLOSING("Negotiation / Closing"),
    CLOSED_WON("Closed Won")
}

enum class Sentiment(val label: String) {
    POSITIVE("Positive"),
    CAUTIOUS("Cautious"),
    NEUTRAL("Neutral"),
    CONCERNED("Concerned"),
    BLOCKER("Blocker")
}

enum class FactCategory(val label: String) {
    WORLD("World Fact"),
    EXPERIENCE("Experience Fact")
}

enum class MentalModelType(val title: String, val subtitle: String) {
    STAKEHOLDER_MAP("Stakeholder Map & Sentiment", "Buying committee alignment, authority, and sentiment trajectory"),
    OBJECTIONS_COUNTERS("Top Objections & Winning Counters", "Verified friction points paired with field-tested tactical responses"),
    COMPETITOR_VULNERABILITIES("Competitor Vulnerabilities", "Observed rival weaknesses and win-loss differentiators"),
    DEAL_RISK_MOMENTUM("Deal Risk & Momentum", "Risk assessment weighted by bank disposition and close readiness")
}

enum class AgentRole(val displayName: String, val title: String) {
    DEAL_SCOUT("Deal Scout", "Memory & Signal Retrieval"),
    OBJECTION_STRATEGIST("Objection Strategist", "Tactical Risk & Competitor Counter"),
    CLOSER_BRIEF("Closer Brief", "Executive Battlecard Synthesis")
}

enum class ActivityType(val label: String) {
    TRANSCRIPT_INGESTED("Transcript Ingested"),
    MEMORY_RETAINED("Memory Retained"),
    OBSERVATION_UPDATED("Observation Consolidated"),
    MENTAL_MODEL_REFLECTED("Mental Model Refreshed"),
    AGENT_COLLABORATION("Agent Collaboration"),
    BATTLECARD_GENERATED("Battlecard Generated"),
    CONFIG_CHANGED("Configuration Updated")
}

data class Deal(
    val id: String,
    val bankId: String,
    val companyName: String,
    val productName: String,
    val arrUsd: Int,
    val stage: DealStage,
    val owner: String,
    val nextActivity: String,
    val healthScore: Int,
    val summary: String,
    val updatedAtMillis: Long
)

data class Stakeholder(
    val id: String,
    val dealId: String,
    val name: String,
    val roleTitle: String,
    val influence: String,
    val sentiment: Sentiment,
    val priorities: List<String>,
    val lastActiveLabel: String
)

data class InteractionMemory(
    val id: String,
    val dealId: String,
    val bankId: String,
    val title: String,
    val sourceType: SourceType,
    val interactionDateLabel: String,
    val timestampMillis: Long,
    val participants: List<String>,
    val rawTranscript: String,
    val contentHash: String,
    val remoteMemoryId: String? = null
)

data class ExtractedFact(
    val id: String,
    val dealId: String,
    val memoryId: String,
    val category: FactCategory,
    val factType: String,
    val content: String,
    val evidenceQuote: String,
    val stakeholderName: String?,
    val competitorName: String?,
    val outcome: String?,
    val timestampMillis: Long
)

data class EntityRelationship(
    val id: String,
    val dealId: String,
    val memoryId: String,
    val sourceEntity: String,
    val sourceType: String,
    val relation: String,
    val targetEntity: String,
    val targetType: String,
    val confidence: Double
)

data class ConsolidatedObservation(
    val id: String,
    val dealId: String,
    val topicKey: String,
    val title: String,
    val belief: String,
    val proofCount: Int,
    val confidence: Double,
    val evidenceRefs: List<String>,
    val relatedStakeholders: List<String>,
    val relatedCalls: List<String>,
    val lastUpdatedLabel: String,
    val lastUpdatedMillis: Long
)

data class MentalModel(
    val id: String,
    val dealId: String,
    val type: MentalModelType,
    val summary: String,
    val keyPoints: List<String>,
    val dispositionNote: String,
    val lastUpdatedLabel: String,
    val lastUpdatedMillis: Long
)

data class BankDisposition(
    val dealId: String,
    val skepticism: Int = 3,
    val literalism: Int = 3,
    val empathy: Int = 3
) {
    fun describeEffect(): String {
        val sk = when {
            skepticism >= 4 -> "High skepticism: raises proof thresholds and highlights unverified assumptions."
            skepticism <= 2 -> "Low skepticism: surfaces early directional signals quickly."
            else -> "Balanced skepticism: weighs confirmed proof alongside emerging signals."
        }
        val lit = when {
            literalism >= 4 -> "High literalism: anchors strictly to explicit buyer quotes."
            literalism <= 2 -> "Low literalism: allows broader strategic pattern inference."
            else -> "Balanced literalism: pairs direct quotes with pragmatic deal context."
        }
        val emp = when {
            empathy >= 4 -> "High empathy: prioritizes stakeholder anxieties, political pressures, and rapport."
            empathy <= 2 -> "Low empathy: focuses purely on commercial and technical mechanics."
            else -> "Balanced empathy: aligns technical proof with buyer communication preferences."
        }
        return "$sk $lit $emp"
    }
}

data class Battlecard(
    val id: String,
    val dealId: String,
    val targetStakeholder: String,
    val title: String,
    val dealOverview: String,
    val stakeholderMap: String,
    val buyerPriorities: List<String>,
    val knownObjections: List<String>,
    val winningResponses: List<String>,
    val competitorIntel: String,
    val pricingStrategy: String,
    val recommendedAgenda: List<String>,
    val talkingPoints: List<String>,
    val risksAndOpenQuestions: List<String>,
    val nextActions: List<String>,
    val evidenceReferences: List<String>,
    val followUpEmail: String,
    val engineLabel: String,
    val createdAtMillis: Long
)

data class AgentStepOutput(
    val role: AgentRole,
    val status: String,
    val handoffMessage: String,
    val findings: List<String>,
    val contextBadges: List<String>,
    val retrievedEvidence: List<String>,
    val durationMs: Long
)

data class AgentCollaborationSession(
    val id: String,
    val dealId: String,
    val focusPrompt: String,
    val agentOutputs: List<AgentStepOutput>,
    val battlecardId: String?,
    val engineLabel: String,
    val createdAtMillis: Long
)

data class ActivityLogEntry(
    val id: String,
    val dealId: String,
    val dealName: String,
    val type: ActivityType,
    val title: String,
    val detail: String,
    val sourceRef: String?,
    val timestampMillis: Long
)

data class IngestionStepResult(
    val stepNumber: Int,
    val title: String,
    val status: StepStatus,
    val detail: String
)

enum class StepStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED,
    SKIPPED
}

data class ComparisonPanelResult(
    val question: String,
    val dealName: String,
    val statelessAnswer: String,
    val statelessLimitations: List<String>,
    val statelessDurationMs: Long,
    val memoryAnswer: String,
    val confirmedFacts: List<String>,
    val citedObservations: List<ConsolidatedObservation>,
    val interpretations: List<String>,
    val recommendations: List<String>,
    val retrievalSummary: String,
    val confidenceLabel: String,
    val memoryDurationMs: Long,
    val engineLabel: String
)

data class HindsightSettings(
    val engineType: EngineType = EngineType.LOCAL_DEMO,
    val apiUrl: String = "https://api.hindsight.ai",
    val bankIdOverride: String = "",
    val connectionStatus: ConnectionStatus = ConnectionStatus.ACTIVE_LOCAL,
    val lastTestMessage: String = "Instant Local Demo Engine active — zero credentials required.",
    val darkMode: Boolean = false
)
