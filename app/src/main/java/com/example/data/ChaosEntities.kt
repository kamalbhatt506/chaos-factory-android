package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelIndex: Int, // 1..50
    val completed: Boolean = false,
    val stars: Int = 0,
    val bestScore: Int = 0,
    val bestTimeSec: Float = 9999f,
    val bestCoins: Int = 0
)

@Entity(tableName = "unlocked_items")
data class UnlockedItemEntity(
    @PrimaryKey val itemKey: String, // "skin:classic", "acc:hardhat"
    val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val achievementId: String,
    val unlocked: Boolean = true,
    val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "game_profile")
data class GameProfileEntity(
    @PrimaryKey val id: Int = 1,
    val coinWallet: Int = 0,
    val totalCoinsEarned: Int = 0,
    val totalDoubleJumps: Int = 0,
    val totalBotsStomped: Int = 0,
    val totalSecretsFound: Int = 0,
    val totalShieldSaves: Int = 0,
    val endlessBestDistanceM: Int = 0,
    val endlessBestScore: Int = 0,
    val equippedSkin: String = "classic",
    val equippedAccessory: String = "none",
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Float = 0.55f,
    val sfxVolume: Float = 0.85f,
    val chaosEventsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showTouchControls: Boolean = true,
    val dailyStreak: Int = 0,
    val lastDailyCompletedDate: String = ""
)

@Entity(tableName = "daily_records")
data class DailyRecordEntity(
    @PrimaryKey val dateKey: String,
    val completed: Boolean = false,
    val bestScore: Int = 0,
    val bestTimeSec: Float = 9999f,
    val rewardClaimed: Boolean = false
)
