package com.example.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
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

    @Query("SELECT * FROM game_level_progress WHERE gameTitle = :gameTitle")
    fun getGameProgressFlow(gameTitle: String): Flow<GameLevelProgress?>

    @Query("SELECT * FROM game_level_progress WHERE gameTitle = :gameTitle")
    suspend fun getGameProgressDirect(gameTitle: String): GameLevelProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGameProgress(progress: GameLevelProgress)

    // Game History
    @Query("SELECT * FROM game_history ORDER BY timestamp DESC")
    fun getAllGameHistoryFlow(): Flow<List<GameHistory>>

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
}

@Database(
    entities = [
        UserProfile::class,
        GameLevelProgress::class,
        GameHistory::class,
        SafetyFilters::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): RelationshipDao
}
