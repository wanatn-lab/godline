package com.example.waterpipe.ui.screens

import androidx.compose.ui.geometry.Offset
import com.example.waterpipe.ui.art.MonsterPose
import com.example.waterpipe.ui.art.monsterMouth
import org.junit.Assert.*
import org.junit.Test

class MonsterPoseTest {
    @Test fun reducedMotionKeepsSpriteStill() {
        for (phase in 0..2) for (c in listOf(0f, 0.3f, 0.5f, 0.8f, 1f))
            assertEquals(MonsterPose(), monsterPose(phase, c, 1.25f, false))
    }
    @Test fun motionsMatchPhases() {
        assertNotEquals(MonsterPose(), monsterPose(0, 0f, 0.7f, true))
        assertTrue(monsterPose(1, 0.1f, 0.5f, true).lift < 0f)
        assertTrue(monsterPose(1, 0.27f, 0f, true).angle < 0f)
        assertTrue(monsterPose(1, 0.335f, 0f, true).angle > 0f)
        assertTrue(monsterPose(1, 0.85f, 0f, true).scaleY > 1f)
        assertEquals(-1f, monsterPose(2, 0.7f, 0.5f, true).scaleX, 0f)
    }
    @Test fun mouthMovesWithSpriteTransform() {
        val feet = Offset(100f, 200f)
        val still = monsterMouth(feet, 100f)
        val lifted = monsterMouth(feet, 100f, MonsterPose(lift = -5f))
        assertEquals(still.x, lifted.x, 0.001f)
        assertEquals(still.y - 5f, lifted.y, 0.001f)
        val flipped = monsterMouth(feet, 100f, MonsterPose(scaleX = -1f))
        assertEquals(2 * feet.x - still.x, flipped.x, 0.001f)
    }
}
