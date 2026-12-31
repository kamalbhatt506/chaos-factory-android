package com.example.game.render

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.game.engine.GameEngine
import com.example.game.model.*
import com.example.game.render.BoboRenderer.drawBobo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object WorldRenderer {

    private val ink = Color(0xFF1A2238)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    fun DrawScope.renderGame(
        engine: GameEngine,
        skin: SkinDef,
        accessoryId: String
    ) {
        val level = engine.level
        val palette = GameCatalog.worldPalettes[level.worldId] ?: GameCatalog.worldPalettes.getValue(WorldId.CRAZY_FACTORY)
        val w = size.width
        val h = size.height
        val scale = engine.computeWorldScale(w, h)

        // 1. Full-Height Multi-Layered Cartoon Factory Interior (softer depth contrast so foreground pops!)
        val floorScreenY = (level.floorY - engine.cameraY) * scale
        drawParallaxBackground(palette, engine.cameraX, engine.worldTime, floorScreenY)

        val shakeX = if (engine.screenShake > 0.2f) sin(engine.worldTime * 80f) * engine.screenShake else 0f
        val shakeY = if (engine.screenShake > 0.2f) cos(engine.worldTime * 92f) * engine.screenShake * 0.7f else 0f

        withTransform({
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            translate(left = -engine.cameraX + shakeX, top = -engine.cameraY + shakeY)
        }) {
            val viewLeft = engine.cameraX - 180f
            val viewRight = engine.cameraX + (w / scale) + 180f
            val viewBottom = engine.cameraY + (h / scale) + 180f

            // Grounded industrial support pillars extending down from solid/conveyor/sticky decks
            drawPlatformSupports(level.platforms, palette, viewLeft, viewRight, viewBottom)

            // Exit door (behind Bobo when dancing!)
            drawExitDoor(level.exitDoor, engine.worldTime, palette)

            // Checkpoints
            for (cp in level.checkpoints) {
                if (cp.x in viewLeft..viewRight) drawCheckpoint(cp, engine.worldTime)
            }

            // Platforms (skip SECRET_COVER until after collectibles/Bobo so it hides secrets!)
            for (p in level.platforms) {
                if (p.kind == PlatformKind.SECRET_COVER) continue
                if (p.x + p.w < viewLeft || p.x > viewRight || p.disappearState == 2) continue
                drawPlatform(p, palette, engine.worldTime)
            }

            // Falling boxes
            for (box in level.fallingBoxes) {
                if (box.x + box.w < viewLeft || box.x > viewRight) continue
                drawFallingBox(box, engine.worldTime)
            }

            // Rotating gears
            for (g in level.gears) {
                if (g.cx + g.radius < viewLeft || g.cx - g.radius > viewRight) continue
                drawGear(g.cx, g.cy, g.radius, g.teeth, g.angle, palette.gearColor)
            }

            // Electric hazards
            for (e in level.electrics) {
                if (e.x + e.w < viewLeft || e.x > viewRight) continue
                drawElectricHazard(e, engine.worldTime)
            }

            // Laser barriers
            for (l in level.lasers) {
                if (l.x1 < viewLeft - 80f || l.x1 > viewRight + 80f) continue
                drawLaserBarrier(l, engine.worldTime)
            }

            // Coins & Gems
            for (c in level.coins) {
                if (c.collected || c.x < viewLeft || c.x > viewRight) continue
                drawCoin(c)
            }

            // Power-ups
            for (pu in level.powerUps) {
                if (pu.collected || pu.x < viewLeft || pu.x > viewRight) continue
                drawPowerUp(pu, engine.worldTime)
            }

            // Robot enemies
            for (r in level.robots) {
                if ((!r.alive && r.squashedTimer <= 0f) || r.x + r.w < viewLeft || r.x > viewRight) continue
                drawRobot(r)
            }

            // Boss DR. CLANK-BOT 9000!
            if (level.boss.active && !level.boss.defeated) {
                drawBoss(level.boss)
            }
            for (orb in level.boss.orbs) {
                drawCircle(Color(0xFFFF1E56).copy(alpha = 0.3f), orb.radius * 1.45f, Offset(orb.x, orb.y))
                drawCircle(Color(0xFFFFD43B), orb.radius, Offset(orb.x, orb.y))
                drawCircle(ink, orb.radius, Offset(orb.x, orb.y), style = Stroke(3.2f))
                drawCircle(Color(0xFFFF1E56), orb.radius * 0.45f, Offset(orb.x, orb.y))
            }

            // BOBO!
            val b = engine.bobo
            drawBobo(
                x = b.x,
                y = b.y,
                w = b.w,
                h = b.h,
                facing = b.facing,
                anim = b.anim,
                animTime = b.animTime,
                scaleX = b.scaleX,
                scaleY = b.scaleY,
                spinAngle = b.spinAngle,
                blinking = b.blinkTimer < 0f,
                invincibleFlash = b.invincibleTimer > 0f,
                skin = skin,
                accessoryId = accessoryId,
                activePowerUps = engine.activePowerUps.keys
            )

            // Secret covers on top (fade smoothly when Bobo enters!)
            for (p in level.platforms) {
                if (p.kind != PlatformKind.SECRET_COVER) continue
                if (p.x + p.w < viewLeft || p.x > viewRight) continue
                drawSecretCover(p, palette, engine.worldTime)
            }

            // Particles & Expanding Rings
            for (pt in engine.particles) {
                val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                if (pt.isRing) {
                    val rr = pt.size * (1.8f - a * 0.8f)
                    drawCircle(
                        color = pt.color.copy(alpha = a * 0.85f),
                        radius = rr,
                        center = Offset(pt.x, pt.y),
                        style = Stroke(width = 4f * a)
                    )
                } else {
                    drawCircle(
                        color = pt.color.copy(alpha = a),
                        radius = pt.size * a.coerceAtLeast(0.35f),
                        center = Offset(pt.x, pt.y)
                    )
                }
            }

            // Floating score/callout popups
            for (ft in engine.floatingTexts) {
                val a = (ft.life / ft.maxLife).coerceIn(0f, 1f)
                textPaint.textSize = 22f
                textPaint.color = ink.copy(alpha = a).toArgb()
                drawContext.canvas.nativeCanvas.drawText(ft.text, ft.x + 2f, ft.y + 2f, textPaint)
                textPaint.color = ft.color.copy(alpha = a).toArgb()
                drawContext.canvas.nativeCanvas.drawText(ft.text, ft.x, ft.y, textPaint)
            }
        }

        // Slow-motion tint vignette
        if (PowerUpType.SLOW_MOTION in engine.activePowerUps) {
            drawRect(
                color = PowerUpType.SLOW_MOTION.color.copy(alpha = 0.14f),
                size = size
            )
        }
    }

    private fun DrawScope.drawParallaxBackground(
        palette: WorldPalette,
        camX: Float,
        time: Float,
        floorScreenY: Float
    ) {
        val w = size.width
        val h = size.height
        val isPortrait = h > w * 1.05f
        val unit = minOf(w, h)

        // Blend bright world palette into a softer, slightly desaturated cartoon factory interior wall
        val wallTop = lerpColor(palette.bgHillFar, Color(0xFF1F2D45), 0.34f)
        val wallMid = lerpColor(palette.skyTop, palette.bgHillFar, 0.56f)
        val wallLow = lerpColor(palette.bgHillNear, Color(0xFF1D273A), 0.44f)

        // 1. Full-height interior wall gradient
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to wallTop,
                0.48f to wallMid,
                1.0f to wallLow
            ),
            size = size
        )

        // 2. Subtle corrugated steel vertical wall panels (slowest parallax)
        val panelW = (unit * 0.14f).coerceIn(58f, 110f)
        val panelShift = -(camX * 0.08f) % panelW
        var px = panelShift - panelW
        var pIdx = 0
        while (px < w + panelW) {
            if (pIdx % 2 == 0) {
                drawRect(
                    color = Color.White.copy(alpha = 0.045f),
                    topLeft = Offset(px, 0f),
                    size = Size(panelW * 0.5f, h)
                )
            }
            drawLine(
                color = ink.copy(alpha = 0.12f),
                start = Offset(px, 0f),
                end = Offset(px, h),
                strokeWidth = 2f
            )
            px += panelW
            pIdx++
        }

        // Riveted horizontal dado wall bands for architectural depth
        val bandPositions = listOf(0.24f, 0.48f, 0.72f)
        for (bp in bandPositions) {
            val by = h * bp
            drawRect(ink.copy(alpha = 0.10f), Offset(0f, by), Size(w, 8f))
            drawRect(Color.White.copy(alpha = 0.07f), Offset(0f, by - 2f), Size(w, 2.5f))
        }

        // 3. Large arched industrial factory windows showing bright exterior sky & sunlit shafts!
        val winSpacing = (unit * 0.58f).coerceIn(240f, 440f)
        val winW = (winSpacing * 0.46f).coerceIn(110f, 185f)
        val winTop = h * if (isPortrait) 0.18f else 0.16f
        val winH = (h * if (isPortrait) 0.25f else 0.34f).coerceIn(150f, 340f)
        val winShift = -(camX * 0.14f) % winSpacing
        var wx = winShift - winSpacing
        while (wx < w + winSpacing) {
            // Soft diagonal sunlight beam pouring from window
            val beamPath = Path().apply {
                moveTo(wx + 8f, winTop + winH)
                lineTo(wx + winW - 8f, winTop + winH)
                lineTo(wx + winW + 95f, h * 0.88f)
                lineTo(wx - 35f, h * 0.88f)
                close()
            }
            drawPath(
                path = beamPath,
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFFFFF8D6).copy(alpha = 0.14f),
                    1.0f to Color.Transparent,
                    startY = winTop + winH,
                    endY = h * 0.88f
                )
            )
            // Outer window frame
            drawRoundRect(
                color = ink.copy(alpha = 0.32f),
                topLeft = Offset(wx - 6f, winTop - 6f),
                size = Size(winW + 12f, winH + 12f),
                cornerRadius = CornerRadius(winW * 0.46f, winW * 0.46f)
            )
            // Bright soft sky pane
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(
                        lerpColor(palette.skyTop, Color.White, 0.22f).copy(alpha = 0.72f),
                        lerpColor(palette.skyBottom, Color.White, 0.3f).copy(alpha = 0.62f)
                    ),
                    startY = winTop,
                    endY = winTop + winH
                ),
                topLeft = Offset(wx, winTop),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(winW * 0.44f, winW * 0.44f)
            )
            // Mullion crossbars
            drawLine(ink.copy(alpha = 0.32f), Offset(wx + winW / 2f, winTop), Offset(wx + winW / 2f, winTop + winH), 5f)
            drawLine(ink.copy(alpha = 0.32f), Offset(wx, winTop + winH * 0.42f), Offset(wx + winW, winTop + winH * 0.42f), 5f)
            drawLine(ink.copy(alpha = 0.32f), Offset(wx, winTop + winH * 0.72f), Offset(wx + winW, winTop + winH * 0.72f), 5f)
            wx += winSpacing
        }

        // 4. Giant slowly rotating interlocking background gears (upper & lower hall depth!)
        val gSpan = (unit * 0.88f).coerceIn(320f, 560f)
        val gShift = -(camX * 0.22f) % gSpan
        var gx = gShift - gSpan
        val gearTint = lerpColor(palette.gearColor, wallMid, 0.62f).copy(alpha = 0.46f)
        val gearTintAlt = lerpColor(palette.bgHillNear, ink, 0.28f).copy(alpha = 0.34f)
        while (gx < w + gSpan) {
            // Upper-mid interlocking pair
            drawSimpleBgGear(gx + gSpan * 0.22f, h * 0.28f, unit * 0.14f, time * 0.28f, gearTint)
            drawSimpleBgGear(gx + gSpan * 0.42f, h * 0.36f, unit * 0.095f, -time * 0.42f, gearTintAlt)
            // Lower-mid giant background gear
            drawSimpleBgGear(gx + gSpan * 0.72f, h * 0.56f, unit * 0.18f, -time * 0.22f, gearTintAlt)
            drawSimpleBgGear(gx + gSpan * 0.50f, h * 0.66f, unit * 0.10f, time * 0.36f, gearTint)
            gx += gSpan
        }

        // 5. Vertical industrial pipes with flange rings, pressure gauges & gentle rising steam puffs
        val pipeSpan = (unit * 0.64f).coerceIn(240f, 440f)
        val pipeShift = -(camX * 0.30f) % pipeSpan
        var ppx = pipeShift - pipeSpan
        var pipeIdx = 0
        val pipeBase = lerpColor(palette.pipeColor, wallLow, 0.55f).copy(alpha = 0.56f)
        val pipeSpec = lerpColor(palette.pipeHighlight, Color.White, 0.35f).copy(alpha = 0.30f)
        while (ppx < w + pipeSpan) {
            val pw = if (pipeIdx % 2 == 0) 30f else 22f
            drawRect(pipeBase, Offset(ppx, 0f), Size(pw, h))
            drawRect(pipeSpec, Offset(ppx + 5f, 0f), Size(pw * 0.22f, h))
            drawLine(ink.copy(alpha = 0.20f), Offset(ppx, 0f), Offset(ppx, h), 2.5f)
            drawLine(ink.copy(alpha = 0.20f), Offset(ppx + pw, 0f), Offset(ppx + pw, h), 2.5f)
            // Flange collars every ~180px
            var fy = h * 0.16f
            while (fy < h) {
                drawRoundRect(
                    color = lerpColor(pipeBase, ink, 0.2f).copy(alpha = 0.6f),
                    topLeft = Offset(ppx - 6f, fy),
                    size = Size(pw + 12f, 12f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                fy += (h * 0.22f).coerceAtLeast(140f)
            }
            // Cartoon steam puff drifting gently up from side valve
            val steamPhase = (time * 0.45f + pipeIdx * 0.37f) % 1f
            val steamY = h * 0.54f - steamPhase * 110f
            val steamA = (1f - steamPhase) * 0.22f
            drawCircle(
                color = Color.White.copy(alpha = steamA),
                radius = 12f + steamPhase * 22f,
                center = Offset(ppx + pw + 10f + sin(steamPhase * 6f) * 8f, steamY)
            )
            // Tiny pressure gauge on alternate pipes
            if (pipeIdx % 2 == 0) {
                val gy = h * 0.45f
                drawCircle(Color(0xFFE2E8F0).copy(alpha = 0.72f), 14f, Offset(ppx + pw / 2f, gy))
                drawCircle(ink.copy(alpha = 0.35f), 14f, Offset(ppx + pw / 2f, gy), style = Stroke(2.5f))
                val needleAng = sin(time * 2.2f + pipeIdx) * 1.1f - 1.57f
                drawLine(
                    Color(0xFFFF4757).copy(alpha = 0.8f),
                    Offset(ppx + pw / 2f, gy),
                    Offset(ppx + pw / 2f + cos(needleAng) * 9f, gy + sin(needleAng) * 9f),
                    2.5f,
                    StrokeCap.Round
                )
            }
            ppx += pipeSpan
            pipeIdx++
        }

        // 6. Soft overhead steel truss rafters + horizontal girder (top depth!)
        val trussH = (h * if (isPortrait) 0.085f else 0.11f).coerceIn(46f, 88f)
        val trussColor = lerpColor(palette.platformTrim, ink, 0.38f).copy(alpha = 0.62f)
        drawRect(trussColor, Offset(0f, 0f), Size(w, trussH * 0.55f))
        val girderY = trussH
        drawRect(trussColor, Offset(0f, girderY - 12f), Size(w, 12f))
        val braceStep = 72f
        val braceShift = -(camX * 0.36f) % braceStep
        var bx = braceShift - braceStep
        while (bx < w + braceStep) {
            drawLine(trussColor, Offset(bx, trussH * 0.5f), Offset(bx + braceStep * 0.5f, girderY - 6f), 5f)
            drawLine(trussColor, Offset(bx + braceStep * 0.5f, girderY - 6f), Offset(bx + braceStep, trussH * 0.5f), 5f)
            bx += braceStep
        }

        // 7. Hanging glowing industrial pendant lamps swaying gently from overhead rafters!
        val lampSpan = (unit * 0.68f).coerceIn(250f, 440f)
        val lampShift = -(camX * 0.42f) % lampSpan
        var lx = lampShift - lampSpan
        var lIdx = 0
        while (lx < w + lampSpan) {
            val sway = sin(time * 1.1f + lIdx * 1.7f) * 5f
            val cordLen = (h * if (isPortrait) 0.09f else 0.12f).coerceIn(48f, 92f)
            val bulbX = lx + sway
            val bulbY = girderY + cordLen
            // Soft warm volumetric light cone
            val conePath = Path().apply {
                moveTo(bulbX - 18f, bulbY + 4f)
                lineTo(bulbX + 18f, bulbY + 4f)
                lineTo(bulbX + 135f, bulbY + h * 0.44f)
                lineTo(bulbX - 135f, bulbY + h * 0.44f)
                close()
            }
            drawPath(
                path = conePath,
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFFFFF3B0).copy(alpha = 0.24f),
                    1.0f to Color.Transparent,
                    startY = bulbY,
                    endY = bulbY + h * 0.44f
                )
            )
            // Cord
            drawLine(ink.copy(alpha = 0.55f), Offset(lx, girderY - 2f), Offset(bulbX, bulbY - 12f), 4f)
            // Metal shade
            drawArc(
                color = lerpColor(palette.accentColor, ink, 0.45f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(bulbX - 24f, bulbY - 18f),
                size = Size(48f, 34f)
            )
            drawArc(
                color = ink.copy(alpha = 0.65f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(bulbX - 24f, bulbY - 18f),
                size = Size(48f, 34f),
                style = Stroke(2.5f)
            )
            // Glowing bulb
            drawCircle(Color(0xFFFFF3B0).copy(alpha = 0.45f), 20f, Offset(bulbX, bulbY + 3f))
            drawCircle(Color(0xFFFFF8D6), 10f, Offset(bulbX, bulbY + 1f))
            lx += lampSpan
            lIdx++
        }

        // 8. Grounded deep sub-floor factory pit shadow behind bottom touch controls
        val subTop = floorScreenY.coerceIn(h * 0.48f, h * 0.90f)
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.28f to ink.copy(alpha = 0.30f),
                1.0f to ink.copy(alpha = 0.68f),
                startY = subTop,
                endY = h
            ),
            topLeft = Offset(0f, subTop),
            size = Size(w, h - subTop)
        )
    }

    private fun DrawScope.drawPlatformSupports(
        platforms: List<Platform>,
        palette: WorldPalette,
        viewLeft: Float,
        viewRight: Float,
        viewBottom: Float
    ) {
        val pillarColor = lerpColor(palette.platformTrim, ink, 0.35f)
        for (p in platforms) {
            if (p.x + p.w < viewLeft || p.x > viewRight) continue
            if (p.kind != PlatformKind.SOLID && p.kind != PlatformKind.CONVEYOR && p.kind != PlatformKind.STICKY) continue
            if (p.h < 40f) continue
            val startY = p.y + p.h - 6f
            val legH = (viewBottom - startY).coerceAtLeast(0f)
            if (legH <= 0f) continue

            // Deep dark backing recessed wall beneath continuous decks
            drawRect(
                color = ink.copy(alpha = 0.24f),
                topLeft = Offset(p.x + 8f, startY),
                size = Size((p.w - 16f).coerceAtLeast(0f), legH)
            )
            // Chunky steel girder legs every ~220 world units
            val legW = 28f
            var lx = p.x + 28f
            while (lx + legW < p.x + p.w - 12f) {
                drawRect(pillarColor.copy(alpha = 0.78f), Offset(lx, startY), Size(legW, legH))
                drawRect(Color.White.copy(alpha = 0.08f), Offset(lx + 4f, startY), Size(5f, legH))
                drawRect(ink.copy(alpha = 0.45f), Offset(lx, startY), Size(legW, legH), style = Stroke(2.5f))
                lx += 220f
            }
        }
    }

    private fun lerpColor(a: Color, b: Color, t: Float): Color {
        val c = t.coerceIn(0f, 1f)
        return Color(
            red = a.red + (b.red - a.red) * c,
            green = a.green + (b.green - a.green) * c,
            blue = a.blue + (b.blue - a.blue) * c,
            alpha = a.alpha + (b.alpha - a.alpha) * c
        )
    }

    private fun DrawScope.drawSimpleBgGear(cx: Float, cy: Float, radius: Float, angle: Float, color: Color) {
        withTransform({ rotate(degrees = Math.toDegrees(angle.toDouble()).toFloat(), pivot = Offset(cx, cy)) }) {
            val toothW = (radius * 0.28f).coerceAtLeast(10f)
            val toothH = (radius * 0.26f).coerceAtLeast(10f)
            for (i in 0 until 8) {
                val a = (i * 45f)
                withTransform({ rotate(degrees = a, pivot = Offset(cx, cy)) }) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(cx - toothW / 2f, cy - radius - toothH * 0.65f),
                        size = Size(toothW, toothH),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }
            drawCircle(color, radius, Offset(cx, cy))
            drawCircle(ink.copy(alpha = 0.16f), radius, Offset(cx, cy), style = Stroke(3f))
            drawCircle(Color.White.copy(alpha = 0.14f), radius * 0.42f, Offset(cx, cy))
            drawCircle(ink.copy(alpha = 0.20f), radius * 0.20f, Offset(cx, cy))
        }
    }

    private fun DrawScope.drawPlatform(p: Platform, palette: WorldPalette, time: Float) {
        val compOffset = p.compression * 8f
        val topY = p.y + compOffset

        when (p.kind) {
            PlatformKind.SPRING -> {
                // Red coiled spring!
                val baseY = p.y + p.h
                drawLine(Color(0xFF4A5D7A), Offset(p.x + 12f, baseY), Offset(p.x + p.w - 12f, topY + 10f), 6f)
                drawLine(Color(0xFF4A5D7A), Offset(p.x + p.w - 12f, baseY), Offset(p.x + 12f, topY + 10f), 6f)
                drawRoundRect(Color(0xFFFF4757), Offset(p.x, topY), Size(p.w, 12f), CornerRadius(6f, 6f))
                drawRoundRect(ink, Offset(p.x, topY), Size(p.w, 12f), CornerRadius(6f, 6f), style = Stroke(3f))
            }
            PlatformKind.BOUNCE -> {
                // Glossy bouncy candy/gummy pad
                drawRoundRect(Color(0xFFFF4D8D), Offset(p.x, topY), Size(p.w, p.h - compOffset * 0.5f), CornerRadius(14f, 14f))
                drawRoundRect(Color(0xFFFF9EC2), Offset(p.x + 10f, topY + 4f), Size(p.w - 20f, 8f), CornerRadius(4f, 4f))
                drawRoundRect(ink, Offset(p.x, topY), Size(p.w, p.h - compOffset * 0.5f), CornerRadius(14f, 14f), style = Stroke(3.2f))
            }
            PlatformKind.CONVEYOR -> {
                drawRoundRect(Color(0xFF2F3E56), Offset(p.x, topY), Size(p.w, p.h), CornerRadius(10f, 10f))
                drawRoundRect(Color(0xFF1A2238), Offset(p.x + 4f, topY + 4f), Size(p.w - 8f, 22f), CornerRadius(6f, 6f))
                // Moving chevron arrows
                val dir = if (p.conveyorSpeed >= 0f) 1f else -1f
                val step = 36f
                val shift = ((time * p.conveyorSpeed) % step + step) % step
                var ax = p.x + shift - step
                while (ax < p.x + p.w - 8f) {
                    if (ax > p.x + 4f) {
                        val arrowPath = Path().apply {
                            moveTo(ax - 6f * dir, topY + 9f)
                            lineTo(ax + 6f * dir, topY + 15f)
                            lineTo(ax - 6f * dir, topY + 21f)
                        }
                        drawPath(arrowPath, Color(0xFFFFD43B), style = Stroke(3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    ax += step
                }
                drawRoundRect(ink, Offset(p.x, topY), Size(p.w, p.h), CornerRadius(10f, 10f), style = Stroke(3.2f))
            }
            PlatformKind.DISAPPEARING -> {
                val shake = if (p.disappearState == 1) sin(time * 65f) * 3f else 0f
                val alpha = if (p.disappearState == 1) 0.55f + 0.45f * sin(time * 36f) else 1f
                drawRoundRect(Color(0xFFFFD43B).copy(alpha = alpha), Offset(p.x + shake, topY), Size(p.w, p.h), CornerRadius(8f, 8f))
                drawRoundRect(ink.copy(alpha = alpha), Offset(p.x + shake, topY), Size(p.w, p.h), CornerRadius(8f, 8f), style = Stroke(3f))
            }
            PlatformKind.STICKY -> {
                drawRoundRect(palette.platformBody, Offset(p.x, topY), Size(p.w, p.h), CornerRadius(10f, 10f))
                // Gooey pink frosting top
                drawRoundRect(Color(0xFFFF69B4), Offset(p.x, topY), Size(p.w, 20f), CornerRadius(10f, 10f))
                var dx = p.x + 18f
                while (dx < p.x + p.w - 16f) {
                    val drip = 8f + abs(sin(dx * 0.1f)) * 12f
                    drawRoundRect(Color(0xFFFF69B4), Offset(dx, topY + 12f), Size(14f, drip), CornerRadius(7f, 7f))
                    dx += 34f
                }
                drawRoundRect(ink, Offset(p.x, topY), Size(p.w, p.h), CornerRadius(10f, 10f), style = Stroke(3.2f))
            }
            else -> {
                val isMoving = p.kind == PlatformKind.MOVING_H || p.kind == PlatformKind.MOVING_V
                val bodyCol = if (isMoving) Color(0xFF00A8CC) else palette.platformBody
                val topCol = if (isMoving) Color(0xFF72EFDD) else palette.platformTop
                drawRoundRect(bodyCol, Offset(p.x, topY), Size(p.w, p.h), CornerRadius(10f, 10f))
                drawRoundRect(topCol, Offset(p.x, topY), Size(p.w, 16f.coerceAtMost(p.h * 0.45f)), CornerRadius(10f, 10f))
                // Cartoon rivets
                if (p.h >= 40f) {
                    var rx = p.x + 22f
                    while (rx < p.x + p.w - 16f) {
                        drawCircle(palette.platformTrim, 4f, Offset(rx, topY + 28f))
                        rx += 58f
                    }
                }
                drawRoundRect(ink, Offset(p.x, topY), Size(p.w, p.h), CornerRadius(10f, 10f), style = Stroke(3.2f))
            }
        }
    }

    private fun DrawScope.drawSecretCover(p: Platform, palette: WorldPalette, time: Float) {
        if (p.alpha <= 0.05f) return
        drawRoundRect(
            color = palette.platformBody.copy(alpha = p.alpha * 0.96f),
            topLeft = Offset(p.x, p.y),
            size = Size(p.w, p.h),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = ink.copy(alpha = p.alpha),
            topLeft = Offset(p.x, p.y),
            size = Size(p.w, p.h),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(3f)
        )
        // Subtle pulsing '?' clue so observant players discover hidden rooms!
        val pulse = 0.55f + 0.45f * sin(time * 4f)
        textPaint.textSize = 30f
        textPaint.color = Color(0xFFFFD43B).copy(alpha = p.alpha * pulse).toArgb()
        drawContext.canvas.nativeCanvas.drawText("?", p.x + p.w / 2f, p.y + p.h / 2f + 10f, textPaint)
    }

    private fun DrawScope.drawGear(cx: Float, cy: Float, radius: Float, teeth: Int, angle: Float, color: Color) {
        withTransform({ rotate(degrees = Math.toDegrees(angle.toDouble()).toFloat(), pivot = Offset(cx, cy)) }) {
            val toothW = (2f * PI.toFloat() * radius / teeth) * 0.48f
            for (i in 0 until teeth) {
                val deg = i * (360f / teeth)
                withTransform({ rotate(degrees = deg, pivot = Offset(cx, cy)) }) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(cx - toothW / 2f, cy - radius - 9f),
                        size = Size(toothW, 18f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(cx - toothW / 2f, cy - radius - 9f),
                        size = Size(toothW, 18f),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(2.6f)
                    )
                }
            }
            drawCircle(color, radius, Offset(cx, cy))
            drawCircle(ink, radius, Offset(cx, cy), style = Stroke(3.2f))
            drawCircle(Color(0xFFFF4757), radius * 0.36f, Offset(cx, cy))
            drawCircle(ink, radius * 0.36f, Offset(cx, cy), style = Stroke(2.6f))
            drawCircle(Color.White.copy(alpha = 0.7f), radius * 0.14f, Offset(cx - radius * 0.08f, cy - radius * 0.08f))
        }
    }

    private fun DrawScope.drawFallingBox(box: FallingBox, time: Float) {
        val shakeX = if (box.state == 1) sin(time * 75f) * 4f else 0f
        drawRoundRect(Color(0xFFD99B52), Offset(box.x + shakeX, box.y), Size(box.w, box.h), CornerRadius(6f, 6f))
        drawLine(Color(0xFF9C6323), Offset(box.x + shakeX + 6f, box.y + 6f), Offset(box.x + shakeX + box.w - 6f, box.y + box.h - 6f), 4f)
        drawLine(Color(0xFF9C6323), Offset(box.x + shakeX + box.w - 6f, box.y + 6f), Offset(box.x + shakeX + 6f, box.y + box.h - 6f), 4f)
        drawRoundRect(ink, Offset(box.x + shakeX, box.y), Size(box.w, box.h), CornerRadius(6f, 6f), style = Stroke(3.2f))
        if (box.state == 1) {
            // Funny warning exclamation mark
            drawCircle(Color(0xFFFF4757), 13f, Offset(box.x + box.w / 2f, box.y - 22f))
            drawCircle(ink, 13f, Offset(box.x + box.w / 2f, box.y - 22f), style = Stroke(2.4f))
            textPaint.textSize = 18f
            textPaint.color = Color.White.toArgb()
            drawContext.canvas.nativeCanvas.drawText("!", box.x + box.w / 2f, box.y - 16f, textPaint)
        }
    }

    private fun DrawScope.drawElectricHazard(e: ElectricHazard, time: Float) {
        // Top & bottom metal caps
        drawRoundRect(Color(0xFF3A4E70), Offset(e.x - 6f, e.y), Size(e.w + 12f, 14f), CornerRadius(4f, 4f))
        drawRoundRect(ink, Offset(e.x - 6f, e.y), Size(e.w + 12f, 14f), CornerRadius(4f, 4f), style = Stroke(2.5f))
        drawRoundRect(Color(0xFF3A4E70), Offset(e.x - 6f, e.y + e.h - 14f), Size(e.w + 12f, 14f), CornerRadius(4f, 4f))
        drawRoundRect(ink, Offset(e.x - 6f, e.y + e.h - 14f), Size(e.w + 12f, 14f), CornerRadius(4f, 4f), style = Stroke(2.5f))

        if (e.active) {
            val midX = e.x + e.w / 2f
            val path = Path().apply {
                moveTo(midX, e.y + 12f)
                val segs = 6
                for (i in 1 until segs) {
                    val yy = e.y + 12f + (e.h - 24f) * (i.toFloat() / segs)
                    val jag = sin(time * 48f + i * 2.1f) * 11f
                    lineTo(midX + jag, yy)
                }
                lineTo(midX, e.y + e.h - 12f)
            }
            drawPath(path, Color(0xFF00E5FF).copy(alpha = 0.55f), style = Stroke(11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, Color(0xFFFFFF99), style = Stroke(4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        } else if (e.warning) {
            drawLine(
                Color(0xFFFFEA00).copy(alpha = 0.5f + 0.5f * sin(time * 32f)),
                Offset(e.x + e.w / 2f, e.y + 12f),
                Offset(e.x + e.w / 2f, e.y + e.h - 12f),
                3f
            )
        }
    }

    private fun DrawScope.drawLaserBarrier(l: LaserBarrier, time: Float) {
        drawCircle(Color(0xFF475569), 11f, Offset(l.x1, l.y1))
        drawCircle(ink, 11f, Offset(l.x1, l.y1), style = Stroke(2.5f))
        drawCircle(Color(0xFF475569), 11f, Offset(l.x2, l.y2))
        drawCircle(ink, 11f, Offset(l.x2, l.y2), style = Stroke(2.5f))

        if (l.active) {
            drawLine(Color(0xFFFF1E56).copy(alpha = 0.35f), Offset(l.x1, l.y1), Offset(l.x2, l.y2), 18f, StrokeCap.Round)
            drawLine(Color(0xFFFF4757), Offset(l.x1, l.y1), Offset(l.x2, l.y2), 8f, StrokeCap.Round)
            drawLine(Color.White, Offset(l.x1, l.y1), Offset(l.x2, l.y2), 3f, StrokeCap.Round)
        } else if (l.warning) {
            val a = 0.35f + 0.5f * sin(time * 30f)
            drawLine(Color(0xFFFF4757).copy(alpha = a), Offset(l.x1, l.y1), Offset(l.x2, l.y2), 3f)
        }
    }

    private fun DrawScope.drawCoin(c: Coin) {
        val bob = sin(c.bobPhase) * 5f
        val spinW = 0.55f + 0.45f * abs(cos(c.bobPhase * 0.7f))
        if (c.isBonusGem) {
            val path = Path().apply {
                moveTo(c.x, c.y + bob - c.radius * 1.25f)
                lineTo(c.x + c.radius * 1.0f * spinW, c.y + bob)
                lineTo(c.x, c.y + bob + c.radius * 1.25f)
                lineTo(c.x - c.radius * 1.0f * spinW, c.y + bob)
                close()
            }
            drawPath(path, Color(0xFF00E5FF))
            drawPath(path, ink, style = Stroke(2.8f, join = StrokeJoin.Round))
            drawCircle(Color.White.copy(alpha = 0.8f), 3.5f, Offset(c.x - 2f, c.y + bob - 4f))
        } else {
            val r = c.radius
            drawOval(Color(0xFFFFD43B), Offset(c.x - r * spinW, c.y + bob - r), Size(r * 2f * spinW, r * 2f))
            drawOval(Color(0xFFFFEFA1), Offset(c.x - r * spinW * 0.55f, c.y + bob - r * 0.55f), Size(r * 1.1f * spinW, r * 1.1f))
            drawOval(ink, Offset(c.x - r * spinW, c.y + bob - r), Size(r * 2f * spinW, r * 2f), style = Stroke(2.6f))
        }
    }

    private fun DrawScope.drawPowerUp(pu: PowerUpItem, time: Float) {
        val bob = sin(pu.bobPhase) * 7f
        val pulse = 1f + sin(time * 6f) * 0.08f
        val r = 21f * pulse
        drawCircle(pu.type.color.copy(alpha = 0.25f), r * 1.45f, Offset(pu.x, pu.y + bob))
        drawCircle(pu.type.color, r, Offset(pu.x, pu.y + bob))
        drawCircle(ink, r, Offset(pu.x, pu.y + bob), style = Stroke(3f))
        textPaint.textSize = 20f
        textPaint.color = Color.White.toArgb()
        drawContext.canvas.nativeCanvas.drawText(pu.type.badge, pu.x, pu.y + bob + 7f, textPaint)
    }

    private fun DrawScope.drawRobot(r: RobotEnemy) {
        val sy = if (r.alive) 1f else 0.35f
        val yOff = if (r.alive) 0f else r.h * 0.65f
        withTransform({
            translate(r.x + r.w / 2f, r.y + r.h / 2f + yOff)
            scale(scaleX = 1f, scaleY = sy)
        }) {
            val w = r.w
            val h = r.h
            drawRoundRect(Color(0xFFFF595E), Offset(-w / 2f, -h / 2f), Size(w, h * 0.85f), CornerRadius(10f, 10f))
            drawRoundRect(ink, Offset(-w / 2f, -h / 2f), Size(w, h * 0.85f), CornerRadius(10f, 10f), style = Stroke(3f))
            // Visor
            drawRoundRect(Color(0xFF1A2238), Offset(-w * 0.38f, -h * 0.24f), Size(w * 0.76f, h * 0.30f), CornerRadius(5f, 5f))
            val eyeShift = r.dir * 3f
            drawCircle(Color(0xFFFFEA00), 4.5f, Offset(-6f + eyeShift, -h * 0.09f))
            drawCircle(Color(0xFFFFEA00), 4.5f, Offset(8f + eyeShift, -h * 0.09f))
            // Treads
            val wheel = r.animTime * 10f
            drawCircle(Color(0xFF475569), 8f, Offset(-11f, h * 0.36f))
            drawCircle(ink, 8f, Offset(-11f, h * 0.36f), style = Stroke(2.4f))
            drawCircle(Color(0xFF475569), 8f, Offset(11f, h * 0.36f))
            drawCircle(ink, 8f, Offset(11f, h * 0.36f), style = Stroke(2.4f))
            drawCircle(Color.White, 2f, Offset(-11f + cos(wheel) * 3f, h * 0.36f + sin(wheel) * 3f))
        }
    }

    private fun DrawScope.drawBoss(boss: BossState) {
        val flash = boss.hitFlash > 0f && ((boss.animTime * 22f).toInt() % 2 == 0)
        val bodyColor = if (flash) Color.White else Color(0xFF8B5CF6)
        val cx = boss.x + boss.w / 2f
        val cy = boss.y + boss.h / 2f

        // Hover jet flame underneath
        val flameH = 26f + abs(sin(boss.animTime * 35f)) * 18f
        drawOval(Color(0xFFFFB703), Offset(cx - 22f, boss.y + boss.h - 10f), Size(44f, flameH))
        drawOval(Color(0xFFFF4757), Offset(cx - 12f, boss.y + boss.h - 10f), Size(24f, flameH * 0.7f))

        // Giant chassis
        drawRoundRect(bodyColor, Offset(boss.x, boss.y), Size(boss.w, boss.h), CornerRadius(24f, 24f))
        drawRoundRect(ink, Offset(boss.x, boss.y), Size(boss.w, boss.h), CornerRadius(24f, 24f), style = Stroke(4.5f))

        // Stomp target arrow on top of head!
        val bounce = sin(boss.animTime * 8f) * 5f
        val arrowY = boss.y - 26f + bounce
        drawPath(
            Path().apply {
                moveTo(cx - 12f, arrowY - 12f)
                lineTo(cx + 12f, arrowY - 12f)
                lineTo(cx, arrowY + 4f)
                close()
            },
            Color(0xFFFFD43B)
        )

        // Grumpy screen face
        drawRoundRect(ink, Offset(boss.x + 16f, boss.y + 24f), Size(boss.w - 32f, 44f), CornerRadius(10f, 10f))
        drawCircle(Color(0xFFFF1E56), 9f, Offset(cx - 20f, boss.y + 46f))
        drawCircle(Color(0xFFFF1E56), 9f, Offset(cx + 20f, boss.y + 46f))
        // Angry brows
        drawLine(Color(0xFFFFD43B), Offset(cx - 32f, boss.y + 30f), Offset(cx - 10f, boss.y + 38f), 4f, StrokeCap.Round)
        drawLine(Color(0xFFFFD43B), Offset(cx + 32f, boss.y + 30f), Offset(cx + 10f, boss.y + 38f), 4f, StrokeCap.Round)
        // Zig-zag mouth
        drawLine(Color(0xFFFFD43B), Offset(cx - 24f, boss.y + 84f), Offset(cx + 24f, boss.y + 84f), 4.5f, StrokeCap.Round)
    }

    private fun DrawScope.drawCheckpoint(cp: Checkpoint, time: Float) {
        drawRoundRect(Color(0xFF64748B), Offset(cp.x - 4f, cp.y - 82f), Size(8f, 82f), CornerRadius(4f, 4f))
        drawRoundRect(ink, Offset(cp.x - 4f, cp.y - 82f), Size(8f, 82f), CornerRadius(4f, 4f), style = Stroke(2.4f))
        val wave = if (cp.activated) sin(time * 8f) * 4f else 0f
        val flagColor = if (cp.activated) Color(0xFF2EE59D) else Color(0xFFFF6B2B)
        val flagPath = Path().apply {
            moveTo(cp.x + 4f, cp.y - 78f)
            lineTo(cp.x + 44f, cp.y - 62f + wave)
            lineTo(cp.x + 4f, cp.y - 44f)
            close()
        }
        drawPath(flagPath, flagColor)
        drawPath(flagPath, ink, style = Stroke(2.6f, join = StrokeJoin.Round))
    }

    private fun DrawScope.drawExitDoor(door: ExitDoor, time: Float, palette: WorldPalette) {
        val pulse = 0.85f + 0.15f * sin(time * 5f)
        if (door.unlocked) {
            drawCircle(
                Color(0xFFFFD43B).copy(alpha = 0.28f * pulse),
                radius = 74f,
                center = Offset(door.x + door.w / 2f, door.y - door.h / 2f)
            )
        }
        // Frame
        drawRoundRect(
            if (door.unlocked) Color(0xFFFFD43B) else Color(0xFF64748B),
            Offset(door.x - 8f, door.y - door.h - 8f),
            Size(door.w + 16f, door.h + 8f),
            CornerRadius(24f, 24f)
        )
        drawRoundRect(
            ink,
            Offset(door.x - 8f, door.y - door.h - 8f),
            Size(door.w + 16f, door.h + 8f),
            CornerRadius(24f, 24f),
            style = Stroke(3.6f)
        )
        // Inside portal glow
        drawRoundRect(
            if (door.unlocked) Color(0xFF2EE59D) else Color(0xFF334155),
            Offset(door.x + 2f, door.y - door.h + 4f),
            Size(door.w - 4f, door.h - 4f),
            CornerRadius(18f, 18f)
        )
        // Sign text
        textPaint.textSize = 15f
        textPaint.color = ink.toArgb()
        drawContext.canvas.nativeCanvas.drawText(
            if (door.unlocked) "EXIT" else "LOCKED",
            door.x + door.w / 2f,
            door.y - door.h - 18f + sin(time * 6f) * 3f,
            textPaint
        )
    }
}
