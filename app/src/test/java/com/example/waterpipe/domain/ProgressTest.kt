package com.example.waterpipe.domain

import org.junit.Assert.*
import org.junit.Test

class ProgressTest {
    @Test fun anyLevelCanBeSelectedWithoutAwardingStars() {
        val p = Progress()
        assertTrue((1..LEVEL_COUNT).all { p.unlocked(it) })
        assertFalse(p.unlocked(0)); assertFalse(p.unlocked(31))
        assertEquals(0, p.stars)
        assertEquals(setOf(16), p.complete(16).completed)
    }

    @Test fun starsEqualCompletedCountAndReplayDoesNotAdd() {
        val p = Progress().complete(1).complete(2).complete(2).complete(1)
        assertEquals(2, p.stars)
        assertEquals(0, Progress().complete(99).stars)
    }

    @Test fun continueTargetIsLowestIncomplete() {
        assertEquals(1, Progress().continueLevel())
        assertEquals(3, Progress().complete(1).complete(2).continueLevel())
        assertEquals(1, (1..LEVEL_COUNT).fold(Progress()) { acc, i -> acc.complete(i) }.continueLevel())
    }

    @Test fun newLevelsPreserveProgressAndCanBeSelected() {
        val old = progressFromRaw((1..15).map(Int::toString), null, null, null, null)
        assertEquals(15, old.stars)
        assertEquals(16, old.continueLevel())
        assertTrue(old.unlocked(16)); assertTrue(old.unlocked(17))
        val all = (16..LEVEL_COUNT).fold(old) { p, id -> p.complete(id) }
        assertEquals(30, all.stars); assertEquals(1, all.continueLevel())
    }

    @Test fun resetClearsOnlyProgress() {
        val p = Progress(completed = setOf(1, 2), music = false, sfx = false, voice = false, seenTutorial = true).clearProgress()
        assertTrue(p.completed.isEmpty())
        assertFalse(p.music); assertFalse(p.sfx); assertFalse(p.voice); assertTrue(p.seenTutorial)
    }

    @Test fun corruptOrMissingStoredValuesFallBackToDefaults() {
        assertEquals(Progress(), progressFromRaw(null, null, null, null, null))
        val p = progressFromRaw(listOf("1", "x", "99", "-3", "2"), null, false, null, true)
        assertEquals(setOf(1, 2), p.completed)
        assertTrue(p.music); assertFalse(p.sfx); assertTrue(p.voice); assertTrue(p.seenTutorial)
    }
}
