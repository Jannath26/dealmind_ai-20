package com.example.data.local.db

import com.example.domain.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

private const val SEP = "\u001F"

fun String.toListDelimited(): List<String> =
    if (isBlank()) emptyList() else split(SEP).filter { it.isNotBlank() }

fun List<String>.toJoinedString(): String = joinToString(SEP)

fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.trim().lowercase().toByteArray())
    return digest.joinToString("") { "%02x".format(it) }
}

fun DealEntity.toDomain() = Deal(
    id = id,
    bankId = bankId,
    companyName = companyName,
    productName = productName,
    arrUsd = arrUsd,
    stage = DealStage.entries.firstOrNull { it.name == stage } ?: DealStage.DISCOVERY,
    owner = owner,
    nextActivity = nextActivity,
    healthScore = healthScore,
    summary = summary,
    updatedAtMillis = updatedAtMillis
)

fun Deal.toEntity() = DealEntity(
    id = id,
    bankId = bankId,
    companyName = companyName,
    productName = productName,
    arrUsd = arrUsd,
    stage = stage.name,
    owner = owner,
    nextActivity = nextActivity,
    healthScore = healthScore,
    summary = summary,
    updatedAtMillis = updatedAtMillis
)

fun StakeholderEntity.toDomain() = Stakeholder(
    id = id,
    dealId = dealId,
    name = name,
    roleTitle = roleTitle,
    influence = influence,
    sentiment = Sentiment.entries.firstOrNull { it.name == sentiment } ?: Sentiment.NEUTRAL,
    priorities = prioritiesJoined.toListDelimited(),
    lastActiveLabel = lastActiveLabel
)

fun Stakeholder.toEntity() = StakeholderEntity(
    id = id,
    dealId = dealId,
    name = name,
    roleTitle = roleTitle,
    influence = influence,
    sentiment = sentiment.name,
    prioritiesJoined = priorities.toJoinedString(),
    lastActiveLabel = lastActiveLabel
)

fun MemoryEntity.toDomain() = InteractionMemory(
    id = id,
    dealId = dealId,
    bankId = bankId,
    title = title,
    sourceType = SourceType.entries.firstOrNull { it.name == sourceType } ?: SourceType.CALL_TRANSCRIPT,
    interactionDateLabel = interactionDateLabel,
    timestampMillis = timestampMillis,
    participants = participantsJoined.toListDelimited(),
    rawTranscript = rawTranscript,
    contentHash = contentHash,
    remoteMemoryId = remoteMemoryId
)

fun InteractionMemory.toEntity() = MemoryEntity(
    id = id,
    dealId = dealId,
    bankId = bankId,
    title = title,
    sourceType = sourceType.name,
    interactionDateLabel = interactionDateLabel,
    timestampMillis = timestampMillis,
    participantsJoined = participants.toJoinedString(),
    rawTranscript = rawTranscript,
    contentHash = contentHash,
    remoteMemoryId = remoteMemoryId
)

fun FactEntity.toDomain() = ExtractedFact(
    id = id,
    dealId = dealId,
    memoryId = memoryId,
    category = FactCategory.entries.firstOrNull { it.name == category } ?: FactCategory.WORLD,
    factType = factType,
    content = content,
    evidenceQuote = evidenceQuote,
    stakeholderName = stakeholderName,
    competitorName = competitorName,
    outcome = outcome,
    timestampMillis = timestampMillis
)

fun ExtractedFact.toEntity() = FactEntity(
    id = id,
    dealId = dealId,
    memoryId = memoryId,
    category = category.name,
    factType = factType,
    content = content,
    evidenceQuote = evidenceQuote,
    stakeholderName = stakeholderName,
    competitorName = competitorName,
    outcome = outcome,
    timestampMillis = timestampMillis
)

fun RelationshipEntity.toDomain() = EntityRelationship(
    id = id,
    dealId = dealId,
    memoryId = memoryId,
    sourceEntity = sourceEntity,
    sourceType = sourceType,
    relation = relation,
    targetEntity = targetEntity,
    targetType = targetType,
    confidence = confidence
)

fun EntityRelationship.toEntity() = RelationshipEntity(
    id = id,
    dealId = dealId,
    memoryId = memoryId,
    sourceEntity = sourceEntity,
    sourceType = sourceType,
    relation = relation,
    targetEntity = targetEntity,
    targetType = targetType,
    confidence = confidence
)

fun ObservationEntity.toDomain() = ConsolidatedObservation(
    id = id,
    dealId = dealId,
    topicKey = topicKey,
    title = title,
    belief = belief,
    proofCount = proofCount,
    confidence = confidence,
    evidenceRefs = evidenceRefsJoined.toListDelimited(),
    relatedStakeholders = relatedStakeholdersJoined.toListDelimited(),
    relatedCalls = relatedCallsJoined.toListDelimited(),
    lastUpdatedLabel = lastUpdatedLabel,
    lastUpdatedMillis = lastUpdatedMillis
)

fun ConsolidatedObservation.toEntity() = ObservationEntity(
    id = id,
    dealId = dealId,
    topicKey = topicKey,
    title = title,
    belief = belief,
    proofCount = proofCount,
    confidence = confidence,
    evidenceRefsJoined = evidenceRefs.toJoinedString(),
    relatedStakeholdersJoined = relatedStakeholders.toJoinedString(),
    relatedCallsJoined = relatedCalls.toJoinedString(),
    lastUpdatedLabel = lastUpdatedLabel,
    lastUpdatedMillis = lastUpdatedMillis
)

fun MentalModelEntity.toDomain() = MentalModel(
    id = id,
    dealId = dealId,
    type = MentalModelType.entries.firstOrNull { it.name == type } ?: MentalModelType.DEAL_RISK_MOMENTUM,
    summary = summary,
    keyPoints = keyPointsJoined.toListDelimited(),
    dispositionNote = dispositionNote,
    lastUpdatedLabel = lastUpdatedLabel,
    lastUpdatedMillis = lastUpdatedMillis
)

