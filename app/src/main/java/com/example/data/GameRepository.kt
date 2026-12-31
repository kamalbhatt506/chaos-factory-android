package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SaveSnapshot(
    val profile: GameProfileEntity = GameProfileEntity(),
    val levels: Map<Int, LevelProgressEntity> = emptyMap(),
    val unlockedSkins: Set<String> = setOf("classic"),
    val unlockedAccessories: Set<String> = setOf("none"),
    val achievements: Set<String> = emptySet(),
    val todayDaily: DailyRecordEntity? = null,
    val todayKey: String = todayDateKey()
) {
    val totalStars: Int get() = levels.values.sumOf { it.stars }
    val completedCount: Int get() = levels.values.count { it.completed }
    val highestUnlockedLevel: Int
        get() {
            var highest = 1
            for (i in 1..50) {
                if (levels[i]?.completed == true) highest = maxOf(highest, (i + 1).coerceAtMost(50))
            }
            return highest
        }

    fun isLevelUnlocked(levelIndex: Int): Boolean {
        if (levelIndex == 1) return true
        // First level of each world unlocks when previous world has at least 4 cleared,
        // or previous level is cleared. Always allow seamless linear progression.
        if (levels[levelIndex - 1]?.completed == true) return true
        val worldStart = ((levelIndex - 1) / 10) * 10 + 1
        if (levelIndex == worldStart && worldStart > 1) {
            val prevWorldClears = (worldStart - 10 until worldStart).count { levels[it]?.completed == true }
            if (prevWorldClears >= 5) return true
        }
        return false
    }

    fun isWorldUnlocked(worldNumber: Int): Boolean {
        if (worldNumber == 1) return true
        return isLevelUnlocked((worldNumber - 1) * 10 + 1)
    }

    fun worldStars(worldNumber: Int): Int {
        val start = (worldNumber - 1) * 10 + 1
        return (start until start + 10).sumOf { levels[it]?.stars ?: 0 }
    }

    fun worldClears(worldNumber: Int): Int {
        val start = (worldNumber - 1) * 10 + 1
        return (start until start + 10).count { levels[it]?.completed == true }
    }

    companion object {
        fun todayDateKey(): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
    }
}

class GameRepository(private val dao: ChaosDao) {
    private val todayKey: String = SaveSnapshot.todayDateKey()

    val saveSnapshot: Flow<SaveSnapshot> = combine(
        dao.observeProfile(),
        dao.observeAllLevelProgress(),
        dao.observeUnlockedItems(),
        dao.observeAchievements(),
        dao.observeDailyRecord(todayKey)
    ) { profile, levels, unlocked, achievements, daily ->
        val skinSet = unlocked.filter { it.itemKey.startsWith("skin:") }
            .map { it.itemKey.removePrefix("skin:") }
            .toMutableSet()
            .apply { add("classic") }
        val accSet = unlocked.filter { it.itemKey.startsWith("acc:") }
            .map { it.itemKey.removePrefix("acc:") }
            .toMutableSet()
            .apply { add("none") }
        SaveSnapshot(
            profile = profile ?: GameProfileEntity(),
            levels = levels.associateBy { it.levelIndex },
            unlockedSkins = skinSet,
            unlockedAccessories = accSet,
            achievements = achievements.filter { it.unlocked }.map { it.achievementId }.toSet(),
            todayDaily = daily,
            todayKey = todayKey
        )
    }

    private suspend fun getOrCreateProfile(): GameProfileEntity {
        val existing = dao.getProfile()
        if (existing != null) return existing
        val fresh = GameProfileEntity()
        dao.upsertProfile(fresh)
        dao.insertUnlockedItem(UnlockedItemEntity("skin:classic"))
        dao.insertUnlockedItem(UnlockedItemEntity("acc:none"))
        return fresh
    }

    suspend fun ensureInitialized() {
        getOrCreateProfile()
    }

