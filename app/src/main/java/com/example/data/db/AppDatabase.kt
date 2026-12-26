package com.example.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RelationshipDao {

    // Profiles
    @Query("SELECT * FROM profiles WHERE id = :id")
    fun getProfileFlow(id: Int): Flow<UserProfile?>

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun getProfileDirect(id: Int): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: UserProfile)

    // Game level progresses
    @Query("SELECT * FROM game_level_progress")
    fun getAllGameProgressesFlow(): Flow<List<GameLevelProgress>>

    @Query("SELECT * FROM game_level_progress")
    suspend fun getAllGameProgressesDirect(): List<GameLevelProgress>

    @Query("SELECT * FROM game_level_progress WHERE gameTitle = :gameTitle")
    fun getGameProgressFlow(gameTitle: String): Flow<GameLevelProgress?>

    @Query("SELECT * FROM game_level_progress WHERE gameTitle = :gameTitle")
    suspend fun getGameProgressDirect(gameTitle: String): GameLevelProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGameProgress(progress: GameLevelProgress)

    // Game History
    @Query("SELECT * FROM game_history ORDER BY timestamp DESC")
    fun getAllGameHistoryFlow(): Flow<List<GameHistory>>

    @Query("SELECT * FROM game_history ORDER BY timestamp DESC")
    suspend fun getAllGameHistoryDirect(): List<GameHistory>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGameHistory(history: GameHistory)

    @Query("DELETE FROM game_history")
    suspend fun clearGameHistory()

    // Safety Filters
    @Query("SELECT * FROM safety_filters WHERE id = 1")
    fun getSafetyFiltersFlow(): Flow<SafetyFilters?>

    @Query("SELECT * FROM safety_filters WHERE id = 1")
    suspend fun getSafetyFiltersDirect(): SafetyFilters?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSafetyFilters(filters: SafetyFilters)

    // Applied Room Events (Room v6 — controle persistente de idempotência)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAppliedRoomEventIgnore(event: AppliedRoomEvent): Long

    @Query("SELECT EXISTS(SELECT 1 FROM applied_room_events WHERE eventId = :eventId AND effectType = :effectType)")
    suspend fun isRoomEventApplied(eventId: String, effectType: String): Boolean

    @Query("SELECT * FROM applied_room_events WHERE eventId = :eventId AND effectType = :effectType LIMIT 1")
    suspend fun getAppliedRoomEvent(eventId: String, effectType: String): AppliedRoomEvent?

    @Query("SELECT * FROM applied_room_events WHERE matchId = :matchId ORDER BY appliedAtMillis ASC")
    suspend fun getAppliedRoomEventsForMatch(matchId: String): List<AppliedRoomEvent>

    @Query("SELECT COUNT(*) FROM applied_room_events")
    suspend fun countAppliedRoomEvents(): Int
}

@Database(
    entities = [
        UserProfile::class,
        GameLevelProgress::class,
        GameHistory::class,
        SafetyFilters::class,
        AppliedRoomEvent::class
    ],
    version = AppDatabase.SCHEMA_VERSION,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): RelationshipDao

    companion object {
        const val DATABASE_NAME = "verdade_desafio_db"
        const val SCHEMA_VERSION = 6

        /**
         * Migração explícita e não destrutiva da versão 5 para a versão 6.
         * Cria exclusivamente a tabela `applied_room_events` e seu índice em `matchId`,
         * preservando integralmente `profiles`, `game_level_progress`, `game_history` e `safety_filters`.
         */
        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `applied_room_events` (
                        `eventId` TEXT NOT NULL,
                        `effectType` TEXT NOT NULL,
                        `matchId` TEXT NOT NULL,
                        `appliedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`eventId`, `effectType`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_applied_room_events_matchId` ON `applied_room_events` (`matchId`)"
                )
            }
        }

        /**
         * Constrói o banco Room v6 com migrações explícitas e SEM fallback destrutivo.
         * Qualquer incompatibilidade de schema sem migração registrada falha explicitamente
         * em vez de apagar dados do usuário.
         */
        fun buildDatabase(
            context: Context,
            dbName: String = DATABASE_NAME
        ): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                dbName
            )
                .addMigrations(MIGRATION_5_6)
                .build()
        }
    }
}
