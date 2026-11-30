package com.example.waterpipe.domain.tracing

import kotlin.random.Random

/** A chapter of word practice: [SIZE] words picked at random each time. Clean on every word = a mystery fruit. */
data class RoundState(val ids: List<Int>, val index: Int = 0, val failures: Int = 0) {
    val current: Int get() = ids[index.coerceIn(0, ids.size - 1)]
    val done: Boolean get() = index >= ids.size
    val perfect: Boolean get() = failures == 0
    fun advance() = copy(index = index + 1)
    fun fail() = copy(failures = failures + 1)
}

object WordRounds {
    const val SIZE = 5

    /**
     * Picks [size] different words at random from [theme] (or from every theme when null).
     * Words not yet done come first as candidates, then done ones; words from [recent] rounds are avoided
     * unless there is nothing else. The order of the result is shuffled, so no two rounds look alike.
     */
    fun pick(theme: Int?, completed: Set<Int>, recent: Collection<Int>, rnd: Random, size: Int = SIZE): List<Int> {
        val pool = (if (theme == null) WordBank.all else WordBank.inTheme(theme)).map { it.id }
        val fresh = pool.filter { it !in recent }
        val tiers = listOf(fresh.filter { it !in completed }, fresh.filter { it in completed }, pool.filter { it in recent })
        val out = ArrayList<Int>()
        for (t in tiers) { if (out.size >= size) break; out.addAll(t.shuffled(rnd).take(size - out.size)) }
        return out.shuffled(rnd)
    }
}

/** Weighted random choice (mystery fruit draw). */
fun <T> pickWeighted(items: List<T>, weight: (T) -> Int, rnd: Random): T {
    val total = items.sumOf { weight(it) }
    var roll = rnd.nextInt(total)
    for (it in items) { roll -= weight(it); if (roll < 0) return it }
    return items.last()
}
