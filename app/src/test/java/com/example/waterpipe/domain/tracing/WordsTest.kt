package com.example.waterpipe.domain.tracing

import org.junit.Assert.*
import org.junit.Test

class WordsTest {
    private fun write(letter: Letter, d: TraceDifficulty): LetterState {
        var s = LetterState.start(letter, d)
        for (stroke in letter.strokes) {
            s = s.down(stroke.path.start)
            var x = 0f
            while (x <= stroke.path.length && !s.finished) {
                s = s.move(stroke.path.pointAt(x))
                x += 16f
            }
            s = s.move(stroke.path.end).up()
        }
        return s
    }

    @Test fun grade3ListHas152WordsInEightThemes() {
        assertEquals(152, WordBank.count)
        assertEquals(8, WordBank.themes.size)
        assertEquals((1..152).toList(), WordBank.all.map { it.id })
        assertEquals(WordBank.all.size, WordBank.all.map { it.text }.toSet().size)
        assertTrue(WordBank.themes.all { it.words.size in 5..25 })
    }

    @Test fun leftOutWordsAreNotPresent() {
        assertFalse(WordBank.all.any { it.text == "gun" || it.text.contains('-') })
    }

    @Test fun everyWordIsDrawableAndHasAThaiMeaning() {
        for (w in WordBank.all) {
            assertTrue(w.text, w.text.all { it in 'a'..'z' || it in 'A'..'Z' })
            assertTrue(w.text, w.text.all { Letters.glyph(it) != null })
            assertTrue(w.text, w.thai.isNotBlank())
        }
    }

    @Test fun strokesStayInsideTheWordBoxAndFollowTheLettersInOrder() {
        for (w in WordBank.all) {
            val l = w.toLetter()
            assertEquals(w.text, l.label); assertEquals(w.text, l.speech)
            assertEquals(w.text, w.text.sumOf { Letters.glyph(it)!!.size }, l.strokes.size)
            for (s in l.strokes) for (p in s.path.points) {
                assertTrue("${w.text} x ${p.x}", p.x >= WordBox.X - 1f && p.x <= WordBox.X + WordBox.W + 1f)
                assertTrue("${w.text} y ${p.y}", p.y >= WordBox.Y - 1f && p.y <= WordBox.Y + WordBox.H + 1f)
            }
        }
    }

    @Test fun longWordsUseTwoRowsAndShortOnesOne() {
        assertEquals(1, WordBox.rowsFor(6)); assertEquals(2, WordBox.rowsFor(7))
        val ys = WordBank.all.first { it.text == "grandmother" }.toLetter().strokes.flatMap { it.path.points }.map { it.y }
        assertTrue(ys.max() - ys.min() > 250f) // two rows
    }

    @Test fun everyWordCanBeWrittenCleanAtEveryDifficulty() {
        for (d in TraceDifficulty.entries) for (w in WordBank.all) {
            val s = write(w.toLetter(), d)
            assertTrue("${w.text} $d finished", s.finished)
            assertTrue("${w.text} $d clean", s.clean)
        }
    }

    @Test fun buildingGrowsWithWordLength() {
        assertTrue(WordBank.all.first { it.text == "ox" }.toLetter().tier < WordBank.all.first { it.text == "toothpaste" }.toLetter().tier)
        assertTrue(WordBank.all.all { it.toLetter().tier in 0f..1f })
    }

    @Test fun wordProgressIsSeparateAndIgnoresBadValues() {
        val p = wordProgressFromRaw(listOf("1", "x", "153", "0", "152"))
        assertEquals(setOf(1, 152), p.completed)
        assertEquals(2, p.stars)
        assertEquals(p, p.complete(153).complete(0))
        assertTrue(p.clearProgress().completed.isEmpty())
        assertEquals(listOf("word_completed"), StoreKeys.words)
        assertTrue(StoreKeys.words.none { it in StoreKeys.tracing + StoreKeys.pipe })
    }
}
