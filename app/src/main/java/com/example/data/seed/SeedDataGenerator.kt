package com.example.data.seed

import com.example.data.local.db.sha256Hex
import com.example.domain.model.*

object SeedDataGenerator {

    const val ACME_DEAL_ID = "deal_acme"
    const val VANGUARD_DEAL_ID = "deal_vanguard"
    const val FINPULSE_DEAL_ID = "deal_finpulse"

    const val SAMPLE_CALL_5_TITLE = "Call #5 — Live Demo & Security Sign-Off"
    const val SAMPLE_CALL_5_PARTICIPANTS = "Sarah Jenkins (VP Engineering), Marcus Vance (CISO), Elena Rostova (CFO)"
    const val SAMPLE_CALL_5_DATE = "Today"
    val SAMPLE_CALL_5_TRANSCRIPT = """
        [00:01:12] Sarah Jenkins (VP Engineering): Thanks Alex. Before we run the live zero-downtime migration demo from Snowflake ETL, I wanted Marcus and Elena to align on final sign-off criteria.
        [00:02:45] Marcus Vance (CISO): Let's be crystal clear on security. Our board compliance committee confirmed this morning that SIEM-ready exportable RBAC audit logs (JSON and syslog streaming) are mandatory for final security approval, alongside SOC 2 Type II and HIPAA BAA coverage. DataFlow sent a revised 25% discount yesterday, but they still cannot export immutable field-level RBAC audit logs, so they are out.
        [00:04:18] Elena Rostova (CFO): From finance, we have approved the $180,000 ARR envelope strictly on the phased quarterly milestone structure ($45,000 per quarter tied to Q3 zero-downtime cutover). Annual upfront billing remains a hard no. If today's live demo proves automated rollback and exportable RBAC logs, procurement can issue the order form by Friday.
        [00:05:40] Alex Morgan (AE): Understood. Let's walk through the live RBAC audit-log exporter to Splunk/Datadog first, then run the live blue-green Snowflake ETL cutover simulation.
    """.trimIndent()

    val PRELOADED_COMMAND_CENTER_QUESTIONS = listOf(
        "How should I handle pricing and security objections on tomorrow's closing call with Acme Corp?",
        "What are Marcus's biggest concerns?",
        "Why did Elena respond positively to quarterly milestones?",
        "How does DataFlow compare against our solution?",
        "Draft a personalized follow-up email to Elena and Marcus.",
        "What should I demonstrate in Call #5?"
    )

    data class SeedBundle(
        val deals: List<Deal>,
        val stakeholders: List<Stakeholder>,
        val memories: List<InteractionMemory>,
        val facts: List<ExtractedFact>,
        val relationships: List<EntityRelationship>,
        val observations: List<ConsolidatedObservation>,
        val mentalModels: List<MentalModel>,
        val dispositions: List<BankDisposition>,
        val activities: List<ActivityLogEntry>
    )

