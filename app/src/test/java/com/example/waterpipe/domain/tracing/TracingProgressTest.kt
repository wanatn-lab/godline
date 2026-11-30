package com.example.waterpipe.domain.tracing

import com.example.waterpipe.domain.Progress
import org.junit.Assert.*
import org.junit.Test

class TracingProgressTest {
    @Test fun everyLevelIsPlayableWithoutEarlierOnesDone() {
        val p = TracingProgress()
        assertTrue((1..52).all { p.canPlay(it) })
        assertFalse(p.canPlay(0)); assertFalse(p.canPlay(53))
    }

    @Test fun oneStarPerCompletedLevelAndReplayAddsNone() {
        var p = TracingProgress()
        p = p.complete(7)
        assertEquals(1, p.stars)
        assertEquals(1, p.complete(7).stars)
        assertEquals(2, p.complete(3).stars)
        assertEquals(1, p.complete(99).stars)
    }

    @Test fun clearOnlyClearsTracingStarsAndKeepsTutorialFlag() {
        val p = TracingProgress(setOf(1, 2), true).clearProgress()
        assertEquals(0, p.stars)
        assertTrue(p.seenTutorial)
    }

    @Test fun corruptOrMissingStoredValuesFallBackToDefaults() {
        assertEquals(TracingProgress(), tracingProgressFromRaw(null, null))
        val p = tracingProgressFromRaw(listOf("2", "x", "99", "0", "5"), null)
        assertEquals(setOf(2, 5), p.completed)
    }

    @Test fun tracingAndPipeProgressAreIndependent() {
        val pipe = Progress(completed = setOf(1, 2, 3))
        val trace = TracingProgress().complete(5)
        assertEquals(3, pipe.stars)
        assertEquals(1, trace.stars)
        assertEquals(0, pipe.clearProgress().stars)
        assertEquals(1, trace.stars)
        assertEquals(setOf(1, 2, 3), pipe.complete(4).completed - 4)
    }

    @Test fun storageKeysDoNotOverlap() {
        assertTrue(StoreKeys.pipe.intersect(StoreKeys.tracing.toSet()).isEmpty())
        assertEquals(StoreKeys.pipe.size, StoreKeys.pipe.toSet().size)
    }

    @Test fun oldSavedPipeDataStillReadsTheSame() {
        val p = com.example.waterpipe.domain.progressFromRaw(listOf("1", "2"), false, true, true, true)
        assertEquals(setOf(1, 2), p.completed)
        assertFalse(p.music)
    }
}
