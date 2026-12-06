package com.example.waterpipe.data

import org.junit.Assert.*
import org.junit.Test

class RailCheckpointTest {
    @Test fun loadsExistingSavesForOriginalFourTracks() {
        val numbers = (1..20).joinToString(",")
        for (track in 0..3) {
            // Existing JSON format, as written before the route changes.
            val json = """{"numbers":[$numbers],"index":5,"scene":2,"track":$track,"monster":"Main","stroke":0,"progress":0.0,"elapsed":23.5,"caught":false}"""
            val round = requireNotNull(RailCheckpoint.decode(json, setOf("Main")))
            assertEquals(track, round.track)
            assertEquals(6, round.number)
            assertEquals(23.5f, round.elapsedSeconds, 0f)
            assertEquals(round, RailCheckpoint.decode(RailCheckpoint.encode(round), setOf("Main")))
        }
    }
}
