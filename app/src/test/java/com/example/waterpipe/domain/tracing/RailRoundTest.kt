package com.example.waterpipe.domain.tracing

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class RailRoundTest {
    private val monsters = listOf("Main", "Tidal", "Crystal")

    @Test fun journeyVisitsEachNumberExactlyOnceAndStops() {
        for (range in listOf(1..10, 11..20)) {
            var round = RailRound.create(monsters, range, Random(42))
            val visited = mutableListOf<Int>()
            while (!round.finished) {
                assertTrue(round.valid(monsters.toSet()))
                visited.add(requireNotNull(round.number))
                val next = round.advance(monsters, Random(round.index))
                assertNotEquals(round.track, next.track)
                assertNotEquals(round.monster, next.monster)
                round = next
            }
            assertEquals(range.toList(), visited)
            assertEquals(10, visited.size)
            assertEquals(round, round.advance(monsters))
        }
    }

    @Test fun roundsSelectValidAndVariedScenesTracksAndMonsters() {
        val random = Random(17)
        val rounds = (1..200).map { RailRound.create(monsters, random = random) }
        assertEquals((0 until RailRound.SCENES).toSet(), rounds.map { it.scene }.toSet())
        assertEquals((0 until RailRound.TRACKS).toSet(), rounds.map { it.track }.toSet())
        assertEquals(monsters.toSet(), rounds.map { it.monster }.toSet())
        assertTrue(rounds.all { it.valid(monsters.toSet()) })
    }

    @Test fun invalidCheckpointsAreRejected() {
        val round = RailRound.create(monsters, random = Random(4))
        assertFalse(round.copy(numbers = List(20) { 1 }).valid(monsters.toSet()))
        assertFalse(round.copy(index = 21).valid(monsters.toSet()))
        assertFalse(round.copy(scene = 6).valid(monsters.toSet()))
        assertFalse(round.copy(track = RailRound.TRACKS).valid(monsters.toSet()))
        assertFalse(round.copy(progress = Float.NaN).valid(monsters.toSet()))
        assertFalse(round.copy(elapsedSeconds = 91f).valid(monsters.toSet()))
        assertFalse(round.copy(monster = "unknown").valid(monsters.toSet()))
    }

    @Test fun tracksRemainInsideSceneAndAllNumbersFitWritingPanel() {
        assertEquals(RailRound.TRACKS, RailTracks.all.size)
        assertEquals(7, RailTracks.all.size)
        assertEquals(7, RailTracks.all.map { it.points }.toSet().size)
        RailTracks.all.forEach { track ->
            assertTrue(track.length > 500f)
            assertTrue(track.points.all { it.x in 500f..1250f && it.y in 120f..670f })
        }
        (1..20).forEach { n ->
            val letter = Numbers.forRail(n)
            assertTrue(letter.strokes.isNotEmpty())
            assertTrue(letter.strokes.flatMap { it.path.points }.all { it.x in 20f..465f && it.y in 145f..645f })
        }
    }

    @Test fun firstTrackKeepsSeparateSectionsApart() {
        val track = RailTracks.all[0]
        var closest = Float.MAX_VALUE
        for (i in track.points.indices) for (j in i + 1 until track.points.size) {
            // Adjacent bends are one continuous section; compare portions at least 300 px apart along the rail.
            if (track.cumulative[j] - track.cumulative[i] >= 300f) {
                closest = minOf(closest, track.points[i].dist(track.points[j]))
            }
        }
        // Sleepers are 30 px wide: 70 px centerline separation gives 40 px of visible space.
        assertTrue("Closest separate centerlines: $closest", closest >= 70f)
    }

    @Test fun charactersStayBelowTopControlsOnEveryTrack() {
        // Both sprites are 100 px tall with feet 12–14 px below the track centerline.
        val controlBottom = 116f
        RailTracks.all.forEachIndexed { index, track ->
            assertTrue("Track ${index + 1}", track.points.all { it.y - 88f >= controlBottom })
        }
    }
}