    suspend fun recordLevelComplete(
        levelIndex: Int,
        stars: Int,
        score: Int,
        timeSec: Float,
        coinsCollected: Int,
        bonusReward: Int,
        isBossLevel: Boolean
    ): Boolean {
        val prev = dao.getLevelProgress(levelIndex)
        val isNewBest = prev == null || score > prev.bestScore
        val updated = LevelProgressEntity(
            levelIndex = levelIndex,
            completed = true,
            stars = maxOf(prev?.stars ?: 0, stars),
            bestScore = maxOf(prev?.bestScore ?: 0, score),
            bestTimeSec = minOf(prev?.bestTimeSec ?: 9999f, timeSec),
            bestCoins = maxOf(prev?.bestCoins ?: 0, coinsCollected)
        )
        dao.upsertLevelProgress(updated)

        val profile = getOrCreateProfile()
        val coinGain = coinsCollected + bonusReward
        dao.upsertProfile(
            profile.copy(
                coinWallet = profile.coinWallet + coinGain,
                totalCoinsEarned = profile.totalCoinsEarned + coinGain
            )
        )

        unlockAchievementInternal("first_escape", 40)
        if (levelIndex in 21..30) {
            unlockAchievementInternal("world3_clear", 100)
        }
        if (isBossLevel) {
            unlockAchievementInternal("boss_win", 300)
        }
        // Check world 1 clear (levels 1..10)
        if (levelIndex in 1..10) {
            val allCleared = (1..10).all { idx ->
                if (idx == levelIndex) true else dao.getLevelProgress(idx)?.completed == true
            }
            if (allCleared) unlockAchievementInternal("world1_clear", 150)
        }
        checkCoinAchievements()
        return isNewBest
    }

    suspend fun recordDailyComplete(
        dateKey: String,
        score: Int,
        timeSec: Float,
        coinsCollected: Int,
        bonusReward: Int
    ): Boolean {
        val prev = dao.getDailyRecord(dateKey)
        val isNewBest = prev == null || score > prev.bestScore
        val alreadyClaimed = prev?.rewardClaimed == true
        val finalReward = if (alreadyClaimed) coinsCollected else coinsCollected + bonusReward
        dao.upsertDailyRecord(
            DailyRecordEntity(
                dateKey = dateKey,
                completed = true,
                bestScore = maxOf(prev?.bestScore ?: 0, score),
                bestTimeSec = minOf(prev?.bestTimeSec ?: 9999f, timeSec),
                rewardClaimed = true
            )
        )
        val profile = getOrCreateProfile()
        val newStreak = if (profile.lastDailyCompletedDate == dateKey) profile.dailyStreak else profile.dailyStreak + 1
        dao.upsertProfile(
            profile.copy(
                coinWallet = profile.coinWallet + finalReward,
                totalCoinsEarned = profile.totalCoinsEarned + finalReward,
                dailyStreak = newStreak,
                lastDailyCompletedDate = dateKey
            )
        )
        unlockAchievementInternal("daily_hero", 120)
        checkCoinAchievements()
        return isNewBest
    }

    suspend fun recordEndlessRun(distanceM: Int, score: Int, coinsCollected: Int): Boolean {
        val profile = getOrCreateProfile()
        val isNewBest = distanceM > profile.endlessBestDistanceM || score > profile.endlessBestScore
        dao.upsertProfile(
            profile.copy(
                coinWallet = profile.coinWallet + coinsCollected,
                totalCoinsEarned = profile.totalCoinsEarned + coinsCollected,
                endlessBestDistanceM = maxOf(profile.endlessBestDistanceM, distanceM),
                endlessBestScore = maxOf(profile.endlessBestScore, score)
            )
        )
        if (distanceM >= 100) {
            unlockAchievementInternal("endless_100", 100)
        }
        checkCoinAchievements()
        return isNewBest
    }

