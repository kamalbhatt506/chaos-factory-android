package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SaveSnapshot
import com.example.game.levels.LevelFactory
import com.example.game.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun WorldSelectScreen(
    save: SaveSnapshot,
    initialMode: GameMode,
    onSelectLevel: (Int, GameMode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var selectedWorld by remember { mutableStateOf(WorldId.CRAZY_FACTORY) }
    var mode by remember { mutableStateOf(if (initialMode == GameMode.TIME_ATTACK) GameMode.TIME_ATTACK else GameMode.STORY) }
    val palette = GameCatalog.worldPalettes[selectedWorld] ?: GameCatalog.worldPalettes.getValue(WorldId.CRAZY_FACTORY)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.skyTop.copy(alpha = 0.25f), ChaosCream)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            CartoonTopBar(
                title = if (mode == GameMode.TIME_ATTACK) "TIME ATTACK" else "WORLD SELECT",
                coins = save.profile.coinWallet,
                onBack = onBack
            )

            // Mode toggle pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CartoonButton(
                    text = "STORY MODE",
                    height = 44.dp,
                    containerColor = if (mode == GameMode.STORY) ChaosMint else ChaosCreamCard,
                    shadowColor = if (mode == GameMode.STORY) ChaosMintDark else ChaosSlate,
                    contentColor = ChaosInk,
                    onClick = { mode = GameMode.STORY },
                    testTag = "mode_story_btn",
                    modifier = Modifier.weight(1f)
                )
                CartoonButton(
                    text = "TIME ATTACK",
                    height = 44.dp,
                    containerColor = if (mode == GameMode.TIME_ATTACK) ChaosOrange else ChaosCreamCard,
                    shadowColor = if (mode == GameMode.TIME_ATTACK) ChaosOrangeDark else ChaosSlate,
                    contentColor = if (mode == GameMode.TIME_ATTACK) Color.White else ChaosInk,
                    onClick = { mode = GameMode.TIME_ATTACK },
                    testTag = "mode_time_btn",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            // 5 World selector tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WorldId.entries.forEach { w ->
                    val active = w == selectedWorld
                    val wPal = GameCatalog.worldPalettes.getValue(w)
                    val shape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("world_tab_${w.number}")
                            .clip(shape)
                            .background(if (active) wPal.accentColor else ChaosCreamCard)
                            .border(if (active) 3.dp else 2.dp, ChaosInk, shape)
                            .clickable { selectedWorld = w },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "W${w.number}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else ChaosInk
                            )
                            Text(
                                text = "${save.worldStars(w.number)}★",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White.copy(alpha = 0.9f) else ChaosSlate
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Selected World Card Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp)
            ) {
                CartoonCard(backgroundColor = palette.accentColor.copy(alpha = 0.16f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "WORLD ${selectedWorld.number}: ${selectedWorld.title.uppercase()}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChaosInk
                            )
                            Text(
                                text = selectedWorld.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChaosSlate
                            )
                        }
                        Text(
                            text = "${save.worldClears(selectedWorld.number)}/10",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ChaosInk
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 10 Levels grid for selected world
            val startIdx = (selectedWorld.number - 1) * 10 + 1
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items((0 until 10).toList()) { offset ->
                    val globalIndex = startIdx + offset
                    val localLevel = offset + 1
                    val progress = save.levels[globalIndex]
                    val unlocked = save.isLevelUnlocked(globalIndex) || offset == 0
                    val isBoss = globalIndex == 50
                    val shape = RoundedCornerShape(18.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("level_item_$globalIndex")
                            .clip(shape)
                            .background(
                                when {
                                    !unlocked -> Color(0xFFE2E8F0)
                                    isBoss -> Color(0xFFFFE4E6)
                                    else -> ChaosCreamCard
                                }
                            )
                            .border(2.5.dp, ChaosInk, shape)
                            .clickable(enabled = unlocked) { onSelectLevel(globalIndex, mode) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (unlocked) palette.accentColor else Color(0xFF94A3B8))
                                    .border(2.5.dp, ChaosInk, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (unlocked) {
                                    Text(
                                        text = "${selectedWorld.number}-$localLevel",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Locked",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBoss) "BOSS: ${LevelFactory.titleFor(selectedWorld, localLevel)}"
                                    else LevelFactory.titleFor(selectedWorld, localLevel),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (unlocked) ChaosInk else ChaosSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = when {
                                    !unlocked -> "Clear previous stage to unlock"
                                    progress?.completed == true && progress.bestTimeSec < 9000f ->
                                        "Best ${String.format(Locale.US, "%.1fs", progress.bestTimeSec)} • ${progress.bestScore} pts"
                                    else -> "Ready to play!"
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChaosSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (unlocked) {
                            StarRow(earned = progress?.stars ?: 0, starSize = 20.dp)
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun CustomizeScreen(
    save: SaveSnapshot,
    onSelectSkin: (SkinDef) -> Unit,
    onSelectAccessory: (AccessoryDef) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var tab by remember { mutableIntStateOf(0) } // 0 = skins, 1 = accessories

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF0C2), ChaosCream)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            CartoonTopBar(title = "BOBO SHOP", coins = save.profile.coinWallet, onBack = onBack)

            // Big live animated Bobo preview stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp)
            ) {
                CartoonCard(backgroundColor = Color(0xFFD6F7FF)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BoboPreviewAvatar(
                            skinId = save.profile.equippedSkin,
                            accessoryId = save.profile.equippedAccessory,
                            anim = BoboAnim.VICTORY,
                            modifier = Modifier.size(120.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            val skin = GameCatalog.skinById(save.profile.equippedSkin)
                            val acc = GameCatalog.accessoryById(save.profile.equippedAccessory)
                            Text(
                                text = skin.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = ChaosInk
                            )
                            Text(
                                text = skin.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChaosSlate
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Gear: ${acc.name}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChaosOrangeDark
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CartoonButton(
                    text = "SKINS (${GameCatalog.skins.size})",
                    height = 46.dp,
                    containerColor = if (tab == 0) ChaosTeal else ChaosCreamCard,
                    shadowColor = if (tab == 0) ChaosTealDark else ChaosSlate,
                    contentColor = ChaosInk,
                    onClick = { tab = 0 },
                    modifier = Modifier.weight(1f)
                )
                CartoonButton(
                    text = "ACCESSORIES (${GameCatalog.accessories.size})",
                    height = 46.dp,
                    containerColor = if (tab == 1) ChaosBerry else ChaosCreamCard,
                    shadowColor = if (tab == 1) ChaosBerryDark else ChaosSlate,
                    contentColor = if (tab == 1) Color.White else ChaosInk,
                    onClick = { tab = 1 },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (tab == 0) {
                    items(GameCatalog.skins) { skin ->
                        val owned = skin.id in save.unlockedSkins
                        val equipped = save.profile.equippedSkin == skin.id
                        CartoonCard(
                            backgroundColor = if (equipped) Color(0xFFD9FFF0) else ChaosCreamCard
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(skin.bodyColor)
                                        .border(3.dp, ChaosInk, CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(skin.name, style = MaterialTheme.typography.titleMedium, color = ChaosInk)
                                    Text(skin.tagline, style = MaterialTheme.typography.bodyMedium, color = ChaosSlate)
                                }
                                CartoonButton(
                                    text = when {
                                        equipped -> "WORN"
                                        owned -> "EQUIP"
                                        else -> "${skin.cost} ◉"
                                    },
                                    height = 42.dp,
                                    containerColor = when {
                                        equipped -> ChaosMint
                                        owned -> ChaosTeal
                                        else -> ChaosYellow
                                    },
                                    shadowColor = when {
                                        equipped -> ChaosMintDark
                                        owned -> ChaosTealDark
                                        else -> ChaosYellowDark
                                    },
                                    contentColor = ChaosInk,
                                    enabled = !equipped,
                                    onClick = { onSelectSkin(skin) },
                                    modifier = Modifier.width(108.dp)
                                )
                            }
                        }
                    }
                } else {
                    items(GameCatalog.accessories) { acc ->
                        val owned = acc.id in save.unlockedAccessories
                        val equipped = save.profile.equippedAccessory == acc.id
                        CartoonCard(
                            backgroundColor = if (equipped) Color(0xFFFFE5F1) else ChaosCreamCard
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ChaosYellow)
                                        .border(3.dp, ChaosInk, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(acc.badge, fontSize = 24.sp, color = ChaosInk)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(acc.name, style = MaterialTheme.typography.titleMedium, color = ChaosInk)
                                    Text(acc.tagline, style = MaterialTheme.typography.bodyMedium, color = ChaosSlate)
                                }
                                CartoonButton(
                                    text = when {
                                        equipped -> "WORN"
                                        owned -> "EQUIP"
                                        else -> "${acc.cost} ◉"
                                    },
                                    height = 42.dp,
                                    containerColor = when {
                                        equipped -> ChaosMint
                                        owned -> ChaosBerry
                                        else -> ChaosYellow
                                    },
                                    shadowColor = when {
                                        equipped -> ChaosMintDark
                                        owned -> ChaosBerryDark
                                        else -> ChaosYellowDark
                                    },
                                    contentColor = if (!equipped && owned) Color.White else ChaosInk,
                                    enabled = !equipped,
                                    onClick = { onSelectAccessory(acc) },
                                    modifier = Modifier.width(108.dp)
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun DailyChallengeScreen(
    save: SaveSnapshot,
    onStartDaily: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val done = save.todayDaily?.completed == true

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFFFD6E5), ChaosCream)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            CartoonTopBar(title = "DAILY CHALLENGE", coins = save.profile.coinWallet, onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CartoonCard(backgroundColor = ChaosYellow) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            tint = ChaosInk,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "TODAY: ${save.todayKey}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ChaosInk
                        )
                        Text(
                            text = "A fresh randomized factory course every single day!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChaosInkSoft,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CartoonCard(modifier = Modifier.weight(1f)) {
                        Text("STREAK", style = MaterialTheme.typography.labelMedium, color = ChaosSlate)
                        Text("${save.profile.dailyStreak} days", style = MaterialTheme.typography.headlineMedium, color = ChaosOrange)
                    }
                    CartoonCard(modifier = Modifier.weight(1f)) {
                        Text("BONUS", style = MaterialTheme.typography.labelMedium, color = ChaosSlate)
                        Text("+120 ◉", style = MaterialTheme.typography.headlineMedium, color = ChaosMintDark)
                    }
                }

                CartoonCard {
                    Text(
                        text = if (done) "Completed today! Beat your score!" else "Status: Ready to race!",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (done) ChaosMintDark else ChaosInk
                    )
                    if (save.todayDaily != null) {
                        Text(
                            text = "Best Score: ${save.todayDaily.bestScore}  •  Best Time: ${String.format(Locale.US, "%.1fs", save.todayDaily.bestTimeSec)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChaosSlate
                        )
                    }
                }

                CartoonButton(
                    text = if (done) "REPLAY DAILY" else "PLAY DAILY CHALLENGE",
                    icon = Icons.Rounded.PlayArrow,
                    containerColor = ChaosBerry,
                    shadowColor = ChaosBerryDark,
                    height = 60.dp,
                    onClick = onStartDaily,
                    testTag = "start_daily_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun AchievementsScreen(
    save: SaveSnapshot,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFD6E6FF), ChaosCream)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            CartoonTopBar(
                title = "TROPHIES (${save.achievements.size}/${GameCatalog.achievements.size})",
                coins = save.profile.coinWallet,
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(GameCatalog.achievements) { ach ->
                    val unlocked = ach.id in save.achievements
                    CartoonCard(
                        backgroundColor = if (unlocked) Color(0xFFFFF8D6) else Color(0xFFEDF2F7)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (unlocked) ChaosYellow else Color(0xFFCBD5E1))
                                    .border(2.5.dp, ChaosInk, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(ach.badgeIcon, fontSize = 22.sp, color = ChaosInk)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ach.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (unlocked) ChaosInk else ChaosSlate
                                )
                                Text(
                                    text = ach.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChaosSlate
                                )
                            }
                            Text(
                                text = if (unlocked) "✓" else "+${ach.rewardCoins}◉",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (unlocked) ChaosMintDark else ChaosOrangeDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    save: SaveSnapshot,
    onMusicToggle: (Boolean) -> Unit,
    onSfxToggle: (Boolean) -> Unit,
    onMusicVol: (Float) -> Unit,
    onSfxVol: (Float) -> Unit,
    onChaosToggle: (Boolean) -> Unit,
    onHapticsToggle: (Boolean) -> Unit,
    onTouchControlsToggle: (Boolean) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var showResetConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFC8F7FA), ChaosCream)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            CartoonTopBar(title = "SETTINGS", coins = save.profile.coinWallet, onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CartoonCard {
                    SettingSwitchRow("Background Music", save.profile.musicEnabled, onMusicToggle)
                    Slider(
                        value = save.profile.musicVolume,
                        onValueChange = onMusicVol,
                        enabled = save.profile.musicEnabled,
                        colors = SliderDefaults.colors(thumbColor = ChaosOrange, activeTrackColor = ChaosOrange)
                    )
                    HorizontalDivider(color = ChaosInk.copy(alpha = 0.1f))
                    Spacer(Modifier.height(6.dp))
                    SettingSwitchRow("Sound Effects", save.profile.sfxEnabled, onSfxToggle)
                    Slider(
                        value = save.profile.sfxVolume,
                        onValueChange = onSfxVol,
                        enabled = save.profile.sfxEnabled,
                        colors = SliderDefaults.colors(thumbColor = ChaosTealDark, activeTrackColor = ChaosTeal)
                    )
                }

                CartoonCard {
                    SettingSwitchRow("Funny Chaos Events", save.profile.chaosEventsEnabled, onChaosToggle)
                    Text(
                        text = "Random conveyor reversals, bonus coin showers & announcements",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChaosSlate
                    )
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = ChaosInk.copy(alpha = 0.1f))
                    Spacer(Modifier.height(10.dp))
                    SettingSwitchRow("Button Vibration", save.profile.hapticsEnabled, onHapticsToggle)
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = ChaosInk.copy(alpha = 0.1f))
                    Spacer(Modifier.height(10.dp))
                    SettingSwitchRow("On-Screen Touch Buttons", save.profile.showTouchControls, onTouchControlsToggle)
                    Text(
                        text = "Turn off for unobstructed keyboard/desktop play",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChaosSlate
                    )
                }

                CartoonCard {
                    Text("ENDLESS HIGH SCORE", style = MaterialTheme.typography.labelMedium, color = ChaosSlate)
                    Text(
                        text = "${save.profile.endlessBestDistanceM}m  •  ${save.profile.endlessBestScore} pts",
                        style = MaterialTheme.typography.titleLarge,
                        color = ChaosInk
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("DESKTOP KEYS", style = MaterialTheme.typography.labelMedium, color = ChaosSlate)
                    Text(
                        text = "A / D or Arrows: Move  •  Space: Jump / Double Jump  •  ESC: Pause",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChaosSlate
                    )
                }

                CartoonButton(
                    text = "RESET ALL PROGRESS",
                    containerColor = ChaosDanger,
                    shadowColor = Color(0xFFB31D2D),
                    height = 50.dp,
                    onClick = { showResetConfirm = true },
                    testTag = "reset_progress_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset all progress?", fontWeight = FontWeight.Bold) },
            text = { Text("This clears all 50 level stars, coins, unlocked skins, and trophies.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onReset()
                }) { Text("RESET", color = ChaosDanger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("CANCEL") }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = ChaosInk)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = ChaosMint, checkedThumbColor = ChaosInk)
        )
    }
}
