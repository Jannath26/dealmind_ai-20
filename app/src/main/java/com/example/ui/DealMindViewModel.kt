package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.LocalDealMindReasoningEngine
import com.example.data.export.ExportService
import com.example.data.hindsight.*
import com.example.data.local.db.DealMindDatabase
import com.example.data.preferences.SessionSettingsStore
import com.example.data.repository.DealMindRepository
import com.example.data.seed.SeedDataGenerator
import com.example.domain.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppSection(val label: String, val shortLabel: String) {
    COMMAND_CENTER("Command Center", "Command"),
    PIPELINE("Deal Pipeline", "Pipeline"),
    INGEST("Ingest & Retain", "Ingest"),
    MEMORY_EXPLORER("Memory Explorer", "Memory"),
    AGENT_ROOM("Agent Collaboration", "Agents"),
    BATTLECARDS("Battlecards", "Cards"),
    ACTIVITY("Activity & History", "Activity")
}

data class AgentRoomUiState(
    val isRunning: Boolean = false,
    val activeStepIndex: Int = -1,
    val focusPrompt: String = "Prepare Call #5 Live Demo closing strategy addressing pricing & security",
    val targetStakeholder: String = "Full Buying Committee",
    val scoutOutput: AgentStepOutput? = null,
    val strategistOutput: AgentStepOutput? = null,
    val closerOutput: AgentStepOutput? = null,
    val generatedBattlecard: Battlecard? = null,
    val errorMessage: String? = null
)

data class IngestUiState(
    val dealId: String = SeedDataGenerator.ACME_DEAL_ID,
    val title: String = "",
    val sourceType: SourceType = SourceType.CALL_TRANSCRIPT,
    val interactionDate: String = "Today",
    val participants: String = "",
    val transcript: String = "",
    val isProcessing: Boolean = false,
    val steps: List<IngestionStepResult> = emptyList(),
    val lastResult: RetainResult? = null,
    val errorMessage: String? = null
)

data class ComparisonUiState(
    val question: String = SeedDataGenerator.PRELOADED_COMMAND_CENTER_QUESTIONS.first(),
    val isLoading: Boolean = false,
    val result: ComparisonPanelResult? = null,
    val errorMessage: String? = null
)

class DealMindViewModel(application: Application) : AndroidViewModel(application) {

    private val database = DealMindDatabase.getInstance(application)
    private val settingsStore = SessionSettingsStore(application)
    private val localEngine = LocalHindsightEngine(database.dealMindDao())
    private val remoteClient = RemoteHindsightClient()
    private val aiEngine = LocalDealMindReasoningEngine()

    val repository = DealMindRepository(
        dao = database.dealMindDao(),
        localEngine = localEngine,
        remoteClient = remoteClient,
        settingsStore = settingsStore,
        aiEngine = aiEngine
    )

    val aiNotice: String = repository.aiEngineNotice

