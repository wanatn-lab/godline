package com.example.waterpipe.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import kotlin.math.sin

/** Small fixed-size particle pool (sparkles, embers, confetti, hearts); no allocation while running. */
class ParticleSystem(private val cap: Int = 220) {
    private val px = FloatArray(cap)
    private val py = FloatArray(cap)
    private val pvx = FloatArray(cap)
    private val pvy = FloatArray(cap)
    private val life = FloatArray(cap)
    private val maxLife = FloatArray(cap)
    private val size = FloatArray(cap)
    private val grav = FloatArray(cap)
    private val kind = IntArray(cap)
    private val color = IntArray(cap)
    private var overwrite = 0
    var count = 0
        private set

    /** kind: 0 = dot, 1 = star, 2 = heart. Positive [gravity] falls, negative rises. */
    fun emit(x: Float, y: Float, vx: Float, vy: Float, lifeSec: Float, radius: Float, c: Color, kind: Int = 0, gravity: Float = 0f) {
        val i = if (count < cap) count++ else (overwrite++ % cap)
        px[i] = x; py[i] = y; pvx[i] = vx; pvy[i] = vy
        life[i] = lifeSec; maxLife[i] = lifeSec; size[i] = radius
        this.kind[i] = kind; color[i] = c.toArgb(); grav[i] = gravity
    }

    fun step(dt: Float) {
        var i = 0
        while (i < count) {
            life[i] -= dt
            if (life[i] <= 0f) {
                val last = count - 1
                px[i] = px[last]; py[i] = py[last]; pvx[i] = pvx[last]; pvy[i] = pvy[last]
                life[i] = life[last]; maxLife[i] = maxLife[last]; size[i] = size[last]
                grav[i] = grav[last]; kind[i] = kind[last]; color[i] = color[last]
                count--
                continue
            }
            pvy[i] += grav[i] * dt
            px[i] += pvx[i] * dt
            py[i] += pvy[i] * dt
            i++
        }
    }

    fun clear() { count = 0 }

    fun draw(scope: DrawScope) {
        with(scope) {
            for (i in 0 until count) {
                val a = (life[i] / maxLife[i]).coerceIn(0f, 1f)
                val c = Color(color[i]).copy(alpha = a)
                val at = Offset(px[i], py[i])
                when (kind[i]) {
                    1 -> drawStar(at.x, at.y, this@ParticleSystem.size[i] * (0.6f + 0.4f * a), c, c.copy(alpha = a * 0.6f))
                    2 -> drawHeart(at, this@ParticleSystem.size[i] * (0.7f + 0.3f * a), c)
                    else -> drawCircle(c, this@ParticleSystem.size[i] * (0.4f + 0.6f * a), at, blendMode = BlendMode.Plus)
                }
            }
        }
    }
}

/** Soft additive glow. */
fun DrawScope.drawGlow(center: Offset, radius: Float, color: Color, alpha: Float = 1f) {
    drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = 0.85f * alpha), color.copy(alpha = 0.3f * alpha), color.copy(alpha = 0f)), center, radius),
        radius, center, blendMode = BlendMode.Plus,
    )
}

/**
 * Cartoon fire breath travelling from [from] toward [to]. [reach] (0..1) is how far the flame has travelled,
 * [alpha] fades it in and out and [time] makes it flicker. It is only a visual effect; nothing is hurt.
 */
fun DrawScope.drawFireBreath(from: Offset, to: Offset, reach: Float, alpha: Float, time: Float) {
    if (reach <= 0.01f || alpha <= 0.01f) return
    val n = 24
    val dir = to - from
    for (i in n - 1 downTo 0) {
        val u = i / (n - 1f)
        val along = u * reach
        val wob = sin(time * 15f + i * 0.9f) * (5f + 16f * u)
        val c = from + dir * along + Offset(0f, wob - 26f * along * (1f - along))
        val r = (16f + 40f * u) * (0.88f + 0.12f * sin(time * 22f + i * 1.7f))
        val core = lerpColor(Color(0xFFFFF6BF), Color(0xFFFF6A1A), u)
        drawCircle(
            Brush.radialGradient(
                listOf(core.copy(alpha = 0.95f * alpha), Color(0xFFFF8A24).copy(alpha = 0.55f * alpha), Color(0xFFE23B14).copy(alpha = 0f)),
                c, r,
            ),
            r, c, blendMode = BlendMode.Plus,
        )
    }
    drawGlow(from, 46f, Color(0xFFFFE08A), alpha)
}

/** Simple fire stream used by static screens (home, tutorial, result). */
fun DrawScope.drawMonsterFire(from: Offset, to: Offset, intensity: Float) = drawFireBreath(from, to, intensity, 1f, 0f)
