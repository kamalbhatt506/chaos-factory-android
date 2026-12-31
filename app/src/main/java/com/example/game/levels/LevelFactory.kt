package com.example.game.levels

import com.example.game.model.*
import kotlin.math.abs
import kotlin.random.Random

object LevelFactory {

    const val FLOOR_Y = 540f

    private val levelTitles = mapOf(
        1 to listOf(
            "Clock In, Freak Out",
            "Conveyor Commotion",
            "Crate Escape",
            "Gear Head Alley",
            "Spring Fever",
            "Who Turned On Speed?",
            "Secret Breakroom",
            "Wobbly Catwalk",
            "Rush Hour Rumble",
            "Foreman's Finale"
        ),
        2 to listOf(
            "Spark Starter",
            "Static Surprise",
            "Zap & Hop",
            "Volt Conveyors",
            "Tesla Timing",
            "Short Circuit",
            "Arc Reactor Dash",
            "Don't Lick the Coil",
            "High Voltage Leap",
            "Breaker Blowout"
        ),
        3 to listOf(
            "Sugar Rush Gate",
            "Gummy Bounce Bay",
            "Frosting Sloth Zone",
            "Lollipop Spinners",
            "Caramel Catapult",
            "Jellybean Juggle",
            "Sprinkle Secret",
            "Double Bounce Blvd",
            "Sticky Situation",
            "Sweet Escape Core"
        ),
        4 to listOf(
            "Boot Sequence",
            "Beep Boop Patrol",
            "Laser Limbo",
            "Assembly Line X",
            "Bot Bounce Brigade",
            "Red Beam Tango",
            "Hover Lift Havoc",
            "Circuit Breaker Lab",
            "Overtime Automaton",
            "Lab Lockdown"
        ),
        5 to listOf(
            "Warning Siren",
            "Meltdown Express",
            "Zero chill Gears",
            "Triple Trouble",
            "Crumble Corridor",
            "Turbo Candy-Bots",
            "Plasma Gauntlet",
            "Big Red Button",
            "Final Countdown",
            "DR. CLANK-BOT 9000"
        )
    )

    fun worldForIndex(globalIndex: Int): WorldId {
        val w = ((globalIndex - 1) / 10) + 1
        return WorldId.entries.firstOrNull { it.number == w } ?: WorldId.CRAZY_FACTORY
    }

    fun titleFor(worldId: WorldId, localLevel: Int): String {
        return levelTitles[worldId.number]?.getOrNull(localLevel - 1) ?: "Chaos Stage $localLevel"
    }

    fun buildStoryLevel(globalIndex: Int): LevelData {
        val clamped = globalIndex.coerceIn(1, 50)
        val world = worldForIndex(clamped)
        val local = ((clamped - 1) % 10) + 1
        return when {
            clamped == 1 -> buildTutorialFactoryLevel()
            clamped == 50 -> buildBossLevel()
            else -> buildProceduralLevel(
                globalIndex = clamped,
                world = world,
                local = local,
                title = titleFor(world, local),
                seed = clamped * 7919 + world.number * 313,
                segmentCount = 8 + (local / 2) + world.number / 2
            )
        }
    }

    fun buildDailyChallenge(dateKey: String): LevelData {
        val seed = dateKey.hashCode() * 31 + 1777
        val rng = Random(seed)
        val worlds = WorldId.entries
        val world = worlds[abs(seed) % worlds.size]
        val level = buildProceduralLevel(
            globalIndex = 900,
            world = world,
            local = 1,
            title = "Daily Chaos • ${world.title}",
            seed = seed,
            segmentCount = 11
        )
        // Add an extra fun power-up early in daily challenge
        level.powerUps.add(
            PowerUpItem(
                id = 9991,
                x = 460f,
                y = FLOOR_Y - 120f,
                type = PowerUpType.entries[rng.nextInt(PowerUpType.entries.size)]
            )
        )
        return level
    }

