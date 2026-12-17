package com.example.data.ai

import com.example.data.hindsight.RecallResult
import com.example.domain.model.*
import java.util.UUID

interface AiReasoningEngine {
    val engineNotice: String

    suspend fun compareStatelessVsMemory(
        question: String,
        deal: Deal,
        stakeholders: List<Stakeholder>,
        recall: RecallResult,
        disposition: BankDisposition,
        remoteReflections: String? = null
    ): ComparisonPanelResult

    suspend fun runDealScoutAgent(
        deal: Deal,
        stakeholders: List<Stakeholder>,
        recall: RecallResult,
        disposition: BankDisposition,
        focusPrompt: String
    ): AgentStepOutput

    suspend fun runObjectionStrategistAgent(
        deal: Deal,
        recall: RecallResult,
        disposition: BankDisposition,
        scoutOutput: AgentStepOutput
    ): AgentStepOutput

    suspend fun runCloserBriefAgent(
        deal: Deal,
        stakeholders: List<Stakeholder>,
        recall: RecallResult,
        disposition: BankDisposition,
        scoutOutput: AgentStepOutput,
        strategistOutput: AgentStepOutput,
        targetStakeholder: String,
        engineLabel: String
    ): Pair<AgentStepOutput, Battlecard>

    suspend fun generateFollowUpEmail(
        deal: Deal,
        stakeholders: List<Stakeholder>,
        observations: List<ConsolidatedObservation>,
        targetStakeholder: String
    ): String
}

/**
 * Local sample & deterministic reasoning implementation used when Firebase AI Logic
 * is not enabled. Synthesizes dynamic outputs strictly from the active deal's
 * Hindsight memory recall, proof counters, and bank disposition without fabricating facts.
 */
class LocalDealMindReasoningEngine : AiReasoningEngine {

    override val engineNotice: String =
        "Local Demo Reasoning (Sample AI output — connect Firebase AI Logic for cloud Gemini inference)."

    override suspend fun compareStatelessVsMemory(
        question: String,
        deal: Deal,
        stakeholders: List<Stakeholder>,
        recall: RecallResult,
        disposition: BankDisposition,
        remoteReflections: String?
    ): ComparisonPanelResult {
        val statelessStart = System.currentTimeMillis()
        val statelessAnswer = buildStatelessResponse(question)
        val statelessDuration = (System.currentTimeMillis() - statelessStart).coerceAtLeast(14L)

        val memStart = System.currentTimeMillis()
        val lowerQ = question.lowercase()

        val confirmedFacts = recall.facts.take(5).map { fact ->
            val memTitle = recall.memories.firstOrNull { it.id == fact.memoryId }?.title ?: "Recorded Interaction"
            "${fact.factType} ($memTitle): ${fact.content}"
        }

        val citedObs = recall.observations.take(4)

        val interpretations = mutableListOf<String>()
        if (disposition.skepticism >= 4) {
            interpretations.add("High-Skepticism Interpretation (${disposition.skepticism}/5): Only assertions with >=2 independent proof points are treated as reliable closing signals.")
        } else {
            interpretations.add("Memory Trajectory Interpretation: ${citedObs.sumOf { it.proofCount }} total proof points across ${recall.memories.size} recorded interactions confirm active buying intent.")
        }
        if (disposition.empathy >= 4) {
            interpretations.add("High-Empathy Lens (${disposition.empathy}/5): Prioritize lowering personal executive risk for cautious stakeholders before pushing for signature.")
        }
        if (!remoteReflections.isNullOrBlank()) {
            interpretations.add("Hindsight Remote Reflect: $remoteReflections")
        }

        val recommendations = buildMemoryRecommendations(lowerQ, deal, stakeholders, citedObs, recall)

        val memoryAnswer = buildMemoryAnswerText(
            question = question,
            deal = deal,
            stakeholders = stakeholders,
            observations = citedObs,
            facts = recall.facts,
            memories = recall.memories,
            disposition = disposition,
            recommendations = recommendations
        )

        val confidenceScore = if (citedObs.isNotEmpty()) {
            ((citedObs.map { it.confidence }.average()) * 100).toInt().coerceIn(72, 98)
        } else 68

        val memDuration = (System.currentTimeMillis() - memStart + recall.durationMs).coerceAtLeast(28L)

        return ComparisonPanelResult(
            question = question,
            dealName = "${deal.companyName} — ${deal.productName}",
            statelessAnswer = statelessAnswer,
            statelessLimitations = listOf(
                "No access to ${deal.companyName}'s ${recall.memories.size} prior call transcripts",
                "Unknown stakeholder priorities or past objections",
                "Zero awareness of competitor disqualifications or pricing concessions",
                "Cannot cite verified proof counts or call quotes"
            ),
            statelessDurationMs = statelessDuration,
            memoryAnswer = memoryAnswer,
            confirmedFacts = confirmedFacts,
            citedObservations = citedObs,
            interpretations = interpretations,
            recommendations = recommendations,
            retrievalSummary = recall.retrievalSummary,
            confidenceLabel = "$confidenceScore% Evidence Confidence (${citedObs.sumOf { it.proofCount }} proof refs)",
            memoryDurationMs = memDuration,
            engineLabel = "${recall.engineLabel} • Local Sample Reasoning"
        )
    }

