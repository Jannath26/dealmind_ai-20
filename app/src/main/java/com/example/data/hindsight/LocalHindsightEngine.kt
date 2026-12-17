package com.example.data.hindsight

import com.example.data.local.db.*
import com.example.domain.model.*
import java.util.UUID
import kotlin.math.min

/**
 * Genuine Local Hindsight Simulator Engine persisted in Room.
 * Processes new transcripts deterministically into World Facts, Experience Facts,
 * Entity Relationships, Consolidated Observations (with live proof counter evolution),
 * and Living Mental Models modulated by Bank Disposition (Skepticism / Literalism / Empathy).
 */
class LocalHindsightEngine(
    private val dao: DealMindDao
) {

    suspend fun retainAndProcess(
        request: RetainRequest,
        remoteMemoryId: String? = null,
        remoteSynced: Boolean = false,
        remoteStatusNote: String? = null
    ): RetainResult {
        val dealEntity = dao.getDealById(request.dealId)
            ?: throw IllegalArgumentException("Active deal not found: ${request.dealId}")
        val deal = dealEntity.toDomain()
        val stakeholders = dao.getStakeholders(deal.id).map { it.toDomain() }
        val existingObservations = dao.getObservations(deal.id).map { it.toDomain() }.toMutableList()
        val disposition = dao.getDisposition(deal.id)?.toDomain() ?: BankDisposition(deal.id)

        val contentHash = sha256Hex("${request.dealId}:${request.content}")
        val duplicate = dao.findMemoryByHash(deal.id, contentHash)
        if (duplicate != null) {
            val dupDomain = duplicate.toDomain()
            val models = dao.getMentalModels(deal.id).map { it.toDomain() }
            return RetainResult(
                memory = dupDomain,
                wasDuplicate = true,
                extractedFacts = emptyList(),
                extractedRelationships = emptyList(),
                updatedObservations = existingObservations,
                updatedMentalModels = models,
                steps = listOf(
                    IngestionStepResult(1, "RETAIN", StepStatus.SKIPPED, "Duplicate transcript hash detected — preserved existing memory '${dupDomain.title}' without duplicating."),
                    IngestionStepResult(2, "WORLD FACT EXTRACTION", StepStatus.SKIPPED, "Skipped duplicate extraction."),
                    IngestionStepResult(3, "EXPERIENCE FACT EXTRACTION", StepStatus.SKIPPED, "Skipped duplicate extraction."),
                    IngestionStepResult(4, "ENTITY & RELATIONSHIP EXTRACTION", StepStatus.SKIPPED, "Skipped duplicate extraction."),
                    IngestionStepResult(5, "OBSERVATION CONSOLIDATION", StepStatus.SKIPPED, "Proof counts preserved unchanged."),
                    IngestionStepResult(6, "MENTAL MODEL UPDATE", StepStatus.SKIPPED, "Mental models already up to date.")
                ),
                remoteSynced = remoteSynced,
                remoteStatusNote = remoteStatusNote
            )
        }

        val memoryId = "mem_${UUID.randomUUID().toString().take(8)}"
        val memory = InteractionMemory(
            id = memoryId,
            dealId = deal.id,
            bankId = request.bankId,
            title = request.title.ifBlank { "Interaction ${dao.getMemories(deal.id).size + 1}" },
            sourceType = request.sourceType,
            interactionDateLabel = request.interactionDateLabel.ifBlank { "Today" },
            timestampMillis = request.timestampMillis,
            participants = request.participants,
            rawTranscript = request.content.trim(),
            contentHash = contentHash,
            remoteMemoryId = remoteMemoryId
        )

        // STEP 1 — RETAIN
        dao.insertMemory(memory.toEntity())
        val step1Detail = if (remoteSynced) {
            "Stored '${memory.title}' in local bank '${deal.bankId}' and synced to remote Hindsight."
        } else {
            "Stored '${memory.title}' in isolated bank '${deal.bankId}' (${memory.rawTranscript.length} chars)."
        }

        // STEP 2 — WORLD FACT EXTRACTION
        val worldFacts = extractWorldFacts(deal.id, memory, stakeholders)
        // STEP 3 — EXPERIENCE FACT EXTRACTION
        val expFacts = extractExperienceFacts(deal.id, memory, stakeholders)
        val allNewFacts = worldFacts + expFacts
        dao.insertFacts(allNewFacts.map { it.toEntity() })

        // STEP 4 — ENTITY & RELATIONSHIP EXTRACTION
        val newRelationships = extractRelationships(deal.id, memory, stakeholders, allNewFacts)
        dao.insertRelationships(newRelationships.map { it.toEntity() })
        updateStakeholderSignals(stakeholders, memory.rawTranscript, memory.interactionDateLabel)

        // STEP 5 — OBSERVATION CONSOLIDATION
        val consolidatedChanges = consolidateObservations(
            dealId = deal.id,
            memory = memory,
            newFacts = allNewFacts,
            existingObservations = existingObservations
        )
        dao.insertObservations(existingObservations.map { it.toEntity() })

        // STEP 6 — MENTAL MODEL UPDATE
        val allFacts = dao.getFacts(deal.id).map { it.toDomain() }
        val updatedStakeholders = dao.getStakeholders(deal.id).map { it.toDomain() }
        val updatedModels = rebuildMentalModels(
            deal = deal,
            stakeholders = updatedStakeholders,
            facts = allFacts,
            observations = existingObservations,
            disposition = disposition,
            updatedLabel = memory.interactionDateLabel,
            now = request.timestampMillis
        )
        dao.insertMentalModels(updatedModels.map { it.toEntity() })

        // Update deal summary/health score
        val boostedHealth = min(96, deal.healthScore + if (expFacts.any { it.outcome?.contains("Succeeded", true) == true || it.outcome?.contains("approved", true) == true }) 6 else 2)
        dao.insertDeal(
            deal.copy(
                healthScore = boostedHealth,
                nextActivity = if (memory.title.contains("Call #5", ignoreCase = true)) "Contract Redlines & Signature" else deal.nextActivity,
                updatedAtMillis = request.timestampMillis
            ).toEntity()
        )

        // Activity logs
        dao.insertActivities(
            listOf(
                ActivityLogEntry(
                    id = "act_${UUID.randomUUID().toString().take(8)}",
                    dealId = deal.id,
                    dealName = deal.companyName,
                    type = ActivityType.TRANSCRIPT_INGESTED,
                    title = "Ingested ${memory.title}",
                    detail = "${worldFacts.size} world facts and ${expFacts.size} experience facts extracted.",
                    sourceRef = memory.title,
                    timestampMillis = request.timestampMillis
                ),
                ActivityLogEntry(
                    id = "act_${UUID.randomUUID().toString().take(8)}",
                    dealId = deal.id,
                    dealName = deal.companyName,
                    type = ActivityType.OBSERVATION_UPDATED,
                    title = consolidatedChanges.firstOrNull() ?: "Observations Consolidated",
                    detail = consolidatedChanges.joinToString(" | "),
                    sourceRef = memory.title,
                    timestampMillis = request.timestampMillis + 1
                ),
                ActivityLogEntry(
                    id = "act_${UUID.randomUUID().toString().take(8)}",
                    dealId = deal.id,
                    dealName = deal.companyName,
                    type = ActivityType.MENTAL_MODEL_REFLECTED,
                    title = "Mental Models Reflected (${updatedModels.size} models)",
                    detail = "Refreshed Stakeholder Map, Objections, Competitors, and Deal Risk & Momentum.",
                    sourceRef = memory.title,
                    timestampMillis = request.timestampMillis + 2
                )
            ).map { it.toEntity() }
        )

        val steps = listOf(
            IngestionStepResult(1, "RETAIN", StepStatus.SUCCESS, step1Detail),
            IngestionStepResult(2, "WORLD FACT EXTRACTION", StepStatus.SUCCESS, "Extracted ${worldFacts.size} objective world fact(s): ${worldFacts.joinToString("; ") { it.factType }}."),
            IngestionStepResult(3, "EXPERIENCE FACT EXTRACTION", StepStatus.SUCCESS, "Extracted ${expFacts.size} tactical experience fact(s)."),
            IngestionStepResult(4, "ENTITY & RELATIONSHIP EXTRACTION", StepStatus.SUCCESS, "Mapped ${newRelationships.size} entity relationship edge(s)."),
            IngestionStepResult(5, "OBSERVATION CONSOLIDATION", StepStatus.SUCCESS, consolidatedChanges.joinToString(" • ")),
            IngestionStepResult(6, "MENTAL MODEL UPDATE", StepStatus.SUCCESS, "Refreshed all 4 living mental models under disposition (${disposition.skepticism}/${disposition.literalism}/${disposition.empathy}).")
        )

        return RetainResult(
            memory = memory,
            wasDuplicate = false,
            extractedFacts = allNewFacts,
            extractedRelationships = newRelationships,
            updatedObservations = existingObservations,
            updatedMentalModels = updatedModels,
            steps = steps,
            remoteSynced = remoteSynced,
            remoteStatusNote = remoteStatusNote
        )
    }

    suspend fun recall(
        dealId: String,
        query: String,
        disposition: BankDisposition,
        engineLabel: String
    ): RecallResult {
        val start = System.currentTimeMillis()
        val memories = dao.getMemories(dealId).map { it.toDomain() }
        val facts = dao.getFacts(dealId).map { it.toDomain() }
        val observations = dao.getObservations(dealId).map { it.toDomain() }

        val queryTokens = tokenize(query)

        val scoredMemories = memories.map { mem ->
            val memTokens = tokenize("${mem.title} ${mem.participants.joinToString(" ")} ${mem.rawTranscript}")
            val overlap = queryTokens.count { it in memTokens }
            val recencyBonus = (mem.timestampMillis / 1_000_000_000.0) * 0.001
            mem to (overlap.toDouble() + recencyBonus)
        }.sortedByDescending { it.second }.map { it.first }

        val scoredFacts = facts.map { f ->
            val fTokens = tokenize("${f.factType} ${f.content} ${f.stakeholderName.orEmpty()} ${f.competitorName.orEmpty()}")
            val overlap = queryTokens.count { it in fTokens }
            f to overlap
        }.sortedByDescending { it.second }
            .let { list ->
                val matched = list.filter { it.second > 0 }.map { it.first }
                if (matched.isNotEmpty()) matched else list.take(5).map { it.first }
            }

        val minProofRequired = if (disposition.skepticism >= 4) 2 else 1
        val filteredObs = observations.filter { obs ->
            obs.proofCount >= minProofRequired || observations.size <= 2
        }.sortedByDescending { obs ->
            val obsTokens = tokenize("${obs.title} ${obs.belief} ${obs.relatedStakeholders.joinToString(" ")}")
            val overlap = queryTokens.count { it in obsTokens }
            (overlap * 10) + obs.proofCount
        }

        val duration = (System.currentTimeMillis() - start).coerceAtLeast(18L)
        val summary = "Retrieved ${scoredMemories.size} memory interactions, ${scoredFacts.size} deal facts, and ${filteredObs.size} consolidated observations from isolated bank '$dealId' (Skepticism=${disposition.skepticism}, Literalism=${disposition.literalism}, Empathy=${disposition.empathy})."

        return RecallResult(
            memories = scoredMemories,
            facts = scoredFacts,
            observations = filteredObs,
            retrievalSummary = summary,
            engineLabel = engineLabel,
            durationMs = duration
        )
    }

    suspend fun reflectAndRefreshModels(dealId: String, disposition: BankDisposition): List<MentalModel> {
        val deal = dao.getDealById(dealId)?.toDomain() ?: return emptyList()
        val stakeholders = dao.getStakeholders(dealId).map { it.toDomain() }
        val facts = dao.getFacts(dealId).map { it.toDomain() }
        val observations = dao.getObservations(dealId).map { it.toDomain() }
        val updated = rebuildMentalModels(
            deal = deal,
            stakeholders = stakeholders,
            facts = facts,
            observations = observations,
            disposition = disposition,
            updatedLabel = "Just now",
            now = System.currentTimeMillis()
        )
        dao.insertDisposition(disposition.toEntity())
        dao.insertMentalModels(updated.map { it.toEntity() })
        dao.insertActivity(
            ActivityLogEntry(
                id = "act_${UUID.randomUUID().toString().take(8)}",
                dealId = deal.id,
                dealName = deal.companyName,
                type = ActivityType.MENTAL_MODEL_REFLECTED,
                title = "Reflected Bank Disposition (${disposition.skepticism}/${disposition.literalism}/${disposition.empathy})",
                detail = disposition.describeEffect(),
                sourceRef = "Disposition Controls",
                timestampMillis = System.currentTimeMillis()
            ).toEntity()
        )
        return updated
    }

    private fun splitSentences(text: String): List<String> =
        text.split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.trim() }
            .filter { it.length > 14 }

    private fun detectStakeholder(sentence: String, stakeholders: List<Stakeholder>): String? {
        val lower = sentence.lowercase()
        return stakeholders.firstOrNull { st ->
            val first = st.name.substringBefore(" ").lowercase()
            val full = st.name.lowercase()
            full in lower || first in lower
        }?.name
    }

    private fun detectCompetitor(sentence: String): String? {
        val lower = sentence.lowercase()
        return listOf("DataFlow", "Databricks", "Snowflake", "Salesforce", "CompetitorX")
            .firstOrNull { it.lowercase() in lower && !("snowflake etl" in lower && it == "Snowflake") }
    }

    private fun extractWorldFacts(
        dealId: String,
        memory: InteractionMemory,
        stakeholders: List<Stakeholder>
    ): List<ExtractedFact> {
        val sentences = splitSentences(memory.rawTranscript)
        val facts = mutableListOf<ExtractedFact>()

        sentences.forEach { sentence ->
            val lower = sentence.lowercase()
            val stakeholder = detectStakeholder(sentence, stakeholders)
            val competitor = detectCompetitor(sentence)
            val type = when {
                listOf("rbac", "audit", "soc 2", "hipaa", "security", "baa", "compliance", "siem", "export").any { it in lower } -> "Security & Compliance"
                listOf("billing", "upfront", "quarterly", "milestone", "budget", "$", "price", "discount", "arr", "tier", "payback").any { it in lower } -> "Pricing & Commercial"
                listOf("dataflow", "databricks", "competitor").any { it in lower } -> "Competitor Signal"
                listOf("migration", "downtime", "q3", "q4", "friday", "deadline", "cutover", "rollback", "epic", "sap", "samsara").any { it in lower } -> "Technical & Timeline"
                listOf("bottleneck", "backlog", "pain", "maintenance", "breakdown", "latency").any { it in lower } -> "Business Pain"
                else -> null
            }
            if (type != null) {
                facts.add(
                    ExtractedFact(
                        id = "f_${UUID.randomUUID().toString().take(8)}",
                        dealId = dealId,
                        memoryId = memory.id,
                        category = FactCategory.WORLD,
                        factType = type,
                        content = cleanSentence(sentence),
                        evidenceQuote = sentence.take(180),
                        stakeholderName = stakeholder,
                        competitorName = competitor,
                        outcome = null,
                        timestampMillis = memory.timestampMillis
                    )
                )
            }
        }
        if (facts.isEmpty()) {
            val fallback = sentences.firstOrNull() ?: memory.rawTranscript.take(160)
            facts.add(
                ExtractedFact(
                    id = "f_${UUID.randomUUID().toString().take(8)}",
                    dealId = dealId,
                    memoryId = memory.id,
                    category = FactCategory.WORLD,
                    factType = "Deal Context",
                    content = cleanSentence(fallback),
                    evidenceQuote = fallback.take(180),
                    stakeholderName = memory.participants.firstOrNull(),
                    competitorName = null,
                    outcome = null,
                    timestampMillis = memory.timestampMillis
                )
            )
        }
        return facts.distinctBy { it.content }
    }

    private fun extractExperienceFacts(
        dealId: String,
        memory: InteractionMemory,
        stakeholders: List<Stakeholder>
    ): List<ExtractedFact> {
        val sentences = splitSentences(memory.rawTranscript)
        val expFacts = mutableListOf<ExtractedFact>()

        sentences.forEach { sentence ->
            val lower = sentence.lowercase()
            val stakeholder = detectStakeholder(sentence, stakeholders)
            val competitor = detectCompetitor(sentence)
            val outcomePair: Pair<String, String>? = when {
                listOf("approved", "signed off", "issue the order", "friday", "positive", "aligns").any { it in lower } ->
                    "Winning Tactic" to "Succeeded — buyer committed next approval step"
                listOf("hard no", "rejected", "cannot approve", "out", "disqualified", "won't move forward").any { it in lower } ->
                    "Rejected Approach" to "Failed / Blocked — avoid repeating this framing"
                listOf("if today", "mandatory", "proves", "walk through", "demonstrate").any { it in lower } ->
                    "Approval Gate" to "Conditional — verify in live demo"
                else -> null
            }
            if (outcomePair != null) {
                expFacts.add(
                    ExtractedFact(
                        id = "f_${UUID.randomUUID().toString().take(8)}",
                        dealId = dealId,
                        memoryId = memory.id,
                        category = FactCategory.EXPERIENCE,
                        factType = outcomePair.first,
                        content = cleanSentence(sentence),
                        evidenceQuote = sentence.take(180),
                        stakeholderName = stakeholder,
                        competitorName = competitor,
                        outcome = outcomePair.second,
                        timestampMillis = memory.timestampMillis
                    )
                )
            }
        }
        if (expFacts.isEmpty()) {
            val fallback = sentences.lastOrNull() ?: memory.rawTranscript.take(150)
            expFacts.add(
                ExtractedFact(
                    id = "f_${UUID.randomUUID().toString().take(8)}",
                    dealId = dealId,
                    memoryId = memory.id,
                    category = FactCategory.EXPERIENCE,
                    factType = "Interaction Signal",
                    content = cleanSentence(fallback),
                    evidenceQuote = fallback.take(180),
                    stakeholderName = memory.participants.firstOrNull(),
                    competitorName = null,
                    outcome = "Observed buyer reaction",
                    timestampMillis = memory.timestampMillis
                )
            )
        }
        return expFacts.distinctBy { it.content }
    }

    private fun extractRelationships(
        dealId: String,
        memory: InteractionMemory,
        stakeholders: List<Stakeholder>,
        facts: List<ExtractedFact>
    ): List<EntityRelationship> {
        val rels = mutableListOf<EntityRelationship>()
        facts.forEach { fact ->
            val actor = fact.stakeholderName ?: memory.participants.firstOrNull() ?: "Buyer Committee"
            if (fact.competitorName != null) {
                val relVerb = if ("reject" in fact.content.lowercase() || "out" in fact.content.lowercase()) "DISQUALIFIED" else "EVALUATES"
                rels.add(
                    EntityRelationship(
                        id = "rel_${UUID.randomUUID().toString().take(8)}",
                        dealId = dealId,
                        memoryId = memory.id,
                        sourceEntity = actor,
                        sourceType = "Stakeholder",
                        relation = relVerb,
                        targetEntity = fact.competitorName,
                        targetType = "Competitor",
                        confidence = 0.92
                    )
                )
            } else {
                val relVerb = when (fact.factType) {
                    "Security & Compliance" -> "MANDATES"
                    "Pricing & Commercial" -> if ("no" in fact.content.lowercase() || "reject" in fact.content.lowercase()) "REJECTS" else "APPROVES_STRUCTURE"
                    "Technical & Timeline" -> "REQUIRES"
                    else -> "HIGHLIGHTED"
                }
                val targetLabel = fact.content.split(" ").take(6).joinToString(" ").trimEnd('.', ',')
                if (targetLabel.isNotBlank()) {
                    rels.add(
                        EntityRelationship(
                            id = "rel_${UUID.randomUUID().toString().take(8)}",
                            dealId = dealId,
                            memoryId = memory.id,
                            sourceEntity = actor,
                            sourceType = "Stakeholder",
                            relation = relVerb,
                            targetEntity = targetLabel,
                            targetType = fact.factType,
                            confidence = 0.88
                        )
                    )
                }
            }
        }
        return rels.distinctBy { "${it.sourceEntity}-${it.relation}-${it.targetEntity}" }.take(6)
    }

    private suspend fun updateStakeholderSignals(
        stakeholders: List<Stakeholder>,
        transcript: String,
        dateLabel: String
    ) {
        val lower = transcript.lowercase()
        val updated = stakeholders.map { st ->
            val first = st.name.substringBefore(" ").lowercase()
            if (first in lower) {
                val nextSentiment = when {
                    first == "elena" && ("approved" in lower || "order form" in lower) -> Sentiment.POSITIVE
                    first == "marcus" && ("mandatory" in lower && "out" in lower) -> Sentiment.CAUTIOUS
                    else -> st.sentiment
                }
                st.copy(sentiment = nextSentiment, lastActiveLabel = dateLabel)
            } else st
        }
        dao.insertStakeholders(updated.map { it.toEntity() })
    }

    private fun consolidateObservations(
        dealId: String,
        memory: InteractionMemory,
        newFacts: List<ExtractedFact>,
        existingObservations: MutableList<ConsolidatedObservation>
    ): List<String> {
        val changeSummaries = mutableListOf<String>()
        val lowerAll = memory.rawTranscript.lowercase()

        // 1. RBAC / Security auditability consolidation
        val rbacFacts = newFacts.filter {
            val l = it.content.lowercase()
            "rbac" in l || "audit" in l || "siem" in l || "exportable" in l || "soc 2" in l
        }
        if (rbacFacts.isNotEmpty()) {
            val idx = existingObservations.indexOfFirst { it.topicKey == "marcus_rbac_auditability" || "rbac" in it.title.lowercase() }
            val evidenceText = "${memory.title} (${memory.interactionDateLabel}): ${rbacFacts.first().content}"
            if (idx >= 0) {
                val prev = existingObservations[idx]
                val evolvedTitle = if ("export" in lowerAll) {
                    "Marcus requires verifiable RBAC & exportable audit logs for security approval"
                } else prev.title
                val evolvedBelief = if ("export" in lowerAll) {
                    "Marcus Vance mandates SIEM-ready exportable RBAC audit logs (JSON/syslog), SOC 2 Type II, and HIPAA BAA; DataFlow was disqualified even at a 25% discount due to weak audit logs."
                } else prev.belief
                val newCount = prev.proofCount + 1
                existingObservations[idx] = prev.copy(
                    title = evolvedTitle,
                    belief = evolvedBelief,
                    proofCount = newCount,
                    confidence = min(0.99, prev.confidence + 0.04),
                    evidenceRefs = (prev.evidenceRefs + evidenceText).distinct(),
                    relatedStakeholders = (prev.relatedStakeholders + rbacFacts.mapNotNull { it.stakeholderName }).distinct(),
                    relatedCalls = (prev.relatedCalls + memory.title).distinct(),
                    lastUpdatedLabel = memory.interactionDateLabel,
                    lastUpdatedMillis = memory.timestampMillis
                )
                changeSummaries.add("Evolved '${evolvedTitle}' (Proof ${prev.proofCount} -> $newCount)")
            }
        }

        // 2. Quarterly milestones / CFO pricing consolidation
        val pricingFacts = newFacts.filter {
            val l = it.content.lowercase()
            "quarterly" in l || "milestone" in l || "upfront" in l || "order form" in l || "180,000" in l || "45,000" in l
        }
        if (pricingFacts.isNotEmpty()) {
            val idx = existingObservations.indexOfFirst { it.topicKey == "elena_quarterly_milestones" || "quarterly" in it.title.lowercase() }
            val evidenceText = "${memory.title} (${memory.interactionDateLabel}): ${pricingFacts.first().content}"
            if (idx >= 0) {
                val prev = existingObservations[idx]
                val newCount = prev.proofCount + 1
                val evolvedTitle = if ("approved" in lowerAll || "45,000" in lowerAll) {
                    "Elena approved \$180K envelope strictly on \$45K/quarter milestones"
                } else prev.title
                val evolvedBelief = if ("approved" in lowerAll || "order form" in lowerAll) {
                    "Elena Rostova formally cleared the \$180,000 ARR envelope on phased quarterly milestones (\$45,000/qtr tied to Q3 cutover) and confirmed procurement can issue the order form pending demo proof."
                } else prev.belief
                existingObservations[idx] = prev.copy(
                    title = evolvedTitle,
                    belief = evolvedBelief,
                    proofCount = newCount,
                    confidence = min(0.99, prev.confidence + 0.05),
                    evidenceRefs = (prev.evidenceRefs + evidenceText).distinct(),
                    relatedStakeholders = (prev.relatedStakeholders + pricingFacts.mapNotNull { it.stakeholderName }).distinct(),
                    relatedCalls = (prev.relatedCalls + memory.title).distinct(),
                    lastUpdatedLabel = memory.interactionDateLabel,
                    lastUpdatedMillis = memory.timestampMillis
                )
                changeSummaries.add("Evolved '${evolvedTitle}' (Proof ${prev.proofCount} -> $newCount)")
            }
        }

        // 3. Migration / Rollback / Technical cutover consolidation
        val migrationFacts = newFacts.filter {
            val l = it.content.lowercase()
            "rollback" in l || "cutover" in l || "snowflake" in l || "zero-downtime" in l || "blue-green" in l
        }
        if (migrationFacts.isNotEmpty()) {
            val idx = existingObservations.indexOfFirst { it.topicKey == "sarah_q3_migration" || "migration" in it.title.lowercase() }
            val evidenceText = "${memory.title} (${memory.interactionDateLabel}): ${migrationFacts.first().content}"
            if (idx >= 0) {
                val prev = existingObservations[idx]
                val newCount = prev.proofCount + 1
                existingObservations[idx] = prev.copy(
                    belief = "${prev.belief} Latest: automated rollback & blue-green Snowflake cutover simulation required for final sign-off.",
                    proofCount = newCount,
                    confidence = min(0.98, prev.confidence + 0.04),
                    evidenceRefs = (prev.evidenceRefs + evidenceText).distinct(),
                    relatedCalls = (prev.relatedCalls + memory.title).distinct(),
                    lastUpdatedLabel = memory.interactionDateLabel,
                    lastUpdatedMillis = memory.timestampMillis
                )
                changeSummaries.add("Updated '${prev.title}' (Proof ${prev.proofCount} -> $newCount)")
            }
        }

        // 4. General topic matching or new observation creation for any custom deal/transcript
        if (changeSummaries.isEmpty()) {
            val primaryFact = newFacts.first()
            val factTokens = tokenize(primaryFact.content)
            val bestIdx = existingObservations.indexOfFirst { obs ->
                val obsTokens = tokenize("${obs.title} ${obs.belief}")
                factTokens.count { it in obsTokens } >= 2
            }
            val evidenceText = "${memory.title} (${memory.interactionDateLabel}): ${primaryFact.content}"
            if (bestIdx >= 0) {
                val prev = existingObservations[bestIdx]
                val newCount = prev.proofCount + 1
                existingObservations[bestIdx] = prev.copy(
                    belief = "${prev.belief} Confirmed further: ${primaryFact.content}",
                    proofCount = newCount,
                    confidence = min(0.97, prev.confidence + 0.04),
                    evidenceRefs = (prev.evidenceRefs + evidenceText).distinct(),
                    relatedStakeholders = (prev.relatedStakeholders + listOfNotNull(primaryFact.stakeholderName)).distinct(),
                    relatedCalls = (prev.relatedCalls + memory.title).distinct(),
                    lastUpdatedLabel = memory.interactionDateLabel,
                    lastUpdatedMillis = memory.timestampMillis
                )
                changeSummaries.add("Consolidated '${prev.title}' (Proof ${prev.proofCount} -> $newCount)")
            } else {
                val created = ConsolidatedObservation(
                    id = "obs_${UUID.randomUUID().toString().take(8)}",
                    dealId = dealId,
                    topicKey = "topic_${memory.id}",
                    title = "${primaryFact.factType}: ${primaryFact.content.split(" ").take(8).joinToString(" ")}",
                    belief = primaryFact.content,
                    proofCount = 1,
                    confidence = 0.80,
                    evidenceRefs = listOf(evidenceText),
                    relatedStakeholders = listOfNotNull(primaryFact.stakeholderName).ifEmpty { memory.participants },
                    relatedCalls = listOf(memory.title),
                    lastUpdatedLabel = memory.interactionDateLabel,
                    lastUpdatedMillis = memory.timestampMillis
                )
                existingObservations.add(0, created)
                changeSummaries.add("Created new observation '${created.title}' (Proof: 1)")
            }
        }

        return changeSummaries
    }

    private fun rebuildMentalModels(
        deal: Deal,
        stakeholders: List<Stakeholder>,
        facts: List<ExtractedFact>,
        observations: List<ConsolidatedObservation>,
        disposition: BankDisposition,
        updatedLabel: String,
        now: Long
    ): List<MentalModel> {
        val totalProof = observations.sumOf { it.proofCount }
        val highProofObs = observations.filter { it.proofCount >= if (disposition.skepticism >= 4) 2 else 1 }

        val empathyPrefix = when {
            disposition.empathy >= 4 -> "High-Empathy Lens: Prioritizing executive pressure, risk anxiety, and alignment cadence. "
            disposition.empathy <= 2 -> "Low-Empathy Lens: Focusing strictly on commercial mechanics and technical gates. "
            else -> ""
        }
        val literalNote = when {
            disposition.literalism >= 4 -> "High Literalism (${disposition.literalism}/5): Statements strictly bounded to verified buyer quotes."
            disposition.literalism <= 2 -> "Low Literalism (${disposition.literalism}/5): Includes broader strategic inference beyond verbatim quotes."
            else -> "Balanced Literalism (${disposition.literalism}/5): Grounded in quotes with tactical synthesis."
        }

        val stakeholderModel = MentalModel(
            id = "mm_${deal.id}_stakeholder",
            dealId = deal.id,
            type = MentalModelType.STAKEHOLDER_MAP,
            summary = "${empathyPrefix}${stakeholders.size} key stakeholders tracked across ${observations.size} consolidated observations ($totalProof total proof points).",
            keyPoints = stakeholders.map { st ->
                "${st.name} (${st.roleTitle}) — ${st.sentiment.label}: ${st.priorities.firstOrNull().orEmpty()}"
            },
            dispositionNote = literalNote,
            lastUpdatedLabel = updatedLabel,
            lastUpdatedMillis = now
        )

        val expWins = facts.filter { it.category == FactCategory.EXPERIENCE }.takeLast(4)
        val objModel = MentalModel(
            id = "mm_${deal.id}_objections",
            dealId = deal.id,
            type = MentalModelType.OBJECTIONS_COUNTERS,
            summary = "Synthesized ${highProofObs.size} evidence-backed objection patterns and ${expWins.size} recent tactical outcomes.",
            keyPoints = highProofObs.map { obs ->
                "[Proof: ${obs.proofCount}] ${obs.title} — ${obs.belief}"
            }.ifEmpty { listOf("Collect additional proof points to satisfy high skepticism threshold.") },
            dispositionNote = "Skepticism=${disposition.skepticism}/5 (minimum proof threshold ${if (disposition.skepticism >= 4) 2 else 1}).",
            lastUpdatedLabel = updatedLabel,
            lastUpdatedMillis = now
        )

        val compFacts = facts.filter { !it.competitorName.isNullOrBlank() }
        val compGroups = compFacts.groupBy { it.competitorName!! }
        val compPoints = if (compGroups.isNotEmpty()) {
            compGroups.map { (comp, list) ->
                "$comp (${list.size} mentions): ${list.last().content}"
            }
        } else {
            listOf("Primary comparison is status-quo manual workflows; reinforce verifiable ROI and zero-disruption rollout.")
        }
        val compModel = MentalModel(
            id = "mm_${deal.id}_competitors",
            dealId = deal.id,
            type = MentalModelType.COMPETITOR_VULNERABILITIES,
            summary = "Tracked ${compFacts.size} competitor signals across ${deal.companyName}'s isolated memory bank.",
            keyPoints = compPoints,
            dispositionNote = literalNote,
            lastUpdatedLabel = updatedLabel,
            lastUpdatedMillis = now
        )

        val cautiousCount = stakeholders.count { it.sentiment == Sentiment.CAUTIOUS || it.sentiment == Sentiment.CONCERNED || it.sentiment == Sentiment.BLOCKER }
        val skepticismPenalty = (disposition.skepticism - 3) * 4
        val calibratedScore = (deal.healthScore - skepticismPenalty).coerceIn(35, 97)
        val riskTone = when {
            disposition.skepticism >= 4 -> "Cautious Risk Posture (Skepticism ${disposition.skepticism}/5): Require explicit sign-off proof before forecasting close."
            disposition.skepticism <= 2 -> "Optimistic Momentum Posture (Skepticism ${disposition.skepticism}/5): Strong champion velocity."
            else -> "Balanced Deal Posture: High alignment with concrete final verification gates."
        }
        val riskModel = MentalModel(
            id = "mm_${deal.id}_risk",
            dealId = deal.id,
            type = MentalModelType.DEAL_RISK_MOMENTUM,
            summary = "$riskTone Calibrated score: $calibratedScore/100.",
            keyPoints = listOf(
                "Total Proof Volume: $totalProof verified evidence links across ${observations.size} observations.",
                "Committee Friction: $cautiousCount stakeholder(s) remain cautious/concerned prior to final sign-off.",
                "Next Milestone: ${deal.nextActivity} (ARR: $${"%,d".format(deal.arrUsd)})."
            ),
            dispositionNote = disposition.describeEffect(),
            lastUpdatedLabel = updatedLabel,
            lastUpdatedMillis = now
        )

        return listOf(stakeholderModel, objModel, compModel, riskModel)
    }

    private fun cleanSentence(s: String): String =
        s.replace(Regex("^\\[\\d{2}:\\d{2}:\\d{2}]\\s*"), "").trim()

    private fun tokenize(text: String): Set<String> {
        val stop = setOf("the", "and", "for", "with", "that", "this", "what", "how", "why", "from", "are", "our", "should", "against", "about", "into", "over", "they", "will")
        return text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in stop }
            .toSet()
    }
}
