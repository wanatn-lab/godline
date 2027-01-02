package com.example.waterpipe.ui.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private fun seg(p: Float, a: Float, b: Float) = ((p - a) / (b - a)).coerceIn(0f, 1f)
private fun mix(a: Offset, b: Offset, t: Float) = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

/**
 * Battle-mode attacks, five per kaiju (variant 0..4, the order of design/GODLINE_BATTLE_DESIGN.md).
 * Main and Crystal have all five; every other kaiju keeps its single effect from [drawAttack].
 * [p] runs 0..1 from the mouth [from] to the target [to]; [groundY] is the floor line.
 */
fun DrawScope.drawBattleAttack(kind: MonsterKind, variant: Int, from: Offset, to: Offset, groundY: Float, p: Float, time: Float) {
    if (p <= 0f || p >= 1f) return
    val env = minOf(seg(p, 0f, 0.08f), 1f - seg(p, 0.88f, 1f))
    when (kind) {
        MonsterKind.Main -> when (variant) {
            0 -> drawFireBreath(from, to, seg(p, 0f, 0.3f), env, time)
            1 -> fireball(mix(from, to, seg(p, 0.05f, 0.9f)) + Offset(0f, -60f * 4f * seg(p, 0.05f, 0.9f) * (1f - seg(p, 0.05f, 0.9f))), 34f, env)
            2 -> for (i in 0..2) {
                val t = seg(p, 0.05f + i * 0.14f, 0.6f + i * 0.14f)
                if (t > 0f && t < 1f) fireball(mix(from, to, t), 17f, env)
            }
            3 -> {
                val t = seg(p, 0.05f, 0.9f)
                val dir = if (to.x >= from.x) 1f else -1f
                val x = from.x + (to.x - from.x) * t
                val r = 60f + 30f * t
                drawArc(Color(0xFFFF8A1F).copy(alpha = 0.85f * env), if (dir > 0f) -60f else 120f, 120f, false,
                    Offset(x - r, groundY - r), Size(r * 2f, r * 2f), style = Stroke(22f, cap = StrokeCap.Round))
                drawArc(Color(0xFFFFE08A).copy(alpha = 0.9f * env), if (dir > 0f) -60f else 120f, 120f, false,
                    Offset(x - r, groundY - r), Size(r * 2f, r * 2f), style = Stroke(8f, cap = StrokeCap.Round))
            }
            else -> {
                val g = seg(p, 0.1f, 0.5f)
                val hgt = 230f * g
                val w = 70f * (0.6f + 0.4f * g)
                drawRect(Brush.verticalGradient(listOf(Color(0xFFFFE08A), Color(0xFFFF8A1F), Color(0xFFD23A10)), groundY - hgt, groundY),
                    Offset(to.x - w / 2f, groundY - hgt), Size(w, hgt), alpha = env)
                drawCircle(Color(0xFFFFE08A).copy(alpha = 0.6f * env), w * 0.8f, Offset(to.x, groundY - hgt))
            }
        }
        MonsterKind.Crystal -> when (variant) {
            0 -> gem(mix(from, to, seg(p, 0.05f, 0.7f)), angleTo(from, to), 15f, 3.2f, env)
            1 -> for (i in 0..2) {
                val t = seg(p, 0.05f, 0.75f)
                val end = to + Offset(0f, (i - 1) * 55f)
                if (t > 0f && t < 1f) gem(mix(from, end, t), angleTo(from, end), 13f, 2.4f, env)
            }
            2 -> {
                val w = 8f + 4f * sin(time * 20f)
                val cols = listOf(Color(0xFFFF6B9A), Color(0xFFFFD36B), Color(0xFF6BE0FF))
                val reach = mix(from, to, seg(p, 0f, 0.25f))
                for ((i, c) in cols.withIndex()) {
                    val off = Offset(0f, (i - 1) * w)
                    drawLine(c.copy(alpha = 0.8f * env), from + off, reach + off, w, StrokeCap.Round)
                }
                drawLine(Color.White.copy(alpha = env), from, reach, 4f, StrokeCap.Round)
            }
            3 -> {
                val t = seg(p, 0.1f, 0.9f)
                for (i in 0 until 10) {
                    val a = (i * 36f + t * 120f) * PI.toFloat() / 180f
                    val d = 30f + 150f * t
                    gem(to + Offset(cos(a) * d, sin(a) * d * 0.6f), a * 180f / PI.toFloat(), 11f, 2.2f, env)
                }
            }
            else -> for (i in 0..2) {
                val t = seg(p, 0.05f + i * 0.12f, 0.65f + i * 0.12f)
                if (t > 0f && t < 1f) {
                    val x = to.x + (i - 1) * 55f
                    gem(Offset(x, to.y - 330f * (1f - t)), 90f, 14f, 2.6f, env)
                }
            }
        }
        else -> drawOthers(kind, variant, from, to, groundY, p, env, time)
    }
}