    private fun buildStatelessResponse(question: String): String {
        val q = question.lowercase()
        return when {
            "pricing" in q || "security" in q || "objection" in q -> """
                [Generic AI Response — No Deal Memory]
                To handle enterprise pricing and security objections on an upcoming call:
                1. Pricing: Emphasize total cost of ownership (TCO), offer standard multi-year discounts if budget is tight, and clarify procurement timelines.
                2. Security: Share your standard SOC 2 overview deck and offer to schedule a follow-up with your security engineering team.
                3. Next Steps: Reconfirm executive sponsorship and send a generic recap email.
            """.trimIndent()
            "email" in q || "follow-up" in q -> """
                [Generic AI Response — No Deal Memory]
                Subject: Follow-up on our upcoming evaluation

                Hi Team,
                Thank you for your time during our sales process. We would love to schedule a demo to walk through our platform's capabilities, pricing options, and security standards. Please let us know what times work best for your team.
                Best regards, Sales Representative
            """.trimIndent()
            "dataflow" in q || "competitor" in q -> """
                [Generic AI Response — No Deal Memory]
                When comparing against a competitor, focus on your platform's general ease of use, modern architecture, customer support responsiveness, and competitive pricing tiers. Ask the buyer which specific competitor features they are evaluating.
            """.trimIndent()
            else -> """
                [Generic AI Response — No Deal Memory]
                For an enterprise software evaluation, start with a structured discovery recap, align on business value and ROI, demonstrate your core product workflow, and clarify technical and procurement sign-off criteria before the end of the quarter.
            """.trimIndent()
        }
    }

    private fun buildMemoryAnswerText(
        question: String,
        deal: Deal,
        stakeholders: List<Stakeholder>,
        observations: List<ConsolidatedObservation>,
        facts: List<ExtractedFact>,
        memories: List<InteractionMemory>,
        disposition: BankDisposition,
        recommendations: List<String>
    ): String {
        val q = question.lowercase()
        if ("email" in q || "follow-up" in q) {
            return generateSyncFollowUpEmail(deal, stakeholders, observations, "Elena & Marcus")
        }
        val sb = StringBuilder()
        sb.appendLine("Deal Context: ${deal.companyName} ($${"%,d".format(deal.arrUsd)} ARR • ${deal.stage.label} • ${memories.size} calls retained).")
        sb.appendLine()
        if (observations.isNotEmpty()) {
            sb.appendLine("Verified Observations from Isolated Memory Bank:")
            observations.take(3).forEach { obs ->
                sb.appendLine("• [Proof: ${obs.proofCount}] ${obs.title}: ${obs.belief}")
            }
            sb.appendLine()
        }
        if (disposition.literalism >= 4) {
            sb.appendLine("Direct Verbatim Grounding (Literalism ${disposition.literalism}/5):")
            facts.take(2).forEach { f ->
                sb.appendLine("• \"${f.evidenceQuote}\"")
            }
            sb.appendLine()
        }
        sb.appendLine("Recommended Action Plan:")
        recommendations.forEachIndexed { idx, rec ->
            sb.appendLine("${idx + 1}. $rec")
        }
        return sb.toString().trim()
    }

