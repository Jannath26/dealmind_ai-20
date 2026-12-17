package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DealEntity::class,
        StakeholderEntity::class,
        MemoryEntity::class,
        FactEntity::class,
        RelationshipEntity::class,
        ObservationEntity::class,
        MentalModelEntity::class,
        DispositionEntity::class,
        BattlecardEntity::class,
        AgentSessionEntity::class,
        ActivityEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DealMindDatabase : RoomDatabase() {
    abstract fun dealMindDao(): DealMindDao

    companion object {
        @Volatile
        private var INSTANCE: DealMindDatabase? = null

        fun getInstance(context: Context): DealMindDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DealMindDatabase::class.java,
                    "dealmind_memory.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
