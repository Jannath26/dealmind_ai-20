package com.example.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "deals")
data class DealEntity(
    @PrimaryKey val id: String,
    val bankId: String,
    val companyName: String,
    val productName: String,
    val arrUsd: Int,
    val stage: String,
    val owner: String,
    val nextActivity: String,
    val healthScore: Int,
    val summary: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "stakeholders")
data class StakeholderEntity(
    @PrimaryKey val id: String,
    val dealId: String,
    val name: String,
    val roleTitle: String,
    val influence: String,
    val sentiment: String,
    val prioritiesJoined: String,
    val lastActiveLabel: String
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey val id: String,
    val dealId: String,
    val bankId: String,
    val title: String,
    val sourceType: String,
    val interactionDateLabel: String,
    val timestampMillis: Long,
    val participantsJoined: String,
    val rawTranscript: String,
    val contentHash: String,
    val remoteMemoryId: String?
)

@Entity(tableName = "facts")
data class FactEntity(
    @PrimaryKey val id: String,
    val dealId: String,
    val memoryId: String,
    val category: String,
    val factType: String,
    val content: String,
    val evidenceQuote: String,
    val stakeholderName: String?,
    val competitorName: String?,
    val outcome: String?,
    val timestampMillis: Long
)

@Entity(tableName = "relationships")
data class RelationshipEntity(
    @PrimaryKey val id: String,
    val dealId: String,
    val memoryId: String,
    val sourceEntity: String,
    val sourceType: String,
    val relation: String,
    val targetEntity: String,
    val targetType: String,
    val confidence: Double
)

@Entity(tableName = "observations")
data class ObservationEntity(
    @PrimaryKey val id: String,
    val dealId: String,
    val topicKey: String,
    val title: String,
    val belief: String,
    val proofCount: Int,
    val confidence: Double,
    val evidenceRefsJoined: String,
    val relatedStakeholdersJoined: String,
    val relatedCallsJoined: String,
    val lastUpdatedLabel: String,
    val lastUpdatedMillis: Long
)

@Entity(tableName = "mental_models")
data class MentalModelEntity(
    @PrimaryKey val id: String,
    val dealId: String,
    val type: String,
    val summary: String,
    val keyPointsJoined: String,
    val dispositionNote: String,
    val lastUpdatedLabel: String,
    val lastUpdatedMillis: Long
)

@Entity(tableName = "dispositions")
data class DispositionEntity(
    @PrimaryKey val dealId: String,
    val skepticism: Int,
    val literalism: Int,
    val empathy: Int
)

@Entity(tableName = "battlecards")
data class BattlecardEntity(
    @PrimaryKey val id: String,
    val dealId: String,
    val targetStakeholder: String,
    val title: String,
    val jsonPayload: String,
    val engineLabel: String,
    val createdAtMillis: Long
)

@Entity(tableName = "agent_sessions")
data class AgentSessionEntity(
    @PrimaryKey val id: String,
    val dealId: String,
    val focusPrompt: String,
    val jsonPayload: String,
    val battlecardId: String?,
    val engineLabel: String,
    val createdAtMillis: Long
)

@Entity(tableName = "activity_logs")
data class ActivityEntity(
    @PrimaryKey val id: String,
    val dealId: String,
    val dealName: String,
    val type: String,
    val title: String,
    val detail: String,
    val sourceRef: String?,
    val timestampMillis: Long
)
