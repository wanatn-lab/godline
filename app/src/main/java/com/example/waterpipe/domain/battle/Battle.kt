package com.example.waterpipe.domain.battle

import com.example.waterpipe.domain.tracing.Letter
import com.example.waterpipe.domain.tracing.Letters
import com.example.waterpipe.domain.tracing.PanelBox
import com.example.waterpipe.domain.tracing.Pt
import com.example.waterpipe.domain.tracing.TraceLevel
import kotlin.random.Random

/** Pure battle rules. No Android types, so every rule here is unit-testable. */
enum class CaseSet { Upper, Lower }
enum class Side { Player, Enemy }
enum class Result { None, Won, Lost }

object BattleJourney {
    const val BATTLES = 6
    const val MAX_HP = 5
    private val groups = listOf("ABCDE", "FGHIJ", "KLMNO", "PQRST", "UVWXY", "Z")

    fun letters(set: CaseSet, battle: Int): String =
        groups[battle].let { if (set == CaseSet.Upper) it else it.lowercase() }

    /** Same ids as the existing ABC mode: A-Z are 1..26, a-z are 27..52. */
    fun letterId(ch: Char): Int = if (ch.isUpperCase()) ch - 'A' + 1 else ch - 'a' + 27

    /** The existing letter strokes, moved into the left-hand writing panel. */
    fun letterFor(ch: Char): Letter {
        val o = Letters.byId(letterId(ch))
        val strokes = o.strokes.map { level ->
            TraceLevel(level.id, level.waypoints.map { Pt(it.x - 275f, it.y) }, emptyList(), smooth = false)
        }
        return Letter(o.id, o.ch, strokes, o.label, o.speech, PanelBox(20f, 145f, 445f, 500f), o.tier)
    }
}

/**
 * The child's own rule: leaving the line is fine if the child comes back in time.
 * Only staying off the line for [GRACE_SECONDS] in a row counts as a failed attempt.
 * Lifting the finger resets the clock; it is never a mistake.
 */
object AttemptRule {
    const val GRACE_SECONDS = 1.2f
    fun offSeconds(current: Float, offPath: Boolean, dt: Float): Float = if (offPath) current + dt else 0f
    fun failed(offSeconds: Float): Boolean = offSeconds >= GRACE_SECONDS
}

/** Five attacks per kaiju: all five are used once before the order is shuffled again. */
data class AttackDeck(val order: List<Int>, val pos: Int) {
    fun next(random: Random): Pair<Int, AttackDeck> {
        val deck = if (pos >= SIZE) fresh(random) else this
        return deck.order[deck.pos] to deck.copy(pos = deck.pos + 1)
    }
    fun valid(): Boolean = order.sorted() == (0 until SIZE).toList() && pos in 0..SIZE
    companion object {
        const val SIZE = 5
        fun fresh(random: Random) = AttackDeck((0 until SIZE).shuffled(random), 0)
    }
}

object KaijuPicker {
    /** Two different kaiju; avoids repeating either side of the previous pair when there is a choice. */
    fun pick(all: List<String>, prevPlayer: String?, prevEnemy: String?, random: Random): Pair<String, String> {
        require(all.size >= 2)
        val player = all.filter { it != prevPlayer }.ifEmpty { all }.random(random)
        val enemy = all.filter { it != player && it != prevEnemy }.ifEmpty { all.filter { it != player } }.random(random)
        return player to enemy
    }
}

/** What one exchange produced: the new state, who attacks, with which kaiju and which of its five attacks. */
data class Exchange(val state: BattleState, val attacker: Side, val kaiju: String, val variant: Int)

data class BattleState(
    val set: CaseSet, val battle: Int, val letterIndex: Int,
    val playerHp: Int, val enemyHp: Int,
    val player: String, val enemy: String,
    val decks: Map<String, AttackDeck>,
    val result: Result = Result.None,
    val stroke: Int = 0, val progress: Float = 0f,
) {
    val letters: String get() = BattleJourney.letters(set, battle)
    val letter: Char? get() = letters.getOrNull(letterIndex)
    val ended: Boolean get() = result != Result.None

    /** The child finished the letter: the player attacks and the computer loses one segment. */
    fun succeeded(random: Random): Exchange {
        require(!ended && letter != null)
        val (variant, deck) = deckOf(player).next(random)
        val hp = enemyHp - 1
        val next = copy(enemyHp = hp, letterIndex = letterIndex + 1, stroke = 0, progress = 0f,
            decks = decks + (player to deck), result = if (hp <= 0) Result.Won else Result.None)
        return Exchange(next, Side.Player, player, variant)
    }

    /** The attempt failed: the computer attacks, the player loses one segment, the same letter is tried again. */
    fun failed(random: Random): Exchange {
        require(!ended)
        val (variant, deck) = deckOf(enemy).next(random)
        val hp = playerHp - 1
        val next = copy(playerHp = hp, stroke = 0, progress = 0f,
            decks = decks + (enemy to deck), result = if (hp <= 0) Result.Lost else Result.None)
        return Exchange(next, Side.Enemy, enemy, variant)
    }

    /** After a loss: full health for the player, same letter, computer keeps the health it has already lost. */
    fun retry(): BattleState = copy(playerHp = BattleJourney.MAX_HP, result = Result.None, stroke = 0, progress = 0f)

    private fun deckOf(name: String) = decks[name] ?: error("no deck for $name")

    fun valid(kaiju: Set<String>): Boolean {
        if (battle !in 0 until BattleJourney.BATTLES) return false
        val len = letters.length
        if (letterIndex !in 0..len) return false
        if (playerHp !in 0..BattleJourney.MAX_HP || enemyHp !in 0..BattleJourney.MAX_HP) return false
        if (enemyHp != len - letterIndex) return false
        if (player == enemy || player !in kaiju || enemy !in kaiju) return false
        if (!decks.keys.all { it in kaiju } || !decks.values.all { it.valid() }) return false
        if (player !in decks || enemy !in decks) return false
        if (stroke < 0 || !progress.isFinite() || progress < 0f) return false
        return when (result) {
            Result.None -> playerHp > 0 && enemyHp > 0
            Result.Won -> enemyHp == 0
            Result.Lost -> playerHp == 0
        }
    }

    companion object {
        fun start(set: CaseSet, battle: Int, kaiju: List<String>, prevPlayer: String?, prevEnemy: String?,
                  decks: Map<String, AttackDeck>, random: Random = Random.Default): BattleState {
            val (p, e) = KaijuPicker.pick(kaiju, prevPlayer, prevEnemy, random)
            val all = decks.toMutableMap()
            for (k in listOf(p, e)) if (k !in all) all[k] = AttackDeck.fresh(random)
            return BattleState(set, battle, 0, BattleJourney.MAX_HP, BattleJourney.letters(set, battle).length, p, e, all)
        }
    }
}
