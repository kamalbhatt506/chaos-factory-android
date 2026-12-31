package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SaveSnapshot
import com.example.game.engine.GameEngine
import com.example.game.model.*
import com.example.game.render.WorldRenderer.renderGame
import com.example.ui.components.BoboPreviewAvatar
import com.example.ui.components.CartoonButton
import com.example.ui.components.CartoonCard
import com.example.ui.components.StarRow
import com.example.ui.theme.*
import kotlinx.coroutines.isActive
import java.util.Locale

@Composable
fun GameScreen(
    engine: GameEngine,
    hud: HudSnapshot,
    save: SaveSnapshot,
    onHudTick: () -> Unit,
    onPauseToggle: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onRespawnCheckpoint: () -> Unit,
    onOpenSettings: () -> Unit,
    onMainMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onPauseToggle() }

    val skin = remember(save.profile.equippedSkin) { GameCatalog.skinById(save.profile.equippedSkin) }
    val accessoryId = save.profile.equippedAccessory

    // Frame counter forces Canvas redraw every display frame cleanly
    var frameTick by remember { mutableLongStateOf(0L) }
    var canvasSize by remember { mutableStateOf(IntSize(1080, 1920)) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    // Smooth fixed-cap 60fps simulation loop synced to Choreographer via withFrameNanos
    LaunchedEffect(engine) {
        var lastNanos = 0L
        var hudAccumulator = 0f
        while (isActive) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.033f)
                lastNanos = now
                engine.step(dt, canvasSize.width.toFloat().coerceAtLeast(320f), canvasSize.height.toFloat().coerceAtLeast(320f))
                frameTick++
                hudAccumulator += dt
                if (hudAccumulator >= 0.08f) {
                    hudAccumulator = 0f
                    onHudTick()
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                when (ev.key) {
                    Key.A, Key.DirectionLeft -> {
                        engine.inputLeft = ev.type != KeyEventType.KeyUp
                        true
                    }
                    Key.D, Key.DirectionRight -> {
                        engine.inputRight = ev.type != KeyEventType.KeyUp
                        true
                    }
                    Key.Spacebar, Key.W, Key.DirectionUp -> {
                        if (ev.type == KeyEventType.KeyDown) {
                            engine.triggerJumpPress()
                        } else if (ev.type == KeyEventType.KeyUp) {
                            engine.releaseJump()
                        }
                        true
                    }
                    Key.Escape -> {
                        if (ev.type == KeyEventType.KeyDown) onPauseToggle()
                        true
                    }
                    else -> false
                }
            }
    ) {
        // Live 2D Cartoon World Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
        ) {
            // Read frameTick so Compose invalidates every frame
            val unusedTick = frameTick
            if (unusedTick >= 0L) {
                renderGame(engine, skin, accessoryId)
            }
        }

        // Top In-Game HUD (compact, safe-area padded, zero overlap on narrow phones!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Compact Level & Progress badge
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(ChaosCreamCard.copy(alpha = 0.95f))
                        .border(2.5.dp, ChaosInk, RoundedCornerShape(14.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when (hud.mode) {
                            GameMode.ENDLESS -> "${hud.endlessDistanceM}m"
                            GameMode.DAILY -> "DAILY"
                            else -> "W${hud.worldId.number}-${hud.localLevel}"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = ChaosInk,
                        maxLines = 1
                    )
                    LinearProgressIndicator(
                        progress = { hud.progress.coerceIn(0f, 1f) },
                        color = ChaosMintDark,
                        trackColor = ChaosSlate.copy(alpha = 0.22f),
                        modifier = Modifier
                            .width(58.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                // Coins + Score + Shield + Optional Timer Cluster
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudPill(
                        icon = Icons.Rounded.MonetizationOn,
                        iconTint = ChaosYellowDark,
                        text = if (hud.mode == GameMode.ENDLESS) "${hud.coinsCollected}"
                        else "${hud.coinsCollected}/${hud.coinsTotal}"
                    )
                    HudPill(
                        icon = Icons.Rounded.Stars,
                        iconTint = ChaosOrange,
                        text = "${hud.score}"
                    )
                    // Health / Shield status indicator
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (hud.hasShield) ChaosMint else ChaosCreamCard.copy(alpha = 0.92f))
                            .border(2.dp, ChaosInk, CircleShape)
                            .padding(5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (hud.hasShield) Icons.Rounded.Shield else Icons.Rounded.Favorite,
                            contentDescription = if (hud.hasShield) "Shield active" else "Normal health",
                            tint = if (hud.hasShield) ChaosInk else ChaosDanger,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (hud.mode == GameMode.TIME_ATTACK || hud.mode == GameMode.DAILY) {
                        HudPill(
                            icon = Icons.Rounded.Timer,
                            iconTint = ChaosCobalt,
                            text = String.format(Locale.US, "%.0fs", hud.elapsedSec)
                        )
                    }
                }

                // Pause Button (preserves 48.dp minimum touch target!)
                IconButton(
                    onClick = onPauseToggle,
                    modifier = Modifier
                        .testTag("pause_button")
                        .clip(CircleShape)
                        .background(ChaosYellow)
                        .border(2.5.dp, ChaosInk, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = "Pause game",
                        tint = ChaosInk,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Boss HP bar in Level 50!
            if (hud.bossMaxHp > 0 && hud.bossHp > 0) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(50))
                        .background(ChaosInk)
                        .border(2.5.dp, ChaosYellow, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("DR. CLANK-BOT 9000", style = MaterialTheme.typography.labelMedium, color = ChaosYellow)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (i in 1..hud.bossMaxHp) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (i <= hud.bossHp) ChaosDanger else Color(0xFF475569))
                            )
                        }
                    }
                }
            }

            // Active Power-Up Countdown Chips
            if (hud.activePowerUps.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    hud.activePowerUps.forEach { ap ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ap.type.color)
                                .border(2.dp, ChaosInk, RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(ap.type.badge, style = MaterialTheme.typography.labelMedium, color = Color.White)
                            Text(
                                "${String.format(Locale.US, "%.0f", ap.remaining)}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Funny Factory Announcement / Chaos Event Warning Banner neatly below top HUD!
            AnimatedVisibility(
                visible = hud.announcement != null && hud.phase == GamePhase.PLAYING,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 2.dp)
            ) {
                val bgCol = if (hud.isChaosWarning) ChaosOrange else ChaosInk.copy(alpha = 0.90f)
                val borderCol = if (hud.isChaosWarning) ChaosInk else ChaosYellow
                val textCol = if (hud.isChaosWarning) Color.White else ChaosYellow
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(bgCol)
                        .border(2.5.dp, borderCol, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hud.isChaosWarning) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = ChaosYellow,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = hud.announcement.orEmpty(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = textCol,
                        maxLines = 1
                    )
                }
            }
        }

        // Ergonomic Multi-Touch On-Screen Controls OR subtle Keyboard Hints when toggled off
        if (hud.phase == GamePhase.PLAYING) {
            if (save.profile.showTouchControls) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Left + Right movement pads anchored bottom-left
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HoldTouchControl(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDesc = "Move left",
                            color = ChaosCreamCard.copy(alpha = 0.90f),
                            size = 68.dp,
                            testTag = "btn_left",
                            onPressChange = { engine.inputLeft = it }
                        )
                        HoldTouchControl(
                            icon = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDesc = "Move right",
                            color = ChaosCreamCard.copy(alpha = 0.90f),
                            size = 68.dp,
                            testTag = "btn_right",
                            onPressChange = { engine.inputRight = it }
                        )
                    }

                    // Large juicy JUMP / DOUBLE JUMP button anchored bottom-right
                    HoldTouchControl(
                        icon = Icons.Rounded.ArrowUpward,
                        label = "JUMP",
                        contentDesc = "Jump and double jump",
                        color = ChaosOrange.copy(alpha = 0.95f),
                        tint = Color.White,
                        size = 82.dp,
                        testTag = "btn_jump",
                        onPressChange = { down ->
                            if (down) engine.triggerJumpPress() else engine.releaseJump()
                        }
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ChaosInk.copy(alpha = 0.70f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("A / D  Move", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    Text("SPACE  Jump x2", style = MaterialTheme.typography.labelMedium, color = ChaosYellow)
                    Text("ESC  Pause", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }

        // PAUSE MENU OVERLAY
        if (hud.phase == GamePhase.PAUSED) {
            OverlayBackdrop {
                CartoonCard(
                    backgroundColor = ChaosCreamCard,
                    modifier = Modifier.widthIn(max = 360.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("PAUSED", style = MaterialTheme.typography.displayMedium, color = ChaosInk)
                        Text(hud.levelTitle, style = MaterialTheme.typography.bodyMedium, color = ChaosSlate)
                        CartoonButton("RESUME", onClick = onPauseToggle, containerColor = ChaosMint, shadowColor = ChaosMintDark, contentColor = ChaosInk, modifier = Modifier.fillMaxWidth(), testTag = "resume_button")
                        CartoonButton("RESTART", onClick = onRestart, containerColor = ChaosTeal, shadowColor = ChaosTealDark, contentColor = ChaosInk, modifier = Modifier.fillMaxWidth(), testTag = "restart_button")
                        CartoonButton("SETTINGS", onClick = onOpenSettings, containerColor = ChaosYellow, shadowColor = ChaosYellowDark, contentColor = ChaosInk, modifier = Modifier.fillMaxWidth())
                        CartoonButton("MAIN MENU", onClick = onMainMenu, containerColor = ChaosOrange, shadowColor = ChaosOrangeDark, modifier = Modifier.fillMaxWidth(), testTag = "menu_button")
                    }
                }
            }
        }

        // VICTORY / LEVEL COMPLETE OVERLAY
        if (hud.phase == GamePhase.VICTORY) {
            OverlayBackdrop {
                CartoonCard(
                    backgroundColor = Color(0xFFFFFDF0),
                    modifier = Modifier.widthIn(max = 380.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BoboPreviewAvatar(
                            skinId = save.profile.equippedSkin,
                            accessoryId = save.profile.equippedAccessory,
                            anim = BoboAnim.VICTORY,
                            modifier = Modifier.size(92.dp)
                        )
                        Text(
                            text = if (hud.levelIndex == 50) "FACTORY ESCAPED!" else "ESCAPED!",
                            style = MaterialTheme.typography.displayMedium,
                            color = ChaosInk,
                            textAlign = TextAlign.Center
                        )
                        StarRow(earned = hud.starsEarned, starSize = 36.dp)
                        if (hud.isNewBest) {
                            Text(
                                "★ NEW BEST SCORE! ★",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChaosOrange
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatChip("SCORE", "${hud.score}")
                            StatChip("COINS", "${hud.coinsCollected}+${hud.bonusCoinsReward}")
                            StatChip("TIME", String.format(Locale.US, "%.1fs", hud.elapsedSec))
                        }
                        Spacer(Modifier.height(4.dp))
                        if (hud.mode != GameMode.DAILY && hud.levelIndex in 1 until 50) {
                            CartoonButton(
                                text = "NEXT LEVEL",
                                icon = Icons.Rounded.SkipNext,
                                containerColor = ChaosMint,
                                shadowColor = ChaosMintDark,
                                contentColor = ChaosInk,
                                onClick = onNextLevel,
                                testTag = "next_level_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CartoonButton(
                                text = "REPLAY",
                                containerColor = ChaosTeal,
                                shadowColor = ChaosTealDark,
                                contentColor = ChaosInk,
                                onClick = onRestart,
                                testTag = "replay_button",
                                modifier = Modifier.weight(1f)
                            )
                            CartoonButton(
                                text = "MENU",
                                containerColor = ChaosOrange,
                                shadowColor = ChaosOrangeDark,
                                onClick = onMainMenu,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // GAME OVER OVERLAY
        if (hud.phase == GamePhase.GAME_OVER) {
            OverlayBackdrop {
                CartoonCard(
                    backgroundColor = Color(0xFFFFF5F5),
                    modifier = Modifier.widthIn(max = 370.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BoboPreviewAvatar(
                            skinId = save.profile.equippedSkin,
                            accessoryId = save.profile.equippedAccessory,
                            anim = BoboAnim.DEFEAT,
                            modifier = Modifier.size(92.dp)
                        )
                        Text(
                            text = "OOPS! ${hud.defeatReason}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ChaosDanger,
                            textAlign = TextAlign.Center
                        )
                        if (hud.mode == GameMode.ENDLESS) {
                            Text(
                                text = "Distance: ${hud.endlessDistanceM}m  •  Score: ${hud.score}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChaosInk
                            )
                            if (hud.isNewBest) {
                                Text("NEW ENDLESS RECORD!", style = MaterialTheme.typography.labelLarge, color = ChaosOrange)
                            }
                        }
                        if (hud.hasCheckpoint && hud.mode != GameMode.ENDLESS) {
                            CartoonButton(
                                text = "RESPAWN AT CHECKPOINT",
                                containerColor = ChaosMint,
                                shadowColor = ChaosMintDark,
                                contentColor = ChaosInk,
                                onClick = onRespawnCheckpoint,
                                testTag = "respawn_checkpoint_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        CartoonButton(
                            text = "RETRY",
                            icon = Icons.Rounded.Refresh,
                            containerColor = ChaosOrange,
                            shadowColor = ChaosOrangeDark,
                            onClick = onRestart,
                            testTag = "retry_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                        CartoonButton(
                            text = "MAIN MENU",
                            containerColor = ChaosCreamCard,
                            shadowColor = ChaosSlate,
                            contentColor = ChaosInk,
                            onClick = onMainMenu,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    text: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(ChaosCreamCard.copy(alpha = 0.95f))
            .border(2.dp, ChaosInk, RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(14.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = ChaosInk,
            maxLines = 1
        )
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ChaosCream)
            .border(2.dp, ChaosInk, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ChaosSlate)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ChaosInk)
    }
}

@Composable
private fun OverlayBackdrop(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ChaosInk.copy(alpha = 0.56f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun HoldTouchControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    color: Color,
    size: androidx.compose.ui.unit.Dp,
    testTag: String,
    tint: Color = ChaosInk,
    label: String? = null,
    onPressChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnChange by rememberUpdatedState(onPressChange)

    Box(
        modifier = Modifier
            .size(size)
            .testTag(testTag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    currentOnChange(true)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val tracked = event.changes.firstOrNull { it.id == down.id }
                            if (tracked == null || !tracked.pressed) {
                                tracked?.consume()
                                break
                            }
                            tracked.consume()
                        }
                    } finally {
                        pressed = false
                        currentOnChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Chunky drop shadow underneath touch button
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = if (pressed) 2.dp else 4.dp)
                .clip(CircleShape)
                .background(ChaosInk.copy(alpha = 0.55f))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = if (pressed) 2.dp else 0.dp)
                .clip(CircleShape)
                .background(if (pressed) color.copy(alpha = 1f) else color)
                .border(if (pressed) 4.dp else 3.dp, ChaosInk, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDesc,
                    tint = tint,
                    modifier = Modifier.size(if (label != null) 32.dp else 34.dp)
                )
                if (label != null) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = tint
                    )
                }
            }
        }
    }
}
