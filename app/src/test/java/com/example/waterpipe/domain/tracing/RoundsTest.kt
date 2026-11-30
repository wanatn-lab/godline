package com.example.waterpipe.domain.tracing

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class RoundsTest {
    @Test fun roundHasFiveDifferentWordsFromTheTheme() {
        val ids = WordRounds.pick(2, emptySet(), emptyList(), Random(1))
        assertEquals(5, ids.size); assertEquals(5, ids.toSet().size)
        assertTrue(ids.all { WordBank.byId(it).theme == 2 })
    }

    @Test fun allThemesRoundCanComeFromAnyTheme() {
        val themes = (1..40).flatMap { WordRounds.pick(null, emptySet(), emptyList(), Random(it)) }.map { WordBank.byId(it).theme }.toSet()
        assertTrue(themes.size >= 6)
    }

    @Test fun differentSeedsGiveDifferentWordsAndOrders() {
        val rounds = (1..20).map { WordRounds.pick(3, emptySet(), emptyList(), Random(it)) }
        assertTrue(rounds.toSet().size >= 15)
        assertTrue(rounds.map { it.first() }.toSet().size >= 5)
    }

    @Test fun recentWordsAreAvoidedWhenThereAreOthers() {
        val first = WordRounds.pick(2, emptySet(), emptyList(), Random(5))
        repeat(10) { s ->
            val next = WordRounds.pick(2, emptySet(), first, Random(100 + s))
            assertTrue(next.none { it in first })
        }
    }

    @Test fun wordsNotDoneYetComeBeforeDoneOnes() {
        val theme = WordBank.inTheme(4).map { it.id }          // 11 words
        val done = theme.take(6).toSet()
        repeat(10) { s ->
            val ids = WordRounds.pick(4, done, emptyList(), Random(s))
            assertTrue(ids.all { it !in done })               // 5 unfinished words exist, so all five are unfinished
        }
    }

    @Test fun smallPoolStillFillsTheRoundByReusingRecentWords() {
        val all = WordBank.inTheme(4).map { it.id }
        val ids = WordRounds.pick(4, all.toSet(), all, Random(3))
        assertEquals(5, ids.size); assertEquals(5, ids.toSet().size)
    }

    @Test fun roundStateTracksProgressAndFailures() {
        var r = RoundState(listOf(7, 8, 9, 10, 11))
        assertEquals(7, r.current); assertTrue(r.perfect); assertFalse(r.done)
        r = r.advance().advance()
        assertEquals(9, r.current)
        assertTrue(r.advance().advance().advance().done)
        assertFalse(r.fail().perfect)
    }

    @Test fun weightedPickFollowsWeightsAndOnlyReturnsItems() {
        val items = listOf("common", "rare")
        val picks = (1..2000).map { pickWeighted(items, { if (it == "common") 3 else 1 }, Random(it)) }
        val rare = picks.count { it == "rare" }
        assertTrue("rare=$rare", rare in 350..650)
        assertEquals("only", pickWeighted(listOf("only"), { 5 }, Random(1)))
    }
}
