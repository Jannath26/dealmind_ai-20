package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DealMindDao {
    @Query("SELECT * FROM deals ORDER BY arrUsd DESC")
    fun observeDeals(): Flow<List<DealEntity>>

    @Query("SELECT * FROM deals WHERE id = :dealId")
    suspend fun getDealById(dealId: String): DealEntity?

    @Query("SELECT COUNT(*) FROM deals")
    suspend fun countDeals(): Int

    @Query("SELECT * FROM stakeholders WHERE dealId = :dealId")
    fun observeStakeholders(dealId: String): Flow<List<StakeholderEntity>>

    @Query("SELECT * FROM stakeholders WHERE dealId = :dealId")
    suspend fun getStakeholders(dealId: String): List<StakeholderEntity>

    @Query("SELECT * FROM memories WHERE dealId = :dealId ORDER BY timestampMillis ASC")
    fun observeMemories(dealId: String): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE dealId = :dealId ORDER BY timestampMillis ASC")
    suspend fun getMemories(dealId: String): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE dealId = :dealId AND contentHash = :hash LIMIT 1")
    suspend fun findMemoryByHash(dealId: String, hash: String): MemoryEntity?

    @Query("SELECT * FROM facts WHERE dealId = :dealId ORDER BY timestampMillis DESC")
    fun observeFacts(dealId: String): Flow<List<FactEntity>>

    @Query("SELECT * FROM facts WHERE dealId = :dealId ORDER BY timestampMillis ASC")
    suspend fun getFacts(dealId: String): List<FactEntity>

    @Query("SELECT * FROM relationships WHERE dealId = :dealId")
    fun observeRelationships(dealId: String): Flow<List<RelationshipEntity>>

    @Query("SELECT * FROM relationships WHERE dealId = :dealId")
    suspend fun getRelationships(dealId: String): List<RelationshipEntity>

    @Query("SELECT * FROM observations WHERE dealId = :dealId ORDER BY proofCount DESC, lastUpdatedMillis DESC")
    fun observeObservations(dealId: String): Flow<List<ObservationEntity>>

    @Query("SELECT * FROM observations WHERE dealId = :dealId ORDER BY proofCount DESC, lastUpdatedMillis DESC")
    suspend fun getObservations(dealId: String): List<ObservationEntity>

    @Query("SELECT * FROM mental_models WHERE dealId = :dealId")
    fun observeMentalModels(dealId: String): Flow<List<MentalModelEntity>>

    @Query("SELECT * FROM mental_models WHERE dealId = :dealId")
    suspend fun getMentalModels(dealId: String): List<MentalModelEntity>

    @Query("SELECT * FROM dispositions WHERE dealId = :dealId")
    fun observeDisposition(dealId: String): Flow<DispositionEntity?>

    @Query("SELECT * FROM dispositions WHERE dealId = :dealId")
    suspend fun getDisposition(dealId: String): DispositionEntity?

    @Query("SELECT * FROM battlecards ORDER BY createdAtMillis DESC")
    fun observeAllBattlecards(): Flow<List<BattlecardEntity>>

    @Query("SELECT * FROM battlecards WHERE dealId = :dealId ORDER BY createdAtMillis DESC")
    suspend fun getBattlecards(dealId: String): List<BattlecardEntity>

    @Query("SELECT * FROM agent_sessions WHERE dealId = :dealId ORDER BY createdAtMillis DESC")
    fun observeAgentSessions(dealId: String): Flow<List<AgentSessionEntity>>

    @Query("SELECT * FROM activity_logs ORDER BY timestampMillis DESC")
    fun observeAllActivities(): Flow<List<ActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeals(items: List<DealEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeal(item: DealEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStakeholders(items: List<StakeholderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemories(items: List<MemoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(item: MemoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFacts(items: List<FactEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelationships(items: List<RelationshipEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertObservations(items: List<ObservationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertObservation(item: ObservationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMentalModels(items: List<MentalModelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDispositions(items: List<DispositionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDisposition(item: DispositionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBattlecard(item: BattlecardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBattlecards(items: List<BattlecardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAgentSession(item: AgentSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(item: ActivityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivities(items: List<ActivityEntity>)

    @Query("DELETE FROM deals")
    suspend fun clearDeals()

    @Query("DELETE FROM stakeholders")
    suspend fun clearStakeholders()

    @Query("DELETE FROM memories")
    suspend fun clearMemories()

    @Query("DELETE FROM facts")
    suspend fun clearFacts()

    @Query("DELETE FROM relationships")
    suspend fun clearRelationships()

    @Query("DELETE FROM observations")
    suspend fun clearObservations()

    @Query("DELETE FROM mental_models")
    suspend fun clearMentalModels()

    @Query("DELETE FROM dispositions")
    suspend fun clearDispositions()

    @Query("DELETE FROM battlecards")
    suspend fun clearBattlecards()

    @Query("DELETE FROM agent_sessions")
    suspend fun clearAgentSessions()

    @Query("DELETE FROM activity_logs")
    suspend fun clearActivities()

    @Transaction
    suspend fun clearAllDemoData() {
        clearDeals()
        clearStakeholders()
        clearMemories()
        clearFacts()
        clearRelationships()
        clearObservations()
        clearMentalModels()
        clearDispositions()
        clearBattlecards()
        clearAgentSessions()
        clearActivities()
    }
}