private fun angleTo(a: Offset, b: Offset) = atan2(b.y - a.y, b.x - a.x) * 180f / PI.toFloat()

private fun DrawScope.fireball(c: Offset, r: Float, a: Float) {
    drawCircle(Color(0xFFD23A10).copy(alpha = 0.55f * a), r * 1.5f, c)
    drawCircle(Color(0xFFFF8A1F).copy(alpha = a), r, c)
    drawCircle(Color(0xFFFFE08A).copy(alpha = a), r * 0.5f, c)
}

/** A pointed crystal, long axis along [deg]. [len] stretches it. */
private fun DrawScope.gem(c: Offset, deg: Float, r: Float, len: Float, a: Float) {
    val shape = Path().apply {
        moveTo(c.x + r * len, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r * len * 0.6f, c.y); lineTo(c.x, c.y - r); close()
    }
    rotate(deg, pivot = c) {
        drawPath(shape, Color(0xFFAF78D8).copy(alpha = a))
        drawPath(shape, Color(0xFFFFE6FF).copy(alpha = a), style = Stroke(3f))
    }
}

// ---- the other nine kaiju: five attacks each, built from a few shared pieces ----

private class Pal(val core: Color, val edge: Color)
private enum class Shape { Ball, Shard, Rock, Feather, Drop, Fist }

private val MINT = Pal(Color(0xFFE6FFF6), Color(0xFF6FD6C0))
private val DRAGON = Pal(Color(0xFFFFD08A), Color(0xFFE5441C))
private val STONE = Pal(Color(0xFFF2D26B), Color(0xFF9A7418))
private val SILVER = Pal(Color(0xFFE5E9EF), Color(0xFF7B8594))
private val EMERALD = Pal(Color(0xFFD6FFE0), Color(0xFF2DBE6A))
private val VIOLET = Pal(Color(0xFFFFE6FF), Color(0xFFC24FD8))
private val ABYSS = Pal(Color(0xFF8FB8FF), Color(0xFF14308F))
private val LAVA = Pal(Color(0xFFFFC060), Color(0xFFC22A0A))
private val TIDAL = Pal(Color(0xFFDBFFFF), Color(0xFF28C4CC))

