package com.example

import com.example.game.engine.GameEngine
import com.example.game.levels.LevelFactory
import com.example.game.model.GameMode
import com.example.game.model.GamePhase
import org.junit.Assert.*
import org.junit.Test

class ChaosFactoryUnitTest {

    @Test
    fun all50LevelsAreValidAndPlayable() {
        for (i in 1..50) {
            val lvl = LevelFactory.buildStoryLevel(i)
            assertEquals("Level index mismatch", i, lvl.globalIndex)
            assertTrue("Level $i must have platforms", lvl.platforms.size >= 3)
            assertTrue("Level $i must have coins", lvl.coins.isNotEmpty())
            assertTrue("Level $i width must exceed exit door", lvl.width >= lvl.exitDoor.x)
            if (i == 50) {
                assertTrue("Level 50 must have boss", lvl.hasBoss)
                assertEquals(3, lvl.boss.hp)
                assertFalse("Boss exit door starts locked", lvl.exitDoor.unlocked)
            } else {
                assertTrue("Exit door unlocked on normal level $i", lvl.exitDoor.unlocked)
            }
        }
    }

    @Test
    fun dailyChallengeIsDeterministicPerDate() {
        val a1 = LevelFactory.buildDailyChallenge("2026-12-30")
        val a2 = LevelFactory.buildDailyChallenge("2026-12-30")
        val b = LevelFactory.buildDailyChallenge("2026-12-31")
        assertEquals(a1.worldId, a2.worldId)
        assertEquals(a1.coins.size, a2.coins.size)
        assertEquals(a1.platforms.size, a2.platforms.size)
        assertTrue(b.platforms.isNotEmpty())
    }

    @Test
    fun boboMovesJumpsDoubleJumpsAndCollectsCoins() {
        val engine = GameEngine()
        val lvl = LevelFactory.buildStoryLevel(1)
        engine.loadLevel(lvl, GameMode.STORY, chaosEnabled = false)

        val startX = engine.bobo.x
        // Let Bobo settle onto the starting platform
        repeat(20) { engine.step(0.016f, 1080f, 1920f) }
        assertTrue("Bobo should land on starting deck", engine.bobo.onGround)

        // Move right toward coins
        engine.inputRight = true
        repeat(35) { engine.step(0.016f, 1080f, 1920f) }
        assertTrue("Bobo should move right", engine.bobo.x > startX + 80f)
        assertTrue("Bobo should collect coins while running right", engine.coinsCollected >= 1)

        // Jump
        val groundY = engine.bobo.y
        engine.triggerJumpPress()
        repeat(10) { engine.step(0.016f, 1080f, 1920f) }
        assertTrue("Bobo should rise when jumping", engine.bobo.y < groundY - 20f)
        engine.releaseJump()

        // Double jump
        engine.triggerJumpPress()
        repeat(5) { engine.step(0.016f, 1080f, 1920f) }
        assertEquals("Double jump stat should increment", 1, engine.statsDelta.doubleJumps)
    }

    @Test
    fun exitDoorTriggersVictory() {
        val engine = GameEngine()
        val lvl = LevelFactory.buildStoryLevel(1)
        engine.loadLevel(lvl, GameMode.STORY, chaosEnabled = false)
        // Place Bobo directly at the exit door
        engine.bobo.x = lvl.exitDoor.x + 12f
        engine.bobo.y = lvl.exitDoor.y - engine.bobo.h
        engine.step(0.016f, 1080f, 1920f)
        assertEquals(GamePhase.VICTORY, engine.phase)
        assertTrue("Victory should award at least 1 star", engine.starsEarned >= 1)
    }

    @Test
    fun portraitAndLandscapeCameraFramingStayCenteredAndReadable() {
        val portraitEngine = GameEngine()
        val lvl = LevelFactory.buildStoryLevel(1)
        portraitEngine.loadLevel(lvl, GameMode.STORY, chaosEnabled = false)
        portraitEngine.step(0.016f, 1080f, 2400f)

        val pScale = portraitEngine.computeWorldScale(1080f, 2400f)
        val pFloorScreenFrac = ((lvl.floorY - portraitEngine.cameraY) * pScale) / 2400f
        assertTrue("Portrait scale should zoom in clearly for phone screens", pScale >= 2.2f)
        assertTrue(
            "Portrait floor should sit in lower-middle band (0.55..0.68), was $pFloorScreenFrac",
            pFloorScreenFrac in 0.55f..0.68f
        )

        val landscapeEngine = GameEngine()
        landscapeEngine.loadLevel(lvl, GameMode.STORY, chaosEnabled = false)
        landscapeEngine.step(0.016f, 2400f, 1080f)

        val lScale = landscapeEngine.computeWorldScale(2400f, 1080f)
        val lFloorScreenFrac = ((lvl.floorY - landscapeEngine.cameraY) * lScale) / 1080f
        assertTrue("Landscape scale should frame ~500 world units vertically", lScale >= 2.0f)
        assertTrue(
            "Landscape floor should sit comfortably near bottom (0.68..0.80), was $lFloorScreenFrac",
            lFloorScreenFrac in 0.68f..0.80f
        )
    }
}
