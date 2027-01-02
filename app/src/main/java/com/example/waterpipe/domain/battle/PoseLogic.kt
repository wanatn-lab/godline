package com.example.waterpipe.domain.battle

/** The picture a 2.5D kaiju shows. Pure logic so it can be unit-tested. */
enum class Pose { Idle, Windup, Release, Hit, Victory, Defeat }

enum class Outcome { None, Won, Lost }

object PoseLogic {
    const val WINDUP_END = 0.35f   // attacker raises, then releases
    const val RELEASE_TAIL = 0.25f // release pose is held a little after the impact
    const val HIT_LEN = 0.5f       // defender shows the hit pose this long after impact

    /**
     * [t] is seconds since the exchange started, or null when nothing is playing.
     * [outcome] only matters when nothing is playing (the end-of-battle screen).
     */
    fun pose(t: Float?, attacker: Boolean, impact: Float, outcome: Outcome): Pose {
        if (t == null) return when (outcome) {
            Outcome.Won -> Pose.Victory
            Outcome.Lost -> Pose.Defeat
            Outcome.None -> Pose.Idle
        }
        return if (attacker) when {
            t < WINDUP_END -> Pose.Windup
            t < impact + RELEASE_TAIL -> Pose.Release
            else -> Pose.Idle
        } else when {
            t >= impact && t < impact + HIT_LEN -> Pose.Hit
            else -> Pose.Idle
        }
    }
}
