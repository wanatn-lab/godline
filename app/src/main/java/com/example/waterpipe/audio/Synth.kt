package com.example.waterpipe.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Pure-Kotlin sound synthesis (no Android classes) so it can be unit tested. Everything is generated locally. */
object Synth {
    const val RATE = 22050
    private const val BPM = 112.0
    private const val SLOTS = 64 // 8 bars of eighth notes

    private fun freq(midi: Int) = 440.0 * 2.0.pow((midi - 69) / 12.0)

    private class Mix(val n: Int) {
        val buf = DoubleArray(n)
        /** Adds [src] at [start]; the end wraps around so the loop is seamless. */
        fun add(start: Int, src: DoubleArray, vol: Double) {
            for (i in src.indices) buf[(start + i) % n] += src[i] * vol
        }
    }

    private fun pluck(midi: Int, seconds: Double, decay: Double): DoubleArray {
        val f = freq(midi)
        val n = (seconds * RATE).toInt()
        return DoubleArray(n) { i ->
            val t = i.toDouble() / RATE
            val env = exp(-t * decay) * min(1.0, t / 0.004)
            env * (sin(2 * PI * f * t) + 0.38 * sin(4 * PI * f * t) * exp(-t * 7) + 0.18 * sin(6 * PI * f * t) * exp(-t * 13))
        }
    }

    private fun bass(midi: Int, seconds: Double): DoubleArray {
        val f = freq(midi)
        val n = (seconds * RATE).toInt()
        return DoubleArray(n) { i ->
            val t = i.toDouble() / RATE
            exp(-t * 3.2) * min(1.0, t / 0.01) * (sin(2 * PI * f * t) + 0.3 * sin(4 * PI * f * t))
        }
    }

