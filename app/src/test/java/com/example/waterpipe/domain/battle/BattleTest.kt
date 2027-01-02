package com.example.waterpipe.domain.battle

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class BattleTest {
    private val kaiju = listOf("Main", "Bird", "Dragon", "Stone", "Gorilla", "Emerald", "Violet", "Abyss", "Lava", "Tidal", "Crystal")
    private fun start(set: CaseSet = CaseSet.Upper, battle: Int = 0, seed: Int = 1) =
        BattleState.start(set, battle, kaiju, null, null, emptyMap(), Random(seed))

    @Test fun twelveBattlesCoverAll52LettersOnce() {
        val all = CaseSet.entries.flatMap { s -> (0 until 6).map { BattleJourney.letters(s, it) } }
        assertEquals(12, all.size)
        assertEquals(listOf(5, 5, 5, 5, 5, 1, 5, 5, 5, 5, 5, 1), all.map { it.length })
        val chars = all.joinToString("")
        assertEquals(52, chars.length)
        assertEquals(('A'..'Z').toList() + ('a'..'z').toList(), chars.toList())
        assertEquals((1..52).toList(), chars.map { BattleJourney.letterId(it) })
    }

    @Test fun finalBattleStartsComputerWithOneSegmentAndEndsAfterOneLetter() {
        val s = start(battle = 5)
        assertEquals(5, s.playerHp); assertEquals(1, s.enemyHp)
        val ex = s.succeeded(Random(2))
        assertEquals(Result.Won, ex.state.result); assertEquals(0, ex.state.enemyHp)
        assertTrue(ex.state.valid(kaiju.toSet()))
    }

    @Test fun successfulLettersWinAfterFiveAndAttackIsThePlayers() {
        var s = start(); val random = Random(3)
        for (i in 1..5) {
            val ex = s.succeeded(random)
            assertEquals(Side.Player, ex.attacker); assertEquals(s.player, ex.kaiju)
            assertEquals(5 - i, ex.state.enemyHp); assertEquals(5, ex.state.playerHp)
            s = ex.state
        }
        assertEquals(Result.Won, s.result)
    }

    @Test fun failedAttemptHurtsPlayerKeepsSameLetterAndLosesAtZero() {
        var s = start(); val random = Random(4)
        val first = s.letter
        for (i in 1..5) {
            val ex = s.failed(random)
            assertEquals(Side.Enemy, ex.attacker); assertEquals(s.enemy, ex.kaiju)
            assertEquals(first, ex.state.letter); assertEquals(5, ex.state.enemyHp)
            s = ex.state
        }
        assertEquals(0, s.playerHp); assertEquals(Result.Lost, s.result)
        assertTrue(s.valid(kaiju.toSet()))
    }

    @Test fun retryRefillsPlayerKeepsLetterAndEnemyDamage() {
        var s = start(); val random = Random(5)
        s = s.succeeded(random).state.succeeded(random).state
        repeat(5) { s = s.failed(random).state }
        assertEquals(Result.Lost, s.result)
        val r = s.retry()
        assertEquals(5, r.playerHp); assertEquals(s.letterIndex, r.letterIndex); assertEquals(s.enemyHp, r.enemyHp)
        assertEquals(Result.None, r.result); assertTrue(r.valid(kaiju.toSet()))
    }

    @Test fun attackDeckUsesAllFiveBeforeReshuffling() {
        val random = Random(6); var deck = AttackDeck.fresh(random)
        repeat(4) {
            val seen = (1..5).map { val (v, d) = deck.next(random); deck = d; v }
            assertEquals(setOf(0, 1, 2, 3, 4), seen.toSet())
        }
        assertTrue(deck.valid())
    }

    @Test fun bothSidesShareOneDeckPerKaiju() {
        var s = start(); val random = Random(7)
        val a = s.succeeded(random); s = a.state
        assertEquals(1, s.decks.getValue(s.player).pos)
        assertEquals(0, s.decks.getValue(s.enemy).pos)
    }

    @Test fun kaijuPairsAreDifferentAndAvoidThePreviousPair() {
        val random = Random(8)
        var prev: Pair<String, String>? = null
        repeat(500) {
            val (p, e) = KaijuPicker.pick(kaiju, prev?.first, prev?.second, random)
            assertNotEquals(p, e)
            if (prev != null) { assertNotEquals(prev!!.first, p); assertNotEquals(prev!!.second, e) }
            prev = p to e
        }
        val two = KaijuPicker.pick(listOf("A", "B"), "A", "B", random)
        assertNotEquals(two.first, two.second)
    }

    @Test fun attemptFailsOnlyAfterStayingOffTheLineWithoutComingBack() {
        var t = 0f
        repeat(10) { t = AttemptRule.offSeconds(t, true, 0.1f) }
        assertFalse(AttemptRule.failed(t))
        t = AttemptRule.offSeconds(t, false, 0.1f)
        assertEquals(0f, t, 0f)
        repeat(13) { t = AttemptRule.offSeconds(t, true, 0.1f) }
        assertTrue(AttemptRule.failed(t))
    }

    @Test fun invalidSavedStatesAreRejected() {
        val ok = start(); val k = kaiju.toSet()
        assertTrue(ok.valid(k))
        assertFalse(ok.copy(battle = 6).valid(k))
        assertFalse(ok.copy(playerHp = 6).valid(k))
        assertFalse(ok.copy(enemyHp = 3).valid(k))
        assertFalse(ok.copy(enemy = ok.player).valid(k))
        assertFalse(ok.copy(player = "Unknown").valid(k))
        assertFalse(ok.copy(result = Result.Won).valid(k))
        assertFalse(ok.copy(progress = Float.NaN).valid(k))
        assertFalse(ok.copy(decks = ok.decks + (ok.player to AttackDeck(listOf(0, 0, 1, 2, 3), 0))).valid(k))
    }

    @Test fun battleLettersFitTheLeftPanel() {
        for (id in 1..52) {
            val ch = (('A'..'Z') + ('a'..'z'))[id - 1]
            val l = BattleJourney.letterFor(ch)
            assertEquals(id, l.id)
            assertTrue(l.strokes.flatMap { it.path.points }.all { it.x in 20f..465f && it.y in 145f..645f })
        }
    }
}
