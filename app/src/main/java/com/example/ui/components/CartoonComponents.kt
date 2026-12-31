package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.BoboAnim
import com.example.game.model.GameCatalog
import com.example.game.render.BoboRenderer.drawBobo
import com.example.ui.theme.*

@Composable
fun CartoonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ChaosOrange,
    shadowColor: Color = ChaosOrangeDark,
    contentColor: Color = Color.White,
    icon: ImageVector? = null,
    height: Dp = 56.dp,
    enabled: Boolean = true,
    testTag: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "btn_scale"
    )
    val pressOffset = if (pressed && enabled) 4.dp else 0.dp
    val bg = if (enabled) containerColor else Color(0xFF94A3B8)
    val sh = if (enabled) shadowColor else Color(0xFF64748B)
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .height(height + 5.dp)
            .scale(scale)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        // Chunky comic drop shadow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.BottomCenter)
                .background(ChaosInk, shape)
        )
        // Raised face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = pressOffset)
                .clip(shape)
                .background(bg)
                .border(3.dp, ChaosInk, shape)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            // Top glossy bevel highlight
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(6.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = 5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.28f))
            )
            // Bottom shade strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .align(Alignment.BottomCenter)
                    .background(sh.copy(alpha = 0.55f))
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = if (height >= 58.dp) 18.sp else 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CartoonCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = ChaosCreamCard,
    borderColor: Color = ChaosInk,
    cornerRadius: Dp = 22.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 0.dp, y = 4.dp)
                .background(ChaosInk, shape)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(backgroundColor)
                .border(3.dp, borderColor, shape)
                .padding(14.dp),
            content = content
        )
    }
}

@Composable
fun CoinPill(coins: Int, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(ChaosCreamCard)
            .border(2.5.dp, ChaosInk, shape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = "Coins",
            tint = ChaosYellowDark,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = "$coins",
            style = MaterialTheme.typography.labelLarge,
            color = ChaosInk
        )
    }
}

@Composable
fun StarRow(
    earned: Int,
    total: Int = 3,
    starSize: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..total) {
            Icon(
                imageVector = if (i <= earned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = null,
                tint = if (i <= earned) ChaosYellow else ChaosSlate.copy(alpha = 0.45f),
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun BoboPreviewAvatar(
    skinId: String,
    accessoryId: String,
    anim: BoboAnim = BoboAnim.IDLE,
    modifier: Modifier = Modifier.size(110.dp)
) {
    val skin = GameCatalog.skinById(skinId)
    val inf = rememberInfiniteTransition(label = "bobo_preview")
    val animTime by inf.animateFloat(
        initialValue = 0f,
        targetValue = 62.83f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing)
        ),
        label = "bobo_time"
    )
    Canvas(modifier = modifier) {
        val bw = size.width * 0.56f
        val bh = bw * 1.22f
        drawBobo(
            x = (size.width - bw) / 2f,
            y = (size.height - bh) / 2f + size.height * 0.06f,
            w = bw,
            h = bh,
            facing = 1,
            anim = anim,
            animTime = animTime,
            skin = skin,
            accessoryId = accessoryId
        )
    }
}

@Composable
fun CartoonTopBar(
    title: String,
    coins: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .testTag("back_button")
                .clip(CircleShape)
                .background(ChaosCreamCard)
                .border(2.5.dp, ChaosInk, CircleShape)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Go back",
                tint = ChaosInk,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = ChaosInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        CoinPill(coins = coins)
    }
}