    private fun kick(): DoubleArray {
        val n = (0.18 * RATE).toInt()
        var phase = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / RATE
            phase += 2 * PI * (48 + 120 * exp(-t * 32)) / RATE
            sin(phase) * exp(-t * 16)
        }
    }

    private fun tick(seed: Int, seconds: Double, decay: Double): DoubleArray {
        val r = Random(seed)
        val n = (seconds * RATE).toInt()
        var prev = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / RATE
            val x = r.nextDouble() * 2 - 1
            val hp = x - prev
            prev = x
            hp * exp(-t * decay)
        }
    }

    /** About 17 seconds of cheerful instrumental music that loops without a click. */
    fun musicLoop(): ShortArray {
        val eighth = 60.0 / BPM / 2.0
        val n = (SLOTS * eighth * RATE).toInt()
        val mix = Mix(n)
        fun at(slot: Int) = (slot * eighth * RATE).toInt()

        val melody = intArrayOf(
            76, 0, 79, 76, 72, 0, 76, 0,   79, 0, 76, 72, 74, 0, 72, 0,
            69, 0, 72, 76, 81, 0, 76, 72,  76, 0, 72, 0, 69, 72, 76, 0,
            72, 0, 77, 81, 84, 0, 81, 77,  81, 0, 77, 0, 72, 0, 77, 0,
            74, 0, 79, 83, 86, 0, 83, 79,  79, 0, 74, 0, 76, 0, 74, 0,
        )
        val chords = listOf(
            intArrayOf(60, 64, 67), intArrayOf(60, 64, 67), intArrayOf(57, 60, 64), intArrayOf(57, 60, 64),
            intArrayOf(53, 57, 60), intArrayOf(53, 57, 60), intArrayOf(55, 59, 62), intArrayOf(55, 59, 62),
        )
        val roots = intArrayOf(36, 36, 45, 45, 41, 41, 43, 43)
        val arp = intArrayOf(0, 1, 2, 1, 0, 1, 2, 1)
        val kickS = kick()
        val hat = tick(7, 0.05, 70.0)
        val snare = tick(11, 0.11, 28.0)

        for (bar in 0 until 8) {
            for (k in 0 until 8) {
                val slot = bar * 8 + k
                val m = melody[slot]
                if (m != 0) mix.add(at(slot), pluck(m, 0.9, 4.2), 0.34)
                mix.add(at(slot), pluck(chords[bar][arp[k]], 0.5, 6.5), 0.16)
                if (k % 2 == 1) mix.add(at(slot), hat, 0.05)
            }
            mix.add(at(bar * 8), bass(roots[bar], 1.0), 0.42)
            mix.add(at(bar * 8 + 4), bass(roots[bar] + (if (bar % 2 == 0) 7 else 0), 1.0), 0.34)
            mix.add(at(bar * 8), kickS, 0.30)
            mix.add(at(bar * 8 + 4), kickS, 0.24)
            mix.add(at(bar * 8 + 2), snare, 0.07)
            mix.add(at(bar * 8 + 6), snare, 0.07)
        }
        return normalise(mix.buf, 0.7)
    }

    fun sfx(kind: SfxKind): ShortArray = when (kind) {
        SfxKind.Pick -> normalise(sweep(660.0, 990.0, 0.07, 60.0), 0.5)
        SfxKind.Place -> normalise(sweep(520.0, 780.0, 0.12, 30.0), 0.55)
        SfxKind.Tick -> normalise(sweep(1300.0, 1300.0, 0.035, 90.0), 0.4)
        SfxKind.Footstep -> normalise(sweep(115.0, 55.0, 0.16, 24.0), 0.55)
        SfxKind.RailCart -> normalise(concat(sweep(460.0, 260.0, 0.07, 35.0), sweep(390.0, 220.0, 0.09, 30.0)), 0.35)
        SfxKind.RailClock -> normalise(sweep(680.0, 520.0, 0.08, 30.0), 0.25)
        SfxKind.Invalid -> normalise(concat(sweep(330.0, 330.0, 0.09, 14.0), sweep(262.0, 262.0, 0.13, 12.0)), 0.4)
        SfxKind.Water -> normalise(sweep(300.0, 700.0, 0.3, 8.0), 0.45)
        SfxKind.Bloom -> normalise(chime(intArrayOf(72, 76, 79, 84, 88), 0.09), 0.6)
        SfxKind.Fire -> normalise(whoosh(), 0.95)
        SfxKind.Collapse -> normalise(collapseRumble(), 0.95)
        SfxKind.Warn -> normalise(warnBuzz(), 0.9)
        SfxKind.Fireball -> normalise(fireballSound(), 0.95)
        SfxKind.Meteor -> normalise(meteorSound(), 0.95)
        SfxKind.Wind -> normalise(windSound(), 0.85)
        SfxKind.Crystal -> normalise(crystalSound(), 0.9)
        SfxKind.Boulder -> normalise(boulderSound(), 0.95)
        SfxKind.Beam -> normalise(beamSound(), 0.85)
        SfxKind.Thunder -> normalise(thunderSound(), 0.95)
        SfxKind.Tide -> normalise(tideSound(), 0.95)
        SfxKind.Slash -> normalise(slashSound(), 0.9)
        SfxKind.Roar -> normalise(sweep(160.0, 85.0, 0.35, 5.0), 0.8)
        SfxKind.Hit -> normalise(sweep(220.0, 90.0, 0.14, 18.0), 0.5)
        SfxKind.Win -> normalise(concat(concat(sweep(523.0, 523.0, 0.12, 9.0), sweep(659.0, 659.0, 0.12, 9.0)), sweep(784.0, 1047.0, 0.2, 6.0)), 0.55)
        SfxKind.Lose -> normalise(concat(sweep(392.0, 330.0, 0.15, 10.0), sweep(330.0, 262.0, 0.2, 8.0)), 0.4)
    }

    private fun sweep(f0: Double, f1: Double, seconds: Double, decay: Double): DoubleArray {
        val n = (seconds * RATE).toInt()
        var phase = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / RATE
            val f = f0 + (f1 - f0) * (i.toDouble() / n)
            phase += 2 * PI * f / RATE
            sin(phase) * exp(-t * decay) * min(1.0, t / 0.003)
        }
    }

    private fun concat(a: DoubleArray, b: DoubleArray) = a + b

    private fun chime(notes: IntArray, gap: Double): DoubleArray {
        val total = ((gap * (notes.size - 1) + 0.7) * RATE).toInt()
        val out = DoubleArray(total)
        notes.forEachIndexed { i, m ->
            val p = pluck(m, 0.7, 5.0)
            val s = (i * gap * RATE).toInt()
            for (k in p.indices) if (s + k < total) out[s + k] += p[k]
        }
        return out
    }

    /** Cartoon fire breath: rising rush of filtered noise, low rumble and little crackles. */
    private fun whoosh(): DoubleArray {
        val seconds = 1.4
        val n = (seconds * RATE).toInt()
        val r = Random(3)
        var lp = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / n
            val env = min(1.0, t / 0.12) * (1 - t).pow(1.6)
            val alpha = 0.04 + 0.30 * t.coerceAtMost(0.8)
            lp += alpha * ((r.nextDouble() * 2 - 1) - lp)
            val rumble = sin(2 * PI * 62.0 * i / RATE) * 0.35
            val crackle = if (r.nextInt(500) == 0) (r.nextDouble() * 2 - 1) * 1.6 else 0.0
            (lp * 3.2 + rumble) * env + crackle * env
        }
    }

    /** Building falling: a sudden low crash, a long rumble and scattered debris knocks. */
    private fun collapseRumble(): DoubleArray {
        val seconds = 2.4
        val n = (seconds * RATE).toInt()
        val r = Random(11)
        var lp = 0.0
        var lp2 = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / n
            val attack = min(1.0, i.toDouble() / (0.01 * RATE))
            lp += 0.10 * ((r.nextDouble() * 2 - 1) - lp)
            lp2 += 0.35 * ((r.nextDouble() * 2 - 1) - lp2)
            val crash = lp2 * exp(-t * 7.0) * 1.2
            val rumble = (lp * 4.0 + sin(2 * PI * 48.0 * i / RATE) * 0.6) * (1 - t).pow(1.3)
            val knock = if (t > 0.1 && r.nextInt(2200) == 0) (r.nextDouble() * 2 - 1) * 3.0 else 0.0
            ((crash + rumble) * attack) + knock * (1 - t)
        }
    }

    /** Wrong-way warning: two harsh buzzer pulses, clearly different from the happy sounds. */
    private fun warnBuzz(): DoubleArray {
        fun pulse(f: Double, seconds: Double): DoubleArray {
            val n = (seconds * RATE).toInt()
            return DoubleArray(n) { i ->
                val t = i.toDouble() / RATE
                val ph = 2 * PI * f * t
                val body = sin(ph) + 0.55 * sin(2 * ph) + 0.35 * sin(3 * ph) + 0.2 * sin(5 * ph)
                val env = min(1.0, t / 0.006) * min(1.0, (seconds - t) / 0.012)
                body * env
            }
        }
        return pulse(196.0, 0.16) + DoubleArray((0.04 * RATE).toInt()) + pulse(147.0, 0.2)
    }

    // ---- attack sounds (one per monster kind), all synthesised ----

    /** Low-passed noise with an exponential decay (a thud, crash or rush depending on [alpha]). */
    private fun noiseBurst(seconds: Double, alpha: Double, decay: Double, seed: Int): DoubleArray {
        val n = (seconds * RATE).toInt()
        val r = Random(seed)
        var lp = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / RATE
            lp += alpha * ((r.nextDouble() * 2 - 1) - lp)
            lp * exp(-t * decay) * min(1.0, t / 0.004) * 3.0
        }
    }

    private fun overlay(total: Double, vararg parts: Triple<Double, DoubleArray, Double>): DoubleArray {
        val out = DoubleArray((total * RATE).toInt())
        for ((start, src, vol) in parts) {
            val s0 = (start * RATE).toInt()
            for (i in src.indices) if (s0 + i < out.size) out[s0 + i] += src[i] * vol
        }
        return out
    }

    /** Dragon: a deep "whump" as a fireball is launched. */
    private fun fireballSound() = overlay(0.7,
        Triple(0.0, sweep(240.0, 70.0, 0.6, 4.5), 1.0),
        Triple(0.0, noiseBurst(0.6, 0.22, 6.0, 5), 0.8))

    /** Lava: a falling whistle, then a heavy crash. */
    private fun meteorSound() = overlay(1.3,
        Triple(0.0, sweep(1900.0, 380.0, 0.75, 1.6), 0.45),
        Triple(0.72, noiseBurst(0.55, 0.18, 6.0, 8), 1.3),
        Triple(0.72, sweep(70.0, 40.0, 0.5, 6.0), 1.0))

    /** Bird: an airy swish, rising then falling. */
    private fun windSound(): DoubleArray {
        val n = (0.9 * RATE).toInt()
        val r = Random(21)
        var a = 0.0
        var b = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / n
            val w = r.nextDouble() * 2 - 1
            a += 0.45 * (w - a)
            b += 0.06 * (w - b)
            val env = sin(PI * t).pow(1.4)
            (a - b) * env * 3.0 * (0.8 + 0.2 * sin(2 * PI * 7.0 * t))
        }
    }

    /** Stone: glass-like crack on top of a heavy thud. */
    private fun crystalSound(): DoubleArray {
        fun partial(f: Double, decay: Double) = sweep(f, f, 0.7, decay)
        return overlay(0.8,
            Triple(0.0, partial(1760.0, 9.0), 0.5),
            Triple(0.0, partial(2637.0, 11.0), 0.4),
            Triple(0.0, partial(3520.0, 14.0), 0.3),
            Triple(0.0, noiseBurst(0.12, 0.5, 30.0, 13), 0.8),
            Triple(0.02, sweep(75.0, 45.0, 0.45, 9.0), 1.1))
    }

    /** Gorilla: a throw whoosh, then stones smashing. */
    private fun boulderSound(): DoubleArray {
        val n = (0.3 * RATE).toInt()
        val r = Random(31)
        var a = 0.0
        var b = 0.0
        val whoosh = DoubleArray(n) { i ->
            val t = i.toDouble() / n
            val w = r.nextDouble() * 2 - 1
            a += (0.15 + 0.4 * t) * (w - a)
            b += 0.05 * (w - b)
            (a - b) * sin(PI * t) * 2.6
        }
        return overlay(1.0,
            Triple(0.0, whoosh, 0.8),
            Triple(0.32, noiseBurst(0.6, 0.14, 8.0, 33), 1.4),
            Triple(0.32, sweep(60.0, 38.0, 0.5, 7.0), 1.0))
    }

    /** Emerald: an electric hum that rises with a wobble, with a few crackles. */
    private fun beamSound(): DoubleArray {
        val seconds = 1.3
        val n = (seconds * RATE).toInt()
        val r = Random(41)
        var phase = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / RATE
            val f = 260.0 + 300.0 * (t / seconds) + 22.0 * sin(2 * PI * 26.0 * t)
            phase += 2 * PI * f / RATE
            val saw = sin(phase) + 0.5 * sin(2 * phase) + 0.3 * sin(3 * phase)
            val env = min(1.0, t / 0.05) * min(1.0, (seconds - t) / 0.25)
            val crackle = if (r.nextInt(900) == 0) (r.nextDouble() * 2 - 1) * 2.0 else 0.0
            (saw * 0.6 + crackle) * env
        }
    }

    /** Hero (Nava): a short quick sword swish, then a bright sparkle. */
    private fun slashSound(): DoubleArray {
        val n = (0.16 * RATE).toInt()
        val r = Random(71)
        var a = 0.0
        var b = 0.0
        val swish = DoubleArray(n) { i ->
            val t = i.toDouble() / n
            val w = r.nextDouble() * 2 - 1
            a += (0.25 + 0.5 * t) * (w - a)
            b += 0.05 * (w - b)
            (a - b) * sin(PI * t).pow(0.8) * 4.0
        }
        return overlay(0.42,
            Triple(0.0, swish, 1.0),
            Triple(0.1, sweep(1800.0, 3200.0, 0.2, 14.0), 0.35),
            Triple(0.16, sweep(2400.0, 3800.0, 0.2, 16.0), 0.25))
    }

    /** Abyss: a wet rushing surge with bubbling blips, ending in a low splash. */
    private fun tideSound(): DoubleArray {
        val n = (1.1 * RATE).toInt()
        val r = Random(61)
        var lp = 0.0
        val surge = DoubleArray(n) { i ->
            val t = i.toDouble() / n
            lp += (0.05 + 0.25 * t) * ((r.nextDouble() * 2 - 1) - lp)
            lp * sin(PI * t).pow(1.2) * 5.0
        }
        return overlay(1.1,
            Triple(0.0, surge, 1.0),
            Triple(0.05, sweep(300.0, 900.0, 0.12, 14.0), 0.35),
            Triple(0.25, sweep(250.0, 800.0, 0.12, 14.0), 0.3),
            Triple(0.45, sweep(350.0, 1000.0, 0.12, 14.0), 0.3),
            Triple(0.8, noiseBurst(0.3, 0.12, 9.0, 62), 0.9))
    }

    /** Violet: crackling lightning and a deep rolling boom. */
    private fun thunderSound(): DoubleArray {
        val seconds = 1.8
        val n = (seconds * RATE).toInt()
        val r = Random(51)
        var lp = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / RATE
            val dens = (1.0 - t / 0.7).coerceAtLeast(0.0)
            val crack = if (r.nextDouble() < 0.02 * dens + 0.0005) (r.nextDouble() * 2 - 1) * 3.0 * (0.4 + dens) else 0.0
            lp += 0.03 * ((r.nextDouble() * 2 - 1) - lp)
            val boom = (lp * 14.0 + sin(2 * PI * 42.0 * t) * 0.7) * exp(-t * 1.6) * min(1.0, t / 0.03)
            crack + boom
        }
    }

    private fun normalise(x: DoubleArray, level: Double): ShortArray {
        var peak = 1e-9
        for (v in x) peak = max(peak, abs(v))
        val g = level * 32767.0 / peak
        return ShortArray(x.size) { (x[it] * g).toInt().coerceIn(-32767, 32767).toShort() }
    }
}
