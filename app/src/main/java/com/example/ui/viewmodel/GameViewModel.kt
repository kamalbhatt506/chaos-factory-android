package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CartoonAudioManager
import com.example.data.ChaosDatabase
import com.example.data.GameRepository
import com.example.data.SaveSnapshot
import com.example.game.engine.GameEngine
import com.example.game.engine.RunStatsDelta
import com.example.game.levels.LevelFactory
import com.example.game.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object MainMenu : AppScreen
    data class WorldSelect(val initialMode: GameMode = GameMode.STORY) : AppScreen
    data object Customize : AppScreen
    data object DailyChallenge : AppScreen
    data object Achievements : AppScreen
    data object Settings : AppScreen
    data object Playing : AppScreen
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ChaosDatabase.getInstance(application)
    val repository = GameRepository(database.chaosDao())
    val audio = CartoonAudioManager(application)
    val engine = GameEngine(audio)

    private val _screen = MutableStateFlow<AppScreen>(AppScreen.MainMenu)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val saveState: StateFlow<SaveSnapshot> = repository.saveSnapshot
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SaveSnapshot()
        )

    private var previousScreenBeforeSettings: AppScreen = AppScreen.MainMenu

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            repository.saveSnapshot.collect { snap ->
                repository.primeAchievementCache(snap.achievements)
                audio.musicEnabled = snap.profile.musicEnabled
                audio.sfxEnabled = snap.profile.sfxEnabled
                audio.musicVolume = snap.profile.musicVolume
                audio.sfxVolume = snap.profile.sfxVolume
                audio.hapticsEnabled = snap.profile.hapticsEnabled
                engine.chaosEventsEnabled = snap.profile.chaosEventsEnabled
            }
        }
        engine.onVictoryCallback = { snapshot, stats ->
            handleVictory(snapshot, stats)
        }
        engine.onGameOverCallback = { snapshot, stats ->
            handleGameOver(snapshot, stats)
        }
        audio.startMusic()
    }

    fun navigateTo(target: AppScreen) {
        audio.playButtonClick()
        if (target == AppScreen.Settings && _screen.value != AppScreen.Settings) {
            previousScreenBeforeSettings = _screen.value
        }
        _screen.value = target
    }

    fun navigateBack() {
        audio.playButtonClick()
        val cur = _screen.value
        _screen.value = when (cur) {
            AppScreen.Settings -> {
                if (previousScreenBeforeSettings == AppScreen.Playing) {
                    AppScreen.Playing
                } else {
                    AppScreen.MainMenu
                }
            }
            AppScreen.Playing -> {
                engine.setPaused(false)
                AppScreen.MainMenu
            }
            AppScreen.MainMenu -> AppScreen.MainMenu
            else -> AppScreen.MainMenu
        }
    }

    fun startStoryContinue() {
        val next = saveState.value.highestUnlockedLevel
        startLevel(next, GameMode.STORY)
    }

    fun startLevel(globalIndex: Int, mode: GameMode) {
        audio.playButtonClick()
        val lvl = LevelFactory.buildStoryLevel(globalIndex)
        engine.loadLevel(lvl, mode, saveState.value.profile.chaosEventsEnabled)
        _hud.value = engine.buildHudSnapshot()
        _screen.value = AppScreen.Playing
    }

    fun startDailyChallenge() {
        audio.playButtonClick()
        val dateKey = saveState.value.todayKey
        val lvl = LevelFactory.buildDailyChallenge(dateKey)
        engine.loadLevel(lvl, GameMode.DAILY, saveState.value.profile.chaosEventsEnabled, dateKey)
        _hud.value = engine.buildHudSnapshot()
        _screen.value = AppScreen.Playing
    }

    fun startEndlessChaos() {
        audio.playButtonClick()
        val lvl = LevelFactory.buildEndlessStart()
        engine.loadLevel(lvl, GameMode.ENDLESS, saveState.value.profile.chaosEventsEnabled)
        _hud.value = engine.buildHudSnapshot()
        _screen.value = AppScreen.Playing
    }

    fun restartCurrentLevel() {
        audio.playButtonClick()
        when (engine.mode) {
            GameMode.DAILY -> startDailyChallenge()
            GameMode.ENDLESS -> startEndlessChaos()
            else -> startLevel(engine.level.globalIndex, engine.mode)
        }
    }

    fun playNextLevel() {
        val cur = engine.level.globalIndex
        if (cur in 1 until 50) {
            startLevel(cur + 1, engine.mode)
        } else {
            navigateTo(AppScreen.WorldSelect(engine.mode))
        }
    }

    fun togglePause() {
        audio.playButtonClick()
        val nowPaused = engine.phase != GamePhase.PAUSED
        engine.setPaused(nowPaused)
        _hud.value = engine.buildHudSnapshot()
    }

    fun setPaused(paused: Boolean) {
        engine.setPaused(paused)
        _hud.value = engine.buildHudSnapshot()
    }

    fun respawnAtCheckpoint() {
        audio.playButtonClick()
        engine.respawnAtCheckpoint()
        _hud.value = engine.buildHudSnapshot()
    }

    fun publishHud() {
        _hud.value = engine.buildHudSnapshot()
    }

    private fun handleVictory(snapshot: HudSnapshot, stats: RunStatsDelta) {
        viewModelScope.launch {
            repository.addStats(
                doubleJumps = stats.doubleJumps,
                botsStomped = stats.botsStomped,
                secretsFound = stats.secretsFound,
                shieldSaves = stats.shieldSaves
            )
            val newBest = when (snapshot.mode) {
                GameMode.DAILY -> repository.recordDailyComplete(
                    dateKey = snapshot.dailyDateKey,
                    score = snapshot.score,
                    timeSec = snapshot.elapsedSec,
                    coinsCollected = snapshot.coinsCollected,
                    bonusReward = snapshot.bonusCoinsReward
                )
                else -> repository.recordLevelComplete(
                    levelIndex = snapshot.levelIndex,
                    stars = snapshot.starsEarned,
                    score = snapshot.score,
                    timeSec = snapshot.elapsedSec,
                    coinsCollected = snapshot.coinsCollected,
                    bonusReward = snapshot.bonusCoinsReward,
                    isBossLevel = snapshot.levelIndex == 50
                )
            }
            engine.isNewBest = newBest
            _hud.value = engine.buildHudSnapshot()
        }
    }

    private fun handleGameOver(snapshot: HudSnapshot, stats: RunStatsDelta) {
        viewModelScope.launch {
            repository.addStats(
                doubleJumps = stats.doubleJumps,
                botsStomped = stats.botsStomped,
                secretsFound = stats.secretsFound,
                shieldSaves = stats.shieldSaves
            )
            if (snapshot.mode == GameMode.ENDLESS) {
                val newBest = repository.recordEndlessRun(
                    distanceM = snapshot.endlessDistanceM,
                    score = snapshot.score,
                    coinsCollected = snapshot.coinsCollected
                )
                engine.isNewBest = newBest
                _hud.value = engine.buildHudSnapshot()
            } else {
                // Keep coins Bobo grabbed on failed attempts? Award nothing or small partial to reward retries!
                if (snapshot.coinsCollected > 0) {
                    repository.addStats(looseCoins = (snapshot.coinsCollected / 3).coerceAtLeast(1))
                }
            }
        }
    }

    fun selectOrBuySkin(skin: SkinDef) {
        audio.playButtonClick()
        val unlocked = skin.id in saveState.value.unlockedSkins
        viewModelScope.launch {
            val ok = repository.purchaseSkin(skin.id, skin.cost, unlocked)
            if (ok) {
                audio.onPowerUp()
                _toastMessage.value = if (unlocked) "Equipped ${skin.name}!" else "Unlocked ${skin.name}!"
            } else {
                _toastMessage.value = "Need ${skin.cost - saveState.value.profile.coinWallet} more coins!"
            }
        }
    }

    fun selectOrBuyAccessory(acc: AccessoryDef) {
        audio.playButtonClick()
        val unlocked = acc.id in saveState.value.unlockedAccessories
        viewModelScope.launch {
            val ok = repository.purchaseAccessory(acc.id, acc.cost, unlocked)
            if (ok) {
                audio.onPowerUp()
                _toastMessage.value = if (unlocked) "Equipped ${acc.name}!" else "Unlocked ${acc.name}!"
            } else {
                _toastMessage.value = "Need ${acc.cost - saveState.value.profile.coinWallet} more coins!"
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun updateMusicEnabled(enabled: Boolean) {
        audio.musicEnabled = enabled
        viewModelScope.launch { repository.updateSettings { it.copy(musicEnabled = enabled) } }
    }

    fun updateSfxEnabled(enabled: Boolean) {
        audio.sfxEnabled = enabled
        viewModelScope.launch { repository.updateSettings { it.copy(sfxEnabled = enabled) } }
    }

    fun updateMusicVolume(vol: Float) {
        audio.musicVolume = vol
        viewModelScope.launch { repository.updateSettings { it.copy(musicVolume = vol) } }
    }

    fun updateSfxVolume(vol: Float) {
        audio.sfxVolume = vol
        viewModelScope.launch { repository.updateSettings { it.copy(sfxVolume = vol) } }
    }

    fun updateChaosEvents(enabled: Boolean) {
        engine.chaosEventsEnabled = enabled
        viewModelScope.launch { repository.updateSettings { it.copy(chaosEventsEnabled = enabled) } }
    }

    fun updateHaptics(enabled: Boolean) {
        audio.hapticsEnabled = enabled
        viewModelScope.launch { repository.updateSettings { it.copy(hapticsEnabled = enabled) } }
    }

    fun updateShowTouchControls(enabled: Boolean) {
        viewModelScope.launch { repository.updateSettings { it.copy(showTouchControls = enabled) } }
    }

    fun resetProgress() {
        audio.playButtonClick()
        viewModelScope.launch {
            repository.resetAllProgress()
            _toastMessage.value = "Progress reset!"
        }
    }

    fun onAppPause() {
        audio.stopMusic()
        if (_screen.value == AppScreen.Playing && engine.phase == GamePhase.PLAYING) {
            setPaused(true)
        }
    }

    fun onAppResume() {
        audio.startMusic()
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }
}
