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

    /** The round head: starts at the right, goes anticlockwise over the top and ends at the bottom of the circle. */
    private fun head(cx: Float, cy: Float): List<Pt> = arc(cx, cy, 0.13f, 0.095f, 0f, -270f)

    private class Def(val ch: Char, val speech: String, val strokes: List<List<Pt>>)

    private val defs: List<Def> = listOf(
        Def('ก', "กอ ไก่", listOf(
            head(0.22f, 0.2f) + pts(0.22f, 0.95f),
            arc(0.5f, 0.55f, 0.28f, 0.22f, 180f, 360f) + pts(0.78f, 0.95f),
        )),
        Def('ข', "ขอ ไข่", listOf(
            head(0.22f, 0.2f) + pts(0.22f, 0.72f) + arc(0.5f, 0.72f, 0.28f, 0.23f, 180f, 0f) + pts(0.78f, 0.5f),
            arc(0.5f, 0.5f, 0.28f, 0.2f, 180f, 360f),
        )),
        Def('ค', "คอ ควาย", listOf(
            head(0.22f, 0.2f) + pts(0.22f, 0.72f) + arc(0.4f, 0.72f, 0.18f, 0.23f, 180f, 0f) + pts(0.58f, 0.6f),
            arc(0.5f, 0.5f, 0.28f, 0.2f, 180f, 360f) + pts(0.78f, 0.95f),
        )),
        Def('ง', "งอ งู", listOf(
            head(0.3f, 0.2f) + pts(0.3f, 0.65f) + arc(0.52f, 0.65f, 0.22f, 0.3f, 180f, 0f) + pts(0.74f, 0.42f),
        )),
        Def('จ', "จอ จาน", listOf(
            head(0.22f, 0.2f) + pts(0.22f, 0.62f) + arc(0.5f, 0.7f, 0.28f, 0.25f, 180f, 0f) + pts(0.78f, 0.6f),
            pts(0.22f, 0.5f, 0.5f, 0.45f, 0.78f, 0.52f),
        )),
    )

    val all: List<Letter> = defs.mapIndexed { i, d ->
        val strokes = d.strokes.mapIndexed { k, s ->
            TraceLevel(i * 10 + k, s.map { Pt(ThaiBox.X + it.x * ThaiBox.W, ThaiBox.Y + it.y * ThaiBox.H) }, emptyList(), smooth = false)
        }
        Letter(id = i + 1, ch = d.ch, strokes = strokes, label = d.ch.toString(), speech = d.speech)
    }
}
