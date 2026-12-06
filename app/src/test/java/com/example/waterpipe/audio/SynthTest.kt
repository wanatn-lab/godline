package com.example.waterpipe.audio

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class SynthTest {
    private val music = Synth.musicLoop()
    private val longSounds = setOf(SfxKind.Fire, SfxKind.Bloom, SfxKind.Collapse, SfxKind.Fireball, SfxKind.Meteor, SfxKind.Wind,
        SfxKind.Crystal, SfxKind.Boulder, SfxKind.Beam, SfxKind.Thunder, SfxKind.Tide)

    private fun rms(a: ShortArray) = sqrt(a.fold(0.0) { s, v -> s + v.toDouble() * v } / a.size)

    @Test fun musicIsAboutSeventeenSecondsAndNotSilent() {
        val seconds = music.size.toDouble() / Synth.RATE
        assertTrue("$seconds s", seconds in 14.0..20.0)
        assertTrue(rms(music) > 1500)
    }

    @Test fun musicIsGentleAndNeverClips() {
        assertTrue(music.maxOf { abs(it.toInt()) } <= 32000)
        assertTrue(rms(music) < 12000)
    }

    @Test fun musicLoopsWithoutAClick() {
        // the last and first samples must be close so the repeat is seamless
        assertTrue(abs(music.last() - music.first()) < 6000)
        var worst = 0
        for (i in 0 until 40) worst = maxOf(worst, abs(music[i + 1] - music[i]))
        assertTrue(worst < 9000)
    }

    @Test fun everyEffectIsAudibleBoundedAndShortExceptFire() {
        for (k in SfxKind.entries) {
            val s = Synth.sfx(k)
            assertTrue("$k", s.size > Synth.RATE / 40)
            assertTrue("$k", rms(s) > 300)
            assertTrue("$k", s.maxOf { abs(it.toInt()) } <= 32767)
            if (k !in longSounds) assertTrue("$k", s.size < Synth.RATE / 2)
        }
        assertTrue(Synth.sfx(SfxKind.Fire).size > Synth.RATE)
    }

    @Test fun effectsStartAndEndNearSilenceSoTheyDoNotPop() {
        for (k in SfxKind.entries) {
            val s = Synth.sfx(k)
            assertTrue("$k start", abs(s.first().toInt()) < 4000)
            assertTrue("$k end", abs(s.last().toInt()) < 4000)
        }
    }

    @Test fun synthesisIsDeterministic() {
        assertArrayEquals(Synth.sfx(SfxKind.Fire), Synth.sfx(SfxKind.Fire))
    }

    @Test fun cartSoundIsShortAndQuieterThanFootstep() {
        val cart = Synth.sfx(SfxKind.RailCart)
        assertTrue(cart.size < Synth.RATE / 4)
        assertTrue(cart.maxOf { abs(it.toInt()) } < Synth.sfx(SfxKind.Footstep).maxOf { abs(it.toInt()) })
    }
}
