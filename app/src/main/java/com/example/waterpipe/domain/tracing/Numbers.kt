package com.example.waterpipe.domain.tracing

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Arabic numerals 1–20. Digits are drawn left to right with separate strokes. */
object Numbers {
    const val COUNT = 20
    private val spoken = listOf(
        "หนึ่ง", "สอง", "สาม", "สี่", "ห้า", "หก", "เจ็ด", "แปด", "เก้า", "สิบ",
        "สิบเอ็ด", "สิบสอง", "สิบสาม", "สิบสี่", "สิบห้า", "สิบหก", "สิบเจ็ด", "สิบแปด", "สิบเก้า", "ยี่สิบ",
    )
    private fun pts(vararg n: Float): List<Pt> = n.toList().chunked(2).map { Pt(it[0], it[1]) }
    private fun arc(cx: Float, cy: Float, rx: Float, ry: Float, from: Float, to: Float): List<Pt> =
        (0..48).map { i ->
            val a = (from + (to - from) * i / 48f) * PI.toFloat() / 180f
            Pt(cx + rx * cos(a), cy + ry * sin(a))
        }

    /** Unit-space numerals. The two closed loops of 8 are separate intentional strokes. */
    private val glyphs: Map<Char, List<List<Pt>>> = mapOf(
        '0' to listOf(arc(0.5f, 0.5f, 0.38f, 0.48f, -90f, 270f)),
        '1' to listOf(pts(0.35f, 0.18f, 0.55f, 0.03f, 0.55f, 0.97f)),
        '2' to listOf(arc(0.5f, 0.27f, 0.36f, 0.24f, 180f, 370f) + pts(0.15f, 0.97f, 0.88f, 0.97f)),
        '3' to listOf(arc(0.46f, 0.25f, 0.36f, 0.23f, -135f, 90f) + arc(0.46f, 0.73f, 0.36f, 0.25f, -90f, 135f)),
        '4' to listOf(pts(0.7f, 0.03f, 0.12f, 0.68f, 0.88f, 0.68f), pts(0.7f, 0.03f, 0.7f, 0.97f)),
        '5' to listOf(pts(0.85f, 0.03f, 0.2f, 0.03f, 0.2f, 0.48f) + arc(0.46f, 0.72f, 0.37f, 0.25f, -120f, 130f)),
        '6' to listOf(pts(0.75f, 0.04f, 0.25f, 0.42f) + arc(0.5f, 0.7f, 0.36f, 0.27f, -150f, 210f)),
        '7' to listOf(pts(0.12f, 0.03f, 0.88f, 0.03f, 0.3f, 0.97f)),
        '8' to listOf(arc(0.5f, 0.255f, 0.32f, 0.235f, -90f, 270f), arc(0.5f, 0.735f, 0.38f, 0.235f, -90f, 270f)),
        '9' to listOf(arc(0.5f, 0.28f, 0.35f, 0.25f, -90f, 270f) + pts(0.75f, 0.49f, 0.3f, 0.97f)),
    )

    fun byNumber(n: Int): Letter {
        require(n in 1..COUNT)
        val text = n.toString()
        val width = if (text.length == 1) 200f else 145f
        val gap = 25f
        val left = if (text.length == 1) 385f else 330f
        val strokes = text.flatMapIndexed { digitIndex, digit ->
            glyphs.getValue(digit).map { stroke ->
                stroke.map { Pt(left + digitIndex * (width + gap) + it.x * width, 185f + it.y * 420f) }
            }
        }.mapIndexed { i, points -> TraceLevel(20000 + n * 10 + i, points, emptyList(), smooth = false) }
        return Letter(2000 + n, text[0], strokes, label = text, speech = spoken[n - 1], tier = (n - 1) / 19f)
    }

    /** Same digit strokes, repositioned inside the left-hand panel in the railway scene. */
    fun forRail(n: Int): Letter {
        val original = byNumber(n)
        val shifted = original.strokes.map { level ->
            TraceLevel(level.id, level.waypoints.map { Pt(it.x - 275f, it.y) }, emptyList(), smooth = false)
        }
        return Letter(original.id, original.ch, shifted, original.label, original.speech, PanelBox(20f, 145f, 445f, 500f), original.tier)
    }
}

data class NumberProgress(val completed: Set<Int> = emptySet()) {
    fun complete(n: Int) = if (n in 1..Numbers.COUNT) copy(completed = completed + n) else this
}

fun numberProgressFromRaw(raw: Collection<String>?): NumberProgress = NumberProgress(
    raw.orEmpty().mapNotNull(String::toIntOrNull).filter { it in 1..Numbers.COUNT }.toSet()
)