    val deals: StateFlow<List<Deal>> = repository.dealsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeDealId: StateFlow<String> = repository.activeDealIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SeedDataGenerator.ACME_DEAL_ID)

    val activeDeal: StateFlow<Deal?> = combine(deals, activeDealId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val settings: StateFlow<HindsightSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HindsightSettings())

    val sessionToken: StateFlow<String> = repository.sessionTokenFlow

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val stakeholders: StateFlow<List<Stakeholder>> = activeDealId.flatMapLatest { id ->
        repository.observeStakeholders(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val memories: StateFlow<List<InteractionMemory>> = activeDealId.flatMapLatest { id ->
        repository.observeMemories(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val facts: StateFlow<List<ExtractedFact>> = activeDealId.flatMapLatest { id ->
        repository.observeFacts(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val relationships: StateFlow<List<EntityRelationship>> = activeDealId.flatMapLatest { id ->
        repository.observeRelationships(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val observations: StateFlow<List<ConsolidatedObservation>> = activeDealId.flatMapLatest { id ->
        repository.observeObservations(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val mentalModels: StateFlow<List<MentalModel>> = activeDealId.flatMapLatest { id ->
        repository.observeMentalModels(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val disposition: StateFlow<BankDisposition> = activeDealId.flatMapLatest { id ->
        repository.observeDisposition(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BankDisposition(SeedDataGenerator.ACME_DEAL_ID))

    val allBattlecards: StateFlow<List<Battlecard>> = repository.allBattlecardsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allActivities: StateFlow<List<ActivityLogEntry>> = repository.allActivitiesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val agentSessions: StateFlow<List<AgentCollaborationSession>> = activeDealId.flatMapLatest { id ->
        repository.observeAgentSessions(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentSection = MutableStateFlow(AppSection.COMMAND_CENTER)
    val currentSection: StateFlow<AppSection> = _currentSection.asStateFlow()

    private val _comparisonState = MutableStateFlow(ComparisonUiState())
    val comparisonState: StateFlow<ComparisonUiState> = _comparisonState.asStateFlow()

    private val _ingestState = MutableStateFlow(IngestUiState())
    val ingestState: StateFlow<IngestUiState> = _ingestState.asStateFlow()

    private val _agentRoomState = MutableStateFlow(AgentRoomUiState())
    val agentRoomState: StateFlow<AgentRoomUiState> = _agentRoomState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            runComparison(SeedDataGenerator.PRELOADED_COMMAND_CENTER_QUESTIONS.first())
        }
    }

    fun navigateTo(section: AppSection) {
        _currentSection.value = section
    }

    fun selectDeal(dealId: String) {
        viewModelScope.launch {
            repository.setActiveDealId(dealId)
            _ingestState.update { it.copy(dealId = dealId) }
            val currentQ = _comparisonState.value.question.ifBlank {
                SeedDataGenerator.PRELOADED_COMMAND_CENTER_QUESTIONS.first()
            }
            runComparison(currentQ, explicitDealId = dealId)
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    fun updateComparisonQuestion(q: String) {
        _comparisonState.update { it.copy(question = q) }
    }

    fun runComparison(question: String = _comparisonState.value.question, explicitDealId: String? = null) {
        viewModelScope.launch {
            val targetDealId = explicitDealId ?: activeDealId.value
            _comparisonState.update { it.copy(question = question, isLoading = true, errorMessage = null) }
            try {
                delay(180)
                val res = repository.runBeforeAfterComparison(targetDealId, question)
                _comparisonState.update { it.copy(isLoading = false, result = res) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _comparisonState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Comparison failed.") }
            }
        }
    }

    fun updateIngestFields(
        dealId: String = _ingestState.value.dealId,
        title: String = _ingestState.value.title,
        sourceType: SourceType = _ingestState.value.sourceType,
        interactionDate: String = _ingestState.value.interactionDate,
        participants: String = _ingestState.value.participants,
        transcript: String = _ingestState.value.transcript
    ) {
        _ingestState.update {
            it.copy(
                dealId = dealId,
                title = title,
                sourceType = sourceType,
                interactionDate = interactionDate,
                participants = participants,
                transcript = transcript,
                errorMessage = null
            )
        }
    }

    fun loadSampleCall5() {
        viewModelScope.launch {
            repository.setActiveDealId(SeedDataGenerator.ACME_DEAL_ID)
            _ingestState.update {
                it.copy(
                    dealId = SeedDataGenerator.ACME_DEAL_ID,
                    title = SeedDataGenerator.SAMPLE_CALL_5_TITLE,
                    sourceType = SourceType.CALL_TRANSCRIPT,
                    interactionDate = SeedDataGenerator.SAMPLE_CALL_5_DATE,
                    participants = SeedDataGenerator.SAMPLE_CALL_5_PARTICIPANTS,
                    transcript = SeedDataGenerator.SAMPLE_CALL_5_TRANSCRIPT,
                    steps = emptyList(),
                    lastResult = null,
                    errorMessage = null
                )
            }
            _toastMessage.value = "Loaded Acme Corp Sample Call #5 transcript."
        }
    }

    fun retainAndLearn() {
        val st = _ingestState.value
        if (st.isProcessing) return
        viewModelScope.launch {
            _ingestState.update {
                it.copy(
                    isProcessing = true,
                    errorMessage = null,
                    steps = listOf(
                        IngestionStepResult(1, "RETAIN", StepStatus.RUNNING, "Storing interaction in isolated memory bank..."),
                        IngestionStepResult(2, "WORLD FACT EXTRACTION", StepStatus.PENDING, "Waiting..."),
                        IngestionStepResult(3, "EXPERIENCE FACT EXTRACTION", StepStatus.PENDING, "Waiting..."),
                        IngestionStepResult(4, "ENTITY & RELATIONSHIP EXTRACTION", StepStatus.PENDING, "Waiting..."),
                        IngestionStepResult(5, "OBSERVATION CONSOLIDATION", StepStatus.PENDING, "Waiting..."),
                        IngestionStepResult(6, "MENTAL MODEL UPDATE", StepStatus.PENDING, "Waiting...")
                    )
                )
            }
            try {
                delay(220)
                val result = repository.ingestTranscript(
                    dealId = st.dealId,
                    title = st.title,
                    sourceType = st.sourceType,
                    interactionDateLabel = st.interactionDate,
                    participantsCsv = st.participants,
                    transcript = st.transcript
                )
                // Reveal each step cleanly for judge clarity
                val progressive = result.steps.toMutableList()
                for (i in progressive.indices) {
                    val currentSnapshot = progressive.mapIndexed { idx, step ->
                        when {
                            idx < i -> step
                            idx == i -> step
                            else -> step.copy(status = StepStatus.PENDING, detail = "Processing...")
                        }
                    }
                    _ingestState.update { it.copy(steps = currentSnapshot) }
                    delay(140)
                }
                _ingestState.update {
                    it.copy(
                        isProcessing = false,
                        steps = result.steps,
                        lastResult = result
                    )
                }
                _toastMessage.value = if (result.wasDuplicate) {
                    "Duplicate transcript detected — preserved existing memory."
                } else {
                    "Retained & consolidated ${result.extractedFacts.size} facts; mental models refreshed."
                }
                // Refresh comparison arena so right-side panel reflects new memory immediately
                runComparison(_comparisonState.value.question, explicitDealId = st.dealId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ingestState.update {
                    it.copy(
                        isProcessing = false,
                        errorMessage = e.localizedMessage ?: "Ingestion failed.",
                        steps = listOf(
                            IngestionStepResult(1, "RETAIN", StepStatus.FAILED, e.localizedMessage ?: "Failed to retain memory.")
                        )
                    )
                }
            }
        }
    }

    fun updateDisposition(skepticism: Int, literalism: Int, empathy: Int) {
        viewModelScope.launch {
            repository.updateBankDisposition(activeDealId.value, skepticism, literalism, empathy)
            runComparison(_comparisonState.value.question)
        }
    }

    fun updateAgentFocus(prompt: String, targetStakeholder: String) {
        _agentRoomState.update { it.copy(focusPrompt = prompt, targetStakeholder = targetStakeholder) }
    }

    fun runMultiAgentCollaboration(
        customFocus: String? = null,
        customTarget: String? = null,
        navigateToAgents: Boolean = false
    ) {
        if (_agentRoomState.value.isRunning) return
        if (navigateToAgents) {
            _currentSection.value = AppSection.AGENT_ROOM
        }
        viewModelScope.launch {
            val dealId = activeDealId.value
            val focus = customFocus ?: _agentRoomState.value.focusPrompt
            val target = customTarget ?: _agentRoomState.value.targetStakeholder

            _agentRoomState.update {
                it.copy(
                    isRunning = true,
                    activeStepIndex = 0,
                    focusPrompt = focus,
                    targetStakeholder = target,
                    scoutOutput = null,
                    strategistOutput = null,
                    closerOutput = null,
                    generatedBattlecard = null,
                    errorMessage = null
                )
            }

            try {
                delay(240)
                val (recall, scout) = repository.runDealScout(dealId, focus)
                _agentRoomState.update { it.copy(activeStepIndex = 1, scoutOutput = scout) }

                delay(280)
                val strategist = repository.runObjectionStrategist(dealId, recall, scout)
                _agentRoomState.update { it.copy(activeStepIndex = 2, strategistOutput = strategist) }

                delay(300)
                val (closer, card) = repository.runCloserBriefAndSave(
                    dealId = dealId,
                    focusPrompt = focus,
                    targetStakeholder = target,
                    recall = recall,
                    scoutOutput = scout,
                    strategistOutput = strategist
                )
                _agentRoomState.update {
                    it.copy(
                        isRunning = false,
                        activeStepIndex = 3,
                        closerOutput = closer,
                        generatedBattlecard = card
                    )
                }
                _toastMessage.value = "3-Agent Collaboration complete! Battlecard saved."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _agentRoomState.update {
                    it.copy(
                        isRunning = false,
                        errorMessage = e.localizedMessage ?: "Agent collaboration failed."
                    )
                }
            }
        }
    }

    fun generateBattlecardForDeal(dealId: String, targetStakeholder: String) {
        viewModelScope.launch {
            repository.setActiveDealId(dealId)
            val focus = "Generate executive battlecard for $targetStakeholder"
            val (recall, scout) = repository.runDealScout(dealId, focus)
            val strategist = repository.runObjectionStrategist(dealId, recall, scout)
            val (_, card) = repository.runCloserBriefAndSave(
                dealId = dealId,
                focusPrompt = focus,
                targetStakeholder = targetStakeholder,
                recall = recall,
                scoutOutput = scout,
                strategistOutput = strategist
            )
            _toastMessage.value = "Generated battlecard: ${card.title}"
        }
    }

    fun saveBattlecardEdit(card: Battlecard) {
        viewModelScope.launch {
            repository.saveEditedBattlecard(card)
            _toastMessage.value = "Battlecard changes saved."
        }
    }

    suspend fun generateFollowUpEmail(dealId: String, targetStakeholder: String): String {
        return repository.generateFollowUpEmail(dealId, targetStakeholder)
    }

    suspend fun exportActiveDealJson(): String {
        return repository.exportDealMemoryJson(activeDealId.value)
    }

    fun formatBattlecardMarkdown(card: Battlecard): String = ExportService.formatBattlecardMarkdown(card)

    fun saveSettings(
        engineType: EngineType,
        apiUrl: String,
        bankIdOverride: String,
        token: String,
        darkMode: Boolean
    ) {
        viewModelScope.launch {
            repository.saveSettings(engineType, apiUrl, bankIdOverride, token, darkMode)
            _toastMessage.value = "Saved ${engineType.label} settings."
        }
    }

    fun clearKeys() {
        viewModelScope.launch {
            repository.clearSessionKeys()
            _toastMessage.value = "Cleared session credentials."
        }
    }

    fun testConnection(engineType: EngineType, apiUrl: String, bankId: String, token: String) {
        viewModelScope.launch {
            _isTestingConnection.value = true
            val effectiveBank = bankId.ifBlank { activeDeal.value?.bankId ?: "acme-corp-enterprise" }
            val result = repository.testConnection(engineType, apiUrl, effectiveBank, token)
            _isTestingConnection.value = false
            _toastMessage.value = result.message
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.resetDemoData()
            _ingestState.value = IngestUiState()
            _agentRoomState.value = AgentRoomUiState()
            _comparisonState.update { it.copy(question = SeedDataGenerator.PRELOADED_COMMAND_CENTER_QUESTIONS.first()) }
            runComparison(SeedDataGenerator.PRELOADED_COMMAND_CENTER_QUESTIONS.first(), explicitDealId = SeedDataGenerator.ACME_DEAL_ID)
            _toastMessage.value = "Demo data reset to original 3 enterprise deals (API config preserved)."
        }
    }
}
