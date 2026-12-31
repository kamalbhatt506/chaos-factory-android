package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class WorldId(val number: Int, val title: String, val subtitle: String) {
    CRAZY_FACTORY(1, "Crazy Factory", "Conveyors, Crates & Gears"),
    ELECTRIC_ZONE(2, "Electric Zone", "Zaps, Sparks & Timing"),
    CANDY_MACHINE(3, "Candy Machine", "Bounce Pads & Sticky Glaze"),
    ROBOT_LAB(4, "Robot Lab", "Patrol Bots & Laser Beams"),
    FINAL_CHAOS(5, "Final Chaos", "Overdrive & Boss Escape")
}

data class WorldPalette(
    val skyTop: Color,
    val skyBottom: Color,
    val bgHillFar: Color,
    val bgHillNear: Color,
    val pipeColor: Color,
    val pipeHighlight: Color,
    val platformTop: Color,
    val platformBody: Color,
    val platformTrim: Color,
    val accentColor: Color,
    val gearColor: Color,
    val hazardGlow: Color,
)

enum class GameMode(val label: String) {
    STORY("Story Mode"),
    TIME_ATTACK("Time Attack"),
    ENDLESS("Endless Chaos"),
    DAILY("Daily Challenge")
}

enum class PowerUpType(
    val label: String,
    val durationSec: Float,
    val color: Color,
    val badge: String
) {
    SUPER_JUMP("Super Jump", 9f, Color(0xFF00D2FF), "↑↑"),
    SPEED_BOOST("Speed Boost", 8f, Color(0xFFFFB703), "⚡"),
    SHIELD("Shield", 14f, Color(0xFF2EE59D), "⛨"),
    MAGNET("Magnet", 10f, Color(0xFFFF4D8D), "∩"),
    SLOW_MOTION("Slow-Mo", 7f, Color(0xFF8B5CF6), "◷")
}

enum class BoboAnim {
    IDLE, WALK, RUN, JUMP, FALL, LAND, VICTORY, DEFEAT
}

enum class PlatformKind {
    SOLID,
    CONVEYOR,
    MOVING_H,
    MOVING_V,
    BOUNCE,
    SPRING,
    DISAPPEARING,
    STICKY,
    SECRET_COVER,
    ONE_WAY
}

data class Platform(
    val id: Int,
    var x: Float,
    var y: Float,
    val w: Float,
    val h: Float,
    val kind: PlatformKind = PlatformKind.SOLID,
    val originX: Float = x,
    val originY: Float = y,
    val moveRange: Float = 0f,
    val moveSpeed: Float = 0f,
    val movePhase: Float = 0f,
    var conveyorSpeed: Float = 0f, // px/s, +right, -left
    var bounceFactor: Float = 1.6f,
    // runtime state
    var vx: Float = 0f,
    var vy: Float = 0f,
    var dx: Float = 0f,
    var dy: Float = 0f,
    var disappearState: Int = 0, // 0=solid, 1=shaking, 2=gone
    var disappearTimer: Float = 0f,
    var compression: Float = 0f, // spring/bounce animation
    var alpha: Float = 1f, // secret walls fade out
    var secretFound: Boolean = false
)

data class RotatingGear(
    val id: Int,
    val cx: Float,
    val cy: Float,
    val radius: Float,
    val teeth: Int = 10,
    val rotSpeed: Float = 2.1f, // rad/s
    var angle: Float = 0f
)

data class FallingBox(
    val id: Int,
    val x: Float,
    val startY: Float,
    val w: Float,
    val h: Float,
    val groundY: Float,
    val triggerDist: Float = 170f,
    val resetDelay: Float = 2.6f,
    // runtime
    var y: Float = startY,
    var vy: Float = 0f,
    var state: Int = 0, // 0=waiting, 1=warning shake, 2=falling, 3=landed, 4=resetting
    var timer: Float = 0f
)

data class ElectricHazard(
    val id: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val onDuration: Float = 1.8f,
    val offDuration: Float = 1.6f,
    val phaseOffset: Float = 0f,
    var active: Boolean = true,
    var warning: Boolean = false,
    var timer: Float = 0f
)

data class LaserBarrier(
    val id: Int,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val onDuration: Float = 2.0f,
    val offDuration: Float = 1.5f,
    val phaseOffset: Float = 0f,
    var active: Boolean = true,
    var warning: Boolean = false,
    var timer: Float = 0f
)

data class RobotEnemy(
    val id: Int,
    var x: Float,
    var y: Float,
    val w: Float = 44f,
    val h: Float = 42f,
    val minX: Float,
    val maxX: Float,
    val speed: Float = 105f,
    var dir: Int = 1,
    var alive: Boolean = true,
    var squashedTimer: Float = 0f,
    var animTime: Float = 0f
)

data class Coin(
    val id: Int,
    var x: Float,
    var y: Float,
    val radius: Float = 14f,
    val value: Int = 1,
    val isBonusGem: Boolean = false,
    val isSecret: Boolean = false,
    var collected: Boolean = false,
    var bobPhase: Float = 0f
)