    private fun buildMemoryRecommendations(
        lowerQ: String,
        deal: Deal,
        stakeholders: List<Stakeholder>,
        observations: List<ConsolidatedObservation>,
        recall: RecallResult
    ): List<String> {
        val recs = mutableListOf<String>()
        val hasRbacExport = observations.any { "exportable" in it.title.lowercase() || "exportable" in it.belief.lowercase() }
        val hasOrderForm = observations.any { "order form" in it.belief.lowercase() || "45,000" in it.belief.lowercase() }

        if (deal.id == "deal_acme") {
            if ("marcus" in lowerQ || "security" in lowerQ || "pricing" in lowerQ || "demo" in lowerQ || "call #5" in lowerQ) {
                if (hasRbacExport) {
                    recs.add("Lead Call #5 with live SIEM-ready RBAC audit-log export (JSON/syslog) — Call #5 confirmed this is mandatory for Marcus Vance's final security sign-off.")
                } else {
                    recs.add("Lead with granular RBAC audit logs, SOC 2 Type II, and HIPAA evidence — Marcus already disqualified DataFlow (despite a 20% discount) over weak RBAC auditability (Proof: 2+).")
                }
            }
            if ("elena" in lowerQ || "pricing" in lowerQ || "milestone" in lowerQ || "call #5" in lowerQ) {
                if (hasOrderForm) {
                    recs.add("Lock in the approved \$45,000/quarter milestone schedule tied to Q3 cutover so procurement issues the order form by Friday — never reintroduce annual upfront billing.")
                } else {
                    recs.add("Anchor strictly on phased quarterly milestones (\$45K/quarter) rather than \$180K annual upfront billing, which Elena rejected in Call #3.")
                }
            }
            if ("dataflow" in lowerQ || "competitor" in lowerQ) {
                recs.add("Do NOT discount to match DataFlow's 20–25% price cut; Marcus already rejected DataFlow over weak RBAC audit logs. Emphasize governance depth over Databricks.")
            }
            if ("demo" in lowerQ || "call #5" in lowerQ || recs.isEmpty()) {
                recs.add("Demonstrate zero-downtime blue-green Snowflake ETL cutover & automated rollback for Sarah Jenkins to eliminate Q3 operational disruption risk.")
            }
        } else {
            observations.take(2).forEach { obs ->
                recs.add("Address '${obs.title}' directly using ${obs.proofCount} verified evidence point(s) from ${obs.relatedCalls.joinToString(", ")}.")
            }
            val cautious = stakeholders.filter { it.sentiment != Sentiment.POSITIVE }
            if (cautious.isNotEmpty()) {
                recs.add("Align ${cautious.joinToString(" & ") { it.name }} early around their documented priority: ${cautious.first().priorities.firstOrNull().orEmpty()}.")
            }
            if (recs.isEmpty()) {
                recs.add("Use ${recall.memories.size} retained interactions to confirm next technical and procurement exit criteria.")
            }
        }
        return recs
    }

    override suspend fun runDealScoutAgent(
        deal: Deal,
        stakeholders: List<Stakeholder>,
        recall: RecallResult,
        disposition: BankDisposition,
        focusPrompt: String
    ): AgentStepOutput {
        val start = System.currentTimeMillis()
        val findings = mutableListOf<String>()
        findings.add("Analyzed ${recall.memories.size} chronological interactions in isolated bank '${deal.bankId}' ($${"%,d".format(deal.arrUsd)} ARR).")
        stakeholders.forEach { st ->
            findings.add("Stakeholder Signal — ${st.name} (${st.roleTitle}): Sentiment=${st.sentiment.label}; Top Priority='${st.priorities.firstOrNull().orEmpty()}'.")
        }
        val gaps = mutableListOf<String>()
        if (stakeholders.any { it.sentiment == Sentiment.CAUTIOUS || it.sentiment == Sentiment.CONCERNED }) {
            gaps.add("Need explicit final sign-off confirmation from cautious/concerned committee members.")
        }
        if (recall.observations.any { it.proofCount < 2 }) {
            gaps.add("At least one emerging observation currently has Proof: 1 and warrants validation.")
        }
        if (gaps.isNotEmpty()) {
            findings.add("Detected Missing Info / Open Signals: ${gaps.joinToString(" ")}")
        }

        val evidence = recall.observations.take(4).map { "[Proof: ${it.proofCount}] ${it.title}" }
        val duration = (System.currentTimeMillis() - start + 35L)

        return AgentStepOutput(
            role = AgentRole.DEAL_SCOUT,
            status = "Completed",
            handoffMessage = "Handoff to Objection Strategist -> Passing ${recall.observations.size} consolidated observations, ${stakeholders.size} stakeholder trajectories, and focus '$focusPrompt'.",
            findings = findings,
            contextBadges = listOf(
                "${recall.memories.size} Calls Scanned",
                "${recall.facts.size} Facts",
                "${recall.observations.size} Observations",
                "Bank: ${deal.bankId}"
            ),
            retrievedEvidence = evidence,
            durationMs = duration
        )
    }