fun MentalModel.toEntity() = MentalModelEntity(
    id = id,
    dealId = dealId,
    type = type.name,
    summary = summary,
    keyPointsJoined = keyPoints.toJoinedString(),
    dispositionNote = dispositionNote,
    lastUpdatedLabel = lastUpdatedLabel,
    lastUpdatedMillis = lastUpdatedMillis
)

fun DispositionEntity.toDomain() = BankDisposition(
    dealId = dealId,
    skepticism = skepticism,
    literalism = literalism,
    empathy = empathy
)

fun BankDisposition.toEntity() = DispositionEntity(
    dealId = dealId,
    skepticism = skepticism,
    literalism = literalism,
    empathy = empathy
)

fun ActivityEntity.toDomain() = ActivityLogEntry(
    id = id,
    dealId = dealId,
    dealName = dealName,
    type = ActivityType.entries.firstOrNull { it.name == type } ?: ActivityType.MEMORY_RETAINED,
    title = title,
    detail = detail,
    sourceRef = sourceRef,
    timestampMillis = timestampMillis
)

fun ActivityLogEntry.toEntity() = ActivityEntity(
    id = id,
    dealId = dealId,
    dealName = dealName,
    type = type.name,
    title = title,
    detail = detail,
    sourceRef = sourceRef,
    timestampMillis = timestampMillis
)

fun Battlecard.toEntity(): BattlecardEntity {
    val obj = JSONObject().apply {
        put("dealOverview", dealOverview)
        put("stakeholderMap", stakeholderMap)
        put("buyerPriorities", JSONArray(buyerPriorities))
        put("knownObjections", JSONArray(knownObjections))
        put("winningResponses", JSONArray(winningResponses))
        put("competitorIntel", competitorIntel)
        put("pricingStrategy", pricingStrategy)
        put("recommendedAgenda", JSONArray(recommendedAgenda))
        put("talkingPoints", JSONArray(talkingPoints))
        put("risksAndOpenQuestions", JSONArray(risksAndOpenQuestions))
        put("nextActions", JSONArray(nextActions))
        put("evidenceReferences", JSONArray(evidenceReferences))
        put("followUpEmail", followUpEmail)
    }
    return BattlecardEntity(
        id = id,
        dealId = dealId,
        targetStakeholder = targetStakeholder,
        title = title,
        jsonPayload = obj.toString(),
        engineLabel = engineLabel,
        createdAtMillis = createdAtMillis
    )
}

fun BattlecardEntity.toDomain(): Battlecard {
    val obj = JSONObject(jsonPayload)
    fun arr(key: String): List<String> {
        val a = obj.optJSONArray(key) ?: return emptyList()
        return (0 until a.length()).map { a.optString(it) }
    }
    return Battlecard(
        id = id,
        dealId = dealId,
        targetStakeholder = targetStakeholder,
        title = title,
        dealOverview = obj.optString("dealOverview"),
        stakeholderMap = obj.optString("stakeholderMap"),
        buyerPriorities = arr("buyerPriorities"),
        knownObjections = arr("knownObjections"),
        winningResponses = arr("winningResponses"),
        competitorIntel = obj.optString("competitorIntel"),
        pricingStrategy = obj.optString("pricingStrategy"),
        recommendedAgenda = arr("recommendedAgenda"),
        talkingPoints = arr("talkingPoints"),
        risksAndOpenQuestions = arr("risksAndOpenQuestions"),
        nextActions = arr("nextActions"),
        evidenceReferences = arr("evidenceReferences"),
        followUpEmail = obj.optString("followUpEmail"),
        engineLabel = engineLabel,
        createdAtMillis = createdAtMillis
    )
}

fun AgentCollaborationSession.toEntity(): AgentSessionEntity {
    val arr = JSONArray()
    agentOutputs.forEach { step ->
        arr.put(JSONObject().apply {
            put("role", step.role.name)
            put("status", step.status)
            put("handoffMessage", step.handoffMessage)
            put("findings", JSONArray(step.findings))
            put("contextBadges", JSONArray(step.contextBadges))
            put("retrievedEvidence", JSONArray(step.retrievedEvidence))
            put("durationMs", step.durationMs)
        })
    }
    return AgentSessionEntity(
        id = id,
        dealId = dealId,
        focusPrompt = focusPrompt,
        jsonPayload = arr.toString(),
        battlecardId = battlecardId,
        engineLabel = engineLabel,
        createdAtMillis = createdAtMillis
    )
}

fun AgentSessionEntity.toDomain(): AgentCollaborationSession {
    val arr = JSONArray(jsonPayload)
    val steps = (0 until arr.length()).map { idx ->
        val o = arr.getJSONObject(idx)
        fun strList(key: String): List<String> {
            val a = o.optJSONArray(key) ?: return emptyList()
            return (0 until a.length()).map { a.optString(it) }
        }
        AgentStepOutput(
            role = AgentRole.entries.firstOrNull { it.name == o.optString("role") } ?: AgentRole.DEAL_SCOUT,
            status = o.optString("status"),
            handoffMessage = o.optString("handoffMessage"),
            findings = strList("findings"),
            contextBadges = strList("contextBadges"),
            retrievedEvidence = strList("retrievedEvidence"),
            durationMs = o.optLong("durationMs")
        )
    }
    return AgentCollaborationSession(
        id = id,
        dealId = dealId,
        focusPrompt = focusPrompt,
        agentOutputs = steps,
        battlecardId = battlecardId,
        engineLabel = engineLabel,
        createdAtMillis = createdAtMillis
    )
}
