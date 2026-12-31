package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SaveSnapshot
import com.example.game.model.BoboAnim
import com.example.game.model.GameMode
import com.example.ui.components.BoboPreviewAvatar
import com.example.ui.components.CartoonButton
import com.example.ui.components.CoinPill
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen

@Composable
fun MainMenuScreen(
    save: SaveSnapshot,
    onPlayContinue: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onStartEndless: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_menu_hero) else null
    val inf = rememberInfiniteTransition(label = "title_bob")
    val titleTilt by inf.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tilt"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed vibrant cartoon factory panorama!
        AsyncImage(
            model = R.drawable.img_menu_hero,
            contentDescription = stringResource(R.string.cd_hero_banner),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle scrim for crisp comic text legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ChaosInk.copy(alpha = 0.25f),
                        0.38f to Color.Transparent,
                        1.0f to ChaosInk.copy(alpha = 0.68f)
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val isLandscape = maxWidth > maxHeight * 1.1f
            val playLabel = if (save.completedCount == 0) {
                "PLAY NOW"
            } else {
                "PLAY • LVL ${save.highestUnlockedLevel}"
            }

            if (isLandscape) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top bar spanning full landscape width
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ChaosCreamCard)
                                .border(2.5.dp, ChaosInk, RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Stars earned",
                                tint = ChaosYellowDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${save.totalStars}/150",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChaosInk
                            )
                        }
                        CoinPill(coins = save.profile.coinWallet)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(28.dp)
                    ) {
                        // Left: Title logo + Bobo live preview
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .rotate(titleTilt)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(ChaosYellow)
                                    .border(4.dp, ChaosInk, RoundedCornerShape(24.dp))
                                    .padding(horizontal = 22.dp, vertical = 8.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "CHAOS FACTORY",
                                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp, lineHeight = 36.sp),
                                        color = ChaosInk,
                                        textAlign = TextAlign.Center
                                    )
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(ChaosOrange)
                                            .border(2.dp, ChaosInk, RoundedCornerShape(50))
                                            .padding(horizontal = 12.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.game_subtitle),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            BoboPreviewAvatar(
                                skinId = save.profile.equippedSkin,
                                accessoryId = save.profile.equippedAccessory,
                                anim = BoboAnim.VICTORY,
                                modifier = Modifier.size(116.dp)
                            )
                        }

                        // Right: Full play & mode action grid
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 460.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CartoonButton(
                                text = playLabel,
                                icon = Icons.Rounded.PlayArrow,
                                containerColor = ChaosMint,
                                shadowColor = ChaosMintDark,
                                contentColor = ChaosInk,
                                height = 58.dp,
                                onClick = onPlayContinue,
                                testTag = "play_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CartoonButton(
                                    text = stringResource(R.string.menu_worlds),
                                    icon = Icons.Rounded.Map,
                                    containerColor = ChaosTeal,
                                    shadowColor = ChaosTealDark,
                                    contentColor = ChaosInk,
                                    height = 48.dp,
                                    onClick = { onNavigate(AppScreen.WorldSelect(GameMode.STORY)) },
                                    testTag = "worlds_button",
                                    modifier = Modifier.weight(1f)
                                )
                                CartoonButton(
                                    text = stringResource(R.string.menu_time_attack),
                                    icon = Icons.Rounded.Timer,
                                    containerColor = ChaosOrange,
                                    shadowColor = ChaosOrangeDark,
                                    height = 48.dp,
                                    onClick = { onNavigate(AppScreen.WorldSelect(GameMode.TIME_ATTACK)) },
                                    testTag = "time_attack_button",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CartoonButton(
                                    text = stringResource(R.string.menu_endless),
                                    icon = Icons.Rounded.AllInclusive,
                                    containerColor = ChaosPurple,
                                    shadowColor = Color(0xFF5B21B6),
                                    height = 48.dp,
                                    onClick = onStartEndless,
                                    testTag = "endless_button",
                                    modifier = Modifier.weight(1f)
                                )
                                CartoonButton(
                                    text = stringResource(R.string.menu_daily),
                                    icon = Icons.Rounded.Today,
                                    containerColor = ChaosBerry,
                                    shadowColor = ChaosBerryDark,
                                    height = 48.dp,
                                    onClick = { onNavigate(AppScreen.DailyChallenge) },
                                    testTag = "daily_button",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CartoonButton(
                                    text = stringResource(R.string.menu_customize),
                                    icon = Icons.Rounded.Checkroom,
                                    containerColor = ChaosYellow,
                                    shadowColor = ChaosYellowDark,
                                    contentColor = ChaosInk,
                                    height = 48.dp,
                                    onClick = { onNavigate(AppScreen.Customize) },
                                    testTag = "customize_button",
                                    modifier = Modifier.weight(1f)
                                )
                                CartoonButton(
                                    text = stringResource(R.string.menu_achievements),
                                    icon = Icons.Rounded.EmojiEvents,
                                    containerColor = ChaosCobalt,
                                    shadowColor = ChaosCobaltDark,
                                    height = 48.dp,
                                    onClick = { onNavigate(AppScreen.Achievements) },
                                    testTag = "achievements_button",
                                    modifier = Modifier.weight(1f)
                                )
                                CartoonButton(
                                    text = "",
                                    icon = Icons.Rounded.Settings,
                                    containerColor = ChaosCreamCard,
                                    shadowColor = ChaosSlate,
                                    contentColor = ChaosInk,
                                    height = 48.dp,
                                    onClick = { onNavigate(AppScreen.Settings) },
                                    testTag = "settings_button",
                                    modifier = Modifier.width(64.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ChaosCreamCard)
                                .border(2.5.dp, ChaosInk, RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Stars earned",
                                tint = ChaosYellowDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${save.totalStars}/150",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChaosInk
                            )
                        }
                        CoinPill(coins = save.profile.coinWallet)
                    }

                    Spacer(Modifier.height(14.dp))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.widthIn(max = 560.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .rotate(titleTilt)
                                .clip(RoundedCornerShape(24.dp))
                                .background(ChaosYellow)
                                .border(4.dp, ChaosInk, RoundedCornerShape(24.dp))
                                .padding(horizontal = 22.dp, vertical = 10.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "CHAOS FACTORY",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 36.sp,
                                        lineHeight = 38.sp
                                    ),
                                    color = ChaosInk,
                                    textAlign = TextAlign.Center
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(ChaosOrange)
                                        .border(2.dp, ChaosInk, RoundedCornerShape(50))
                                        .padding(horizontal = 12.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.game_subtitle),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.game_tagline),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ChaosInk.copy(alpha = 0.58f))
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            textAlign = TextAlign.Center
                        )

                        BoboPreviewAvatar(
                            skinId = save.profile.equippedSkin,
                            accessoryId = save.profile.equippedAccessory,
                            anim = BoboAnim.VICTORY,
                            modifier = Modifier.size(112.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CartoonButton(
                            text = playLabel,
                            icon = Icons.Rounded.PlayArrow,
                            containerColor = ChaosMint,
                            shadowColor = ChaosMintDark,
                            contentColor = ChaosInk,
                            height = 64.dp,
                            onClick = onPlayContinue,
                            testTag = "play_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CartoonButton(
                                text = stringResource(R.string.menu_worlds),
                                icon = Icons.Rounded.Map,
                                containerColor = ChaosTeal,
                                shadowColor = ChaosTealDark,
                                contentColor = ChaosInk,
                                height = 52.dp,
                                onClick = { onNavigate(AppScreen.WorldSelect(GameMode.STORY)) },
                                testTag = "worlds_button",
                                modifier = Modifier.weight(1f)
                            )
                            CartoonButton(
                                text = stringResource(R.string.menu_time_attack),
                                icon = Icons.Rounded.Timer,
                                containerColor = ChaosOrange,
                                shadowColor = ChaosOrangeDark,
                                height = 52.dp,
                                onClick = { onNavigate(AppScreen.WorldSelect(GameMode.TIME_ATTACK)) },
                                testTag = "time_attack_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CartoonButton(
                                text = stringResource(R.string.menu_endless),
                                icon = Icons.Rounded.AllInclusive,
                                containerColor = ChaosPurple,
                                shadowColor = Color(0xFF5B21B6),
                                height = 52.dp,
                                onClick = onStartEndless,
                                testTag = "endless_button",
                                modifier = Modifier.weight(1f)
                            )
                            CartoonButton(
                                text = stringResource(R.string.menu_daily),
                                icon = Icons.Rounded.Today,
                                containerColor = ChaosBerry,
                                shadowColor = ChaosBerryDark,
                                height = 52.dp,
                                onClick = { onNavigate(AppScreen.DailyChallenge) },
                                testTag = "daily_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CartoonButton(
                                text = stringResource(R.string.menu_customize),
                                icon = Icons.Rounded.Checkroom,
                                containerColor = ChaosYellow,
                                shadowColor = ChaosYellowDark,
                                contentColor = ChaosInk,
                                height = 48.dp,
                                onClick = { onNavigate(AppScreen.Customize) },
                                testTag = "customize_button",
                                modifier = Modifier.weight(1f)
                            )
                            CartoonButton(
                                text = stringResource(R.string.menu_achievements),
                                icon = Icons.Rounded.EmojiEvents,
                                containerColor = ChaosCobalt,
                                shadowColor = ChaosCobaltDark,
                                height = 48.dp,
                                onClick = { onNavigate(AppScreen.Achievements) },
                                testTag = "achievements_button",
                                modifier = Modifier.weight(1f)
                            )
                            CartoonButton(
                                text = "",
                                icon = Icons.Rounded.Settings,
                                containerColor = ChaosCreamCard,
                                shadowColor = ChaosSlate,
                                contentColor = ChaosInk,
                                height = 48.dp,
                                onClick = { onNavigate(AppScreen.Settings) },
                                testTag = "settings_button",
                                modifier = Modifier.width(64.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}