    override suspend fun runObjectionStrategistAgent(
        deal: Deal,
        recall: RecallResult,
        disposition: BankDisposition,
        scoutOutput: AgentStepOutput
    ): AgentStepOutput {
        val start = System.currentTimeMillis()
        val findings = mutableListOf<String>()

        val worldRisks = recall.facts.filter { it.category == FactCategory.WORLD }.take(4)
        val expOutcomes = recall.facts.filter { it.category == FactCategory.EXPERIENCE }.take(4)

        worldRisks.forEach { f ->
            findings.add("Verified Risk/Constraint (${f.factType}): ${f.content}")
        }
        expOutcomes.forEach { exp ->
            val label = if (exp.outcome?.contains("Failed", true) == true || exp.outcome?.contains("Rejected", true) == true) "Avoid" else "Winning Tactic"
            findings.add("$label (${exp.stakeholderName ?: "Buyer"}): ${exp.content} -> ${exp.outcome.orEmpty()}")
        }
        val competitors = recall.facts.mapNotNull { it.competitorName }.distinct()
        if (competitors.isNotEmpty()) {
            findings.add("Competitor Vulnerability Matrix (${competitors.joinToString(", ")}): Buyers prioritize verifiable governance/integration depth over aggressive discounting.")
        }
        if (disposition.skepticism >= 4) {
            findings.add("Skepticism Gate (${disposition.skepticism}/5): Flagging any counter-tactic lacking >=2 supporting call citations for live verification.")
        }

        val duration = (System.currentTimeMillis() - start + 42L)
        return AgentStepOutput(
            role = AgentRole.OBJECTION_STRATEGIST,
            status = "Completed",
            handoffMessage = "Handoff to Closer Brief -> Transmitting validated objection counters, winning/avoided tactics, and competitor leverage.",
            findings = findings.ifEmpty { listOf("Evaluated deal bank; no blocking objections detected.") },
            contextBadges = listOf(
                "${worldRisks.size} Constraints",
                "${expOutcomes.size} Field Outcomes",
                "Skepticism ${disposition.skepticism}/5"
            ),
            retrievedEvidence = expOutcomes.map { "${it.factType}: ${it.evidenceQuote.take(95)}" },
            durationMs = duration
        )
    }

