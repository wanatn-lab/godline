package com.example.waterpipe.domain.tracing

import org.junit.Assert.*
import org.junit.Test

class LettersTest {
    private fun write(letter: Letter, d: TraceDifficulty, offset: Float = 0f): LetterState {
        var s = LetterState.start(letter, d)
        for (stroke in letter.strokes) {
            s = s.down(stroke.path.start)
            var x = 0f
            while (x <= stroke.path.length && !s.finished) {
                val p = stroke.path.pointAt(x)
                s = s.move(Pt(p.x + offset, p.y))
                x += 16f
            }
            s = s.move(stroke.path.end).up()
        }
        return s
    }

    @Test fun capitalsThenLowercaseInOrder() {
        assertEquals(('A'..'Z').toList() + ('a'..'z').toList(), Letters.all.map { it.ch })
        assertEquals((1..52).toList(), Letters.all.map { it.id })
        assertEquals(TraceRules.LEVEL_COUNT, Letters.all.size)
    }

    @Test fun everyStrokeStaysInsideTheWritingBoxAndIsLongEnough() {
        for (l in Letters.all) for (s in l.strokes) {
            assertTrue("${l.ch} length", s.path.length >= 60f)
            for (p in s.path.points) {
                assertTrue("${l.ch} x", p.x >= LetterBox.X - 1f && p.x <= LetterBox.X + LetterBox.W + 1f)
                assertTrue("${l.ch} y", p.y >= LetterBox.Y - 1f && p.y <= LetterBox.Y + LetterBox.H + 1f)
            }
        }
    }

    @Test fun everyLetterIsFinishedCleanAtEveryDifficulty() {
        for (d in TraceDifficulty.entries) for (l in Letters.all) {
            val s = write(l, d)
            assertTrue("${l.ch} $d finished", s.finished)
            assertTrue("${l.ch} $d clean", s.clean)
        }
    }

    @Test fun leavingTheLineCountsAMistakeAndTheLetterIsNotClean() {
        val l = Letters.byId(12) // L
        var s = LetterState.start(l).down(l.strokes[0].path.start)
        s = s.move(Pt(l.strokes[0].path.start.x + 150f, l.strokes[0].path.start.y + 20f))
        assertEquals(1, s.mistakes)
        s = s.move(Pt(l.strokes[0].path.start.x + 160f, l.strokes[0].path.start.y + 30f))
        assertEquals(1, s.mistakes) // one wander = one mistake
        val done = write(l, TraceDifficulty.Easy).let { it }
        assertTrue(done.clean)
        // finish the same letter but with one stumble in the middle
        var t = LetterState.start(l).down(l.strokes[0].path.start)
        t = t.move(Pt(l.strokes[0].path.start.x + 200f, l.strokes[0].path.start.y)).up()
        assertEquals(1, t.mistakes)
        for (stroke in l.strokes.drop(0)) {
            t = t.down(t.cur.position)
            var x = t.cur.progress
            while (x <= stroke.path.length && !t.finished && t.stroke == l.strokes.indexOf(stroke)) {
                t = t.move(stroke.path.pointAt(x)); x += 16f
            }
        }
        assertTrue(t.finished)
        assertFalse(t.clean)
    }

    @Test fun liftingThePenKeepsProgressAndStrokesGoInOrder() {
        val l = Letters.byId(8) // H
        var s = LetterState.start(l).down(l.strokes[0].path.start)
        s = s.move(l.strokes[0].path.pointAt(100f)).up()
        assertTrue(s.cur.progress > 60f)
        // touching the start of the second stroke does nothing while the first is unfinished
        val t = s.down(l.strokes[1].path.start)
        assertFalse(t.cur.active)
        assertEquals(0, t.stroke)
        // coming back to the last valid point resumes
        assertTrue(s.down(s.cur.position).cur.active)
    }

    @Test fun resetStartsOverButKeepsDifficulty() {
        val l = Letters.byId(1)
        val s = write(l, TraceDifficulty.Steady).reset()
        assertFalse(s.finished); assertEquals(0, s.mistakes); assertEquals(0, s.stroke)
        assertEquals(TraceDifficulty.Steady, s.difficulty)
    }

    @Test fun steadyRejectsAnOffsetThatEasyAccepts() {
        val l = Letters.byId(12) // L: straight strokes, so a sideways offset is a true offset
        assertTrue(write(l, TraceDifficulty.Easy, 0f).clean)
        val narrow = TraceDifficulty.Steady.tolerance
        val wide = TraceDifficulty.Easy.tolerance
        assertTrue(wide > narrow)
        // an offset between the two tolerances along a horizontal stroke is only OK on Easy
        val bar = l.strokes[1]
        val off = (narrow + wide) / 2f
        var e = TraceState(bar, difficulty = TraceDifficulty.Easy).down(bar.path.start)
        var st = TraceState(bar, difficulty = TraceDifficulty.Steady).down(bar.path.start)
        var x = 0f
        while (x <= bar.path.length) {
            val p = bar.path.pointAt(x)
            e = e.move(Pt(p.x, p.y - off)).state
            st = st.move(Pt(p.x, p.y - off)).state
            x += 12f
        }
        assertTrue(e.completed)
        assertFalse(st.completed)
    }

    @Test fun everyLetterUsesOnlyItsSpokenName() {
        for (c in ('A'..'Z') + ('a'..'z')) {
            assertEquals(c.uppercaseChar().toString(), LetterSpeech.textFor(c))
        }
        assertEquals("A", LetterSpeech.textFor('a'))
        assertEquals("Z", LetterSpeech.textFor('Z'))
    }

    @Test fun savedProgressUsesNewKeysAndNoOldOnes() {
        assertTrue(StoreKeys.tracing.all { it.startsWith("letter_") })
        assertTrue(StoreKeys.pipe.intersect(StoreKeys.tracing.toSet()).isEmpty())
    }
}