data class PowerUpItem(
    val id: Int,
    val x: Float,
    val y: Float,
    val type: PowerUpType,
    var collected: Boolean = false,
    var bobPhase: Float = 0f
)

data class Checkpoint(
    val id: Int,
    val x: Float,
    val y: Float, // bottom ground y
    var activated: Boolean = false,
    var waveTime: Float = 0f
)

data class ExitDoor(
    val x: Float,
    val y: Float, // bottom ground y
    val w: Float = 72f,
    val h: Float = 104f,
    var unlocked: Boolean = true,
    var openProgress: Float = 0f
)

data class BossOrb(
    val id: Int,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float = 16f,
    var alive: Boolean = true
)

data class BossState(
    val active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var baseY: Float = 0f,
    val w: Float = 116f,
    val h: Float = 112f,
    var hp: Int = 3,
    val maxHp: Int = 3,
    var attackTimer: Float = 2.0f,
    var hitFlash: Float = 0f,
    var vulnerable: Boolean = true,
    var defeated: Boolean = false,
    var animTime: Float = 0f,
    var phaseDir: Float = 1f,
    val orbs: MutableList<BossOrb> = mutableListOf()
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var color: Color,
    var life: Float,
    val maxLife: Float,
    val gravity: Float = 620f,
    val isRing: Boolean = false
)

data class FloatingText(
    var x: Float,
    var y: Float,
    var vy: Float,
    val text: String,
    val color: Color,
    var life: Float,
    val maxLife: Float
)

data class BoboState(
    var x: Float = 80f,
    var y: Float = 300f,
    val w: Float = 42f,
    val h: Float = 52f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var facing: Int = 1,
    var onGround: Boolean = false,
    var onSticky: Boolean = false,
    var onConveyorSpeed: Float = 0f,
    var coyoteTimer: Float = 0f,
    var jumpBufferTimer: Float = 0f,
    var jumpsUsed: Int = 0,
    var anim: BoboAnim = BoboAnim.IDLE,
    var animTime: Float = 0f,
    var scaleX: Float = 1f,
    var scaleY: Float = 1f,
    var spinAngle: Float = 0f,
    var blinkTimer: Float = 2.2f,
    var invincibleTimer: Float = 0f,
    var shieldHits: Int = 0,
    var doubleJumpUsedInRun: Boolean = false
)

data class LevelData(
    val globalIndex: Int, // 1..50, 900=daily, 999=endless
    val worldId: WorldId,
    val localLevel: Int, // 1..10
    val title: String,
    val width: Float,
    val floorY: Float,
    val startX: Float,
    val startY: Float,
    val parTimeSec: Float,
    val hasBoss: Boolean = false,
    val platforms: MutableList<Platform> = mutableListOf(),
    val gears: MutableList<RotatingGear> = mutableListOf(),
    val fallingBoxes: MutableList<FallingBox> = mutableListOf(),
    val electrics: MutableList<ElectricHazard> = mutableListOf(),
    val lasers: MutableList<LaserBarrier> = mutableListOf(),
    val robots: MutableList<RobotEnemy> = mutableListOf(),
    val coins: MutableList<Coin> = mutableListOf(),
    val powerUps: MutableList<PowerUpItem> = mutableListOf(),
    val checkpoints: MutableList<Checkpoint> = mutableListOf(),
    var exitDoor: ExitDoor = ExitDoor(1600f, 480f),
    val boss: BossState = BossState(),
    val totalCoins: Int = 0
)

enum class GamePhase {
    PLAYING,
    PAUSED,
    VICTORY,
    GAME_OVER
}

data class ActivePowerUpHud(
    val type: PowerUpType,
    val remaining: Float,
    val total: Float
)

data class HudSnapshot(
    val phase: GamePhase = GamePhase.PLAYING,
    val mode: GameMode = GameMode.STORY,
    val worldId: WorldId = WorldId.CRAZY_FACTORY,
    val levelIndex: Int = 1,
    val localLevel: Int = 1,
    val levelTitle: String = "",
    val coinsCollected: Int = 0,
    val coinsTotal: Int = 1,
    val score: Int = 0,
    val elapsedSec: Float = 0f,
    val parTimeSec: Float = 35f,
    val progress: Float = 0f,
    val activePowerUps: List<ActivePowerUpHud> = emptyList(),
    val announcement: String? = null,
    val hasCheckpoint: Boolean = false,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val endlessDistanceM: Int = 0,
    val starsEarned: Int = 0,
    val bonusCoinsReward: Int = 0,
    val isNewBest: Boolean = false,
    val defeatReason: String = "BONKED!",
    val dailyDateKey: String = "",
    val hasShield: Boolean = false,
    val isChaosWarning: Boolean = false
)

data class SkinDef(
    val id: String,
    val name: String,
    val cost: Int,
    val bodyColor: Color,
    val bodyShade: Color,
    val gloveColor: Color,
    val accentColor: Color,
    val tagline: String
)

data class AccessoryDef(
    val id: String,
    val name: String,
    val cost: Int,
    val badge: String,
    val tagline: String
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val badgeIcon: String
)
