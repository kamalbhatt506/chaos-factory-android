package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.levels.LevelFactory
import com.example.game.model.*
import kotlin.math.*
import kotlin.random.Random

interface GameEventListener {
    fun onJump(isDouble: Boolean)
    fun onSpring()
    fun onCoin(combo: Int, isGem: Boolean)
    fun onPowerUp()
    fun onCheckpoint()
    fun onSecretFound()
    fun onBotStomp()
    fun onShieldSave()
    fun onChaosEvent()
    fun onDefeat()
    fun onVictory()
}

data class RunStatsDelta(
    val doubleJumps: Int = 0,
    val botsStomped: Int = 0,
    val secretsFound: Int = 0,
    val shieldSaves: Int = 0
)

class GameEngine(
    private val listener: GameEventListener? = null
) {
    // Tuned joyful cartoon platformer physics
    private val gravity = 1780f
    private val moveAccelGround = 2700f
    private val moveAccelAir = 1750f
    private val maxRunSpeed = 315f
    private val frictionGround = 2200f
    private val jumpVel = -665f
    private val doubleJumpVel = -610f
    private val coyoteDuration = 0.11f
    private val jumpBufferDuration = 0.13f

    var level: LevelData = LevelFactory.buildStoryLevel(1)
        private set
    val bobo = BoboState()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()

    var mode: GameMode = GameMode.STORY
        private set
    var phase: GamePhase = GamePhase.PLAYING
        private set
    var dailyDateKey: String = ""
        private set

    var cameraX: Float = 0f
    var cameraY: Float = 0f
    private var cameraSnapped: Boolean = false
    var screenShake: Float = 0f
    var worldTime: Float = 0f
    var elapsedSec: Float = 0f
    var coinsCollected: Int = 0
    var score: Int = 0
    var coinCombo: Int = 0
    var coinComboTimer: Float = 0f
    var chaosEventsEnabled: Boolean = true
    var endlessStartX: Float = 90f
    var endlessMaxDistanceM: Int = 0
    private var endlessCursor: LevelFactory.EndlessCursor? = null
    private val endlessRng = Random(System.currentTimeMillis())

    // Active power-ups map (type -> remaining seconds)
    val activePowerUps = mutableMapOf<PowerUpType, Float>()

    // Checkpoint & respawn
    var spawnX: Float = 90f
    var spawnY: Float = 470f
    var hasCheckpoint: Boolean = false

    // Announcements / funny chaos events
    var announcement: String? = null
    var isChaosWarning: Boolean = false
    private var announcementTimer: Float = 0f
    private var nextChaosTimer: Float = 11f
    private var conveyorSign: Float = 1f

    // Input state
    @Volatile var inputLeft: Boolean = false
    @Volatile var inputRight: Boolean = false
    @Volatile var inputJumpHeld: Boolean = false
    private var pendingJumpPress: Boolean = false

    // Run stats for achievements
    var statsDelta = RunStatsDelta()
        private set

    // Victory / Defeat metadata
    var defeatReason: String = "BONKED!"
    var starsEarned: Int = 0
    var bonusCoinsReward: Int = 0
    var isNewBest: Boolean = false

    // Callback once per terminal event so ViewModel saves progress cleanly
    var onVictoryCallback: ((HudSnapshot, RunStatsDelta) -> Unit)? = null
    var onGameOverCallback: ((HudSnapshot, RunStatsDelta) -> Unit)? = null
    private var terminalReported = false

    fun loadLevel(
        levelData: LevelData,
        gameMode: GameMode,
        chaosEnabled: Boolean,
        dateKey: String = ""
    ) {
        level = levelData
        mode = gameMode
        dailyDateKey = dateKey
        chaosEventsEnabled = chaosEnabled
        phase = GamePhase.PLAYING
        terminalReported = false

        spawnX = levelData.startX
        spawnY = levelData.startY
        hasCheckpoint = false

        bobo.apply {
            x = spawnX
            y = spawnY
            vx = 0f
            vy = 0f
            facing = 1
            onGround = false
            onSticky = false
            onConveyorSpeed = 0f
            coyoteTimer = 0f
            jumpBufferTimer = 0f
            jumpsUsed = 0
            anim = BoboAnim.IDLE
            animTime = 0f
            scaleX = 1f
            scaleY = 1f
            spinAngle = 0f
            invincibleTimer = 0.6f
            shieldHits = 0
            doubleJumpUsedInRun = false
        }

        activePowerUps.clear()
        particles.clear()
        floatingTexts.clear()
        elapsedSec = 0f
        worldTime = 0f
        coinsCollected = 0
        score = 0
        coinCombo = 0
        coinComboTimer = 0f
        screenShake = 0f
        statsDelta = RunStatsDelta()
        conveyorSign = 1f
        nextChaosTimer = 11f
        endlessStartX = levelData.startX
        endlessMaxDistanceM = 0
        endlessCursor = if (gameMode == GameMode.ENDLESS) {
            val lastPlatRight = levelData.platforms.maxOfOrNull { it.x + it.w } ?: 520f
            val maxId = maxOf(
                levelData.platforms.maxOfOrNull { it.id } ?: 100,
                levelData.coins.maxOfOrNull { it.id } ?: 100
            ) + 50
            LevelFactory.EndlessCursor(cursorX = lastPlatRight, nextId = maxId, chunksSpawned = 10)
        } else null

        cameraX = (bobo.x - 110f).coerceAtLeast(0f)
        cameraY = levelData.floorY - 360f
        cameraSnapped = false

        showAnnouncement(GameCatalog.funnyAnnouncements.random(), 3.6f, isChaos = false)
    }

    fun triggerJumpPress() {
        pendingJumpPress = true
        inputJumpHeld = true
    }

    fun releaseJump() {
        inputJumpHeld = false
    }

    fun setPaused(paused: Boolean) {
        if (phase == GamePhase.VICTORY || phase == GamePhase.GAME_OVER) return
        phase = if (paused) GamePhase.PAUSED else GamePhase.PLAYING
    }

    fun respawnAtCheckpoint() {
        if (!hasCheckpoint) return
        phase = GamePhase.PLAYING
        terminalReported = false
        bobo.apply {
            x = spawnX
            y = spawnY
            vx = 0f
            vy = 0f
            onGround = false
            jumpsUsed = 0
            anim = BoboAnim.IDLE
            invincibleTimer = 1.4f
            spinAngle = 0f
            scaleX = 1f
            scaleY = 1f
        }
        // Reset nearby falling boxes so respawn is always fair
        level.fallingBoxes.forEach { box ->
            if (abs(box.x - spawnX) < 380f) {
                box.y = box.startY
                box.vy = 0f
                box.state = 0
                box.timer = 0f
            }
        }
        particles.clear()
        spawnBurst(bobo.x + bobo.w / 2, bobo.y + bobo.h / 2, Color(0xFF2EE59D), 14)
        showAnnouncement("Back in action!", 1.8f)
    }

    fun consumePendingJumpForTest(): Boolean = pendingJumpPress

    fun step(rawDt: Float, viewW: Float, viewH: Float) {
        val dt = rawDt.coerceIn(0f, 0.033f)
        worldTime += dt

        // Update floating text & particles even on Victory/Game Over so animations stay alive!
        updateParticles(dt)
        updateFloatingTexts(dt)

        if (phase == GamePhase.VICTORY) {
            bobo.anim = BoboAnim.VICTORY
            bobo.animTime += dt
            level.exitDoor.openProgress = (level.exitDoor.openProgress + dt * 2.5f).coerceAtMost(1f)
            if (Random.nextFloat() < 0.25f) {
                val colors = listOf(Color(0xFFFFD43B), Color(0xFFFF4D8D), Color(0xFF2EE59D), Color(0xFF00D2FF))
                particles.add(
                    Particle(
                        x = bobo.x + bobo.w / 2f + (Random.nextFloat() - 0.5f) * 140f,
                        y = bobo.y - 40f,
                        vx = (Random.nextFloat() - 0.5f) * 140f,
                        vy = -180f - Random.nextFloat() * 140f,
                        size = 5f + Random.nextFloat() * 6f,
                        color = colors.random(),
                        life = 1.2f,
                        maxLife = 1.2f,
                        gravity = 320f
                    )
                )
            }
            return
        }

        if (phase == GamePhase.GAME_OVER) {
            bobo.anim = BoboAnim.DEFEAT
            bobo.animTime += dt
            return
        }

        if (phase == GamePhase.PAUSED) return

        elapsedSec += dt
        if (announcementTimer > 0f) {
            announcementTimer -= dt
            if (announcementTimer <= 0f) {
                announcement = null
                isChaosWarning = false
            }
        }
        if (coinComboTimer > 0f) {
            coinComboTimer -= dt
            if (coinComboTimer <= 0f) coinCombo = 0
        }
        if (screenShake > 0f) {
            screenShake = (screenShake - dt * 28f).coerceAtLeast(0f)
        }

        // Update power-up durations
        val expired = mutableListOf<PowerUpType>()
        activePowerUps.forEach { (type, rem) ->
            val next = rem - dt
            if (next <= 0f) expired.add(type) else activePowerUps[type] = next
        }
        expired.forEach {
            activePowerUps.remove(it)
            if (it == PowerUpType.SHIELD) bobo.shieldHits = 0
        }

        val slowMoScale = if (activePowerUps.containsKey(PowerUpType.SLOW_MOTION)) 0.45f else 1f
        val obstacleDt = dt * slowMoScale

        // Unexpected funny Chaos Events!
        if (chaosEventsEnabled && !level.hasBoss) {
            nextChaosTimer -= dt
            if (nextChaosTimer <= 0f) {
                triggerRandomChaosEvent()
                nextChaosTimer = 14f + Random.nextFloat() * 8f
            }
        }

        // 1. Update platforms & obstacles
        updatePlatforms(obstacleDt)
        updateGears(obstacleDt)
        updateFallingBoxes(obstacleDt)
        updateElectrics(obstacleDt)
        updateLasers(obstacleDt)
        updateRobots(obstacleDt)
        updateBoss(obstacleDt)

        // 2. Update Bobo movement & jump physics
        updateBoboPhysics(dt)

        // 3. Collect coins, power-ups, checkpoints, secrets
        updateCollectibles(dt)

        // 4. Endless streaming & distance tracking
        if (mode == GameMode.ENDLESS) {
            val distM = ((bobo.x - endlessStartX) / 38f).toInt().coerceAtLeast(0)
            if (distM > endlessMaxDistanceM) {
                score += (distM - endlessMaxDistanceM) * 5
                endlessMaxDistanceM = distM
            }
            val cursor = endlessCursor
            if (cursor != null && cursor.cursorX - bobo.x < 1700f) {
                LevelFactory.appendEndlessChunk(level, cursor, endlessRng)
                // Prune far behind entities for smooth performance
                val cutoff = bobo.x - 1000f
                level.platforms.removeAll { it.x + it.w < cutoff }
                level.gears.removeAll { it.cx + it.radius < cutoff }
                level.coins.removeAll { it.x < cutoff || it.collected }
                level.robots.removeAll { it.x < cutoff || (!it.alive && it.squashedTimer <= 0f) }
                level.fallingBoxes.removeAll { it.x + it.w < cutoff }
                level.electrics.removeAll { it.x + it.w < cutoff }
                level.powerUps.removeAll { it.x < cutoff || it.collected }
            }
        }

        // 5. Responsive camera framing (zooms in cleanly on mobile portrait & frames lower-middle floor!)
        val worldScale = computeWorldScale(viewW, viewH)
        val visibleWorldW = viewW / worldScale
        val visibleWorldH = viewH / worldScale
        val isPortrait = viewH > viewW * 1.05f

        val anchorXFrac = if (isPortrait) 0.28f else 0.34f
        val lookAhead = bobo.facing * (visibleWorldW * if (isPortrait) 0.08f else 0.13f)
        val targetCamX = bobo.x + bobo.w / 2f - visibleWorldW * anchorXFrac + lookAhead
        val maxCamX = if (mode == GameMode.ENDLESS) Float.MAX_VALUE else (level.width - visibleWorldW).coerceAtLeast(0f)
        val clampedCamX = targetCamX.coerceIn(0f, maxCamX)

        // Floor sits around 62% down screen in portrait (clearly above bottom touch controls!)
        // and ~76% down screen in landscape with overhead rafters visible above.
        val floorScreenFrac = if (isPortrait) 0.62f else 0.76f
        val baseCamY = level.floorY - visibleWorldH * floorScreenFrac
        // Gently follow Bobo upward when jumping high or visiting elevated secret alcoves
        val highJumpThreshold = level.floorY - 125f
        val upwardFollow = if (bobo.y < highJumpThreshold) {
            (bobo.y - highJumpThreshold) * if (isPortrait) 0.55f else 0.72f
        } else {
            0f
        }
        val targetCamY = (baseCamY + upwardFollow)
            .coerceIn(baseCamY - 220f, level.floorY - visibleWorldH * (if (isPortrait) 0.55f else 0.68f))

        if (!cameraSnapped) {
            cameraX = clampedCamX
            cameraY = targetCamY
            cameraSnapped = true
        } else {
            cameraX += (clampedCamX - cameraX) * (1f - exp(-8.5f * dt))
            cameraY += (targetCamY - cameraY) * (1f - exp(-6.5f * dt))
        }

        // 6. Check exit door victory
        if (mode != GameMode.ENDLESS && level.exitDoor.unlocked) {
            val d = level.exitDoor
            if (rectsOverlap(bobo.x, bobo.y, bobo.w, bobo.h, d.x + 8f, d.y - d.h, d.w - 16f, d.h)) {
                triggerVictory()
            }
        }
    }

    fun computeWorldScale(viewW: Float, viewH: Float): Float {
        val safeW = viewW.coerceAtLeast(1f)
        val safeH = viewH.coerceAtLeast(1f)
        val isPortrait = safeH > safeW * 1.05f
        return if (isPortrait) {
            // Mobile portrait: zoom in so Bobo, platforms, coins, and gaps are large & bold!
            // ~465 world units across gives crisp sightlines for every jump gap while making Bobo ~2.3x larger on 1080p phones.
            (safeW / 465f).coerceIn(0.75f, 3.6f)
        } else {
            // Desktop / landscape: frame ~500 vertical world units for bold side-scrolling visibility.
            (safeH / 500f).coerceIn(0.75f, 3.2f)
        }
    }

    private fun updatePlatforms(dt: Float) {
        for (p in level.platforms) {
            if (p.compression > 0f) {
                p.compression = (p.compression - dt * 5f).coerceAtLeast(0f)
            }
            when (p.kind) {
                PlatformKind.MOVING_H -> {
                    val prevX = p.x
                    val phase = worldTime * p.moveSpeed + p.movePhase
                    p.x = p.originX + sin(phase) * p.moveRange
                    p.dx = p.x - prevX
                    p.dy = 0f
                    p.vx = if (dt > 0f) p.dx / dt else 0f
                }
                PlatformKind.MOVING_V -> {
                    val prevY = p.y
                    val phase = worldTime * p.moveSpeed + p.movePhase
                    p.y = p.originY + sin(phase) * p.moveRange
                    p.dx = 0f
                    p.dy = p.y - prevY
                    p.vy = if (dt > 0f) p.dy / dt else 0f
                }
                PlatformKind.DISAPPEARING -> {
                    if (p.disappearState == 1) {
                        p.disappearTimer -= dt
                        if (p.disappearTimer <= 0f) {
                            p.disappearState = 2
                            p.disappearTimer = 2.6f
                            spawnBurst(p.x + p.w / 2f, p.y + p.h / 2f, Color(0xFFFFD43B), 8)
                        }
                    } else if (p.disappearState == 2) {
                        p.disappearTimer -= dt
                        if (p.disappearTimer <= 0f) {
                            p.disappearState = 0
                        }
                    }
                }
                PlatformKind.SECRET_COVER -> {
                    val boboCenterX = bobo.x + bobo.w / 2f
                    val boboCenterY = bobo.y + bobo.h / 2f
                    val inside = boboCenterX in (p.x - 16f)..(p.x + p.w + 16f) &&
                        boboCenterY in (p.y - 16f)..(p.y + p.h + 24f)
                    if (inside) {
                        if (!p.secretFound) {
                            p.secretFound = true
                            statsDelta = statsDelta.copy(secretsFound = statsDelta.secretsFound + 1)
                            score += 150
                            listener?.onSecretFound()
                            showAnnouncement("SECRET ROOM FOUND! +150", 2.4f)
                            spawnFloatingText(p.x + p.w / 2f, p.y, "SECRET!", Color(0xFFFFD43B))
                            spawnBurst(p.x + p.w / 2f, p.y + p.h / 2f, Color(0xFFFFD43B), 16)
                        }
                    }
                    val targetAlpha = if (p.secretFound) 0.14f else 1f
                    p.alpha += (targetAlpha - p.alpha) * (1f - exp(-7f * dt))
                }
                else -> {
                    p.dx = 0f
                    p.dy = 0f
                }
            }
        }
    }

    private fun updateGears(dt: Float) {
        for (g in level.gears) {
            g.angle += g.rotSpeed * dt
            // Slightly forgiving circle hitbox for fun fairness
            val bcx = bobo.x + bobo.w / 2f
            val bcy = bobo.y + bobo.h / 2f
            val dist = hypot(bcx - g.cx, bcy - g.cy)
            if (dist < g.radius * 0.80f + 16f) {
                damageBobo("GEAR GRIND!")
            }
        }
    }

    private fun updateFallingBoxes(dt: Float) {
        for (box in level.fallingBoxes) {
            when (box.state) {
                0 -> { // Waiting for Bobo underneath
                    if (abs((bobo.x + bobo.w / 2f) - (box.x + box.w / 2f)) < box.triggerDist &&
                        bobo.y > box.startY - 20f
                    ) {
                        box.state = 1
                        box.timer = 0.55f // clear warning telegraph!
                    }
                }
                1 -> { // Warning shake
                    box.timer -= dt
                    if (box.timer <= 0f) {
                        box.state = 2
                        box.vy = 0f
                    }
                }
                2 -> { // Falling
                    box.vy += 1280f * dt
                    box.y += box.vy * dt
                    if (box.y + box.h >= box.groundY) {
                        box.y = box.groundY - box.h
                        box.vy = 0f
                        box.state = 3
                        box.timer = box.resetDelay
                        screenShake = maxOf(screenShake, 6f)
                        spawnBurst(box.x + box.w / 2f, box.groundY, Color(0xFFD6A86E), 10)
                    } else if (rectsOverlap(bobo.x + 4, bobo.y + 4, bobo.w - 8, bobo.h - 8, box.x + 3, box.y + 3, box.w - 6, box.h - 6)) {
                        damageBobo("SQUASHED BY CRATE!")
                    }
                }
                3 -> { // Resting on floor (acts as a bouncy obstacle you can step over)
                    box.timer -= dt
                    if (box.timer <= 0f) {
                        box.state = 4
                    }
                }
                4 -> { // Resetting smoothly back up
                    box.y -= 260f * dt
                    if (box.y <= box.startY) {
                        box.y = box.startY
                        box.state = 0
                    }
                }
            }
        }
    }

    private fun updateElectrics(dt: Float) {
        for (e in level.electrics) {
            val cycle = e.onDuration + e.offDuration
            val t = (worldTime + e.phaseOffset) % cycle
            e.active = t < e.onDuration
            e.warning = !e.active && (cycle - t) < 0.45f
            if (e.active && rectsOverlap(bobo.x + 5, bobo.y + 5, bobo.w - 10, bobo.h - 10, e.x + 4, e.y + 4, e.w - 8, e.h - 8)) {
                damageBobo("ZAPPED!")
            }
        }
    }

    private fun updateLasers(dt: Float) {
        for (l in level.lasers) {
            val cycle = l.onDuration + l.offDuration
            val t = (worldTime + l.phaseOffset) % cycle
            l.active = t < l.onDuration
            l.warning = !l.active && (cycle - t) < 0.5f
            if (l.active) {
                val minX = min(l.x1, l.x2) - 6f
                val maxX = max(l.x1, l.x2) + 6f
                val minY = min(l.y1, l.y2) - 4f
                val maxY = max(l.y1, l.y2) + 4f
                if (rectsOverlap(bobo.x + 6, bobo.y + 6, bobo.w - 12, bobo.h - 12, minX, minY, maxX - minX, maxY - minY)) {
                    damageBobo("LASER BEAM!")
                }
            }
        }
    }

    private fun updateRobots(dt: Float) {
        for (r in level.robots) {
            if (!r.alive) {
                r.squashedTimer = (r.squashedTimer - dt).coerceAtLeast(0f)
                continue
            }
            r.animTime += dt
            r.x += r.dir * r.speed * dt
            if (r.x <= r.minX) {
                r.x = r.minX
                r.dir = 1
            } else if (r.x >= r.maxX) {
                r.x = r.maxX
                r.dir = -1
            }
            if (rectsOverlap(bobo.x + 3, bobo.y + 2, bobo.w - 6, bobo.h - 2, r.x + 2, r.y + 2, r.w - 4, r.h - 4)) {
                val boboBottom = bobo.y + bobo.h
                val isStomp = bobo.vy > 40f && boboBottom - r.y < 26f
                if (isStomp) {
                    r.alive = false
                    r.squashedTimer = 0.7f
                    bobo.vy = -560f
                    bobo.jumpsUsed = 1
                    score += 120
                    statsDelta = statsDelta.copy(botsStomped = statsDelta.botsStomped + 1)
                    screenShake = maxOf(screenShake, 5f)
                    listener?.onBotStomp()
                    spawnBurst(r.x + r.w / 2f, r.y + r.h / 2f, Color(0xFFFFD43B), 14)
                    spawnFloatingText(r.x + r.w / 2f, r.y - 10f, "BONK! +120", Color(0xFFFFD43B))
                } else {
                    damageBobo("ROBOT BONK!")
                }
            }
        }
    }

    private fun updateBoss(dt: Float) {
        val boss = level.boss
        if (!boss.active || boss.defeated) return
        boss.animTime += dt
        if (boss.hitFlash > 0f) boss.hitFlash = (boss.hitFlash - dt).coerceAtLeast(0f)

        // Hover patrol across arena
        val leftBound = 360f
        val rightBound = 1090f
        boss.x += boss.phaseDir * (135f + (boss.maxHp - boss.hp) * 40f) * dt
        if (boss.x < leftBound) boss.phaseDir = 1f
        if (boss.x > rightBound) boss.phaseDir = -1f
        boss.y = boss.baseY + sin(boss.animTime * 2.4f) * 38f

        // Fire cartoon shock orbs toward Bobo!
        boss.attackTimer -= dt
        if (boss.attackTimer <= 0f) {
            boss.attackTimer = (2.1f - (boss.maxHp - boss.hp) * 0.35f).coerceAtLeast(1.1f)
            val dx = (bobo.x + bobo.w / 2f) - (boss.x + boss.w / 2f)
            val dy = (bobo.y + bobo.h / 2f) - (boss.y + boss.h * 0.7f)
            val len = max(1f, hypot(dx, dy))
            val spd = 280f + (boss.maxHp - boss.hp) * 35f
            boss.orbs.add(
                BossOrb(
                    id = (worldTime * 1000).toInt(),
                    x = boss.x + boss.w / 2f,
                    y = boss.y + boss.h * 0.75f,
                    vx = (dx / len) * spd,
                    vy = (dy / len) * spd
                )
            )
            spawnBurst(boss.x + boss.w / 2f, boss.y + boss.h * 0.75f, Color(0xFFFF595E), 8)
        }

        // Update orbs
        val iter = boss.orbs.iterator()
        while (iter.hasNext()) {
            val orb = iter.next()
            orb.x += orb.vx * dt
            orb.y += orb.vy * dt
            if (orb.x < -100f || orb.x > level.width + 100f || orb.y > level.floorY + 80f || orb.y < -120f) {
                iter.remove()
                continue
            }
            val dist = hypot((bobo.x + bobo.w / 2f) - orb.x, (bobo.y + bobo.h / 2f) - orb.y)
            if (dist < orb.radius + 17f) {
                iter.remove()
                damageBobo("SHOCK ORB!")
            }
        }

        // Bobo vs Boss collision (stomp top to damage!)
        if (rectsOverlap(bobo.x, bobo.y, bobo.w, bobo.h, boss.x + 8f, boss.y + 4f, boss.w - 16f, boss.h - 10f)) {
            val isStomp = bobo.vy > 20f && (bobo.y + bobo.h) - boss.y < 48f
            if (isStomp && boss.hitFlash <= 0f) {
                boss.hp -= 1
                boss.hitFlash = 0.9f
                bobo.vy = -720f
                bobo.jumpsUsed = 1
                screenShake = 12f
                score += 400
                listener?.onBotStomp()
                spawnBurst(boss.x + boss.w / 2f, boss.y + 20f, Color(0xFFFFD43B), 24)
                spawnFloatingText(boss.x + boss.w / 2f, boss.y - 16f, "SMASH! +400", Color(0xFFFFD43B))
                if (boss.hp <= 0) {
                    boss.defeated = true
                    boss.orbs.clear()
                    level.exitDoor.unlocked = true
                    score += 1000
                    showAnnouncement("DR. CLANK-BOT DEFEATED! EXIT OPEN!", 4.0f)
                    spawnBurst(boss.x + boss.w / 2f, boss.y + boss.h / 2f, Color(0xFFFF6B2B), 38)
                } else {
                    showAnnouncement("HIT! ${boss.hp} HP LEFT!", 2.0f)
                }
            } else if (boss.hitFlash <= 0f) {
                damageBobo("CLANK-BOT!")
            }
        }
    }

    private fun updateBoboPhysics(dt: Float) {
        bobo.animTime += dt
        if (bobo.invincibleTimer > 0f) bobo.invincibleTimer = (bobo.invincibleTimer - dt).coerceAtLeast(0f)

        // Blinking timer
        bobo.blinkTimer -= dt
        if (bobo.blinkTimer < -0.14f) bobo.blinkTimer = 1.8f + Random.nextFloat() * 2.4f

        // Smooth squash-and-stretch recovery
        bobo.scaleX += (1f - bobo.scaleX) * (1f - exp(-14f * dt))
        bobo.scaleY += (1f - bobo.scaleY) * (1f - exp(-14f * dt))

        // Spin recovery during double jump
        if (abs(bobo.spinAngle) > 0.01f) {
            bobo.spinAngle *= exp(-9f * dt)
            if (bobo.onGround) bobo.spinAngle = 0f
        }

        // Jump buffer
        if (pendingJumpPress) {
            bobo.jumpBufferTimer = jumpBufferDuration
            pendingJumpPress = false
        } else if (bobo.jumpBufferTimer > 0f) {
            bobo.jumpBufferTimer = (bobo.jumpBufferTimer - dt).coerceAtLeast(0f)
        }

        // Coyote time
        if (bobo.onGround) {
            bobo.coyoteTimer = coyoteDuration
            bobo.jumpsUsed = 0
        } else if (bobo.coyoteTimer > 0f) {
            bobo.coyoteTimer = (bobo.coyoteTimer - dt).coerceAtLeast(0f)
        }

        // Horizontal movement
        val speedMul = if (activePowerUps.containsKey(PowerUpType.SPEED_BOOST)) 1.38f else 1f
        val stickyMul = if (bobo.onSticky) 0.56f else 1f
        val maxSpd = maxRunSpeed * speedMul * stickyMul
        val dirInput = (if (inputRight) 1f else 0f) - (if (inputLeft) 1f else 0f)
        val accel = if (bobo.onGround) moveAccelGround else moveAccelAir

        if (dirInput != 0f) {
            bobo.vx += dirInput * accel * dt
            bobo.vx = bobo.vx.coerceIn(-maxSpd, maxSpd)
            bobo.facing = if (dirInput > 0f) 1 else -1
        } else {
            val decel = if (bobo.onGround) frictionGround else frictionGround * 0.35f
            if (abs(bobo.vx) <= decel * dt) bobo.vx = 0f
            else bobo.vx -= sign(bobo.vx) * decel * dt
        }

        // Execute jump or double jump!
        val jumpMul = if (activePowerUps.containsKey(PowerUpType.SUPER_JUMP)) 1.26f else 1f
        val stickyJumpMul = if (bobo.onSticky) 0.86f else 1f
        if (bobo.jumpBufferTimer > 0f) {
            if (bobo.coyoteTimer > 0f) {
                bobo.vy = jumpVel * jumpMul * stickyJumpMul
                bobo.onGround = false
                bobo.onSticky = false
                bobo.coyoteTimer = 0f
                bobo.jumpBufferTimer = 0f
                bobo.jumpsUsed = 1
                bobo.scaleX = 0.78f
                bobo.scaleY = 1.26f
                listener?.onJump(false)
                spawnDust(bobo.x + bobo.w / 2f, bobo.y + bobo.h, 6)
            } else if (bobo.jumpsUsed < 2) {
                bobo.vy = doubleJumpVel * jumpMul
                bobo.jumpBufferTimer = 0f
                bobo.jumpsUsed = 2
                bobo.scaleX = 0.76f
                bobo.scaleY = 1.28f
                bobo.spinAngle = bobo.facing * 360f
                statsDelta = statsDelta.copy(doubleJumps = statsDelta.doubleJumps + 1)
                listener?.onJump(true)
                particles.add(
                    Particle(
                        x = bobo.x + bobo.w / 2f,
                        y = bobo.y + bobo.h - 4f,
                        vx = 0f, vy = 0f, size = 28f,
                        color = Color(0xFF00E5FF), life = 0.28f, maxLife = 0.28f,
                        gravity = 0f, isRing = true
                    )
                )
            }
        }

        // Variable jump height when button released early
        if (!inputJumpHeld && bobo.vy < -260f) {
            bobo.vy += gravity * 0.9f * dt
        }

        // Apply gravity
        bobo.vy = (bobo.vy + gravity * dt).coerceAtMost(980f)

        // Move horizontally + conveyor speed
        bobo.x += (bobo.vx + bobo.onConveyorSpeed * conveyorSign) * dt
        bobo.x = bobo.x.coerceAtLeast(if (mode == GameMode.ENDLESS) cameraX - 20f else 0f)
        if (mode != GameMode.ENDLESS) {
            bobo.x = bobo.x.coerceAtMost(level.width - bobo.w)
        }

        // Solid horizontal collision (ignore one-way & secret cover)
        for (p in level.platforms) {
            if (p.kind == PlatformKind.ONE_WAY || p.kind == PlatformKind.SECRET_COVER || p.disappearState == 2) continue
            if (rectsOverlap(bobo.x, bobo.y + 4f, bobo.w, bobo.h - 8f, p.x, p.y, p.w, p.h)) {
                val boboCenter = bobo.x + bobo.w / 2f
                val platCenter = p.x + p.w / 2f
                if (boboCenter < platCenter) {
                    bobo.x = p.x - bobo.w
                } else {
                    bobo.x = p.x + p.w
                }
                bobo.vx = 0f
            }
        }

        // Vertical movement & landing collision
        val wasOnGround = bobo.onGround
        val prevBottom = bobo.y + bobo.h
        bobo.y += bobo.vy * dt
        bobo.onGround = false
        bobo.onSticky = false
        bobo.onConveyorSpeed = 0f

        for (p in level.platforms) {
            if (p.kind == PlatformKind.SECRET_COVER || p.disappearState == 2) continue
            val horizOverlap = bobo.x + bobo.w - 5f > p.x && bobo.x + 5f < p.x + p.w
            if (!horizOverlap) continue

            // Landing on top
            if (bobo.vy >= 0f && prevBottom <= p.y + 18f && bobo.y + bobo.h >= p.y) {
                bobo.y = p.y - bobo.h

                if (p.kind == PlatformKind.SPRING || p.kind == PlatformKind.BOUNCE) {
                    val launch = -620f * p.bounceFactor
                    bobo.vy = launch
                    bobo.onGround = false
                    bobo.jumpsUsed = 1
                    bobo.scaleX = 0.72f
                    bobo.scaleY = 1.38f
                    p.compression = 1f
                    listener?.onSpring()
                    spawnBurst(bobo.x + bobo.w / 2f, p.y, if (p.kind == PlatformKind.SPRING) Color(0xFFFF6B2B) else Color(0xFFFF4D8D), 10)
                    continue
                }

                if (!wasOnGround && bobo.vy > 220f) {
                    bobo.scaleX = 1.28f
                    bobo.scaleY = 0.76f
                    spawnDust(bobo.x + bobo.w / 2f, bobo.y + bobo.h, 7)
                }

                bobo.vy = 0f
                bobo.onGround = true
                // Carry with moving platform
                if (p.kind == PlatformKind.MOVING_H || p.kind == PlatformKind.MOVING_V) {
                    bobo.x += p.dx
                    bobo.y += p.dy
                }
                if (p.kind == PlatformKind.CONVEYOR) {
                    bobo.onConveyorSpeed = p.conveyorSpeed
                }
                if (p.kind == PlatformKind.STICKY) {
                    bobo.onSticky = true
                }
                if (p.kind == PlatformKind.DISAPPEARING && p.disappearState == 0) {
                    p.disappearState = 1
                    p.disappearTimer = 0.65f
                }
            } else if (p.kind != PlatformKind.ONE_WAY && bobo.vy < 0f &&
                bobo.y <= p.y + p.h && bobo.y + bobo.h > p.y + p.h
            ) {
                // Head bonk
                bobo.y = p.y + p.h
                bobo.vy = 40f
                bobo.scaleX = 1.2f
                bobo.scaleY = 0.85f
            }
        }

        // Running dust puff
        if (bobo.onGround && abs(bobo.vx) > 210f && Random.nextFloat() < 0.25f) {
            particles.add(
                Particle(
                    x = bobo.x + bobo.w / 2f - bobo.facing * 14f,
                    y = bobo.y + bobo.h - 4f,
                    vx = -bobo.facing * (25f + Random.nextFloat() * 35f),
                    vy = -25f - Random.nextFloat() * 30f,
                    size = 4f + Random.nextFloat() * 4f,
                    color = Color(0xFFFFFFFF).copy(alpha = 0.78f),
                    life = 0.28f,
                    maxLife = 0.28f,
                    gravity = -20f
                )
            )
        }

        // Animation state
        bobo.anim = when {
            !bobo.onGround && bobo.vy < 0f -> BoboAnim.JUMP
            !bobo.onGround && bobo.vy >= 0f -> BoboAnim.FALL
            abs(bobo.vx) > 200f -> BoboAnim.RUN
            abs(bobo.vx) > 25f -> BoboAnim.WALK
            else -> BoboAnim.IDLE
        }

        // Fall into pit check
        if (bobo.y > level.floorY + 230f) {
            triggerDefeat("FELL INTO THE ABYSS!")
        }
    }

    private fun updateCollectibles(dt: Float) {
        val bcx = bobo.x + bobo.w / 2f
        val bcy = bobo.y + bobo.h / 2f
        val hasMagnet = activePowerUps.containsKey(PowerUpType.MAGNET)

        for (c in level.coins) {
            if (c.collected) continue
            c.bobPhase += dt * 4f
            val dist = hypot(bcx - c.x, bcy - c.y)
            if (hasMagnet && dist < 210f) {
                val pull = 560f * dt
                c.x += ((bcx - c.x) / max(1f, dist)) * pull
                c.y += ((bcy - c.y) / max(1f, dist)) * pull
            }
            if (dist < c.radius + 24f) {
                c.collected = true
                coinsCollected += c.value
                coinCombo = (coinCombo + 1).coerceAtMost(8)
                coinComboTimer = 2.0f
                val pts = (if (c.isBonusGem) 150 else 50) + coinCombo * 10
                score += pts
                listener?.onCoin(coinCombo, c.isBonusGem)
                spawnBurst(c.x, c.y, if (c.isBonusGem) Color(0xFF00E5FF) else Color(0xFFFFD43B), if (c.isBonusGem) 12 else 7)
                if (c.isBonusGem) {
                    spawnFloatingText(c.x, c.y - 12f, "+$pts GEM!", Color(0xFF00E5FF))
                }
            }
        }

        for (pu in level.powerUps) {
            if (pu.collected) continue
            pu.bobPhase += dt * 3.5f
            val dist = hypot(bcx - pu.x, bcy - pu.y)
            if (dist < 42f) {
                pu.collected = true
                activePowerUps[pu.type] = pu.type.durationSec
                if (pu.type == PowerUpType.SHIELD) bobo.shieldHits = 1
                score += 100
                listener?.onPowerUp()
                showAnnouncement("${pu.type.badge} ${pu.type.label.uppercase()}!", 2.0f)
                spawnBurst(pu.x, pu.y, pu.type.color, 18)
                spawnFloatingText(pu.x, pu.y - 16f, pu.type.label, pu.type.color)
            }
        }

        for (cp in level.checkpoints) {
            if (cp.activated) {
                cp.waveTime += dt
                continue
            }
            if (abs(bcx - cp.x) < 42f && abs(bobo.y + bobo.h - cp.y) < 90f) {
                cp.activated = true
                hasCheckpoint = true
                spawnX = cp.x - bobo.w / 2f
                spawnY = cp.y - bobo.h - 4f
                listener?.onCheckpoint()
                showAnnouncement("CHECKPOINT SAVED!", 2.0f)
                spawnBurst(cp.x, cp.y - 54f, Color(0xFF2EE59D), 16)
                spawnFloatingText(cp.x, cp.y - 84f, "SAVED!", Color(0xFF2EE59D))
            }
        }
    }

    private fun damageBobo(reason: String) {
        if (bobo.invincibleTimer > 0f || phase != GamePhase.PLAYING) return
        if (bobo.shieldHits > 0 || activePowerUps.containsKey(PowerUpType.SHIELD)) {
            bobo.shieldHits = 0
            activePowerUps.remove(PowerUpType.SHIELD)
            bobo.invincibleTimer = 1.6f
            bobo.vy = -420f
            screenShake = 8f
            statsDelta = statsDelta.copy(shieldSaves = statsDelta.shieldSaves + 1)
            listener?.onShieldSave()
            showAnnouncement("SHIELD SAVED BOBO!", 1.8f)
            spawnBurst(bobo.x + bobo.w / 2f, bobo.y + bobo.h / 2f, Color(0xFF2EE59D), 22)
            return
        }
        triggerDefeat(reason)
    }

    private fun triggerDefeat(reason: String) {
        if (phase != GamePhase.PLAYING) return
        phase = GamePhase.GAME_OVER
        defeatReason = reason
        bobo.anim = BoboAnim.DEFEAT
        bobo.animTime = 0f
        bobo.vy = -460f
        screenShake = 14f
        listener?.onDefeat()
        spawnBurst(bobo.x + bobo.w / 2f, bobo.y + bobo.h / 2f, Color(0xFFFF4757), 24)

        if (!terminalReported) {
            terminalReported = true
            onGameOverCallback?.invoke(buildHudSnapshot(), statsDelta)
        }
    }

    private fun triggerVictory() {
        if (phase != GamePhase.PLAYING) return
        phase = GamePhase.VICTORY
        bobo.anim = BoboAnim.VICTORY
        bobo.animTime = 0f
        bobo.vx = 0f
        bobo.vy = 0f
        val coinRatio = if (level.totalCoins > 0) coinsCollected.toFloat() / level.totalCoins else 1f
        starsEarned = when {
            coinRatio >= 0.85f || (elapsedSec <= level.parTimeSec && coinRatio >= 0.5f) -> 3
            coinRatio >= 0.5f || elapsedSec <= level.parTimeSec * 1.25f -> 2
            else -> 1
        }
        val timeBonus = ((level.parTimeSec - elapsedSec).coerceAtLeast(0f) * 25f).toInt()
        score += 300 + timeBonus + starsEarned * 150
        bonusCoinsReward = when (mode) {
            GameMode.DAILY -> 75 + starsEarned * 15
            GameMode.TIME_ATTACK -> if (elapsedSec <= level.parTimeSec) 45 else 20
            else -> 15 + starsEarned * 10
        }
        listener?.onVictory()
        spawnBurst(bobo.x + bobo.w / 2f, bobo.y + 10f, Color(0xFFFFD43B), 30)

        if (!terminalReported) {
            terminalReported = true
            onVictoryCallback?.invoke(buildHudSnapshot(), statsDelta)
        }
    }

    private fun triggerRandomChaosEvent() {
        val eventIndex = Random.nextInt(4)
        when (eventIndex) {
            0 -> {
                conveyorSign = -conveyorSign
                showAnnouncement("🔄 CONVEYORS REVERSED!", 2.8f, isChaos = true)
            }
            1 -> {
                // Spawn 3 bonus coins slightly ahead of Bobo!
                val baseX = bobo.x + 190f
                for (i in 0 until 3) {
                    level.coins.add(
                        Coin(
                            id = 80000 + (worldTime * 100).toInt() + i,
                            x = baseX + i * 48f,
                            y = bobo.y - 45f - sin(i * 1.0f) * 28f,
                            value = 2
                        )
                    )
                }
                showAnnouncement("✨ BONUS COIN SHOWER!", 2.6f, isChaos = true)
            }
            2 -> {
                activePowerUps[PowerUpType.SUPER_JUMP] = 5f
                showAnnouncement("🎈 BOUNCY SHOES TIME!", 2.6f, isChaos = true)
            }
            else -> {
                showAnnouncement(GameCatalog.funnyAnnouncements.random(), 2.8f, isChaos = false)
            }
        }
        listener?.onChaosEvent()
    }

    fun showAnnouncement(msg: String, duration: Float = 2.5f, isChaos: Boolean = false) {
        announcement = msg
        announcementTimer = duration
        isChaosWarning = isChaos
    }

    private fun spawnDust(x: Float, y: Float, count: Int) {
        repeat(count) {
            particles.add(
                Particle(
                    x = x + (Random.nextFloat() - 0.5f) * 24f,
                    y = y - 2f,
                    vx = (Random.nextFloat() - 0.5f) * 140f,
                    vy = -40f - Random.nextFloat() * 70f,
                    size = 4f + Random.nextFloat() * 5f,
                    color = Color(0xFFFFFFFF).copy(alpha = 0.8f),
                    life = 0.34f,
                    maxLife = 0.34f,
                    gravity = 40f
                )
            )
        }
    }

    private fun spawnBurst(x: Float, y: Float, color: Color, count: Int) {
        repeat(count) { i ->
            val angle = (i.toFloat() / count) * 2f * PI.toFloat() + Random.nextFloat() * 0.4f
            val spd = 90f + Random.nextFloat() * 220f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd - 60f,
                    size = 4f + Random.nextFloat() * 6f,
                    color = color,
                    life = 0.45f + Random.nextFloat() * 0.3f,
                    maxLife = 0.75f,
                    gravity = 460f
                )
            )
        }
    }

    private fun spawnFloatingText(x: Float, y: Float, text: String, color: Color) {
        floatingTexts.add(FloatingText(x, y, -70f, text, color, 1.0f, 1.0f))
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) {
                it.remove()
                continue
            }
            p.vy += p.gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
        }
    }

    private fun updateFloatingTexts(dt: Float) {
        val it = floatingTexts.iterator()
        while (it.hasNext()) {
            val ft = it.next()
            ft.life -= dt
            if (ft.life <= 0f) {
                it.remove()
                continue
            }
            ft.y += ft.vy * dt
        }
    }

    fun buildHudSnapshot(): HudSnapshot {
        val prog = if (mode == GameMode.ENDLESS) {
            ((endlessMaxDistanceM % 100) / 100f)
        } else {
            val totalSpan = (level.exitDoor.x - level.startX).coerceAtLeast(1f)
            ((bobo.x - level.startX) / totalSpan).coerceIn(0f, 1f)
        }
        return HudSnapshot(
            phase = phase,
            mode = mode,
            worldId = level.worldId,
            levelIndex = level.globalIndex,
            localLevel = level.localLevel,
            levelTitle = level.title,
            coinsCollected = coinsCollected,
            coinsTotal = max(1, level.totalCoins),
            score = score,
            elapsedSec = elapsedSec,
            parTimeSec = level.parTimeSec,
            progress = prog,
            activePowerUps = activePowerUps.map { (type, rem) ->
                ActivePowerUpHud(type, rem, type.durationSec)
            },
            announcement = announcement,
            hasCheckpoint = hasCheckpoint,
            bossHp = if (level.hasBoss) level.boss.hp else 0,
            bossMaxHp = if (level.hasBoss) level.boss.maxHp else 0,
            endlessDistanceM = endlessMaxDistanceM,
            starsEarned = starsEarned,
            bonusCoinsReward = bonusCoinsReward,
            isNewBest = isNewBest,
            defeatReason = defeatReason,
            dailyDateKey = dailyDateKey,
            hasShield = bobo.shieldHits > 0 || activePowerUps.containsKey(PowerUpType.SHIELD),
            isChaosWarning = isChaosWarning
        )
    }

    private fun rectsOverlap(
        ax: Float, ay: Float, aw: Float, ah: Float,
        bx: Float, by: Float, bw: Float, bh: Float
    ): Boolean = ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by
}
