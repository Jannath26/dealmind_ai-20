package com.example.data.repository

import com.example.data.ai.AiReasoningEngine
import com.example.data.export.ExportService
import com.example.data.hindsight.*
import com.example.data.local.db.*
import com.example.data.preferences.SessionSettingsStore
import com.example.data.seed.SeedDataGenerator
import com.example.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

class DealMindRepository(
    private val dao: DealMindDao,
    private val localEngine: LocalHindsightEngine,
    private val remoteClient: HindsightAdapter,
    private val settingsStore: SessionSettingsStore,
    private val aiEngine: AiReasoningEngine
) {
    val dealsFlow: Flow<List<Deal>> = dao.observeDeals().map { list -> list.map { it.toDomain() } }
    val allBattlecardsFlow: Flow<List<Battlecard>> = dao.observeAllBattlecards().map { list -> list.map { it.toDomain() } }
    val allActivitiesFlow: Flow<List<ActivityLogEntry>> = dao.observeAllActivities().map { list -> list.map { it.toDomain() } }
    val settingsFlow: Flow<HindsightSettings> = settingsStore.settingsFlow
    val activeDealIdFlow: Flow<String> = settingsStore.activeDealIdFlow
    val sessionTokenFlow = settingsStore.sessionHindsightToken

    val aiEngineNotice: String get() = aiEngine.engineNotice

    fun observeStakeholders(dealId: String): Flow<List<Stakeholder>> =
        dao.observeStakeholders(dealId).map { it.map { e -> e.toDomain() } }

    fun observeMemories(dealId: String): Flow<List<InteractionMemory>> =
        dao.observeMemories(dealId).map { it.map { e -> e.toDomain() } }

    fun observeFacts(dealId: String): Flow<List<ExtractedFact>> =
        dao.observeFacts(dealId).map { it.map { e -> e.toDomain() } }

    fun observeRelationships(dealId: String): Flow<List<EntityRelationship>> =
        dao.observeRelationships(dealId).map { it.map { e -> e.toDomain() } }

    fun observeObservations(dealId: String): Flow<List<ConsolidatedObservation>> =
        dao.observeObservations(dealId).map { it.map { e -> e.toDomain() } }

    fun observeMentalModels(dealId: String): Flow<List<MentalModel>> =
        dao.observeMentalModels(dealId).map { it.map { e -> e.toDomain() } }

    fun observeDisposition(dealId: String): Flow<BankDisposition> =
        dao.observeDisposition(dealId).map { it?.toDomain() ?: BankDisposition(dealId) }

    fun observeAgentSessions(dealId: String): Flow<List<AgentCollaborationSession>> =
        dao.observeAgentSessions(dealId).map { it.map { e -> e.toDomain() } }

    suspend fun ensureSeeded() {
        if (dao.countDeals() == 0) {
            seedInternal()
        }
    }

    suspend fun resetDemoData() {
        dao.clearAllDemoData()
        seedInternal()
        settingsStore.setActiveDealId(SeedDataGenerator.ACME_DEAL_ID)
    }

    private suspend fun seedInternal() {
        val bundle = SeedDataGenerator.buildInitialSeed()
        dao.insertDeals(bundle.deals.map { it.toEntity() })
        dao.insertStakeholders(bundle.stakeholders.map { it.toEntity() })
        dao.insertMemories(bundle.memories.map { it.toEntity() })
        dao.insertFacts(bundle.facts.map { it.toEntity() })
        dao.insertRelationships(bundle.relationships.map { it.toEntity() })
        dao.insertObservations(bundle.observations.map { it.toEntity() })
        dao.insertMentalModels(bundle.mentalModels.map { it.toEntity() })
        dao.insertDispositions(bundle.dispositions.map { it.toEntity() })
        dao.insertActivities(bundle.activities.map { it.toEntity() })
    }

    suspend fun setActiveDealId(dealId: String) {
        settingsStore.setActiveDealId(dealId)
    }

    suspend fun saveSettings(
        engineType: EngineType,
        apiUrl: String,
        bankIdOverride: String,
        token: String,
        darkMode: Boolean
    ) {
        settingsStore.setSessionToken(token)
        settingsStore.savePreferences(engineType, apiUrl, bankIdOverride, darkMode)
        val activeDeal = dao.getDealById(settingsStore.activeDealIdFlow.first())?.toDomain()
        if (activeDeal != null) {
            dao.insertActivity(
                ActivityLogEntry(
                    id = "act_${UUID.randomUUID().toString().take(8)}",
                    dealId = activeDeal.id,
                    dealName = activeDeal.companyName,
                    type = ActivityType.CONFIG_CHANGED,
                    title = "Engine set to ${engineType.label}",
                    detail = "API URL: ${apiUrl.trim()} | Token stored in session memory only.",
                    sourceRef = "Settings",
                    timestampMillis = System.currentTimeMillis()
                ).toEntity()
            )
        }
    }

    suspend fun clearSessionKeys() {
        settingsStore.clearSessionKeys()
    }

    suspend fun setDarkMode(enabled: Boolean) {
        settingsStore.setDarkMode(enabled)
    }

    suspend fun testConnection(
        engineType: EngineType,
        apiUrl: String,
        bankId: String,
        token: String
    ): ConnectionTestResult {
        val res = remoteClient.testConnection(engineType, apiUrl, bankId, token)
        settingsStore.updateConnectionResult(res.status, res.message)
        return res
    }

    suspend fun ingestTranscript(
        dealId: String,
        title: String,
        sourceType: SourceType,
        interactionDateLabel: String,
        participantsCsv: String,
        transcript: String
    ): RetainResult {
        val deal = dao.getDealById(dealId)?.toDomain()
            ?: throw IllegalArgumentException("Selected deal was not found.")
        val cleanContent = ExportService.sanitizePlainText(transcript)
        if (cleanContent.length < 20) {
            throw IllegalArgumentException("Transcript is too short. Please provide at least 20 characters.")
        }
        val settings = settingsFlow.first()
        val effectiveBankId = settings.bankIdOverride.ifBlank { deal.bankId }
        val participants = participantsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
            .ifEmpty { listOf(deal.owner) }

        val req = RetainRequest(
            dealId = deal.id,
            bankId = effectiveBankId,
            title = ExportService.sanitizePlainText(title).ifBlank { "Interaction ${dao.getMemories(deal.id).size + 1}" },
            sourceType = sourceType,
            interactionDateLabel = ExportService.sanitizePlainText(interactionDateLabel).ifBlank { "Today" },
            participants = participants,
            content = cleanContent,
            timestampMillis = System.currentTimeMillis()
        )

        var remoteMemoryId: String? = null
        var remoteSynced = false
        var remoteNote: String? = null

        if (settings.engineType != EngineType.LOCAL_DEMO) {
            val token = sessionTokenFlow.first()
            val remoteRes = remoteClient.retainRemoteMemory(
                apiUrl = settings.apiUrl,
                bankId = effectiveBankId,
                token = token,
                request = req
            )
            remoteRes.fold(
                onSuccess = { id ->
                    remoteMemoryId = id
                    remoteSynced = true
                    remoteNote = "Synced to ${settings.engineType.label} bank '$effectiveBankId'."
                    settingsStore.updateConnectionResult(ConnectionStatus.CONNECTED, remoteNote!!)
                },
                onFailure = { err ->
                    remoteSynced = false
                    remoteNote = "Remote Retain unavailable (${err.message}); preserved locally in Room without data loss."
                    settingsStore.updateConnectionResult(ConnectionStatus.ERROR, remoteNote!!)
                }
            )
        }

        return localEngine.retainAndProcess(
            request = req,
            remoteMemoryId = remoteMemoryId,
            remoteSynced = remoteSynced,
            remoteStatusNote = remoteNote
        )
    }

    suspend fun runBeforeAfterComparison(dealId: String, question: String): ComparisonPanelResult {
        val cleanQ = ExportService.sanitizePlainText(question)
        if (cleanQ.isBlank()) throw IllegalArgumentException("Please enter a question.")
        val deal = dao.getDealById(dealId)?.toDomain() ?: throw IllegalArgumentException("Deal not found.")
        val stakeholders = dao.getStakeholders(dealId).map { it.toDomain() }
        val disposition = dao.getDisposition(dealId)?.toDomain() ?: BankDisposition(dealId)
        val settings = settingsFlow.first()
        val effectiveBankId = settings.bankIdOverride.ifBlank { deal.bankId }

        val recall = localEngine.recall(
            dealId = dealId,
            query = cleanQ,
            disposition = disposition,
            engineLabel = settings.engineType.badge
        )

        var remoteReflection: String? = null
        if (settings.engineType != EngineType.LOCAL_DEMO) {
            val token = sessionTokenFlow.first()
            remoteClient.reflectRemote(
                apiUrl = settings.apiUrl,
                bankId = effectiveBankId,
                token = token,
                query = cleanQ,
                disposition = disposition
            ).onSuccess { text ->
                if (text.isNotBlank()) remoteReflection = text
            }
        }

        return aiEngine.compareStatelessVsMemory(
            question = cleanQ,
            deal = deal,
            stakeholders = stakeholders,
            recall = recall,
            disposition = disposition,
            remoteReflections = remoteReflection
        )
    }

    suspend fun updateBankDisposition(dealId: String, skepticism: Int, literalism: Int, empathy: Int): List<MentalModel> {
        val disposition = BankDisposition(
            dealId = dealId,
            skepticism = skepticism.coerceIn(1, 5),
            literalism = literalism.coerceIn(1, 5),
            empathy = empathy.coerceIn(1, 5)
        )
        return localEngine.reflectAndRefreshModels(dealId, disposition)
    }

    suspend fun runDealScout(dealId: String, focusPrompt: String): Pair<RecallResult, AgentStepOutput> {
        val deal = dao.getDealById(dealId)?.toDomain() ?: throw IllegalArgumentException("Deal not found.")
        val stakeholders = dao.getStakeholders(dealId).map { it.toDomain() }
        val disposition = dao.getDisposition(dealId)?.toDomain() ?: BankDisposition(dealId)
        val settings = settingsFlow.first()
        val recall = localEngine.recall(dealId, focusPrompt, disposition, settings.engineType.badge)
        val output = aiEngine.runDealScoutAgent(deal, stakeholders, recall, disposition, focusPrompt)
        return recall to output
    }

    suspend fun runObjectionStrategist(
        dealId: String,
        recall: RecallResult,
        scoutOutput: AgentStepOutput
    ): AgentStepOutput {
        val deal = dao.getDealById(dealId)?.toDomain() ?: throw IllegalArgumentException("Deal not found.")
        val disposition = dao.getDisposition(dealId)?.toDomain() ?: BankDisposition(dealId)
        return aiEngine.runObjectionStrategistAgent(deal, recall, disposition, scoutOutput)
    }

    suspend fun runCloserBriefAndSave(
        dealId: String,
        focusPrompt: String,
        targetStakeholder: String,
        recall: RecallResult,
        scoutOutput: AgentStepOutput,
        strategistOutput: AgentStepOutput
    ): Pair<AgentStepOutput, Battlecard> {
        val deal = dao.getDealById(dealId)?.toDomain() ?: throw IllegalArgumentException("Deal not found.")
        val stakeholders = dao.getStakeholders(dealId).map { it.toDomain() }
        val disposition = dao.getDisposition(dealId)?.toDomain() ?: BankDisposition(dealId)
        val settings = settingsFlow.first()

        val (closerOutput, battlecard) = aiEngine.runCloserBriefAgent(
            deal = deal,
            stakeholders = stakeholders,
            recall = recall,
            disposition = disposition,
            scoutOutput = scoutOutput,
            strategistOutput = strategistOutput,
            targetStakeholder = targetStakeholder,
            engineLabel = settings.engineType.badge
        )

        dao.insertBattlecard(battlecard.toEntity())
        val session = AgentCollaborationSession(
            id = "sess_${UUID.randomUUID().toString().take(8)}",
            dealId = dealId,
            focusPrompt = focusPrompt,
            agentOutputs = listOf(scoutOutput, strategistOutput, closerOutput),
            battlecardId = battlecard.id,
            engineLabel = settings.engineType.badge,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.insertAgentSession(session.toEntity())
        dao.insertActivities(
            listOf(
                ActivityLogEntry(
                    id = "act_${UUID.randomUUID().toString().take(8)}",
                    dealId = deal.id,
                    dealName = deal.companyName,
                    type = ActivityType.AGENT_COLLABORATION,
                    title = "3-Agent Collaboration Completed",
                    detail = "Deal Scout -> Objection Strategist -> Closer Brief synthesized intel for ${targetStakeholder.ifBlank { "Buying Committee" }}.",
                    sourceRef = "Agent Room",
                    timestampMillis = System.currentTimeMillis()
                ),
                ActivityLogEntry(
                    id = "act_${UUID.randomUUID().toString().take(8)}",
                    dealId = deal.id,
                    dealName = deal.companyName,
                    type = ActivityType.BATTLECARD_GENERATED,
                    title = "Generated ${battlecard.title}",
                    detail = "Saved 12-section battlecard with ${battlecard.evidenceReferences.size} verified evidence citations.",
                    sourceRef = battlecard.title,
                    timestampMillis = System.currentTimeMillis() + 1
                )
            ).map { it.toEntity() }
        )

        return closerOutput to battlecard
    }

    suspend fun saveEditedBattlecard(card: Battlecard) {
        dao.insertBattlecard(card.toEntity())
    }

    suspend fun generateFollowUpEmail(dealId: String, targetStakeholder: String): String {
        val deal = dao.getDealById(dealId)?.toDomain() ?: return ""
        val stakeholders = dao.getStakeholders(dealId).map { it.toDomain() }
        val observations = dao.getObservations(dealId).map { it.toDomain() }
        return aiEngine.generateFollowUpEmail(deal, stakeholders, observations, targetStakeholder)
    }

    suspend fun exportDealMemoryJson(dealId: String): String {
        val deal = dao.getDealById(dealId)?.toDomain() ?: throw IllegalArgumentException("Deal not found.")
        val stakeholders = dao.getStakeholders(dealId).map { it.toDomain() }
        val memories = dao.getMemories(dealId).map { it.toDomain() }
        val facts = dao.getFacts(dealId).map { it.toDomain() }
        val relationships = dao.getRelationships(dealId).map { it.toDomain() }
        val observations = dao.getObservations(dealId).map { it.toDomain() }
        val models = dao.getMentalModels(dealId).map { it.toDomain() }
        val disposition = dao.getDisposition(dealId)?.toDomain() ?: BankDisposition(dealId)

        return ExportService.exportDealMemoryBankJson(
            deal = deal,
            stakeholders = stakeholders,
            memories = memories,
            facts = facts,
            relationships = relationships,
            observations = observations,
            mentalModels = models,
            disposition = disposition
        )
    }
}