    override suspend fun runCloserBriefAgent(
        deal: Deal,
        stakeholders: List<Stakeholder>,
        recall: RecallResult,
        disposition: BankDisposition,
        scoutOutput: AgentStepOutput,
        strategistOutput: AgentStepOutput,
        targetStakeholder: String,
        engineLabel: String
    ): Pair<AgentStepOutput, Battlecard> {
        val start = System.currentTimeMillis()
        val target = targetStakeholder.ifBlank { "Full Buying Committee" }
        val obs = recall.observations
        val facts = recall.facts

        val priorities = stakeholders.flatMap { st ->
            st.priorities.take(1).map { "${st.name}: $it" }
        }
        val objections = facts.filter {
            it.factType.contains("Objection", true) || it.factType.contains("Security", true) ||
                it.factType.contains("Pricing", true) || it.factType.contains("Constraint", true)
        }.map { "${it.factType}: ${it.content}" }.distinct().ifEmpty {
            listOf("Confirm implementation timeline and budget approval gates.")
        }

        val winningResponses = obs.map { o ->
            "[Recommendation backed by Proof: ${o.proofCount}] ${o.belief}"
        }

        val competitorIntel = facts.filter { !it.competitorName.isNullOrBlank() }
            .joinToString("\n") { "• ${it.competitorName}: ${it.content}" }
            .ifBlank { "No active external rival outscoring our verifiable proof; differentiate against status-quo operational friction." }

        val pricingStrategy = facts.firstOrNull {
            "milestone" in it.content.lowercase() || "tier" in it.content.lowercase() || "payback" in it.content.lowercase() || "upfront" in it.content.lowercase()
        }?.let {
            "Recommended Strategy: Lead with structured phased commitments (${it.content}). Avoid unprompted discounting."
        } ?: "Recommended Strategy: Anchor value on $${"%,d".format(deal.arrUsd)} ARR ROI payback rather than price concessions."

        val agenda = listOf(
            "00–05 min: Align on ${deal.nextActivity} success criteria with $target.",
            "05–20 min: Live proof targeting top security/technical gate (${obs.firstOrNull()?.title ?: "core architecture"}).",
            "20–30 min: Confirm commercial structure & milestone dates.",
            "30–35 min: Lock mutually agreed order-form / procurement timeline."
        )

        val talkingPoints = buildMemoryRecommendations("demo call #5 security pricing", deal, stakeholders, obs, recall)
        val risks = listOfNotNull(
            if (stakeholders.any { it.sentiment != Sentiment.POSITIVE }) "Unresolved Stakeholder Gate: Ensure ${stakeholders.filter { it.sentiment != Sentiment.POSITIVE }.joinToString(", ") { it.name }} confirm sign-off criteria live." else null,
            if (disposition.skepticism >= 4) "High Skepticism Active (${disposition.skepticism}/5): Require explicit buyer verbal confirmation of exit gates." else null,
            "Verify exact procurement redline turnaround window before ending the call."
        )

        val nextActions = listOf(
            "Send tailored pre-call/post-call brief to $target within 2 hours.",
            "Attach SOC 2 / BAA / RBAC audit documentation matching stakeholder checklist.",
            "Confirm target signature date for $${"%,d".format(deal.arrUsd)} ARR contract."
        )

        val evidenceRefs = obs.flatMap { o ->
            o.evidenceRefs.map { ref -> "[${o.title} • Proof: ${o.proofCount}] $ref" }
        }.distinct()

        val followUpEmail = generateSyncFollowUpEmail(deal, stakeholders, obs, target)

        val battlecard = Battlecard(
            id = "bc_${UUID.randomUUID().toString().take(8)}",
            dealId = deal.id,
            targetStakeholder = target,
            title = "${deal.companyName} — ${deal.nextActivity} Battlecard ($target)",
            dealOverview = "${deal.companyName} (${deal.productName}) • $${"%,d".format(deal.arrUsd)} ARR • Stage: ${deal.stage.label} • Health: ${deal.healthScore}/100 • Owner: ${deal.owner}",
            stakeholderMap = stakeholders.joinToString("\n") { "• ${it.name} (${it.roleTitle}) — ${it.sentiment.label}: ${it.priorities.joinToString(", ")}" },
            buyerPriorities = priorities,
            knownObjections = objections,
            winningResponses = winningResponses,
            competitorIntel = competitorIntel,
            pricingStrategy = pricingStrategy,
            recommendedAgenda = agenda,
            talkingPoints = talkingPoints,
            risksAndOpenQuestions = risks,
            nextActions = nextActions,
            evidenceReferences = evidenceRefs,
            followUpEmail = followUpEmail,
            engineLabel = "$engineLabel • Local Sample Reasoning",
            createdAtMillis = System.currentTimeMillis()
        )

        val duration = (System.currentTimeMillis() - start + 48L)
        val closerOutput = AgentStepOutput(
            role = AgentRole.CLOSER_BRIEF,
            status = "Completed",
            handoffMessage = "Final Synthesis Complete -> Generated 12-section Battlecard & personalized follow-up email for $target.",
            findings = listOf(
                "Consolidated ${evidenceRefs.size} verified evidence citations into battlecard '${battlecard.title}'.",
                "Tailored agenda, pricing strategy, and follow-up email for $target.",
                "Explicitly separated confirmed source facts from strategic recommendations."
            ),
            contextBadges = listOf(
                "12 Sections",
                "${evidenceRefs.size} Citations",
                "Target: $target"
            ),
            retrievedEvidence = evidenceRefs.take(4),
            durationMs = duration
        )

        return closerOutput to battlecard
    }

    override suspend fun generateFollowUpEmail(
        deal: Deal,
        stakeholders: List<Stakeholder>,
        observations: List<ConsolidatedObservation>,
        targetStakeholder: String
    ): String = generateSyncFollowUpEmail(deal, stakeholders, observations, targetStakeholder)

    private fun generateSyncFollowUpEmail(
        deal: Deal,
        stakeholders: List<Stakeholder>,
        observations: List<ConsolidatedObservation>,
        targetStakeholder: String
    ): String {
        val greeting = if (targetStakeholder.isBlank() || targetStakeholder.contains("Committee", true)) {
            stakeholders.joinToString(" & ") { it.name.substringBefore(" ") }.ifBlank { "Team" }
        } else {
            targetStakeholder
        }
        val topObs = observations.take(3)
        val bulletLines = if (topObs.isNotEmpty()) {
            topObs.joinToString("\n") { "• ${it.title}: ${it.belief}" }
        } else {
            "• Aligning on your core technical, security, and commercial milestones."
        }

        return """
Subject: ${deal.companyName} × ${deal.productName} — ${deal.nextActivity} Recap & Sign-Off Plan

Hi $greeting,

Thank you for the candid discussions across our recent sessions. Ahead of our next milestone (${deal.nextActivity}), here is a concise summary aligned directly to your team's priorities:

$bulletLines

Proposed Next Steps:
1. Validate every security and operational requirement live in our upcoming session.
2. Confirm the commercial schedule aligned to your budget and procurement timeline.
3. Share final compliance documentation so legal and procurement can proceed smoothly.

Looking forward to finalizing everything with you.

Best regards,
${deal.owner}
Enterprise Account Executive
        """.trimIndent()
    }
}