private fun DrawScope.drawOthers(kind: MonsterKind, v: Int, from: Offset, to: Offset, gy: Float, p: Float, env: Float, time: Float) {
    val low = Offset(from.x, gy - 24f)
    val lowTo = Offset(to.x, gy - 24f)
    when (kind) {
        MonsterKind.Bird -> when (v) {
            0 -> proj(from, to, p, 1, 0f, 10f, 22f, Shape.Feather, MINT, env, 0f)
            1 -> spiral(low, lowTo, p, MINT, env)
            2 -> proj(from, to, p, 3, 0.14f, 20f, 16f, Shape.Feather, MINT, env, 30f)
            3 -> beam(from, to, p, MINT, 46f, 1, env, 0f)
            else -> rings(to, p, MINT, 3, env)
        }
        MonsterKind.Dragon -> when (v) {
            0 -> proj(from, to, p, 1, 0f, 100f, 24f, Shape.Ball, DRAGON, env, 0f)
            1 -> beam(from, to + Offset(0f, -130f + 260f * seg(p, 0.1f, 0.8f)), p, DRAGON, 30f, 1, env, 0f)
            2 -> { val c = mix(from, to, seg(p, 0.05f, 0.9f)); pgem(c, time * 400f, 26f, 1.2f, DRAGON, env); pgem(c, time * 400f + 90f, 26f, 1.2f, DRAGON, env) }
            3 -> spiral(from, to, p, DRAGON, env)
            else -> proj(from, to, p, 3, 0.12f, 90f, 18f, Shape.Ball, DRAGON, env, 40f)
        }
        MonsterKind.Stone -> when (v) {
            0 -> proj(from, to, p, 1, 0f, 30f, 22f, Shape.Shard, STONE, env, 0f)
            1 -> spikes(from.x, to.x, gy, p, STONE, env)
            2 -> { rings(to, p, STONE, 2, env); shardRing(to, p, STONE, env) }
            3 -> proj(low, lowTo, p, 1, 0f, 0f, 28f, Shape.Rock, STONE, env, 0f)
            else -> pillar(to.x, gy, p, STONE, env)
        }
        MonsterKind.Gorilla -> when (v) {
            0 -> proj(from, to, p, 1, 0f, 140f, 26f, Shape.Rock, SILVER, env, 0f)
            1 -> zigzag(low, lowTo, p, SILVER, env, 0)
            2 -> proj(from, to, p, 1, 0f, 0f, 30f, Shape.Fist, SILVER, env, 0f)
            3 -> proj(from, to, p, 3, 0.2f, 140f, 22f, Shape.Rock, SILVER, env, 0f)
            else -> groundWave(from, to, gy, p, SILVER, env, 0f)
        }
        MonsterKind.Emerald -> when (v) {
            0 -> beam(from, to, p, EMERALD, 22f, 1, env, 0f)
            1 -> proj(from, to, p, 1, 0f, 0f, 26f, Shape.Ball, EMERALD, env, 0f)
            2 -> beam(from, to, p, EMERALD, 14f, 3, env, 36f)
            3 -> for (i in 0 until 4) {
                val a = (time * 200f + i * 90f) * PI.toFloat() / 180f
                val len = 100f * seg(p, 0.05f, 0.4f)
                drawLine(EMERALD.edge.copy(alpha = env), to, to + Offset(cos(a) * len, sin(a) * len), 18f, StrokeCap.Round)
                drawLine(EMERALD.core.copy(alpha = env), to, to + Offset(cos(a) * len, sin(a) * len), 6f, StrokeCap.Round)
            }
            else -> travelRings(from, to, p, EMERALD, env)
        }
        MonsterKind.Violet -> when (v) {
            0 -> zigzag(from, to, p, VIOLET, env, 0)
            1 -> proj(from, to, p, 1, 0f, 0f, 24f, Shape.Ball, VIOLET, env, 0f)
            2 -> zigzag(from, to, p, VIOLET, env, 2)
            3 -> rings(to, p, VIOLET, 2, env)
            else -> for (i in 0..1) zigzag(Offset(to.x + (i * 2 - 1) * 45f, to.y - 330f), to + Offset((i * 2 - 1) * 20f, 0f), p, VIOLET, env, 0)
        }
        MonsterKind.Abyss -> when (v) {
            0 -> { groundWave(from, to, gy, p, ABYSS, env, 0f); spikes(from.x, to.x, gy, p, ABYSS, env) }
            1 -> spikes(from.x, to.x, gy, p, ABYSS, env)
            2 -> proj(from, to, p, 1, 0f, 40f, 32f, Shape.Ball, ABYSS, env, 0f)
            3 -> spiral(low, lowTo, p, ABYSS, env)
            else -> { groundWave(from, to, gy, p, ABYSS, env, 0f); groundWave(from, to, gy, p, ABYSS, env, 0.12f) }
        }
        MonsterKind.Lava -> when (v) {
            0 -> shardRing(to, p, LAVA, env)
            1 -> for (i in 0..4) {
                val t = seg(p, 0.03f + i * 0.1f, 0.5f + i * 0.1f)
                if (t > 0f && t < 1f) blob(Offset(to.x + (i - 2) * 50f + 80f * (1f - t), to.y - 340f * (1f - t)), 20f, Shape.Rock, LAVA, env, 0f)
            }
            2 -> beam(from, to, p, LAVA, 26f, 1, env, 0f)
            3 -> proj(from, to, p, 3, 0.14f, 60f, 26f, Shape.Rock, LAVA, env, 30f)
            else -> groundWave(from, to, gy, p, LAVA, env, 0f)
        }
        MonsterKind.Tidal -> when (v) {
            0 -> travelRings(from, to, p, TIDAL, env)
            1 -> beam(from, to, p, TIDAL, 24f, 1, env, 0f)
            2 -> proj(from, to, p, 1, 0f, 30f, 34f, Shape.Drop, TIDAL, env, 0f)
            3 -> spiral(from, to, p, TIDAL, env)
            else -> beam(from, to, p, TIDAL, 14f, 2, env, 34f)
        }
        else -> drawAttack(kind, from, to, p, time)
    }
}

