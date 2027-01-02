package com.example.waterpipe.domain.tracing

import org.junit.Assert.*
import org.junit.Test

class NumbersTest {
    @Test fun allTwentyNumbersHaveThaiNamesAndTraceablePaths() {
        val names = listOf("หนึ่ง", "สอง", "สาม", "สี่", "ห้า", "หก", "เจ็ด", "แปด", "เก้า", "สิบ",
            "สิบเอ็ด", "สิบสอง", "สิบสาม", "สิบสี่", "สิบห้า", "สิบหก", "สิบเจ็ด", "สิบแปด", "สิบเก้า", "ยี่สิบ")
        for (n in 1..Numbers.COUNT) {
            val number = Numbers.byNumber(n)
            assertEquals(n.toString(), number.label)
            assertEquals(names[n - 1], number.speech)
            assertTrue(number.strokes.isNotEmpty())
            var state = LetterState.start(number)
            while (!state.finished) {
                val currentStroke = state.stroke
                val points = state.cur.path.points
                state = state.down(state.cur.position)
                assertTrue("number $n stroke $currentStroke starts", state.cur.active)
                for (point in points) {
                    state = state.move(point)
                    if (state.finished || state.stroke != currentStroke) break
                }
                assertTrue("number $n stroke $currentStroke completes", state.finished || state.stroke > currentStroke)
                state = state.up()
            }
            assertTrue("number $n completes", state.finished)
        }
    }

    @Test fun twoDigitNumbersAreWrittenLeftToRight() {
        for (n in listOf(10, 11, 12, 20)) {
            val number = Numbers.byNumber(n)
            assertTrue(number.strokes.first().waypoints.first().x < 500f)
            assertTrue(number.strokes.last().waypoints.first().x > 500f)
        }
    }

    @Test fun progressIsSeparateAndIgnoresInvalidSavedValues() {
        val progress = numberProgressFromRaw(listOf("1", "20", "0", "21", "abc"))
        assertEquals(setOf(1, 20), progress.completed)
        assertEquals(setOf(1, 20), progress.complete(21).completed)
        assertEquals(setOf(1, 3, 20), progress.complete(3).completed)
    }
}