    fun buildInitialSeed(now: Long = System.currentTimeMillis()): SeedBundle {
        val day = 86_400_000L

        // ==========================================
        // DEAL 1 — ACME CORP (FLAGSHIP DEMO)
        // ==========================================
        val acmeDeal = Deal(
            id = ACME_DEAL_ID,
            bankId = "acme-corp-enterprise",
            companyName = "Acme Corp",
            productName = "Enterprise Data Platform",
            arrUsd = 180_000,
            stage = DealStage.NEGOTIATION_CLOSING,
            owner = "Alex Morgan",
            nextActivity = "Call #5 — Live Demo",
            healthScore = 82,
            summary = "Late-stage closing opportunity. Security (RBAC auditability) outweighs competitor discounting; CFO favors quarterly milestone billing over $180K upfront.",
            updatedAtMillis = now - 2 * day
        )

        val acmeStakeholders = listOf(
            Stakeholder(
                id = "st_acme_sarah",
                dealId = ACME_DEAL_ID,
                name = "Sarah Jenkins",
                roleTitle = "VP Engineering (Primary Champion)",
                influence = "Champion & Technical Sponsor",
                sentiment = Sentiment.POSITIVE,
                priorities = listOf("Zero-downtime Q3 Snowflake ETL migration", "Eliminate legacy pipeline maintenance", "Convincing Call #5 live demo"),
                lastActiveLabel = "2 days ago"
            ),
            Stakeholder(
                id = "st_acme_marcus",
                dealId = ACME_DEAL_ID,
                name = "Marcus Vance",
                roleTitle = "CISO (Security Stakeholder)",
                influence = "Security Veto / Sign-off",
                sentiment = Sentiment.CAUTIOUS,
                priorities = listOf("SOC 2 Type II & HIPAA compliance", "Granular RBAC & data access governance", "Verifiable security evidence over discounts"),
                lastActiveLabel = "2 days ago"
            ),
            Stakeholder(
                id = "st_acme_elena",
                dealId = ACME_DEAL_ID,
                name = "Elena Rostova",
                roleTitle = "CFO (Financial Decision-Maker)",
                influence = "Economic Buyer",
                sentiment = Sentiment.CAUTIOUS,
                priorities = listOf("Avoid $180K annual upfront cash outlay", "Phased quarterly milestone billing", "Predictable budget allocation"),
                lastActiveLabel = "1 week ago"
            )
        )

        val acmeCall1Text = "Sarah Jenkins (VP Engineering): Our existing Snowflake ETL pipelines are hitting severe performance bottlenecks during peak batch windows. My engineering teams spend nearly 35% of their sprint capacity maintaining legacy data workflows. My biggest concern is Q3 migration downtime—we need a phased cutover approach that guarantees zero operational disruption."
        val acmeCall2Text = "Marcus Vance (CISO): Before security signs off, we require verified SOC 2 Type II and HIPAA compliance. I need concrete evidence around data access governance, auditability, and granular RBAC controls. We are actively comparing your architecture against Databricks on role-level lineage and audit logs."
        val acmeCall3Text = "Elena Rostova (CFO): We cannot approve $180,000 in annual upfront billing under our current Q3 budget allocation. However, when Alex proposed phased quarterly milestones tied to deployment gates, that aligns much better—predictable financial commitments simplify board approval."
        val acmeCall4Text = "Sarah Jenkins (VP Engineering): Heads up—DataFlow came back aggressively with a 20% discount off list. However, Marcus rejected DataFlow yesterday because their RBAC audit logs were too weak for our compliance team. Security clearly outweighs competitor discounting here. I'm still strongly supportive, and I want Call #5 to be a crisp live demo that closes Marcus and Elena."

        val acmeMemories = listOf(
            InteractionMemory(
                id = "mem_acme_1",
                dealId = ACME_DEAL_ID,
                bankId = acmeDeal.bankId,
                title = "Call #1 — Discovery",
                sourceType = SourceType.CALL_TRANSCRIPT,
                interactionDateLabel = "3 weeks ago",
                timestampMillis = now - 21 * day,
                participants = listOf("Sarah Jenkins (VP Engineering)", "Alex Morgan"),
                rawTranscript = acmeCall1Text,
                contentHash = sha256Hex(acmeCall1Text)
            ),
            InteractionMemory(
                id = "mem_acme_2",
                dealId = ACME_DEAL_ID,
                bankId = acmeDeal.bankId,
                title = "Call #2 — Technical Deep Dive",
                sourceType = SourceType.CALL_TRANSCRIPT,
                interactionDateLabel = "2 weeks ago",
                timestampMillis = now - 14 * day,
                participants = listOf("Marcus Vance (CISO)", "Alex Morgan"),
                rawTranscript = acmeCall2Text,
                contentHash = sha256Hex(acmeCall2Text)
            ),
            InteractionMemory(
                id = "mem_acme_3",
                dealId = ACME_DEAL_ID,
                bankId = acmeDeal.bankId,
                title = "Call #3 — Pricing & Procurement",
                sourceType = SourceType.CALL_TRANSCRIPT,
                interactionDateLabel = "1 week ago",
                timestampMillis = now - 7 * day,
                participants = listOf("Elena Rostova (CFO)", "Alex Morgan"),
                rawTranscript = acmeCall3Text,
                contentHash = sha256Hex(acmeCall3Text)
            ),
            InteractionMemory(
                id = "mem_acme_4",
                dealId = ACME_DEAL_ID,
                bankId = acmeDeal.bankId,
                title = "Call #4 — Champion Check-In",
                sourceType = SourceType.CALL_TRANSCRIPT,
                interactionDateLabel = "2 days ago",
                timestampMillis = now - 2 * day,
                participants = listOf("Sarah Jenkins (VP Engineering)", "Alex Morgan"),
                rawTranscript = acmeCall4Text,
                contentHash = sha256Hex(acmeCall4Text)
            )
        )

        val acmeFacts = listOf(
            ExtractedFact("f_a1", ACME_DEAL_ID, "mem_acme_1", FactCategory.WORLD, "Pain Point", "Existing Snowflake ETL pipelines create severe performance bottlenecks and legacy maintenance overhead.", "Existing Snowflake ETL pipelines are hitting severe performance bottlenecks...", "Sarah Jenkins", null, null, now - 21 * day),
            ExtractedFact("f_a2", ACME_DEAL_ID, "mem_acme_1", FactCategory.WORLD, "Timeline Constraint", "Sarah requires a migration plan minimizing operational disruption during Q3.", "My biggest concern is Q3 migration downtime—we need a phased cutover...", "Sarah Jenkins", null, null, now - 21 * day),
            ExtractedFact("f_a3", ACME_DEAL_ID, "mem_acme_2", FactCategory.WORLD, "Security Requirement", "Marcus Vance mandates SOC 2 Type II, HIPAA compliance, and detailed RBAC auditability.", "Require verified SOC 2 Type II and HIPAA compliance... granular RBAC controls.", "Marcus Vance", "Databricks", null, now - 14 * day),
            ExtractedFact("f_a4", ACME_DEAL_ID, "mem_acme_2", FactCategory.WORLD, "Competitor Comparison", "Marcus directly compares governance and auditability against Databricks.", "Actively comparing your architecture against Databricks on role-level lineage.", "Marcus Vance", "Databricks", null, now - 14 * day),
            ExtractedFact("f_a5", ACME_DEAL_ID, "mem_acme_3", FactCategory.WORLD, "Pricing Objection", "Elena Rostova pushed back against $180,000 annual upfront billing due to Q3 budget allocation.", "We cannot approve $180,000 in annual upfront billing...", "Elena Rostova", null, "Rejected upfront structure", now - 7 * day),
            ExtractedFact("f_a6", ACME_DEAL_ID, "mem_acme_3", FactCategory.EXPERIENCE, "Winning Tactic", "Proposing phased quarterly milestones shifted Elena Rostova to a positive procurement stance.", "Phased quarterly milestones... predictable financial commitments simplify board approval.", "Elena Rostova", null, "Succeeded — opened approval path", now - 7 * day),
            ExtractedFact("f_a7", ACME_DEAL_ID, "mem_acme_4", FactCategory.WORLD, "Competitor Threat", "DataFlow offered a 20% discount off list price.", "DataFlow came back aggressively with a 20% discount off list.", "Sarah Jenkins", "DataFlow", null, now - 2 * day),
            ExtractedFact("f_a8", ACME_DEAL_ID, "mem_acme_4", FactCategory.EXPERIENCE, "Competitor Loss Signal", "Marcus rejected DataFlow despite 20% discount because of weak RBAC audit logs.", "Marcus rejected DataFlow yesterday because their RBAC audit logs were too weak.", "Marcus Vance", "DataFlow", "Security beat competitor discount", now - 2 * day)
        )

        val acmeRels = listOf(
            EntityRelationship("r_a1", ACME_DEAL_ID, "mem_acme_1", "Sarah Jenkins", "Stakeholder", "CHAMPIONS", "Zero-Downtime Q3 Migration", "Priority", 0.95),
            EntityRelationship("r_a2", ACME_DEAL_ID, "mem_acme_2", "Marcus Vance", "Stakeholder", "REQUIRES", "SOC 2 Type II + HIPAA + RBAC", "Compliance", 0.97),
            EntityRelationship("r_a3", ACME_DEAL_ID, "mem_acme_2", "Marcus Vance", "Stakeholder", "BENCHMARKS_AGAINST", "Databricks", "Competitor", 0.89),
            EntityRelationship("r_a4", ACME_DEAL_ID, "mem_acme_3", "Elena Rostova", "Stakeholder", "REJECTS", "$180K Annual Upfront Billing", "Pricing", 0.94),
            EntityRelationship("r_a5", ACME_DEAL_ID, "mem_acme_3", "Elena Rostova", "Stakeholder", "PREFERS", "Phased Quarterly Milestones", "Pricing", 0.92),
            EntityRelationship("r_a6", ACME_DEAL_ID, "mem_acme_4", "Marcus Vance", "Stakeholder", "DISQUALIFIED", "DataFlow (Weak RBAC Audit Logs)", "Competitor", 0.96)
        )

        val acmeObservations = listOf(
            ConsolidatedObservation(
                id = "obs_acme_rbac",
                dealId = ACME_DEAL_ID,
                topicKey = "marcus_rbac_auditability",
                title = "Marcus prioritizes RBAC auditability over competitor discounts",
                belief = "Marcus Vance requires verifiable SOC 2 Type II, HIPAA, and granular RBAC auditability; security governance outweighs aggressive competitor discounting.",
                proofCount = 2,
                confidence = 0.92,
                evidenceRefs = listOf(
                    "Call #2 (2 weeks ago): Marcus requested detailed RBAC controls, data access governance, and SOC 2 Type II / HIPAA proof.",
                    "Call #4 (2 days ago): Marcus rejected DataFlow's 20% discount because of weak RBAC audit logs."
                ),
                relatedStakeholders = listOf("Marcus Vance", "Sarah Jenkins"),
                relatedCalls = listOf("Call #2 — Technical Deep Dive", "Call #4 — Champion Check-In"),
                lastUpdatedLabel = "2 days ago",
                lastUpdatedMillis = now - 2 * day
            ),
            ConsolidatedObservation(
                id = "obs_acme_quarterly",
                dealId = ACME_DEAL_ID,
                topicKey = "elena_quarterly_milestones",
                title = "Elena responds positively to phased quarterly milestones",
                belief = "Elena Rostova rejects $180,000 annual upfront billing but supports predictable phased quarterly milestones tied to deployment gates.",
                proofCount = 2,
                confidence = 0.90,
                evidenceRefs = listOf(
                    "Call #3 (1 week ago): Rejected $180,000 annual upfront billing due to Q3 budget allocation constraints.",
                    "Call #3 (1 week ago): Responded positively when Alex proposed phased quarterly milestones."
                ),
                relatedStakeholders = listOf("Elena Rostova"),
                relatedCalls = listOf("Call #3 — Pricing & Procurement"),
                lastUpdatedLabel = "1 week ago",
                lastUpdatedMillis = now - 7 * day
            ),
            ConsolidatedObservation(
                id = "obs_acme_migration",
                dealId = ACME_DEAL_ID,
                topicKey = "sarah_q3_migration",
                title = "Zero-downtime Q3 Snowflake cutover is Sarah's core win condition",
                belief = "Sarah Jenkins champions replacing bottlenecked Snowflake ETL pipelines if Q3 migration eliminates engineering maintenance without downtime.",
                proofCount = 2,
                confidence = 0.91,
                evidenceRefs = listOf(
                    "Call #1 (3 weeks ago): Flagged Snowflake ETL bottlenecks consuming sprint capacity on legacy maintenance.",
                    "Call #1 (3 weeks ago): Requested minimal-disruption Q3 migration plan and live proof in Call #5."
                ),
                relatedStakeholders = listOf("Sarah Jenkins"),
                relatedCalls = listOf("Call #1 — Discovery", "Call #4 — Champion Check-In"),
                lastUpdatedLabel = "2 days ago",
                lastUpdatedMillis = now - 2 * day
            )
        )

        val acmeDisposition = BankDisposition(ACME_DEAL_ID, skepticism = 3, literalism = 3, empathy = 3)

        val acmeMentalModels = listOf(
            MentalModel(
                id = "mm_acme_stakeholder",
                dealId = ACME_DEAL_ID,
                type = MentalModelType.STAKEHOLDER_MAP,
                summary = "Sarah Jenkins is an active internal champion pushing for Call #5. Marcus Vance holds security veto focused on RBAC auditability and SOC 2/HIPAA. Elena Rostova controls $180K budget sign-off and needs quarterly milestone predictability.",
                keyPoints = listOf(
                    "Sarah Jenkins (VP Eng) — Positive: Needs zero-downtime Q3 Snowflake ETL cutover.",
                    "Marcus Vance (CISO) — Cautious: Rejected DataFlow over weak RBAC audit logs; comparing vs Databricks.",
                    "Elena Rostova (CFO) — Cautious: Open to $180K envelope only via quarterly milestones."
                ),
                dispositionNote = "Disposition (Skepticism 3 / Literalism 3 / Empathy 3): Balanced stakeholder weighting.",
                lastUpdatedLabel = "2 days ago",
                lastUpdatedMillis = now - 2 * day
            ),
            MentalModel(
                id = "mm_acme_objections",
                dealId = ACME_DEAL_ID,
                type = MentalModelType.OBJECTIONS_COUNTERS,
                summary = "Two decisive hurdles remain before signature: upfront cash flow friction and verifiable RBAC governance depth.",
                keyPoints = listOf(
                    "Objection: $180K annual upfront billing -> Winning Counter: Phased quarterly milestones ($45K/qtr) tied to deployment gates.",
                    "Objection: Security auditability & RBAC depth -> Winning Counter: Live walkthrough of role-level lineage, SOC 2 Type II, and HIPAA BAA.",
                    "Objection: Q3 migration risk -> Winning Counter: Blue-green parallel Snowflake ETL cutover demo."
                ),
                dispositionNote = "Counters backed by Call #2 and Call #3 outcomes.",
                lastUpdatedLabel = "2 days ago",
                lastUpdatedMillis = now - 2 * day
            ),
            MentalModel(
                id = "mm_acme_competitors",
                dealId = ACME_DEAL_ID,
                type = MentalModelType.COMPETITOR_VULNERABILITIES,
                summary = "DataFlow attempted a 20% discount but was disqualified by Marcus Vance due to weak RBAC audit logs. Databricks remains the governance benchmark.",
                keyPoints = listOf(
                    "DataFlow: Vulnerable on enterprise RBAC audit logging and compliance depth; discounting failed to win CISO.",
                    "Databricks: Evaluated on data access governance; differentiate via turnkey Snowflake ETL migration and zero-downtime orchestration."
                ),
                dispositionNote = "Grounded directly in Call #2 and Call #4 competitor evidence.",
                lastUpdatedLabel = "2 days ago",
                lastUpdatedMillis = now - 2 * day
            ),
            MentalModel(
                id = "mm_acme_risk",
                dealId = ACME_DEAL_ID,
                type = MentalModelType.DEAL_RISK_MOMENTUM,
                summary = "High momentum (82/100) entering Call #5 Live Demo. Primary closing risk is failing to give Marcus concrete RBAC evidence or reverting to annual upfront billing with Elena.",
                keyPoints = listOf(
                    "Momentum: Champion confirmed DataFlow elimination; Call #5 scheduled with full buying committee.",
                    "Open Risk: Confirm exact audit log format/export expectations with Marcus during Call #5."
                ),
                dispositionNote = "Risk calibrated at Skepticism=3.",
                lastUpdatedLabel = "2 days ago",
                lastUpdatedMillis = now - 2 * day
            )
        )

        // ==========================================
        // DEAL 2 — VANGUARD LOGISTICS
        // ==========================================
        val vanguardDeal = Deal(
            id = VANGUARD_DEAL_ID,
            bankId = "vanguard-logistics-fleet",
            companyName = "Vanguard Logistics",
            productName = "Fleet AI Automation",
            arrUsd = 95_000,
            stage = DealStage.TECHNICAL_EVALUATION,
            owner = "Alex Morgan",
            nextActivity = "Telematics Sandbox Review",
            healthScore = 71,
            summary = "Mid-stage technical evaluation across 1,400 regional trucks. Predictive maintenance ROI is strong, gated by Samsara telematics + SAP ERP integration and union driver rollout constraints.",
            updatedAtMillis = now - 4 * day
        )

        val vanguardStakeholders = listOf(
            Stakeholder("st_van_derek", VANGUARD_DEAL_ID, "Derek Cho", "VP Fleet Operations", "Technical Champion", Sentiment.POSITIVE, listOf("Reduce unplanned roadside breakdowns", "Predictive maintenance alerts 72h ahead"), "4 days ago"),
            Stakeholder("st_van_priya", VANGUARD_DEAL_ID, "Priya Nair", "Director of Enterprise IT", "Technical Evaluator", Sentiment.CAUTIOUS, listOf("Bi-directional Samsara & SAP PM integration", "Low-bandwidth edge resilience"), "4 days ago"),
            Stakeholder("st_van_greg", VANGUARD_DEAL_ID, "Greg Holloway", "Head of Procurement", "Commercial Gatekeeper", Sentiment.NEUTRAL, listOf("Sub-6-month ROI payback", "Pilot-to-fleet pricing protection"), "10 days ago")
        )

        val vanCall1 = "Derek Cho (VP Fleet Operations): Unplanned diesel engine and brake failures cost us $4,200 per incident in towing and missed SLA penalties. Our dispatchers react too late because Samsara fault codes aren't correlated with maintenance history. Greg in procurement wants proof of a 6-month payback before signing a $95,000 commitment."
        val vanCall2 = "Priya Nair (Director of Enterprise IT): We run SAP Plant Maintenance alongside Samsara telematics. Any Fleet AI solution must ingest J1939 fault streams without touching driver cabin hardware, and must write work orders directly into SAP without breaking our Q4 freeze window."

        val vanguardMemories = listOf(
            InteractionMemory("mem_van_1", VANGUARD_DEAL_ID, vanguardDeal.bankId, "Call #1 — Fleet Ops Discovery", SourceType.CALL_TRANSCRIPT, "10 days ago", now - 10 * day, listOf("Derek Cho", "Greg Holloway", "Alex Morgan"), vanCall1, sha256Hex(vanCall1)),
            InteractionMemory("mem_van_2", VANGUARD_DEAL_ID, vanguardDeal.bankId, "Call #2 — Telematics & ERP Architecture", SourceType.CALL_TRANSCRIPT, "4 days ago", now - 4 * day, listOf("Priya Nair", "Derek Cho", "Alex Morgan"), vanCall2, sha256Hex(vanCall2))
        )

        val vanguardFacts = listOf(
            ExtractedFact("f_v1", VANGUARD_DEAL_ID, "mem_van_1", FactCategory.WORLD, "Operational Pain", "Unplanned breakdowns cost $4,200 per incident plus SLA penalties.", "Unplanned diesel engine and brake failures cost us $4,200 per incident...", "Derek Cho", null, null, now - 10 * day),
            ExtractedFact("f_v2", VANGUARD_DEAL_ID, "mem_van_1", FactCategory.WORLD, "ROI Expectation", "Procurement requires sub-6-month ROI payback for $95,000 ARR approval.", "Greg in procurement wants proof of a 6-month payback...", "Greg Holloway", null, null, now - 10 * day),
            ExtractedFact("f_v3", VANGUARD_DEAL_ID, "mem_van_2", FactCategory.WORLD, "Integration Constraint", "Must integrate bi-directionally with Samsara J1939 feeds and SAP Plant Maintenance without new cabin hardware.", "Must ingest J1939 fault streams without touching driver cabin hardware... write work orders into SAP.", "Priya Nair", null, null, now - 4 * day),
            ExtractedFact("f_v4", VANGUARD_DEAL_ID, "mem_van_2", FactCategory.EXPERIENCE, "Implementation Window", "Cloud-only API connector framing reassured IT regarding Q4 hardware freeze.", "No cabin hardware touch required before Q4 freeze.", "Priya Nair", null, "Reduced IT deployment friction", now - 4 * day)
        )

        val vanguardRels = listOf(
            EntityRelationship("r_v1", VANGUARD_DEAL_ID, "mem_van_1", "Derek Cho", "Stakeholder", "SPONSORS", "Predictive Maintenance ROI", "Priority", 0.91),
            EntityRelationship("r_v2", VANGUARD_DEAL_ID, "mem_van_2", "Priya Nair", "Stakeholder", "REQUIRES_INTEGRATION", "Samsara + SAP Plant Maintenance", "System", 0.94),
            EntityRelationship("r_v3", VANGUARD_DEAL_ID, "mem_van_1", "Greg Holloway", "Stakeholder", "GATES_ON", "6-Month Payback Proof", "Commercial", 0.88)
        )

        val vanguardObservations = listOf(
            ConsolidatedObservation("obs_van_roi", VANGUARD_DEAL_ID, "vanguard_roi_6m", "Vanguard requires sub-6-month payback modeled on $4,200/breakdown savings", "Avoiding just 23 unplanned breakdowns annually covers the entire $95,000 ARR contract.", 2, 0.88, listOf("Call #1: $4,200 average breakdown cost reported by Derek Cho.", "Call #1: Greg Holloway set 6-month payback threshold."), listOf("Derek Cho", "Greg Holloway"), listOf("Call #1 — Fleet Ops Discovery"), "4 days ago", now - 4 * day),
            ConsolidatedObservation("obs_van_erp", VANGUARD_DEAL_ID, "vanguard_zero_hardware", "Software-only Samsara-to-SAP integration avoids Q4 hardware freeze", "Priya Nair will block any vendor requiring new truck hardware; pure API integration clears IT constraints.", 1, 0.85, listOf("Call #2: Priya Nair specified J1939 API ingestion into SAP PM without cabin hardware changes."), listOf("Priya Nair"), listOf("Call #2 — Telematics & ERP Architecture"), "4 days ago", now - 4 * day)
        )

        val vanguardModels = listOf(
            MentalModel("mm_van_stakeholder", VANGUARD_DEAL_ID, MentalModelType.STAKEHOLDER_MAP, "Derek Cho drives operational urgency; Priya Nair validates Samsara/SAP fit; Greg Holloway gates on ROI.", listOf("Derek Cho — Positive", "Priya Nair — Cautious", "Greg Holloway — Neutral"), "Disposition (3/3/3).", "4 days ago", now - 4 * day),
            MentalModel("mm_van_objections", VANGUARD_DEAL_ID, MentalModelType.OBJECTIONS_COUNTERS, "Key friction: Q4 IT freeze & payback certainty.", listOf("Objection: Hardware rollout disruption -> Counter: Cloud-to-cloud Samsara connector.", "Objection: 6-month ROI proof -> Counter: $4,200/breakdown calculator."), "Grounded in Calls #1-2.", "4 days ago", now - 4 * day),
            MentalModel("mm_van_comp", VANGUARD_DEAL_ID, MentalModelType.COMPETITOR_VULNERABILITIES, "Legacy telematics dashboards lack SAP work-order automation.", listOf("Status quo Samsara alerts create dispatcher noise without root-cause prediction."), "No external AI rival named yet.", "4 days ago", now - 4 * day),
            MentalModel("mm_van_risk", VANGUARD_DEAL_ID, MentalModelType.DEAL_RISK_MOMENTUM, "Steady evaluation (71/100). Next step is proving SAP write-back in sandbox.", listOf("Risk: Delayed SAP sandbox credentials from IT."), "Disposition (3/3/3).", "4 days ago", now - 4 * day)
        )

        // ==========================================
        // DEAL 3 — FINPULSE HEALTH
        // ==========================================
        val finpulseDeal = Deal(
            id = FINPULSE_DEAL_ID,
            bankId = "finpulse-health-claims",
            companyName = "FinPulse Health",
            productName = "Clinical Claims Copilot",
            arrUsd = 240_000,
            stage = DealStage.PROPOSAL_NEGOTIATION,
            owner = "Alex Morgan",
            nextActivity = "Clinical Accuracy & BAA Review",
            healthScore = 76,
            summary = "$240K ARR enterprise healthcare automation deal. High denial-recovery upside, gated by >97% clinical coding precision, Epic EHR integration, HIPAA BAA, and CFO unit-pricing alignment.",
            updatedAtMillis = now - 3 * day
        )

        val finpulseStakeholders = listOf(
            Stakeholder("st_fin_amara", FINPULSE_DEAL_ID, "Dr. Amara Okafor", "CMIO (Clinical Lead)", "Clinical Gatekeeper", Sentiment.CAUTIOUS, listOf("Zero hallucinated ICD-10/CPT citations", "Seamless Epic EHR side-panel workflow"), "3 days ago"),
            Stakeholder("st_fin_victor", FINPULSE_DEAL_ID, "Victor Reyes", "VP Revenue Cycle", "Executive Champion", Sentiment.POSITIVE, listOf("Cut 18-day claims denial backlog", "Recover $2.4M annual denied claims"), "3 days ago"),
            Stakeholder("st_fin_claire", FINPULSE_DEAL_ID, "Claire Bennett", "CFO", "Economic Buyer", Sentiment.CONCERNED, listOf("Predictable per-seat vs uncapped volume pricing", "Signed HIPAA BAA & zero PHI retention"), "6 days ago")
        )

        val finCall1 = "Victor Reyes (VP Revenue Cycle): Our clinical appeals team is drowning in a 18-day backlog of denied insurance claims, representing $2.4M in trapped annual revenue. Manual chart review takes 42 minutes per appeal."
        val finCall2 = "Dr. Amara Okafor (CMIO): Clinicians will immediately reject any AI copilot that hallucinates citations or forces them out of Epic. We require 97%+ coding precision, verifiable chart-span citations, and strict Epic FHIR integration."
        val finCall3 = "Claire Bennett (CFO): A $240,000 flat fee feels risky if claim volume fluctuates, and our legal team won't move forward without a zero-PHI-training guarantee in the HIPAA BAA. When Alex offered capped volume tiers with a pilot exit clause, Claire asked legal to review the redlines."

        val finpulseMemories = listOf(
            InteractionMemory("mem_fin_1", FINPULSE_DEAL_ID, finpulseDeal.bankId, "Call #1 — Revenue Cycle Discovery", SourceType.CALL_TRANSCRIPT, "2 weeks ago", now - 14 * day, listOf("Victor Reyes", "Alex Morgan"), finCall1, sha256Hex(finCall1)),
            InteractionMemory("mem_fin_2", FINPULSE_DEAL_ID, finpulseDeal.bankId, "Call #2 — Clinical Workflow & Accuracy", SourceType.CALL_TRANSCRIPT, "1 week ago", now - 7 * day, listOf("Dr. Amara Okafor", "Victor Reyes", "Alex Morgan"), finCall2, sha256Hex(finCall2)),
            InteractionMemory("mem_fin_3", FINPULSE_DEAL_ID, finpulseDeal.bankId, "Call #3 — BAA & Commercial Terms", SourceType.CALL_TRANSCRIPT, "3 days ago", now - 3 * day, listOf("Claire Bennett", "Victor Reyes", "Alex Morgan"), finCall3, sha256Hex(finCall3))
        )

        val finpulseFacts = listOf(
            ExtractedFact("f_fp1", FINPULSE_DEAL_ID, "mem_fin_1", FactCategory.WORLD, "Business Priority", "18-day claims denial backlog traps $2.4M in annual revenue; 42 min per appeal.", "18-day backlog... representing $2.4M in trapped annual revenue.", "Victor Reyes", null, null, now - 14 * day),
            ExtractedFact("f_fp2", FINPULSE_DEAL_ID, "mem_fin_2", FactCategory.WORLD, "Accuracy Requirement", "CMIO mandates >=97% coding precision, verbatim chart citations, and Epic FHIR integration.", "Require 97%+ coding precision, verifiable chart-span citations, and strict Epic FHIR.", "Dr. Amara Okafor", null, null, now - 7 * day),
            ExtractedFact("f_fp3", FINPULSE_DEAL_ID, "mem_fin_3", FactCategory.WORLD, "Compliance Requirement", "HIPAA BAA must explicitly guarantee zero PHI model training or retention.", "Won't move forward without a zero-PHI-training guarantee in the HIPAA BAA.", "Claire Bennett", null, null, now - 3 * day),
            ExtractedFact("f_fp4", FINPULSE_DEAL_ID, "mem_fin_3", FactCategory.EXPERIENCE, "Winning Tactic", "Capped volume tiers + 90-day pilot exit clause unblocked CFO legal redlines.", "When Alex offered capped volume tiers with a pilot exit clause, Claire asked legal to review.", "Claire Bennett", null, "Succeeded — unlocked legal BAA review", now - 3 * day)
        )

        val finpulseRels = listOf(
            EntityRelationship("r_fp1", FINPULSE_DEAL_ID, "mem_fin_1", "Victor Reyes", "Stakeholder", "CHAMPIONS", "$2.4M Denial Recovery", "ROI", 0.94),
            EntityRelationship("r_fp2", FINPULSE_DEAL_ID, "mem_fin_2", "Dr. Amara Okafor", "Stakeholder", "MANDATES", "97%+ Precision & Epic FHIR", "Technical", 0.95),
            EntityRelationship("r_fp3", FINPULSE_DEAL_ID, "mem_fin_3", "Claire Bennett", "Stakeholder", "REQUIRES", "Zero-PHI HIPAA BAA & Capped Tiers", "Compliance", 0.93)
        )

        val finpulseObservations = listOf(
            ConsolidatedObservation("obs_fin_accuracy", FINPULSE_DEAL_ID, "finpulse_clinical_precision", "CMIO adoption hinges on 97%+ precision and clickable chart citations inside Epic", "Dr. Okafor will veto generic LLM summaries; every ICD-10 recommendation must link to exact chart spans inside Epic.", 1, 0.91, listOf("Call #2: Dr. Amara Okafor demanded >=97% precision and Epic FHIR embedded workflow."), listOf("Dr. Amara Okafor"), listOf("Call #2 — Clinical Workflow & Accuracy"), "3 days ago", now - 3 * day),
            ConsolidatedObservation("obs_fin_pricing", FINPULSE_DEAL_ID, "finpulse_capped_tiers", "Capped volume tiers with zero-PHI BAA unblock CFO commercial approval", "Claire Bennett pushed back on uncapped pricing but initiated BAA legal review once capped tiers were proposed.", 2, 0.89, listOf("Call #1: $2.4M recovery upside justifies $240K envelope.", "Call #3: Claire Bennett engaged legal after capped tiers + zero-PHI BAA terms."), listOf("Claire Bennett", "Victor Reyes"), listOf("Call #1 — Revenue Cycle Discovery", "Call #3 — BAA & Commercial Terms"), "3 days ago", now - 3 * day)
        )

        val finpulseModels = listOf(
            MentalModel("mm_fin_stakeholder", FINPULSE_DEAL_ID, MentalModelType.STAKEHOLDER_MAP, "Victor Reyes is executive champion; Dr. Okafor controls clinical trust; Claire Bennett gates BAA & commercial terms.", listOf("Victor Reyes — Positive", "Dr. Amara Okafor — Cautious", "Claire Bennett — Concerned but engaged"), "Disposition (3/3/3).", "3 days ago", now - 3 * day),
            MentalModel("mm_fin_obj", FINPULSE_DEAL_ID, MentalModelType.OBJECTIONS_COUNTERS, "Accuracy/hallucination risk and uncapped fee exposure.", listOf("Objection: Hallucinated citations -> Counter: Verbatim Epic chart-span grounding.", "Objection: Flat $240K fee risk -> Counter: Capped volume tiers + 90-day pilot gate."), "Grounded in Calls #2-3.", "3 days ago", now - 3 * day),
            MentalModel("mm_fin_comp", FINPULSE_DEAL_ID, MentalModelType.COMPETITOR_VULNERABILITIES, "Generic RCM outsourcing lacks real-time Epic FHIR grounding.", listOf("Manual appeal vendors average 18-day turnaround vs minutes with inline chart citations."), "Grounded in Call #1.", "3 days ago", now - 3 * day),
            MentalModel("mm_fin_risk", FINPULSE_DEAL_ID, MentalModelType.DEAL_RISK_MOMENTUM, "Strong momentum (76/100); legal BAA review underway.", listOf("Risk: BAA zero-retention redlines could slip close by 2 weeks if legal delays."), "Disposition (3/3/3).", "3 days ago", now - 3 * day)
        )

        val initialActivities = listOf(
            ActivityLogEntry("act_1", ACME_DEAL_ID, "Acme Corp", ActivityType.OBSERVATION_UPDATED, "Observation Consolidated (Proof: 2)", "Marcus prioritizes RBAC auditability over competitor discounts updated after Call #4.", "Call #4 — Champion Check-In", now - 2 * day),
            ActivityLogEntry("act_2", ACME_DEAL_ID, "Acme Corp", ActivityType.TRANSCRIPT_INGESTED, "Retained Call #4 — Champion Check-In", "Sarah Jenkins reported DataFlow 20% discount rejection by Marcus Vance.", "Call #4 — Champion Check-In", now - 2 * day),
            ActivityLogEntry("act_3", FINPULSE_DEAL_ID, "FinPulse Health", ActivityType.MENTAL_MODEL_REFLECTED, "Mental Model Refreshed", "Updated Stakeholder Map & Pricing strategy following CFO BAA review.", "Call #3 — BAA & Commercial Terms", now - 3 * day),
            ActivityLogEntry("act_4", VANGUARD_DEAL_ID, "Vanguard Logistics", ActivityType.MEMORY_RETAINED, "Retained Call #2 — Telematics & ERP", "Captured Samsara J1939 + SAP Plant Maintenance integration constraints.", "Call #2 — Telematics & ERP Architecture", now - 4 * day)
        )

        return SeedBundle(
            deals = listOf(acmeDeal, vanguardDeal, finpulseDeal),
            stakeholders = acmeStakeholders + vanguardStakeholders + finpulseStakeholders,
            memories = acmeMemories + vanguardMemories + finpulseMemories,
            facts = acmeFacts + vanguardFacts + finpulseFacts,
            relationships = acmeRels + vanguardRels + finpulseRels,
            observations = acmeObservations + vanguardObservations + finpulseObservations,
            mentalModels = acmeMentalModels + vanguardModels + finpulseModels,
            dispositions = listOf(
                acmeDisposition,
                BankDisposition(VANGUARD_DEAL_ID, 3, 3, 3),
                BankDisposition(FINPULSE_DEAL_ID, 3, 3, 3)
            ),
            activities = initialActivities
        )
    }
}