    fun buildEndlessStart(): LevelData {
        val level = LevelData(
            globalIndex = 999,
            worldId = WorldId.CRAZY_FACTORY,
            localLevel = 1,
            title = "Endless Chaos",
            width = 16000f,
            floorY = FLOOR_Y,
            startX = 90f,
            startY = FLOOR_Y - 60f,
            parTimeSec = 999f,
            exitDoor = ExitDoor(x = 99999f, y = FLOOR_Y) // never reached in endless
        )
        var nextId = 1
        // Safe starting runway
        level.platforms.add(Platform(nextId++, -120f, FLOOR_Y, 640f, 96f, PlatformKind.SOLID))
        for (i in 0 until 5) {
            level.coins.add(Coin(nextId++, 240f + i * 54f, FLOOR_Y - 56f, bobPhase = i * 0.5f))
        }
        level.powerUps.add(PowerUpItem(nextId++, 460f, FLOOR_Y - 135f, PowerUpType.MAGNET))
        // Pre-populate 10 chunks
        val state = EndlessCursor(cursorX = 520f, nextId = nextId, chunksSpawned = 0)
        repeat(10) { appendEndlessChunk(level, state, Random(System.currentTimeMillis() + it * 97)) }
        return level
    }

    class EndlessCursor(var cursorX: Float, var nextId: Int, var chunksSpawned: Int)

    fun appendEndlessChunk(level: LevelData, cursor: EndlessCursor, rng: Random) {
        val difficulty = (cursor.chunksSpawned / 4).coerceAtMost(6)
        val x0 = cursor.cursorX
        val gap = (105f + rng.nextFloat() * (65f + difficulty * 10f)).coerceAtMost(210f)
        val cx = x0 + gap
        val pattern = rng.nextInt(7)
        val fy = FLOOR_Y

        when (pattern) {
            0 -> { // Conveyor sprint with overhead coins
                val w = 310f
                val spd = (if (rng.nextBoolean()) 1f else -1f) * (85f + difficulty * 15f)
                level.platforms.add(Platform(cursor.nextId++, cx, fy, w, 64f, PlatformKind.CONVEYOR, conveyorSpeed = spd))
                addCoinArc(level, cursor.nextId, cx + 45f, fy - 75f, w - 90f, 52f, 4)
                cursor.nextId += 6
                if (difficulty >= 1) {
                    level.gears.add(RotatingGear(cursor.nextId++, cx + w * 0.55f, fy - 115f, 34f, rotSpeed = 2.6f))
                }
                cursor.cursorX = cx + w
            }
            1 -> { // Spring pad high vault over spinning gear
                level.platforms.add(Platform(cursor.nextId++, cx, fy, 170f, 64f, PlatformKind.SOLID))
                level.platforms.add(Platform(cursor.nextId++, cx + 52f, fy - 18f, 62f, 18f, PlatformKind.SPRING, bounceFactor = 1.68f))
                level.gears.add(RotatingGear(cursor.nextId++, cx + 240f, fy - 24f, 40f, rotSpeed = 3.0f))
                addCoinArc(level, cursor.nextId, cx + 110f, fy - 160f, 250f, 95f, 5)
                cursor.nextId += 7
                level.platforms.add(Platform(cursor.nextId++, cx + 310f, fy - 48f, 200f, 64f, PlatformKind.SOLID))
                cursor.cursorX = cx + 510f
            }
            2 -> { // Bouncing candy bridge
                level.platforms.add(Platform(cursor.nextId++, cx, fy + 10f, 110f, 34f, PlatformKind.BOUNCE, bounceFactor = 1.48f))
                level.platforms.add(Platform(cursor.nextId++, cx + 205f, fy - 42f, 110f, 34f, PlatformKind.BOUNCE, bounceFactor = 1.48f))
                level.coins.add(Coin(cursor.nextId++, cx + 145f, fy - 125f))
                level.coins.add(Coin(cursor.nextId++, cx + 350f, fy - 140f, value = 3, isBonusGem = true))
                level.platforms.add(Platform(cursor.nextId++, cx + 410f, fy - 12f, 165f, 64f, PlatformKind.SOLID))
                cursor.cursorX = cx + 575f
            }
            3 -> { // Moving platform + electric spark
                val mpX = cx + 95f
                level.platforms.add(
                    Platform(
                        id = cursor.nextId++, x = mpX, y = fy - 25f, w = 132f, h = 28f,
                        kind = PlatformKind.MOVING_H, originX = mpX, originY = fy - 25f,
                        moveRange = 95f, moveSpeed = 1.45f + difficulty * 0.14f, movePhase = rng.nextFloat() * 6f
                    )
                )
                level.electrics.add(
                    ElectricHazard(cursor.nextId++, mpX + 45f, fy - 145f, 26f, 88f, onDuration = 1.5f, offDuration = 1.8f)
                )
                addCoinArc(level, cursor.nextId, cx + 40f, fy - 95f, 240f, 38f, 4)
                cursor.nextId += 6
                level.platforms.add(Platform(cursor.nextId++, cx + 350f, fy, 175f, 64f, PlatformKind.SOLID))
                cursor.cursorX = cx + 525f
            }
            4 -> { // Patrol robot platform
                val w = 360f
                level.platforms.add(Platform(cursor.nextId++, cx, fy, w, 64f, PlatformKind.SOLID))
                level.robots.add(
                    RobotEnemy(
                        id = cursor.nextId++, x = cx + w * 0.5f, y = fy - 42f,
                        minX = cx + 30f, maxX = cx + w - 74f,
                        speed = 110f + difficulty * 16f
                    )
                )
                level.coins.add(Coin(cursor.nextId++, cx + w * 0.35f, fy - 96f))
                level.coins.add(Coin(cursor.nextId++, cx + w * 0.65f, fy - 96f))
                cursor.cursorX = cx + w
            }
            5 -> { // Disappearing plates rush
                for (i in 0 until 3) {
                    val px = cx + i * 155f
                    val py = fy - (i % 2) * 34f
                    level.platforms.add(Platform(cursor.nextId++, px, py, 108f, 28f, PlatformKind.DISAPPEARING))
                    level.coins.add(Coin(cursor.nextId++, px + 54f, py - 46f))
                }
                cursor.cursorX = cx + 430f
            }
            else -> { // Falling crate ambush + power-up
                val w = 380f
                level.platforms.add(Platform(cursor.nextId++, cx, fy, w, 64f, PlatformKind.SOLID))
                level.fallingBoxes.add(
                    FallingBox(
                        id = cursor.nextId++, x = cx + 165f, startY = fy - 245f,
                        w = 56f, h = 56f, groundY = fy
                    )
                )
                if (rng.nextFloat() < 0.55f) {
                    level.powerUps.add(
                        PowerUpItem(
                            cursor.nextId++, cx + 290f, fy - 86f,
                            PowerUpType.entries[rng.nextInt(PowerUpType.entries.size)]
                        )
                    )
                }
                addCoinArc(level, cursor.nextId, cx + 40f, fy - 62f, 220f, 34f, 4)
                cursor.nextId += 6
                cursor.cursorX = cx + w
            }
        }
        cursor.chunksSpawned++
    }

