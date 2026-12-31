package com.example.game.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.model.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object BoboRenderer {

    private val ink = Color(0xFF1A2238)

    fun DrawScope.drawBobo(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        facing: Int,
        anim: BoboAnim,
        animTime: Float,
        scaleX: Float = 1f,
        scaleY: Float = 1f,
        spinAngle: Float = 0f,
        blinking: Boolean = false,
        invincibleFlash: Boolean = false,
        skin: SkinDef = GameCatalog.skins.first(),
        accessoryId: String = "none",
        activePowerUps: Set<PowerUpType> = emptySet()
    ) {
        if (invincibleFlash && ((animTime * 20).toInt() % 2 == 0)) return

        val cx = x + w / 2f
        val cy = y + h / 2f
        val outlineW = (w * 0.085f).coerceIn(2.6f, 4.5f)

        // Power-up auras behind Bobo
        if (PowerUpType.MAGNET in activePowerUps) {
            val pulse = 0.85f + 0.15f * sin(animTime * 8f)
            drawCircle(
                color = PowerUpType.MAGNET.color.copy(alpha = 0.16f),
                radius = w * 1.15f * pulse,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = PowerUpType.MAGNET.color.copy(alpha = 0.48f),
                radius = w * 1.15f * pulse,
                center = Offset(cx, cy),
                style = Stroke(width = 2.5f)
            )
        }
        if (PowerUpType.SPEED_BOOST in activePowerUps) {
            for (i in 1..2) {
                drawLine(
                    color = PowerUpType.SPEED_BOOST.color.copy(alpha = 0.65f - i * 0.2f),
                    start = Offset(cx - facing * (w * 0.55f + i * 10f), cy - 8f + i * 12f),
                    end = Offset(cx - facing * (w * 1.2f + i * 16f), cy - 8f + i * 12f),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
        }

        val walkCycle = when (anim) {
            BoboAnim.RUN -> sin(animTime * 19f)
            BoboAnim.WALK -> sin(animTime * 11f)
            BoboAnim.VICTORY -> sin(animTime * 14f)
            else -> 0f
        }
        val bobY = when (anim) {
            BoboAnim.IDLE -> sin(animTime * 3.8f) * (h * 0.03f)
            BoboAnim.VICTORY -> -abs(sin(animTime * 9f)) * (h * 0.18f)
            BoboAnim.RUN -> -abs(sin(animTime * 19f)) * (h * 0.07f)
            else -> 0f
        }
        val lean = when (anim) {
            BoboAnim.RUN -> facing * 8f
            BoboAnim.WALK -> facing * 3.5f
            BoboAnim.DEFEAT -> sin(animTime * 22f) * 14f
            else -> 0f
        }

        withTransform({
            translate(left = cx, top = cy + bobY)
            rotate(degrees = spinAngle + lean)
            scale(scaleX = scaleX * facing.toFloat(), scaleY = scaleY)
        }) {
            val bw = w * 0.94f
            val bh = h * 0.78f
            val bodyTop = -bh * 0.56f

            // Cape behind body if equipped!
            if (accessoryId == "cape") {
                val flutter = sin(animTime * 12f) * 6f
                val capePath = Path().apply {
                    moveTo(-bw * 0.35f, bodyTop + bh * 0.42f)
                    lineTo(-bw * 0.78f - abs(walkCycle) * 8f, bodyTop + bh * 0.92f + flutter)
                    lineTo(-bw * 0.15f, bodyTop + bh * 0.85f - flutter * 0.4f)
                    close()
                }
                drawPath(capePath, Color(0xFFFF4757))
                drawPath(capePath, ink, style = Stroke(width = outlineW * 0.8f, join = StrokeJoin.Round))
            }

            // Stubby animated feet
            val footL = walkCycle * 9f
            val footR = -walkCycle * 9f
            drawRoundRect(
                color = skin.gloveColor,
                topLeft = Offset(-bw * 0.36f + footL, bh * 0.25f),
                size = Size(bw * 0.32f, h * 0.20f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = ink,
                topLeft = Offset(-bw * 0.36f + footL, bh * 0.25f),
                size = Size(bw * 0.32f, h * 0.20f),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = outlineW * 0.85f)
            )
            drawRoundRect(
                color = skin.gloveColor,
                topLeft = Offset(bw * 0.05f + footR, bh * 0.25f),
                size = Size(bw * 0.32f, h * 0.20f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = ink,
                topLeft = Offset(bw * 0.05f + footR, bh * 0.25f),
                size = Size(bw * 0.32f, h * 0.20f),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = outlineW * 0.85f)
            )

            // Back waving arm
            val armSwing = when (anim) {
                BoboAnim.VICTORY -> -32f
                BoboAnim.JUMP, BoboAnim.FALL -> -24f
                else -> -walkCycle * 10f
            }
            drawCircle(
                color = skin.gloveColor,
                radius = bw * 0.16f,
                center = Offset(-bw * 0.50f, bodyTop + bh * 0.55f + armSwing * 0.35f)
            )
            drawCircle(
                color = ink,
                radius = bw * 0.16f,
                center = Offset(-bw * 0.50f, bodyTop + bh * 0.55f + armSwing * 0.35f),
                style = Stroke(width = outlineW * 0.8f)
            )

            // Main chunky rounded cartoon body
            drawRoundRect(
                color = skin.bodyColor,
                topLeft = Offset(-bw / 2f, bodyTop),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bw * 0.48f, bw * 0.48f)
            )
            // Lower cel shade
            drawRoundRect(
                color = skin.bodyShade.copy(alpha = 0.55f),
                topLeft = Offset(-bw / 2f + 2f, bodyTop + bh * 0.58f),
                size = Size(bw - 4f, bh * 0.40f),
                cornerRadius = CornerRadius(bw * 0.36f, bw * 0.36f)
            )
            // Glossy cartoon highlight
            drawOval(
                color = Color.White.copy(alpha = 0.5f),
                topLeft = Offset(-bw * 0.28f, bodyTop + bh * 0.08f),
                size = Size(bw * 0.32f, bh * 0.15f)
            )
            // Bold ink outline
            drawRoundRect(
                color = ink,
                topLeft = Offset(-bw / 2f, bodyTop),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bw * 0.48f, bw * 0.48f),
                style = Stroke(width = outlineW)
            )

            // Tiny chest gear badge
            drawCircle(
                color = skin.accentColor,
                radius = bw * 0.12f,
                center = Offset(0f, bodyTop + bh * 0.78f)
            )
            drawCircle(
                color = ink,
                radius = bw * 0.12f,
                center = Offset(0f, bodyTop + bh * 0.78f),
                style = Stroke(width = outlineW * 0.6f)
            )

            // Cheeky blushing ovals
            drawOval(
                color = Color(0xFFFF7AA2).copy(alpha = 0.65f),
                topLeft = Offset(-bw * 0.34f, bodyTop + bh * 0.48f),
                size = Size(bw * 0.18f, bh * 0.10f)
            )
            drawOval(
                color = Color(0xFFFF7AA2).copy(alpha = 0.65f),
                topLeft = Offset(bw * 0.18f, bodyTop + bh * 0.48f),
                size = Size(bw * 0.18f, bh * 0.10f)
            )

            // Big expressive cartoon eyes!
            val eyeY = bodyTop + bh * 0.34f
            val eyeLX = -bw * 0.11f
            val eyeRX = bw * 0.21f
            val eyeR = bw * 0.18f

            when {
                anim == BoboAnim.DEFEAT -> {
                    // Funny X eyes!
                    for (ex in listOf(eyeLX, eyeRX)) {
                        drawLine(ink, Offset(ex - 5f, eyeY - 5f), Offset(ex + 5f, eyeY + 5f), outlineW * 0.9f, StrokeCap.Round)
                        drawLine(ink, Offset(ex + 5f, eyeY - 5f), Offset(ex - 5f, eyeY + 5f), outlineW * 0.9f, StrokeCap.Round)
                    }
                }
                anim == BoboAnim.VICTORY -> {
                    // Happy crescent eyes
                    for (ex in listOf(eyeLX, eyeRX)) {
                        drawArc(
                            color = ink,
                            startAngle = 195f,
                            sweepAngle = 150f,
                            useCenter = false,
                            topLeft = Offset(ex - eyeR * 0.75f, eyeY - eyeR * 0.45f),
                            size = Size(eyeR * 1.5f, eyeR * 1.2f),
                            style = Stroke(width = outlineW * 0.9f, cap = StrokeCap.Round)
                        )
                    }
                }
                blinking -> {
                    for (ex in listOf(eyeLX, eyeRX)) {
                        drawLine(ink, Offset(ex - eyeR * 0.7f, eyeY), Offset(ex + eyeR * 0.7f, eyeY), outlineW * 0.85f, StrokeCap.Round)
                    }
                }
                else -> {
                    for (ex in listOf(eyeLX, eyeRX)) {
                        drawCircle(Color.White, eyeR, Offset(ex, eyeY))
                        drawCircle(ink, eyeR, Offset(ex, eyeY), style = Stroke(width = outlineW * 0.65f))
                        val lookY = when (anim) {
                            BoboAnim.JUMP -> -2f
                            BoboAnim.FALL -> 2.5f
                            else -> 0f
                        }
                        drawCircle(ink, eyeR * 0.50f, Offset(ex + eyeR * 0.18f, eyeY + lookY))
                        drawCircle(Color.White, eyeR * 0.22f, Offset(ex + eyeR * 0.04f, eyeY - eyeR * 0.22f + lookY))
                    }
                }
            }

            // Shades accessory!
            if (accessoryId == "shades") {
                drawRoundRect(
                    color = Color(0xFF1E293B),
                    topLeft = Offset(eyeLX - eyeR, eyeY - eyeR * 0.68f),
                    size = Size(eyeR * 2f, eyeR * 1.3f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = Color(0xFF1E293B),
                    topLeft = Offset(eyeRX - eyeR, eyeY - eyeR * 0.68f),
                    size = Size(eyeR * 2f, eyeR * 1.3f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawLine(Color(0xFF1E293B), Offset(eyeLX + eyeR, eyeY - 2f), Offset(eyeRX - eyeR, eyeY - 2f), 4f)
                drawLine(Color.White.copy(alpha = 0.6f), Offset(eyeLX - eyeR * 0.5f, eyeY - eyeR * 0.35f), Offset(eyeLX + eyeR * 0.2f, eyeY + eyeR * 0.2f), 2.5f, StrokeCap.Round)
            }

            // Expressive mouth
            val mouthY = bodyTop + bh * 0.57f
            when (anim) {
                BoboAnim.FALL -> {
                    drawOval(ink, Offset(-2f, mouthY - 2f), Size(12f, 10f))
                    drawOval(Color(0xFFFF6B6B), Offset(0f, mouthY + 2f), Size(8f, 5f))
                }
                BoboAnim.DEFEAT -> {
                    drawArc(ink, 180f, 180f, false, Offset(-6f, mouthY), Size(18f, 10f), style = Stroke(outlineW * 0.8f))
                    drawOval(Color(0xFFFF65A3), Offset(2f, mouthY + 3f), Size(7f, 9f))
                }
                BoboAnim.VICTORY -> {
                    drawArc(Color(0xFF9B1B30), 0f, 180f, true, Offset(-8f, mouthY - 4f), Size(22f, 14f))
                    drawArc(ink, 0f, 180f, true, Offset(-8f, mouthY - 4f), Size(22f, 14f), style = Stroke(outlineW * 0.7f))
                }
                else -> {
                    drawArc(
                        color = ink,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(-6f, mouthY - 5f),
                        size = Size(20f, 11f),
                        style = Stroke(width = outlineW * 0.75f, cap = StrokeCap.Round)
                    )
                }
            }

            // Front waving arm
            val frontArmY = when (anim) {
                BoboAnim.VICTORY -> -bh * 0.30f + sin(animTime * 18f) * 6f
                BoboAnim.JUMP, BoboAnim.FALL -> -bh * 0.25f
                else -> walkCycle * 8f
            }
            drawCircle(
                color = skin.gloveColor,
                radius = bw * 0.16f,
                center = Offset(bw * 0.48f, bodyTop + bh * 0.54f + frontArmY * 0.45f)
            )
            drawCircle(
                color = ink,
                radius = bw * 0.16f,
                center = Offset(bw * 0.48f, bodyTop + bh * 0.54f + frontArmY * 0.45f),
                style = Stroke(width = outlineW * 0.8f)
            )

            // Headgear accessories
            when (accessoryId) {
                "hardhat" -> {
                    drawArc(
                        color = Color(0xFFFFD43B),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(-bw * 0.46f, bodyTop - bh * 0.28f),
                        size = Size(bw * 0.92f, bh * 0.56f)
                    )
                    drawArc(
                        color = ink,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(-bw * 0.46f, bodyTop - bh * 0.28f),
                        size = Size(bw * 0.92f, bh * 0.56f),
                        style = Stroke(width = outlineW * 0.8f)
                    )
                    drawRoundRect(
                        color = Color(0xFFFFC107),
                        topLeft = Offset(-bw * 0.52f, bodyTop - 3f),
                        size = Size(bw * 1.12f, 8f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(-bw * 0.52f, bodyTop - 3f),
                        size = Size(bw * 1.12f, 8f),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(width = outlineW * 0.65f)
                    )
                }
                "propeller" -> {
                    val bladeW = 14f + abs(sin(animTime * 22f)) * 18f
                    drawArc(Color(0xFFFF4D8D), 180f, 180f, true, Offset(-bw * 0.4f, bodyTop - bh * 0.20f), Size(bw * 0.8f, bh * 0.40f))
                    drawArc(ink, 180f, 180f, true, Offset(-bw * 0.4f, bodyTop - bh * 0.20f), Size(bw * 0.8f, bh * 0.40f), style = Stroke(outlineW * 0.7f))
                    drawLine(ink, Offset(0f, bodyTop - bh * 0.20f), Offset(0f, bodyTop - bh * 0.36f), outlineW)
                    drawRoundRect(Color(0xFFFFD43B), Offset(-bladeW / 2f, bodyTop - bh * 0.42f), Size(bladeW, 6f), CornerRadius(3f, 3f))
                    drawRoundRect(ink, Offset(-bladeW / 2f, bodyTop - bh * 0.42f), Size(bladeW, 6f), CornerRadius(3f, 3f), style = Stroke(2f))
                }
                "crown" -> {
                    val crownPath = Path().apply {
                        moveTo(-bw * 0.34f, bodyTop + 2f)
                        lineTo(-bw * 0.38f, bodyTop - bh * 0.30f)
                        lineTo(-bw * 0.12f, bodyTop - bh * 0.12f)
                        lineTo(0f, bodyTop - bh * 0.38f)
                        lineTo(bw * 0.12f, bodyTop - bh * 0.12f)
                        lineTo(bw * 0.38f, bodyTop - bh * 0.30f)
                        lineTo(bw * 0.34f, bodyTop + 2f)
                        close()
                    }
                    drawPath(crownPath, Color(0xFFFFD43B))
                    drawPath(crownPath, ink, style = Stroke(outlineW * 0.75f, join = StrokeJoin.Round))
                    drawCircle(Color(0xFFFF4D8D), 3.5f, Offset(0f, bodyTop - bh * 0.12f))
                }
                else -> {
                    // Classic glowing bouncy antenna bobble!
                    val wiggle = sin(animTime * 7f) * 4f
                    drawLine(
                        color = ink,
                        start = Offset(0f, bodyTop + 1f),
                        end = Offset(wiggle, bodyTop - bh * 0.34f),
                        strokeWidth = outlineW * 0.9f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = skin.accentColor.copy(alpha = 0.35f),
                        radius = bw * 0.20f,
                        center = Offset(wiggle, bodyTop - bh * 0.38f)
                    )
                    drawCircle(
                        color = skin.accentColor,
                        radius = bw * 0.13f,
                        center = Offset(wiggle, bodyTop - bh * 0.38f)
                    )
                    drawCircle(
                        color = ink,
                        radius = bw * 0.13f,
                        center = Offset(wiggle, bodyTop - bh * 0.38f),
                        style = Stroke(width = outlineW * 0.65f)
                    )
                }
            }

            // Defeat dizzy stars!
            if (anim == BoboAnim.DEFEAT) {
                for (i in 0 until 3) {
                    val ang = animTime * 5f + i * 2.09f
                    val sx = cos(ang) * (bw * 0.55f)
                    val sy = bodyTop - bh * 0.38f + sin(ang) * 7f
                    drawCircle(Color(0xFFFFD43B), 5.5f, Offset(sx, sy))
                    drawCircle(ink, 5.5f, Offset(sx, sy), style = Stroke(1.8f))
                }
            }
        }

        // Shield bubble drawn outside facing flip so gloss always faces top-left
        if (PowerUpType.SHIELD in activePowerUps) {
            val pulse = 1f + sin(animTime * 6f) * 0.05f
            val r = maxOf(w, h) * 0.72f * pulse
            drawCircle(
                color = PowerUpType.SHIELD.color.copy(alpha = 0.20f),
                radius = r,
                center = Offset(cx, cy + bobY)
            )
            drawCircle(
                color = PowerUpType.SHIELD.color,
                radius = r,
                center = Offset(cx, cy + bobY),
                style = Stroke(width = 3.5f)
            )
            drawArc(
                color = Color.White.copy(alpha = 0.75f),
                startAngle = 210f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.78f, cy + bobY - r * 0.78f),
                size = Size(r * 1.56f, r * 1.56f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
        }
    }
}
