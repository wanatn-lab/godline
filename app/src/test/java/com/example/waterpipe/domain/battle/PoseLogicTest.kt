package com.example.waterpipe.domain.battle

import org.junit.Assert.assertEquals
import org.junit.Test

class PoseLogicTest {
    private val impact = 1.05f
    private fun p(t: Float?, att: Boolean, o: Outcome = Outcome.None) = PoseLogic.pose(t, att, impact, o)

    @Test fun attackerGoesWindupReleaseIdle() {
        assertEquals(Pose.Windup, p(0f, true))
        assertEquals(Pose.Windup, p(0.34f, true))
        assertEquals(Pose.Release, p(0.35f, true))
        assertEquals(Pose.Release, p(1.2f, true))
        assertEquals(Pose.Idle, p(1.3f, true))
    }
    @Test fun defenderIsHitOnlyAfterImpact() {
        assertEquals(Pose.Idle, p(0.5f, false))
        assertEquals(Pose.Idle, p(1.04f, false))
        assertEquals(Pose.Hit, p(1.05f, false))
        assertEquals(Pose.Hit, p(1.5f, false))
        assertEquals(Pose.Idle, p(1.56f, false))
    }
    @Test fun endScreenUsesOutcomeOnlyWhenNothingPlays() {
        assertEquals(Pose.Victory, p(null, true, Outcome.Won))
        assertEquals(Pose.Defeat, p(null, false, Outcome.Lost))
        assertEquals(Pose.Idle, p(null, true))
        assertEquals(Pose.Hit, p(1.2f, false, Outcome.Lost))
    }
}