    /**
     * Handcrafted joyful opening level — teaches movement, jump, double-jump,
     * conveyor, falling crate, rotating gear, secret alcove, spring pad, checkpoint & exit door!
     */
    private fun buildTutorialFactoryLevel(): LevelData {
        var id = 1
        val fy = FLOOR_Y
        val lvl = LevelData(
            globalIndex = 1,
            worldId = WorldId.CRAZY_FACTORY,
            localLevel = 1,
            title = "Clock In, Freak Out",
            width = 2760f,
            floorY = fy,
            startX = 95f,
            startY = fy - 64f,
            parTimeSec = 28f
        )

        // Start deck
        lvl.platforms.add(Platform(id++, -120f, fy, 560f, 120f, PlatformKind.SOLID))
        for (i in 0 until 4) {
            lvl.coins.add(Coin(id++, 210f + i * 52f, fy - 52f, bobPhase = i * 0.4f))
        }

        // First gap + fun floating step with coins
        lvl.platforms.add(Platform(id++, 540f, fy - 50f, 170f, 34f, PlatformKind.ONE_WAY))
        addCoinArc(lvl, id, 455f, fy - 110f, 190f, 48f, 3); id += 5

        // Conveyor deck
        lvl.platforms.add(Platform(id++, 780f, fy, 360f, 120f, PlatformKind.CONVEYOR, conveyorSpeed = 120f))
        for (i in 0 until 4) {
            lvl.coins.add(Coin(id++, 835f + i * 74f, fy - 52f, bobPhase = i * 0.6f))
        }

        // Falling box gag + powerup
        lvl.platforms.add(Platform(id++, 1140f, fy, 320f, 120f, PlatformKind.SOLID))
        lvl.fallingBoxes.add(FallingBox(id++, 1265f, fy - 245f, 58f, 58f, fy))
        lvl.powerUps.add(PowerUpItem(id++, 1380f, fy - 118f, PowerUpType.MAGNET))

        // Secret alcove above conveyor/falling crate!
        lvl.platforms.add(Platform(id++, 1080f, fy - 185f, 220f, 28f, PlatformKind.ONE_WAY))
        lvl.platforms.add(Platform(id++, 1080f, fy - 285f, 220f, 100f, PlatformKind.SECRET_COVER))
        lvl.coins.add(Coin(id++, 1135f, fy - 232f, value = 3, isBonusGem = true, isSecret = true))
        lvl.coins.add(Coin(id++, 1190f, fy - 232f, value = 3, isBonusGem = true, isSecret = true))
        lvl.coins.add(Coin(id++, 1245f, fy - 232f, value = 3, isBonusGem = true, isSecret = true))

        // Checkpoint!
        lvl.checkpoints.add(Checkpoint(id++, 1420f, fy))

        // Spinning gear gap + moving platform
        lvl.gears.add(RotatingGear(id++, 1580f, fy + 8f, 44f, rotSpeed = 2.2f))
        lvl.platforms.add(
            Platform(
                id++, x = 1545f, y = fy - 76f, w = 132f, h = 28f,
                kind = PlatformKind.MOVING_H, originX = 1545f, originY = fy - 76f,
                moveRange = 65f, moveSpeed = 1.6f
            )
        )
        addCoinArc(lvl, id, 1525f, fy - 148f, 180f, 40f, 3); id += 5

        // Spring pad finale jump!
        lvl.platforms.add(Platform(id++, 1790f, fy, 260f, 120f, PlatformKind.SOLID))
        lvl.platforms.add(Platform(id++, 1945f, fy - 18f, 64f, 18f, PlatformKind.SPRING, bounceFactor = 1.66f))
        lvl.platforms.add(Platform(id++, 2090f, fy - 110f, 160f, 30f, PlatformKind.BOUNCE, bounceFactor = 1.45f))
        addCoinArc(lvl, id, 1980f, fy - 220f, 220f, 60f, 4); id += 6

        // Exit deck
        lvl.platforms.add(Platform(id++, 2300f, fy - 20f, 460f, 140f, PlatformKind.SOLID))
        lvl.coins.add(Coin(id++, 2390f, fy - 72f))
        lvl.coins.add(Coin(id++, 2445f, fy - 72f, value = 3, isBonusGem = true))
        lvl.exitDoor = ExitDoor(x = 2560f, y = fy - 20f)

        return lvl.copy(totalCoins = lvl.coins.size)
    }

