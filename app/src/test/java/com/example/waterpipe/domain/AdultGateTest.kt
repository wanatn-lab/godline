package com.example.waterpipe.domain

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class AdultGateTest {
    @Test fun threeDistinctOptionsExactlyOneCorrect() {
        val rnd = Random(42)
        repeat(500) {
            val q = newAdultQuestion(rnd)
            assertTrue(q.a in 10..19); assertTrue(q.b in 5..9)
            assertEquals(3, q.options.size)
            assertEquals(3, q.options.toSet().size)
            assertEquals(1, q.options.count { q.isCorrect(it) })
            assertTrue(q.options.all { it > 0 })
        }
    }
}
