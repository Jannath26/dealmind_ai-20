package com.example.data.hindsight

import com.example.domain.model.*

data class RetainRequest(
    val dealId: String,
    val bankId: String,
    val title: String,
    val sourceType: SourceType,
    val interactionDateLabel: String,
    val participants: List<String>,
    val content: String,
    val timestampMillis: Long
)

data class RetainResult(
    val memory: InteractionMemory,
    val wasDuplicate: Boolean,
    val extractedFacts: List<ExtractedFact>,
    val extractedRelationships: List<EntityRelationship>,
    val updatedObservations: List<ConsolidatedObservation>,
    val updatedMentalModels: List<MentalModel>,
    val steps: List<IngestionStepResult>,
    val remoteSynced: Boolean,
    val remoteStatusNote: String? = null
)

data class RecallResult(
    val memories: List<InteractionMemory>,
    val facts: List<ExtractedFact>,
    val observations: List<ConsolidatedObservation>,
    val retrievalSummary: String,
    val engineLabel: String,
    val durationMs: Long
)

data class ReflectResult(
    val mentalModels: List<MentalModel>,
    val summary: String,
    val engineLabel: String,
    val durationMs: Long
)

data class ConnectionTestResult(
    val success: Boolean,
    val status: ConnectionStatus,
    val message: String,
    val latencyMs: Long
)

interface HindsightAdapter {
    suspend fun testConnection(
        engineType: EngineType,
        apiUrl: String,
        bankId: String,
        token: String
    ): ConnectionTestResult

    suspend fun retainRemoteMemory(
        apiUrl: String,
        bankId: String,
        token: String,
        request: RetainRequest
    ): Result<String?>

    suspend fun recallRemote(
        apiUrl: String,
        bankId: String,
        token: String,
        query: String,
        limit: Int = 6
    ): Result<List<String>>

    suspend fun reflectRemote(
        apiUrl: String,
        bankId: String,
        token: String,
        query: String,
        disposition: BankDisposition
    ): Result<String>

    suspend fun fetchRemoteObservations(
        apiUrl: String,
        bankId: String,
        token: String
    ): Result<List<Pair<String, Int>>>
}