    /**
     * Grand World 5-10 Boss Arena: DR. CLANK-BOT 9000!
     * Stomp the hovering boss 3 times using springs/bounce pads while dodging shock orbs & lasers.
     */
    private fun buildBossLevel(): LevelData {
        var id = 1
        val fy = FLOOR_Y
        val bossX = 960f
        val lvl = LevelData(
            globalIndex = 50,
            worldId = WorldId.FINAL_CHAOS,
            localLevel = 10,
            title = "DR. CLANK-BOT 9000",
            width = 1480f,
            floorY = fy,
            startX = 110f,
            startY = fy - 64f,
            parTimeSec = 75f,
            hasBoss = true,
            boss = BossState(
                active = true,
                x = bossX,
                y = fy - 225f,
                baseY = fy - 225f,
                hp = 3,
                maxHp = 3,
                attackTimer = 2.0f
            )
        )

        // Wide arena floor
        lvl.platforms.add(Platform(id++, -80f, fy, 1620f, 120f, PlatformKind.SOLID))
        // Bounce pads & elevated platforms so Bobo can stomp Dr. Clank-Bot 9000!
        lvl.platforms.add(Platform(id++, 240f, fy - 18f, 68f, 18f, PlatformKind.SPRING, bounceFactor = 1.65f))
        lvl.platforms.add(Platform(id++, 540f, fy - 18f, 68f, 18f, PlatformKind.BOUNCE, bounceFactor = 1.5f))
        lvl.platforms.add(Platform(id++, 850f, fy - 18f, 68f, 18f, PlatformKind.SPRING, bounceFactor = 1.65f))
        lvl.platforms.add(Platform(id++, 1150f, fy - 18f, 68f, 18f, PlatformKind.BOUNCE, bounceFactor = 1.5f))

        lvl.platforms.add(Platform(id++, 360f, fy - 165f, 160f, 26f, PlatformKind.ONE_WAY))
        lvl.platforms.add(Platform(id++, 690f, fy - 220f, 165f, 26f, PlatformKind.ONE_WAY))
        lvl.platforms.add(Platform(id++, 1020f, fy - 165f, 160f, 26f, PlatformKind.ONE_WAY))

        // Helpful power-ups
        lvl.powerUps.add(PowerUpItem(id++, 440f, fy - 210f, PowerUpType.SHIELD))
        lvl.powerUps.add(PowerUpItem(id++, 1100f, fy - 210f, PowerUpType.SUPER_JUMP))

        // Arena coins
        for (i in 0 until 8) {
            lvl.coins.add(Coin(id++, 220f + i * 130f, fy - 76f, value = 2, bobPhase = i * 0.5f))
        }
        lvl.coins.add(Coin(id++, 770f, fy - 275f, value = 5, isBonusGem = true))

        // Locked exit door unlocks when boss is defeated!
        lvl.exitDoor = ExitDoor(x = 1320f, y = fy, unlocked = false)
        return lvl.copy(totalCoins = lvl.coins.size)
    }

