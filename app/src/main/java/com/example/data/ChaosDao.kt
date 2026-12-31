package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChaosDao {
    @Query("SELECT * FROM game_profile WHERE id = 1")
    fun observeProfile(): Flow<GameProfileEntity?>

    @Query("SELECT * FROM game_profile WHERE id = 1")
    suspend fun getProfile(): GameProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: GameProfileEntity)

    @Query("SELECT * FROM level_progress ORDER BY levelIndex ASC")
    fun observeAllLevelProgress(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress WHERE levelIndex = :index")
    suspend fun getLevelProgress(index: Int): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevelProgress(progress: LevelProgressEntity)

    @Query("SELECT * FROM unlocked_items")
    fun observeUnlockedItems(): Flow<List<UnlockedItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnlockedItem(item: UnlockedItemEntity)

    @Query("SELECT * FROM achievements")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievement(achievement: AchievementEntity)

    @Query("SELECT * FROM daily_records WHERE dateKey = :dateKey")
    fun observeDailyRecord(dateKey: String): Flow<DailyRecordEntity?>

    @Query("SELECT * FROM daily_records WHERE dateKey = :dateKey")
    suspend fun getDailyRecord(dateKey: String): DailyRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyRecord(record: DailyRecordEntity)

    @Query("DELETE FROM level_progress")
    suspend fun clearLevelProgress()

    @Query("DELETE FROM unlocked_items")
    suspend fun clearUnlockedItems()

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()

    @Query("DELETE FROM daily_records")
    suspend fun clearDailyRecords()

    @Query("DELETE FROM game_profile")
    suspend fun clearProfile()
}
