package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.*
import com.example.ui.theme.ChaosInk
import com.example.ui.theme.ChaosYellow
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.GameViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private var activeViewModel: GameViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val controller = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        setContent {
            MyApplicationTheme {
                val vm: GameViewModel = viewModel()
                activeViewModel = vm
                ChaosFactoryApp(vm)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        activeViewModel?.onAppPause()
    }

    override fun onResume() {
        super.onResume()
        activeViewModel?.onAppResume()
    }
}

@Composable
private fun ChaosFactoryApp(vm: GameViewModel) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val save by vm.saveState.collectAsStateWithLifecycle()
    val hud by vm.hud.collectAsStateWithLifecycle()
    val toast by vm.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(1900)
            vm.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val cur = screen) {
            is AppScreen.MainMenu -> MainMenuScreen(
                save = save,
                onPlayContinue = { vm.startStoryContinue() },
                onNavigate = { vm.navigateTo(it) },
                onStartEndless = { vm.startEndlessChaos() }
            )
            is AppScreen.WorldSelect -> WorldSelectScreen(
                save = save,
                initialMode = cur.initialMode,
                onSelectLevel = { idx, mode -> vm.startLevel(idx, mode) },
                onBack = { vm.navigateBack() }
            )
            is AppScreen.Customize -> CustomizeScreen(
                save = save,
                onSelectSkin = { vm.selectOrBuySkin(it) },
                onSelectAccessory = { vm.selectOrBuyAccessory(it) },
                onBack = { vm.navigateBack() }
            )
            is AppScreen.DailyChallenge -> DailyChallengeScreen(
                save = save,
                onStartDaily = { vm.startDailyChallenge() },
                onBack = { vm.navigateBack() }
            )
            is AppScreen.Achievements -> AchievementsScreen(
                save = save,
                onBack = { vm.navigateBack() }
            )
            is AppScreen.Settings -> SettingsScreen(
                save = save,
                onMusicToggle = { vm.updateMusicEnabled(it) },
                onSfxToggle = { vm.updateSfxEnabled(it) },
                onMusicVol = { vm.updateMusicVolume(it) },
                onSfxVol = { vm.updateSfxVolume(it) },
                onChaosToggle = { vm.updateChaosEvents(it) },
                onHapticsToggle = { vm.updateHaptics(it) },
                onTouchControlsToggle = { vm.updateShowTouchControls(it) },
                onReset = { vm.resetProgress() },
                onBack = { vm.navigateBack() }
            )
            is AppScreen.Playing -> GameScreen(
                engine = vm.engine,
                hud = hud,
                save = save,
                onHudTick = { vm.publishHud() },
                onPauseToggle = { vm.togglePause() },
                onRestart = { vm.restartCurrentLevel() },
                onNextLevel = { vm.playNextLevel() },
                onRespawnCheckpoint = { vm.respawnAtCheckpoint() },
                onOpenSettings = { vm.navigateTo(AppScreen.Settings) },
                onMainMenu = { vm.navigateTo(AppScreen.MainMenu) }
            )
        }

        // Playful toast feedback pill
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ChaosYellow)
                    .border(2.5.dp, ChaosInk, RoundedCornerShape(50))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = toast.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = ChaosInk
                )
            }
        }
    }
}