    suspend fun addStats(
        doubleJumps: Int = 0,
        botsStomped: Int = 0,
        secretsFound: Int = 0,
        shieldSaves: Int = 0,
        looseCoins: Int = 0
    ) {
        if (doubleJumps == 0 && botsStomped == 0 && secretsFound == 0 && shieldSaves == 0 && looseCoins == 0) return
        val profile = getOrCreateProfile()
        val updated = profile.copy(
            totalDoubleJumps = profile.totalDoubleJumps + doubleJumps,
            totalBotsStomped = profile.totalBotsStomped + botsStomped,
            totalSecretsFound = profile.totalSecretsFound + secretsFound,
            totalShieldSaves = profile.totalShieldSaves + shieldSaves,
            coinWallet = profile.coinWallet + looseCoins,
            totalCoinsEarned = profile.totalCoinsEarned + looseCoins
        )
        dao.upsertProfile(updated)
        if (updated.totalDoubleJumps >= 15) unlockAchievementInternal("double_jump", 35)
        if (updated.totalBotsStomped >= 5) unlockAchievementInternal("bot_stomper", 75)
        if (updated.totalSecretsFound >= 1) unlockAchievementInternal("secret_finder", 60)
        if (updated.totalShieldSaves >= 1) unlockAchievementInternal("shield_save", 55)
        checkCoinAchievements()
    }

    private suspend fun checkCoinAchievements() {
        val profile = dao.getProfile() ?: return
        if (profile.totalCoinsEarned >= 50) unlockAchievementInternal("coin_50", 50)
        if (profile.totalCoinsEarned >= 250) unlockAchievementInternal("coin_250", 120)
    }

    private suspend fun unlockAchievementInternal(id: String, rewardCoins: Int) {
        val current = existingAchievementsCache
        if (current.contains(id)) return
        dao.insertAchievement(AchievementEntity(achievementId = id, unlocked = true))
        existingAchievementsCache.add(id)
        val p = dao.getProfile() ?: return
        dao.upsertProfile(
            p.copy(
                coinWallet = p.coinWallet + rewardCoins,
                totalCoinsEarned = p.totalCoinsEarned + rewardCoins
            )
        )
    }

    private val existingAchievementsCache = mutableSetOf<String>()

    suspend fun primeAchievementCache(ids: Set<String>) {
        existingAchievementsCache.clear()
        existingAchievementsCache.addAll(ids)
    }

    suspend fun buyOrEquipSkin(skinId: String, cost: Int): Boolean {
        val profile = getOrCreateProfile()
        // Check if already unlocked via caller or wallet
        dao.insertUnlockedItem(UnlockedItemEntity("skin:$skinId"))
        dao.upsertProfile(profile.copy(equippedSkin = skinId))
        return true
    }

    suspend fun purchaseSkin(skinId: String, cost: Int, alreadyUnlocked: Boolean): Boolean {
        val profile = getOrCreateProfile()
        if (alreadyUnlocked) {
            dao.upsertProfile(profile.copy(equippedSkin = skinId))
            return true
        }
        if (profile.coinWallet < cost) return false
        dao.insertUnlockedItem(UnlockedItemEntity("skin:$skinId"))
        dao.upsertProfile(profile.copy(coinWallet = profile.coinWallet - cost, equippedSkin = skinId))
        return true
    }

    suspend fun purchaseAccessory(accessoryId: String, cost: Int, alreadyUnlocked: Boolean): Boolean {
        val profile = getOrCreateProfile()
        if (alreadyUnlocked) {
            dao.upsertProfile(profile.copy(equippedAccessory = accessoryId))
            return true
        }
        if (profile.coinWallet < cost) return false
        dao.insertUnlockedItem(UnlockedItemEntity("acc:$accessoryId"))
        dao.upsertProfile(profile.copy(coinWallet = profile.coinWallet - cost, equippedAccessory = accessoryId))
        return true
    }

    suspend fun updateSettings(transform: (GameProfileEntity) -> GameProfileEntity) {
        val profile = getOrCreateProfile()
        dao.upsertProfile(transform(profile))
    }

    suspend fun resetAllProgress() {
        dao.clearLevelProgress()
        dao.clearUnlockedItems()
        dao.clearAchievements()
        dao.clearDailyRecords()
        dao.clearProfile()
        existingAchievementsCache.clear()
        getOrCreateProfile()
    }
}
