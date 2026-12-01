package com.example.waterpipe.domain.tracing

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Writing area for Thai letters on the 1280x800 design canvas (centred between the plant and the zombie). */
object ThaiBox {
    const val X = 485f
    const val Y = 170f
    const val W = 310f
    const val H = 420f
}

/**
 * Thai consonants for the first MVP (ก ข ค ง จ). Same engine as the English letters: each stroke is a polyline in a unit box
 * (0..1, y down) scaled into [ThaiBox]. The stroke shapes are approximate and still need checking against a trusted
 * Thai handwriting copybook (head-loop style) before real use.
 */
object ThaiLetters {
    private fun pts(vararg v: Float): List<Pt> = (0 until v.size / 2).map { Pt(v[it * 2], v[it * 2 + 1]) }

    /** Points on an ellipse; angles in degrees, 0 = right, 90 = down. May run either direction. */
    private fun arc(cx: Float, cy: Float, rx: Float, ry: Float, a0: Float, a1: Float): List<Pt> {
        val n = (Math.abs(a1 - a0) / 8f).toInt().coerceAtLeast(2)
        return (0..n).map {
            val a = (a0 + (a1 - a0) * it / n) * PI.toFloat() / 180f
            Pt(cx + rx * cos(a), cy + ry * sin(a))
        }
    }

    private class Def(val ch: Char, val speech: String, val strokes: List<List<Pt>>)

    // Shapes follow the school "round head" (หัวกลมตัวมน) style as described by the Thai Ministry of Education:
    // ก has no head; ข double-head; ค จ head-out; ง head-in. Hand-built, NOT yet checked against a printed copybook.
    private val defs: List<Def> = listOf(
        Def('ก', "กอ ไก่", listOf(
            pts(0.16f, 1.0f, 0.16f, 0.62f) + arc(0.5f, 0.45f, 0.34f, 0.40f, 180f, 360f) + pts(0.84f, 1.0f),
        )),
        Def('ข', "ขอ ไข่", listOf(
            arc(0.30f, 0.17f, 0.13f, 0.11f, 0f, -335f) +
                pts(0.20f, 0.45f, 0.18f, 0.80f, 0.25f, 0.97f, 0.40f, 1.0f, 0.70f, 1.0f, 0.82f, 0.93f, 0.82f, 0.0f),
        )),
        Def('ค', "คอ ควาย", listOf(
            pts(0.15f, 1.0f, 0.15f, 0.62f) + arc(0.5f, 0.45f, 0.35f, 0.40f, 180f, 360f) + pts(0.85f, 1.0f),
            pts(0.15f, 0.72f, 0.36f, 0.68f) + arc(0.5f, 0.68f, 0.13f, 0.10f, 180f, -180f),
        )),
        Def('ง', "งอ งู", listOf(
            arc(0.70f, 0.17f, 0.13f, 0.11f, 0f, -335f) +
                pts(0.82f, 0.50f, 0.85f, 0.80f, 0.78f, 0.97f, 0.62f, 1.0f, 0.50f, 0.97f, 0.10f, 0.10f),
        )),
        Def('จ', "จอ จาน", listOf(
            arc(0.28f, 0.50f, 0.13f, 0.10f, 0f, -335f) + pts(0.30f, 0.80f, 0.30f, 1.0f),
            pts(0.10f, 0.14f) + arc(0.5f, 0.5f, 0.38f, 0.46f, -115f, 90f) + pts(0.40f, 1.0f, 0.30f, 1.0f),
        )),
    )

    val all: List<Letter> = defs.mapIndexed { i, d ->
        val strokes = d.strokes.mapIndexed { k, s ->
            TraceLevel(i * 10 + k, s.map { Pt(ThaiBox.X + it.x * ThaiBox.W, ThaiBox.Y + it.y * ThaiBox.H) }, emptyList(), smooth = false)
        }
        Letter(id = i + 1, ch = d.ch, strokes = strokes, label = d.ch.toString(), speech = d.speech)
    }
}