    /**
     * Deterministic, solvable level builder tailored to each of the 5 worlds & difficulty curve.
     */
    private fun buildProceduralLevel(
        globalIndex: Int,
        world: WorldId,
        local: Int,
        title: String,
        seed: Int,
        segmentCount: Int
    ): LevelData {
        val rng = Random(seed)
        val fy = FLOOR_Y
        var id = 1
        val lvl = LevelData(
            globalIndex = globalIndex,
            worldId = world,
            localLevel = local,
            title = title,
            width = 3000f,
            floorY = fy,
            startX = 90f,
            startY = fy - 64f,
            parTimeSec = 24f + segmentCount * 3.4f
        )

        // Start runway
        lvl.platforms.add(Platform(id++, -120f, fy, 420f, 120f, PlatformKind.SOLID))
        lvl.coins.add(Coin(id++, 200f, fy - 52f, bobPhase = 0f))
        lvl.coins.add(Coin(id++, 255f, fy - 52f, bobPhase = 0.5f))

        var cursorX = 300f
        var curY = fy
        val checkpointSeg = segmentCount / 2
        val powerUpSeg = (segmentCount / 3).coerceAtLeast(1)
        val secretSeg = (segmentCount - 3).coerceAtLeast(2)

        for (seg in 0 until segmentCount) {
            // Checkpoint midway
            if (seg == checkpointSeg) {
                lvl.platforms.add(Platform(id++, cursorX + 70f, fy, 230f, 120f, PlatformKind.SOLID))
                lvl.checkpoints.add(Checkpoint(id++, cursorX + 185f, fy))
                cursorX += 300f
                curY = fy
                continue
            }

            // Pick mechanics weighted by World theme!
            val roll = rng.nextInt(100)
            val gap = (90f + rng.nextFloat() * (65f + local * 4f)).coerceAtMost(175f)
            val sx = cursorX + gap
            val heightShift = when (rng.nextInt(3)) {
                0 -> -50f
                1 -> 35f
                else -> 0f
            }
            curY = (curY + heightShift).coerceIn(fy - 110f, fy + 20f)

            when (world) {
                WorldId.CRAZY_FACTORY -> {
                    when {
                        roll < 28 -> { // Conveyor belt
                            val w = 290f + rng.nextFloat() * 70f
                            val dir = if (rng.nextBoolean()) 1f else -1f
                            lvl.platforms.add(Platform(id++, sx, curY, w, 100f, PlatformKind.CONVEYOR, conveyorSpeed = dir * (95f + local * 8f)))
                            addCoinArc(lvl, id, sx + 40f, curY - 66f, w - 80f, 44f, 4); id += 6
                            cursorX = sx + w
                        }
                        roll < 52 -> { // Falling crate zone
                            val w = 310f
                            lvl.platforms.add(Platform(id++, sx, curY, w, 100f, PlatformKind.SOLID))
                            lvl.fallingBoxes.add(FallingBox(id++, sx + 125f, curY - 240f, 56f, 56f, curY))
                            lvl.coins.add(Coin(id++, sx + 68f, curY - 54f))
                            lvl.coins.add(Coin(id++, sx + 225f, curY - 54f))
                            cursorX = sx + w
                        }
                        roll < 72 -> { // Rotating gear + high moving platform
                            lvl.gears.add(RotatingGear(id++, sx + 95f, curY + 4f, 38f, rotSpeed = 2.0f + local * 0.14f))
                            lvl.platforms.add(
                                Platform(
                                    id++, sx + 30f, curY - 68f, 134f, 28f,
                                    PlatformKind.MOVING_H, sx + 30f, curY - 68f,
                                    moveRange = 55f, moveSpeed = 1.4f + local * 0.08f
                                )
                            )
                            addCoinArc(lvl, id, sx + 10f, curY - 135f, 180f, 36f, 3); id += 5
                            cursorX = sx + 210f
                        }
                        roll < 88 -> { // Spring jump
                            lvl.platforms.add(Platform(id++, sx, curY, 175f, 100f, PlatformKind.SOLID))
                            lvl.platforms.add(Platform(id++, sx + 65f, curY - 18f, 62f, 18f, PlatformKind.SPRING, bounceFactor = 1.62f))
                            addCoinArc(lvl, id, sx + 115f, curY - 175f, 190f, 55f, 4); id += 6
                            lvl.platforms.add(Platform(id++, sx + 260f, curY - 70f, 165f, 100f, PlatformKind.SOLID))
                            cursorX = sx + 425f
                            curY -= 70f
                        }
                        else -> { // Disappearing stepping stones
                            for (k in 0 until 2) {
                                val px = sx + k * 145f
                                lvl.platforms.add(Platform(id++, px, curY - k * 25f, 106f, 28f, PlatformKind.DISAPPEARING))
                                lvl.coins.add(Coin(id++, px + 53f, curY - k * 25f - 48f))
                            }
                            cursorX = sx + 260f
                        }
                    }
                }
                WorldId.ELECTRIC_ZONE -> {
                    when {
                        roll < 35 -> { // Electric coil timing gate
                            val w = 320f
                            lvl.platforms.add(Platform(id++, sx, curY, w, 100f, PlatformKind.SOLID))
                            lvl.electrics.add(
                                ElectricHazard(id++, sx + 145f, curY - 108f, 28f, 108f, onDuration = 1.6f, offDuration = 1.7f, phaseOffset = seg * 0.7f)
                            )
                            lvl.coins.add(Coin(id++, sx + 72f, curY - 58f))
                            lvl.coins.add(Coin(id++, sx + 235f, curY - 58f))
                            cursorX = sx + w
                        }
                        roll < 62 -> { // Vertical moving lift + spark
                            lvl.platforms.add(
                                Platform(
                                    id++, sx, curY - 40f, 130f, 28f,
                                    PlatformKind.MOVING_V, sx, curY - 40f,
                                    moveRange = 68f, moveSpeed = 1.6f + local * 0.08f
                                )
                            )
                            lvl.gears.add(RotatingGear(id++, sx + 195f, curY - 12f, 34f, rotSpeed = 2.8f))
                            lvl.coins.add(Coin(id++, sx + 65f, curY - 120f))
                            lvl.platforms.add(Platform(id++, sx + 245f, curY, 165f, 100f, PlatformKind.CONVEYOR, conveyorSpeed = 125f))
                            cursorX = sx + 410f
                        }
                        roll < 82 -> { // Disappearing voltage bridge
                            for (k in 0 until 3) {
                                val px = sx + k * 135f
                                lvl.platforms.add(Platform(id++, px, curY - (k % 2) * 32f, 98f, 26f, PlatformKind.DISAPPEARING))
                                lvl.coins.add(Coin(id++, px + 49f, curY - (k % 2) * 32f - 46f))
                            }
                            cursorX = sx + 370f
                        }
                        else -> { // Electric conveyor sprint
                            val w = 360f
                            lvl.platforms.add(Platform(id++, sx, curY, w, 100f, PlatformKind.CONVEYOR, conveyorSpeed = -130f))
                            lvl.electrics.add(ElectricHazard(id++, sx + 170f, curY - 102f, 26f, 102f, onDuration = 1.3f, offDuration = 1.6f))
                            addCoinArc(lvl, id, sx + 45f, curY - 72f, 270f, 55f, 4); id += 6
                            cursorX = sx + w
                        }
                    }
                }
                WorldId.CANDY_MACHINE -> {
                    when {
                        roll < 36 -> { // Double gummy bounce chain!
                            lvl.platforms.add(Platform(id++, sx, curY, 118f, 34f, PlatformKind.BOUNCE, bounceFactor = 1.48f))
                            lvl.platforms.add(Platform(id++, sx + 195f, curY - 45f, 118f, 34f, PlatformKind.BOUNCE, bounceFactor = 1.48f))
                            addCoinArc(lvl, id, sx + 30f, curY - 140f, 270f, 65f, 5); id += 7
                            lvl.platforms.add(Platform(id++, sx + 385f, curY - 10f, 160f, 100f, PlatformKind.SOLID))
                            cursorX = sx + 545f
                        }
                        roll < 68 -> { // Sticky frosting runway + falling candy crate
                            val w = 340f
                            lvl.platforms.add(Platform(id++, sx, curY, w, 100f, PlatformKind.STICKY))
                            lvl.fallingBoxes.add(FallingBox(id++, sx + 150f, curY - 230f, 56f, 56f, curY))
                            lvl.gears.add(RotatingGear(id++, sx + 260f, curY - 92f, 34f, rotSpeed = 2.4f))
                            lvl.coins.add(Coin(id++, sx + 75f, curY - 56f))
                            lvl.coins.add(Coin(id++, sx + 255f, curY - 145f, value = 2))
                            cursorX = sx + w
                        }
                        else -> { // Spring over lollipop gears
                            lvl.platforms.add(Platform(id++, sx, curY, 160f, 100f, PlatformKind.SOLID))
                            lvl.platforms.add(Platform(id++, sx + 56f, curY - 18f, 62f, 18f, PlatformKind.SPRING, bounceFactor = 1.65f))
                            lvl.gears.add(RotatingGear(id++, sx + 225f, curY - 10f, 44f, rotSpeed = 2.5f))
                            lvl.coins.add(Coin(id++, sx + 225f, curY - 165f, value = 3, isBonusGem = true))
                            lvl.platforms.add(Platform(id++, sx + 295f, curY - 40f, 160f, 100f, PlatformKind.SOLID))
                            cursorX = sx + 455f
                        }
                    }
                }
                WorldId.ROBOT_LAB -> {
                    when {
                        roll < 36 -> { // Patrol robot platform
                            val w = 360f
                            lvl.platforms.add(Platform(id++, sx, curY, w, 100f, PlatformKind.SOLID))
                            lvl.robots.add(
                                RobotEnemy(
                                    id++, x = sx + w * 0.5f, y = curY - 42f,
                                    minX = sx + 26f, maxX = sx + w - 70f,
                                    speed = 105f + local * 9f
                                )
                            )
                            lvl.coins.add(Coin(id++, sx + w * 0.35f, curY - 98f))
                            lvl.coins.add(Coin(id++, sx + w * 0.65f, curY - 98f))
                            cursorX = sx + w
                        }
                        roll < 68 -> { // Laser barrier corridor
                            val w = 340f
                            lvl.platforms.add(Platform(id++, sx, curY, w, 100f, PlatformKind.SOLID))
                            lvl.lasers.add(
                                LaserBarrier(
                                    id++, sx + 160f, curY - 165f, sx + 160f, curY,
                                    onDuration = 1.8f, offDuration = 1.6f, phaseOffset = seg * 0.8f
                                )
                            )
                            lvl.coins.add(Coin(id++, sx + 85f, curY - 56f))
                            lvl.coins.add(Coin(id++, sx + 245f, curY - 56f))
                            cursorX = sx + w
                        }
                        else -> { // Hover lift + bot
                            lvl.platforms.add(
                                Platform(
                                    id++, sx, curY - 35f, 128f, 26f,
                                    PlatformKind.MOVING_H, sx, curY - 35f,
                                    moveRange = 68f, moveSpeed = 1.7f
                                )
                            )
                            lvl.platforms.add(Platform(id++, sx + 230f, curY, 240f, 100f, PlatformKind.SOLID))
                            lvl.robots.add(
                                RobotEnemy(id++, sx + 320f, curY - 42f, minX = sx + 250f, maxX = sx + 420f, speed = 115f)
                            )
                            addCoinArc(lvl, id, sx + 25f, curY - 108f, 190f, 40f, 3); id += 5
                            cursorX = sx + 470f
                        }
                    }
                }
                WorldId.FINAL_CHAOS -> {
                    when {
                        roll < 25 -> { // Laser + robot chaos
                            val w = 380f
                            lvl.platforms.add(Platform(id++, sx, curY, w, 100f, PlatformKind.CONVEYOR, conveyorSpeed = -125f))
                            lvl.robots.add(RobotEnemy(id++, sx + 190f, curY - 42f, minX = sx + 30f, maxX = sx + 310f, speed = 135f))
                            lvl.lasers.add(LaserBarrier(id++, sx + 115f, curY - 175f, sx + 115f, curY, onDuration = 1.5f, offDuration = 1.5f))
                            addCoinArc(lvl, id, sx + 60f, curY - 92f, 250f, 52f, 4); id += 6
                            cursorX = sx + w
                        }
                        roll < 50 -> { // Crumble & bounce combo
                            lvl.platforms.add(Platform(id++, sx, curY, 105f, 26f, PlatformKind.DISAPPEARING))
                            lvl.platforms.add(Platform(id++, sx + 165f, curY + 12f, 110f, 32f, PlatformKind.BOUNCE, bounceFactor = 1.55f))
                            lvl.gears.add(RotatingGear(id++, sx + 225f, curY - 115f, 36f, rotSpeed = 3.2f))
                            lvl.coins.add(Coin(id++, sx + 325f, curY - 140f, value = 3, isBonusGem = true))
                            lvl.platforms.add(Platform(id++, sx + 345f, curY - 30f, 110f, 26f, PlatformKind.DISAPPEARING))
                            cursorX = sx + 455f
                        }
                        roll < 75 -> { // Electric spring vault
                            lvl.platforms.add(Platform(id++, sx, curY, 160f, 100f, PlatformKind.SOLID))
                            lvl.platforms.add(Platform(id++, sx + 55f, curY - 18f, 62f, 18f, PlatformKind.SPRING, bounceFactor = 1.66f))
                            lvl.electrics.add(ElectricHazard(id++, sx + 205f, curY - 125f, 28f, 112f, onDuration = 1.4f, offDuration = 1.5f))
                            lvl.platforms.add(Platform(id++, sx + 280f, curY - 52f, 180f, 100f, PlatformKind.SOLID))
                            lvl.fallingBoxes.add(FallingBox(id++, sx + 365f, curY - 265f, 56f, 56f, curY - 52f))
                            cursorX = sx + 460f
                            curY -= 52f
                        }
                        else -> { // Sticky + gear + moving lift
                            val w = 280f
                            lvl.platforms.add(Platform(id++, sx, curY, w, 100f, PlatformKind.STICKY))
                            lvl.gears.add(RotatingGear(id++, sx + 145f, curY - 90f, 38f, rotSpeed = 3.4f))
                            lvl.platforms.add(
                                Platform(
                                    id++, sx + 340f, curY - 40f, 130f, 26f,
                                    PlatformKind.MOVING_V, sx + 340f, curY - 40f,
                                    moveRange = 64f, moveSpeed = 1.85f
                                )
                            )
                            lvl.coins.add(Coin(id++, sx + 140f, curY - 155f, value = 2))
                            cursorX = sx + 470f
                        }
                    }
                }
            }

            // Place power-up at powerUpSeg
            if (seg == powerUpSeg) {
                val pType = PowerUpType.entries[(globalIndex + seg) % PowerUpType.entries.size]
                lvl.powerUps.add(PowerUpItem(id++, cursorX - 75f, curY - 105f, pType))
            }

            // Add a fun Secret Room alcove on high ground!
            if (seg == secretSeg) {
                val secX = cursorX - 180f
                val secY = curY - 170f
                lvl.platforms.add(Platform(id++, secX, secY, 180f, 24f, PlatformKind.ONE_WAY))
                lvl.platforms.add(Platform(id++, secX, secY - 88f, 180f, 88f, PlatformKind.SECRET_COVER))
                lvl.coins.add(Coin(id++, secX + 42f, secY - 42f, value = 3, isBonusGem = true, isSecret = true))
                lvl.coins.add(Coin(id++, secX + 90f, secY - 42f, value = 3, isBonusGem = true, isSecret = true))
                lvl.coins.add(Coin(id++, secX + 138f, secY - 42f, value = 3, isBonusGem = true, isSecret = true))
            }
        }

        // Exit Runway
        val exitDeckX = cursorX + 110f
        lvl.platforms.add(Platform(id++, exitDeckX, fy, 420f, 120f, PlatformKind.SOLID))
        lvl.coins.add(Coin(id++, exitDeckX + 90f, fy - 56f))
        lvl.coins.add(Coin(id++, exitDeckX + 145f, fy - 56f, value = 2))
        lvl.exitDoor = ExitDoor(x = exitDeckX + 245f, y = fy)

        return lvl.copy(
            width = exitDeckX + 480f,
            totalCoins = lvl.coins.size
        )
    }

    private fun addCoinArc(
        lvl: LevelData,
        startId: Int,
        x0: Float,
        baseY: Float,
        spanW: Float,
        arcH: Float,
        count: Int
    ) {
        if (count <= 1) return
        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1).toFloat()
            val cx = x0 + t * spanW
            val arch = 4f * t * (1f - t) * arcH
            lvl.coins.add(Coin(startId + i, cx, baseY - arch, bobPhase = i * 0.45f))
        }
    }
}