private fun DrawScope.pgem(c: Offset, deg: Float, r: Float, len: Float, pal: Pal, a: Float) {
    val shape = Path().apply {
        moveTo(c.x + r * len, c.y); lineTo(c.x, c.y + r * 0.5f); lineTo(c.x - r * len * 0.6f, c.y); lineTo(c.x, c.y - r * 0.5f); close()
    }
    rotate(deg, pivot = c) {
        drawPath(shape, pal.edge.copy(alpha = a))
        drawPath(shape, pal.core.copy(alpha = a), style = Stroke(3f))
    }
}

private fun DrawScope.blob(c: Offset, r: Float, shape: Shape, pal: Pal, a: Float, deg: Float) {
    when (shape) {
        Shape.Ball -> {
            drawCircle(pal.edge.copy(alpha = 0.5f * a), r * 1.5f, c)
            drawCircle(pal.edge.copy(alpha = a), r, c)
            drawCircle(pal.core.copy(alpha = a), r * 0.5f, c)
        }
        Shape.Shard -> pgem(c, deg, r, 2.2f, pal, a)
        Shape.Feather -> pgem(c, deg, r * 0.7f, 3f, pal, a)
        Shape.Rock -> {
            drawCircle(pal.edge.copy(alpha = a), r, c)
            drawCircle(pal.core.copy(alpha = a), r * 0.5f, c - Offset(r * 0.25f, r * 0.25f))
            drawCircle(Color(0xFF2E333D).copy(alpha = a), r, c, style = Stroke(3f))
        }
        Shape.Drop -> {
            drawCircle(pal.edge.copy(alpha = a), r, c)
            drawCircle(pal.core.copy(alpha = 0.8f * a), r * 0.4f, c - Offset(r * 0.3f, r * 0.3f))
        }
        Shape.Fist -> {
            drawRoundRect(pal.edge.copy(alpha = a), c - Offset(r, r), Size(r * 2f, r * 2f), CornerRadius(r * 0.5f))
            drawRoundRect(pal.core.copy(alpha = a), c - Offset(r, r), Size(r * 2f, r * 2f), CornerRadius(r * 0.5f), style = Stroke(4f))
        }
    }
}

/** [count] projectiles leave one after another; each flies its own arc of height [arcH] to the target, spread [spread] apart. */
private fun DrawScope.proj(from: Offset, to: Offset, p: Float, count: Int, gap: Float, arcH: Float, r: Float, shape: Shape, pal: Pal, env: Float, spread: Float) {
    for (i in 0 until count) {
        val t = seg(p, 0.05f + i * gap, 0.6f + i * gap)
        if (t <= 0f || t >= 1f) continue
        val end = to + Offset(0f, (i - (count - 1) / 2f) * spread)
        val c = mix(from, end, t) + Offset(0f, -arcH * 4f * t * (1f - t))
        blob(c, r, shape, pal, env, if (shape == Shape.Rock) t * 400f else angleTo(from, end))
    }
}

private fun DrawScope.beam(from: Offset, to: Offset, p: Float, pal: Pal, w: Float, count: Int, env: Float, spread: Float) {
    val k = seg(p, 0f, 0.25f)
    for (i in 0 until count) {
        val end = mix(from, to + Offset(0f, (i - (count - 1) / 2f) * spread), k)
        drawLine(pal.edge.copy(alpha = 0.85f * env), from, end, w, StrokeCap.Round)
        drawLine(pal.core.copy(alpha = env), from, end, w * 0.35f, StrokeCap.Round)
    }
}

private fun DrawScope.rings(c: Offset, p: Float, pal: Pal, count: Int, env: Float) {
    for (i in 0 until count) {
        val t = seg(p, 0.05f + i * 0.15f, 0.55f + i * 0.15f)
        if (t <= 0f || t >= 1f) continue
        val rx = 20f + 120f * t
        drawOval(pal.edge.copy(alpha = (1f - t) * env), Offset(c.x - rx, c.y - rx * 0.6f), Size(rx * 2f, rx * 1.2f), style = Stroke(8f))
    }
}

private fun DrawScope.travelRings(from: Offset, to: Offset, p: Float, pal: Pal, env: Float) {
    for (i in 0..4) {
        val t = seg(p, 0.05f + i * 0.11f, 0.5f + i * 0.11f)
        if (t <= 0f || t >= 1f) continue
        val c = mix(from, to, t)
        drawCircle(pal.edge.copy(alpha = 0.75f * env), 14f + 20f * t, c, style = Stroke(7f))
        drawCircle(pal.core.copy(alpha = env), 5f, c)
    }
}

