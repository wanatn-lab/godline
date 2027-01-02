package com.example.waterpipe.domain.tracing

import kotlin.random.Random

/** One bounded journey. Each number appears exactly once; difficulty never changes the order. */
data class RailRound(
    val numbers: List<Int>, val index: Int, val scene: Int, val track: Int, val monster: String,
    val stroke: Int = 0, val progress: Float = 0f, val elapsedSeconds: Float = 0f, val caught: Boolean = false,
) {
    val finished: Boolean get() = index == numbers.size
    val number: Int? get() = numbers.getOrNull(index)

    fun advance(monsters: List<String>, random: Random = Random.Default): RailRound {
        if (finished) return this
        require(monsters.isNotEmpty())
        val nextTrack = (0 until TRACKS).filter { it != track }.random(random)
        val nextMonster = monsters.filter { it != monster }.ifEmpty { monsters }.random(random)
        return copy(index = index + 1, scene = random.nextInt(SCENES), track = nextTrack, monster = nextMonster,
            stroke = 0, progress = 0f, elapsedSeconds = 0f, caught = false)
    }

    fun valid(monsters: Set<String>): Boolean =
        (numbers.size == 10 && (numbers.toSet() == (1..10).toSet() || numbers.toSet() == (11..20).toSet()) ||
            numbers.size == Numbers.COUNT && numbers.toSet() == (1..Numbers.COUNT).toSet()) &&
            index in 0..numbers.size && scene in 0 until SCENES && track in 0 until TRACKS &&
            monster in monsters && stroke >= 0 && progress.isFinite() && progress >= 0f &&
            elapsedSeconds.isFinite() && elapsedSeconds in 0f..CATCH_SECONDS

    companion object {
        const val SCENES = 6
        const val TRACKS = 7
        const val CATCH_SECONDS = 90f
        fun create(monsters: List<String>, range: IntRange = 1..10, random: Random = Random.Default): RailRound {
            require(monsters.isNotEmpty())
            require(range == 1..10 || range == 11..20)
            return RailRound(range.toList(), 0, random.nextInt(SCENES), random.nextInt(TRACKS), monsters.random(random))
        }
    }
}

/** A continuous centerline, expressed in the 1280×800 design canvas. */
object RailTracks {
    // Reserve the area above the board for the full height of the cart and monster.
    private fun point(x: Float, y: Float) = Pt(555f + x * 670f, 225f + y * 420f)
    private fun route(vararg xy: Float): TracePath = TracePath.fromWaypoints(
        xy.toList().chunked(2).map { point(it[0], it[1]) }
    )

    val all: List<TracePath> = listOf(
        route(.12f,.10f, .22f,.10f, .78f,.10f, .90f,.15f, .90f,.28f, .78f,.36f, .22f,.36f, .10f,.41f, .10f,.54f, .22f,.62f, .78f,.62f, .90f,.67f, .90f,.80f, .78f,.88f, .18f,.88f),
        route(.12f,.18f, .25f,.10f, .76f,.12f, .88f,.24f, .78f,.36f, .25f,.36f, .14f,.47f, .23f,.59f, .75f,.59f, .88f,.70f, .79f,.86f, .25f,.88f),
        route(.10f,.78f, .20f,.88f, .45f,.82f, .50f,.65f, .25f,.60f, .12f,.48f, .25f,.35f, .50f,.40f, .55f,.56f, .78f,.60f, .90f,.48f, .80f,.32f, .62f,.20f, .72f,.10f, .88f,.14f),
        route(.10f,.80f, .26f,.85f, .42f,.76f, .44f,.59f, .29f,.49f, .15f,.37f, .21f,.20f, .39f,.11f, .58f,.18f, .61f,.34f, .74f,.45f, .89f,.37f, .87f,.19f),
        route(.10f,.82f, .16f,.70f, .35f,.70f, .40f,.55f, .22f,.50f, .12f,.38f, .22f,.24f, .42f,.26f, .50f,.42f, .68f,.42f, .76f,.30f, .65f,.15f, .45f,.10f, .22f,.13f),
        route(.12f,.20f, .30f,.13f, .48f,.23f, .49f,.38f, .28f,.43f, .17f,.55f, .26f,.70f, .46f,.69f, .54f,.54f, .75f,.50f, .88f,.61f, .82f,.79f, .63f,.87f, .38f,.85f),
        route(.12f,.48f, .18f,.30f, .36f,.19f, .56f,.15f, .77f,.18f, .88f,.30f, .80f,.44f, .64f,.49f, .47f,.45f, .31f,.51f, .23f,.65f, .34f,.79f, .55f,.84f, .76f,.80f, .88f,.69f),
    )
}
