package com.example.waterpipe.domain

import kotlin.random.Random

data class AdultQuestion(val a: Int, val b: Int, val options: List<Int>) {
    val answer: Int get() = a + b
    fun isCorrect(value: Int) = value == answer
}

/** `a + b = ?` with a in 10..19, b in 5..9 and three distinct options (exactly one correct). */
fun newAdultQuestion(random: Random = Random.Default): AdultQuestion {
    val a = random.nextInt(10, 20)
    val b = random.nextInt(5, 10)
    val answer = a + b
    val wrong = mutableSetOf<Int>()
    while (wrong.size < 2) {
        val delta = random.nextInt(1, 5) * (if (random.nextBoolean()) 1 else -1)
        val candidate = answer + delta
        if (candidate > 0 && candidate != answer) wrong.add(candidate)
    }
    return AdultQuestion(a, b, (wrong + answer).shuffled(random))
}