private fun DrawScope.groundWave(from: Offset, to: Offset, gy: Float, p: Float, pal: Pal, env: Float, delay: Float) {
    val t = seg(p, 0.05f + delay, 0.9f)
    if (t <= 0f) return
    val dir = if (to.x >= from.x) 1f else -1f
    val x = from.x + (to.x - from.x) * t
    val r = 55f + 25f * t
    val start = if (dir > 0f) -60f else 120f
    drawArc(pal.edge.copy(alpha = 0.85f * env), start, 120f, false, Offset(x - r, gy - r), Size(r * 2f, r * 2f), style = Stroke(20f, cap = StrokeCap.Round))
    drawArc(pal.core.copy(alpha = 0.9f * env), start, 120f, false, Offset(x - r, gy - r), Size(r * 2f, r * 2f), style = Stroke(7f, cap = StrokeCap.Round))
}

private fun DrawScope.spikes(x0: Float, x1: Float, gy: Float, p: Float, pal: Pal, env: Float) {
    val n = 6
    val t = seg(p, 0.05f, 0.8f)
    for (i in 0 until n) {
        val appear = seg(t, i / n.toFloat(), i / n.toFloat() + 0.25f)
        if (appear <= 0f) continue
        val x = x0 + (x1 - x0) * (i + 1) / n.toFloat()
        val h = 90f * appear
        val tri = Path().apply { moveTo(x - 20f, gy); lineTo(x, gy - h); lineTo(x + 20f, gy); close() }
        drawPath(tri, pal.edge.copy(alpha = env))
        drawPath(tri, pal.core.copy(alpha = env), style = Stroke(3f))
    }
}

private fun DrawScope.pillar(x: Float, gy: Float, p: Float, pal: Pal, env: Float) {
    val g = seg(p, 0.1f, 0.5f)
    val h = 230f * g
    val w = 70f * (0.6f + 0.4f * g)
    drawRect(Brush.verticalGradient(listOf(pal.core, pal.edge), gy - h, gy), Offset(x - w / 2f, gy - h), Size(w, h), alpha = env)
}

private fun DrawScope.shardRing(c: Offset, p: Float, pal: Pal, env: Float) {
    val t = seg(p, 0.1f, 0.9f)
    for (i in 0 until 10) {
        val a = (i * 36f + t * 90f) * PI.toFloat() / 180f
        val d = 30f + 150f * t
        pgem(c + Offset(cos(a) * d, sin(a) * d * 0.6f), a * 180f / PI.toFloat(), 12f, 2f, pal, env)
    }
}

private fun DrawScope.spiral(from: Offset, to: Offset, p: Float, pal: Pal, env: Float) {
    val head = seg(p, 0.05f, 0.9f)
    for (i in 0..6) {
        val t = (head - i * 0.04f).coerceAtLeast(0f)
        if (t <= 0f) continue
        val c = mix(from, to, t) + Offset(0f, sin(t * 14f + i) * 38f)
        drawCircle(pal.edge.copy(alpha = env * (1f - i * 0.1f)), 16f - i, c)
        drawCircle(pal.core.copy(alpha = env * (1f - i * 0.1f)), 6f, c)
    }
}

/** A jagged line from [from] to [to]; [branches] short side lines. The jitter changes quickly so it flickers. */
private fun DrawScope.zigzag(from: Offset, to: Offset, p: Float, pal: Pal, env: Float, branches: Int) {
    if (p < 0.05f || p > 0.85f) return
    val flick = (p * 30f).toInt()
    fun line(a: Offset, b: Offset, seed: Int, amp: Float) {
        val n = 7
        val path = Path().apply {
            moveTo(a.x, a.y)
            for (i in 1 until n) {
                val c = mix(a, b, i / n.toFloat())
                val j = sin((i * 12.9898f + seed * 78.233f + flick * 3.1f)) * amp
                lineTo(c.x + j * 0.4f, c.y + j)
            }
            lineTo(b.x, b.y)
        }
        drawPath(path, pal.edge.copy(alpha = env), style = Stroke(10f, cap = StrokeCap.Round))
        drawPath(path, pal.core.copy(alpha = env), style = Stroke(4f, cap = StrokeCap.Round))
    }
    line(from, to, 0, 26f)
    for (b in 1..branches) {
        val s = mix(from, to, 0.3f + 0.25f * b)
        line(s, s + Offset(50f, (b * 2 - 3) * 50f), b, 12f)
    }
}
