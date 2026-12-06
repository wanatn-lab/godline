package com.example.waterpipe.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private fun seg01(p: Float, a: Float, b: Float) = ((p - a) / (b - a)).coerceIn(0f, 1f)
private fun lerpO(a: Offset, b: Offset, t: Float) = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

/**
 * The attack effect of [kind], drawn while its attack runs: [p] goes 0..1 over the attack, from the mouth [from] to the building [to].
 *  Main: fire breath. Dragon: fireballs. Lava: meteors from the sky. Bird: wind blades. Stone: crystal shards from a charge.
 *  Gorilla: thrown boulders. Emerald: energy beam. Violet: lightning.
 */
fun DrawScope.drawAttack(kind: MonsterKind, from: Offset, to: Offset, p: Float, time: Float) {
    if (p <= 0f || p >= 1f) return
    val env = minOf(seg01(p, 0f, 0.08f), 1f - seg01(p, 0.88f, 1f))
    when (kind) {
        MonsterKind.Tidal -> {
            // A chain of soft, expanding water rings.
            for (i in 0..4) {
                val t = seg01(p, 0.05f + i * 0.11f, 0.50f + i * 0.11f)
                if (t <= 0f || t >= 1f) continue
                val pos = lerpO(from, to, t) + Offset(0f, sin(t * PI.toFloat()) * (i - 2) * 10f)
                drawCircle(Color(0xFF67D9DD).copy(alpha = 0.7f * env), 14f + 20f * t, pos, style = Stroke(7f))
                drawCircle(Color(0xFFDBFFFF).copy(alpha = 0.8f * env), 5f, pos)
            }
        }
        MonsterKind.Crystal -> {
            // Three violet crystals fly in gentle arcs toward the target.
            for (i in 0..2) {
                val t = seg01(p, 0.05f + i * 0.17f, 0.55f + i * 0.17f)
                if (t <= 0f || t >= 1f) continue
                val pos = lerpO(from, to, t) + Offset(0f, -65f * 4f * t * (1f - t))
                val r = 16f + i * 3f
                val gem = Path().apply {
                    moveTo(pos.x, pos.y - r * 1.3f)
                    lineTo(pos.x + r, pos.y)
                    lineTo(pos.x, pos.y + r * 1.3f)
                    lineTo(pos.x - r, pos.y)
                    close()
                }
                drawPath(gem, Color(0xFFAF78D8).copy(alpha = env))
                drawPath(gem, Color(0xFFFFE6FF).copy(alpha = env), style = Stroke(3f))
            }
        }
        MonsterKind.Main -> drawFireBreath(from, to, seg01(p, 0f, 0.3f), env, time)
        MonsterKind.Dragon -> for (j in 0..2) {
            val t = seg01(p, 0.05f + 0.22f * j, 0.05f + 0.22f * j + 0.4f)
            if (t <= 0f || t >= 1f) continue
            fun at(tt: Float) = lerpO(from, to, tt) + Offset(0f, -100f * 4f * tt * (1f - tt))
            for (k in 5 downTo 1) {
                val tp = (t - 0.035f * k).coerceAtLeast(0f)
                drawGlow(at(tp), 30f - 4f * k, Color(0xFFFF6A1A), 0.5f)
            }
            val pos = at(t)
            drawGlow(pos, 52f, Color(0xFFFF3A2A), 0.9f)
            drawCircle(Color(0xFFFFE680), 15f, pos)
        }
        MonsterKind.Lava -> for (j in 0..5) {
            val t = seg01(p, 0.05f + 0.12f * j, 0.05f + 0.12f * j + 0.35f)
            if (t <= 0f || t >= 1f) continue
            val start = Offset(to.x + 160f + 28f * j, -60f)
            val end = Offset(to.x - 50f + 38f * (j % 3), to.y - 90f + 45f * (j % 2))
            val pos = lerpO(start, end, t)
            val tail = lerpO(start, end, (t - 0.18f).coerceAtLeast(0f))
            drawLine(Color(0xAAFF7A1A), tail, pos, 18f, StrokeCap.Round)
            drawLine(Color(0xFFFFD24A), tail, pos, 7f, StrokeCap.Round)
            drawGlow(pos, 40f, Color(0xFFFF5A1A), 0.9f)
            drawCircle(Color(0xFFFFF0A0), 11f, pos)
        }
        MonsterKind.Bird -> for (j in 0..3) {
            val t = seg01(p, 0.04f + 0.16f * j, 0.04f + 0.16f * j + 0.45f)
            if (t <= 0f || t >= 1f) continue
            val pos = lerpO(from, to, t) + Offset(0f, sin(j * 2f) * 26f)
            val s = 26f + 34f * t
            val crescent = Path().apply {
                moveTo(pos.x, pos.y - s)
                quadraticBezierTo(pos.x + s * 0.9f, pos.y, pos.x, pos.y + s)
                quadraticBezierTo(pos.x + s * 0.35f, pos.y, pos.x, pos.y - s)
                close()
            }
            for (k in 1..3) drawLine(Color(0x889FF3E8), pos - Offset(s * (0.6f + 0.5f * k), (k - 2) * 12f), pos - Offset(s * 0.3f, (k - 2) * 12f), 4f, StrokeCap.Round)
            drawPath(crescent, Brush.linearGradient(listOf(Color.White, Color(0xFF3FD6C4)), Offset(pos.x, pos.y - s), Offset(pos.x + s, pos.y + s)))
            drawPath(crescent, Color(0xFFE8C45A), style = Stroke(3f))
        }
        MonsterKind.Stone -> {
            val t = seg01(p, 0.22f, 0.7f)
            if (t > 0f) {
                val fade = 1f - seg01(p, 0.6f, 1f)
                for (i in 0 until 12) {
                    val a = (i * 30f + 15f) * PI.toFloat() / 180f
                    val d = 40f + 220f * t
                    val pos = to + Offset(cos(a) * d * 0.8f, sin(a) * d * 0.6f - 50f)
                    val s = 13f + (i % 3) * 4f
                    val shard = Path().apply {
                        moveTo(pos.x, pos.y - s * 1.7f); lineTo(pos.x + s * 0.7f, pos.y); lineTo(pos.x, pos.y + s * 1.7f); lineTo(pos.x - s * 0.7f, pos.y); close()
                    }
                    rotate(i * 33f + t * 200f, pivot = pos) {
                        drawPath(shard, Color(0xFFFFB020).copy(alpha = fade))
                        drawPath(shard, Color(0xFF7A4A00).copy(alpha = fade), style = Stroke(2f))
                    }
                }
                drawCircle(Color(0xFFFFE08A).copy(alpha = 0.7f * fade), 40f + 230f * t, Offset(to.x, to.y + 110f), style = Stroke(8f))
            }
        }
        MonsterKind.Gorilla -> for (j in 0..2) {
            val t = seg01(p, 0.08f + 0.2f * j, 0.08f + 0.2f * j + 0.45f)
            if (t <= 0f || t >= 1f) continue
            val pos = lerpO(from, to, t) + Offset(0f, -140f * 4f * t * (1f - t))
            val r = 22f + 6f * j
            for (k in 1..4) drawCircle(Color(0x66B8BEC9), r * (0.7f - 0.1f * k).coerceAtLeast(0.2f), lerpO(from, to, (t - 0.04f * k).coerceAtLeast(0f)) + Offset(0f, -140f * 4f * (t - 0.04f * k).coerceAtLeast(0f) * (1f - (t - 0.04f * k).coerceAtLeast(0f))))
            val rock = Path().apply {
                for (i in 0 until 7) {
                    val a = i * 2f * PI.toFloat() / 7f
                    val rr = r * (0.8f + 0.25f * sin(i * 2.3f + j))
                    val x = pos.x + cos(a) * rr
                    val y = pos.y + sin(a) * rr
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            rotate(t * 500f, pivot = pos) {
                drawPath(rock, Brush.linearGradient(listOf(Color(0xFFB8BEC9), Color(0xFF5E6573)), Offset(pos.x - r, pos.y - r), Offset(pos.x + r, pos.y + r)))
                drawPath(rock, Color(0xFF2E333D), style = Stroke(3f))
            }
        }
        MonsterKind.Emerald -> {
            val reach = seg01(p, 0f, 0.2f)
            val tip = lerpO(from, to, reach)
            val pulse = 1f + 0.18f * sin(time * 30f)
            drawLine(Color(0x5533FF66), from, tip, 48f * pulse * env, StrokeCap.Round)
            drawLine(Color(0xAA66FF88), from, tip, 28f * pulse * env, StrokeCap.Round)
            drawLine(Color(0xFFE8FFE8), from, tip, 10f * env, StrokeCap.Round)
            for (i in 0..8) {
                val tt = (i / 8f) * reach
                val q = lerpO(from, to, tt) + Offset(0f, sin(time * 20f + i * 1.7f) * 22f)
                drawCircle(Color(0xFFB8FFC8), 4f, q)
            }
            drawGlow(tip, 50f, Color(0xFF5CFF6E), 0.9f * env)
        }
        MonsterKind.Abyss -> {
            // a tidal surge of water, then bone spines shot after it
            val wave = seg01(p, 0f, 0.35f)
            if (wave > 0f) {
                val tip = lerpO(from, to, wave)
                for (k in 0..6) {
                    val q = lerpO(from, to, (wave - 0.05f * k).coerceAtLeast(0f)) + Offset(0f, sin(time * 12f + k) * 14f)
                    drawGlow(q, 40f - 3f * k, Color(0xFF2FE6C8), 0.55f * env)
                }
                drawGlow(tip, 34f, Color(0xFFE8FFFB), 0.8f * env)
            }
            for (j in 0..4) {
                val t = seg01(p, 0.2f + 0.1f * j, 0.2f + 0.1f * j + 0.3f)
                if (t <= 0f || t >= 1f) continue
                val tipP = lerpO(from, to, t) + Offset(0f, (j - 2) * 22f * (1f - t))
                val tailP = tipP - Offset(46f, (j - 2) * 6f * (1f - t))
                drawLine(Color(0xAA2FE6C8), tailP, tipP, 12f, StrokeCap.Round)
                drawLine(Color(0xFFEDE6CF), tailP, tipP, 6f, StrokeCap.Round)
            }
        }
        MonsterKind.Violet -> if (p in 0.05f..0.85f) {
            val seed = (time * 16f).toInt()
            for (b in 0..1) {
                val rnd = Random(seed * 7 + b)
                val start = Offset(to.x + (b * 2 - 1) * 90f + rnd.nextFloat() * 40f - 20f, -20f)
                val end = to + Offset((b * 2 - 1) * 25f, -30f + b * 40f)
                val pts = (0..9).map { k ->
                    val tt = k / 9f
                    val base = lerpO(start, end, tt)
                    if (k == 0 || k == 9) base else base + Offset(rnd.nextFloat() * 56f - 28f, 0f)
                }
                val path = Path().apply { moveTo(pts[0].x, pts[0].y); for (k in 1 until pts.size) lineTo(pts[k].x, pts[k].y) }
                drawPath(path, Color(0x55D65CFF), style = Stroke(20f, cap = StrokeCap.Round))
                drawPath(path, Color(0xFFFF6AE6), style = Stroke(8f, cap = StrokeCap.Round))
                drawPath(path, Color.White, style = Stroke(3f, cap = StrokeCap.Round))
            }
            if (seed % 3 == 0) drawRect(Color.White.copy(alpha = 0.16f), Offset.Zero, size)
            drawGlow(from, 36f, Color(0xFFD65CFF), 0.8f)
        }
    }
    // impact glow on the building, in the attacker's colour
    if (p > 0.2f) {
        val hit = minOf(seg01(p, 0.2f, 0.3f), 1f - seg01(p, 0.85f, 1f))
        drawGlow(to, 100f + 20f * sin(time * 20f), kind.tint, 0.8f * hit)
        drawGlow(to, 46f, Color.White, 0.8f * hit)
    }
}
