package com.example.waterpipe.domain.tracing

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Letter handwriting practice (capitals, then lowercase). Each letter is a list of strokes drawn in the usual order.
 * Strokes are stored in a unit box (0..1 on both axes, y down) and scaled into the design canvas.
 */
class Letter(
    val id: Int, val ch: Char, val strokes: List<TraceLevel>,
    /** Text shown in the badge and read aloud; a single letter by default, a whole word for word practice. */
    val label: String = ch.toString(),
    val speech: String = LetterSpeech.textFor(ch),
    /** Writing area on the canvas. */
    val panel: PanelBox = PanelBox(290f, 150f, 390f, 500f),
    /** 0..1: how big the building is (bigger = further on). */
    val tier: Float = (((id - 1) % 26) / 25f).coerceIn(0f, 1f),
)

class PanelBox(val x: Float, val y: Float, val w: Float, val h: Float)

/** Writing area on the 1280x800 design canvas. */
object LetterBox {
    const val X = 330f
    const val Y = 175f
    const val W = 310f
    const val H = 420f
}

object Letters {
    private fun pts(vararg v: Float): List<Pt> = (0 until v.size / 2).map { Pt(v[it * 2], v[it * 2 + 1]) }

    /** Points on an ellipse; angles in degrees, 0 = right, 90 = down. May run either direction. */
    private fun arc(cx: Float, cy: Float, rx: Float, ry: Float, a0: Float, a1: Float): List<Pt> {
        val n = (Math.abs(a1 - a0) / 8f).toInt().coerceAtLeast(2)
        return (0..n).map {
            val a = (a0 + (a1 - a0) * it / n) * PI.toFloat() / 180f
            Pt(cx + rx * cos(a), cy + ry * sin(a))
        }
    }

    private val units: Map<Char, List<List<Pt>>> = mapOf(
        'A' to listOf(pts(0.5f, 0f, 0.05f, 1f), pts(0.5f, 0f, 0.95f, 1f), pts(0.25f, 0.62f, 0.75f, 0.62f)),
        'B' to listOf(
            pts(0.15f, 0f, 0.15f, 1f),
            pts(0.15f, 0f, 0.5f, 0f) + arc(0.5f, 0.25f, 0.33f, 0.25f, -90f, 90f) + pts(0.15f, 0.5f),
            pts(0.15f, 0.5f, 0.55f, 0.5f) + arc(0.55f, 0.75f, 0.35f, 0.25f, -90f, 90f) + pts(0.15f, 1f),
        ),
        'C' to listOf(arc(0.55f, 0.5f, 0.45f, 0.5f, -40f, -320f)),
        'D' to listOf(pts(0.15f, 0f, 0.15f, 1f), pts(0.15f, 0f, 0.4f, 0f) + arc(0.4f, 0.5f, 0.5f, 0.5f, -90f, 90f) + pts(0.15f, 1f)),
        'E' to listOf(pts(0.15f, 0f, 0.15f, 1f), pts(0.15f, 0f, 0.85f, 0f), pts(0.15f, 0.5f, 0.75f, 0.5f), pts(0.15f, 1f, 0.85f, 1f)),
        'F' to listOf(pts(0.15f, 0f, 0.15f, 1f), pts(0.15f, 0f, 0.85f, 0f), pts(0.15f, 0.5f, 0.75f, 0.5f)),
        'G' to listOf(arc(0.55f, 0.5f, 0.45f, 0.5f, -40f, -320f) + pts(0.9f, 0.55f, 0.55f, 0.55f)),
        'H' to listOf(pts(0.15f, 0f, 0.15f, 1f), pts(0.85f, 0f, 0.85f, 1f), pts(0.15f, 0.5f, 0.85f, 0.5f)),
        'I' to listOf(pts(0.25f, 0f, 0.75f, 0f), pts(0.5f, 0f, 0.5f, 1f), pts(0.25f, 1f, 0.75f, 1f)),
        'J' to listOf(pts(0.65f, 0f, 0.65f, 0.75f) + arc(0.4f, 0.75f, 0.25f, 0.25f, 0f, 180f)),
        'K' to listOf(pts(0.15f, 0f, 0.15f, 1f), pts(0.85f, 0f, 0.15f, 0.55f), pts(0.4f, 0.35f, 0.85f, 1f)),
        'L' to listOf(pts(0.15f, 0f, 0.15f, 1f), pts(0.15f, 1f, 0.85f, 1f)),
        'M' to listOf(pts(0.1f, 1f, 0.1f, 0f), pts(0.1f, 0f, 0.5f, 0.7f, 0.9f, 0f), pts(0.9f, 0f, 0.9f, 1f)),
        'N' to listOf(pts(0.15f, 1f, 0.15f, 0f), pts(0.15f, 0f, 0.85f, 1f), pts(0.85f, 1f, 0.85f, 0f)),
        'O' to listOf(arc(0.5f, 0.5f, 0.5f, 0.5f, -90f, 270f)),
        'P' to listOf(pts(0.15f, 0f, 0.15f, 1f), pts(0.15f, 0f, 0.5f, 0f) + arc(0.5f, 0.27f, 0.35f, 0.27f, -90f, 90f) + pts(0.15f, 0.54f)),
        'Q' to listOf(arc(0.5f, 0.5f, 0.5f, 0.5f, -90f, 270f), pts(0.6f, 0.7f, 0.95f, 1f)),
        'R' to listOf(
            pts(0.15f, 0f, 0.15f, 1f),
            pts(0.15f, 0f, 0.5f, 0f) + arc(0.5f, 0.27f, 0.35f, 0.27f, -90f, 90f) + pts(0.15f, 0.54f),
            pts(0.45f, 0.54f, 0.9f, 1f),
        ),
        'S' to listOf(arc(0.5f, 0.25f, 0.38f, 0.25f, -30f, -270f) + arc(0.5f, 0.75f, 0.4f, 0.25f, -90f, 150f)),
        'T' to listOf(pts(0.1f, 0f, 0.9f, 0f), pts(0.5f, 0f, 0.5f, 1f)),
        'U' to listOf(pts(0.15f, 0f, 0.15f, 0.65f) + arc(0.5f, 0.65f, 0.35f, 0.35f, 180f, 0f) + pts(0.85f, 0f)),
        'V' to listOf(pts(0.1f, 0f, 0.5f, 1f, 0.9f, 0f)),
        'W' to listOf(pts(0.05f, 0f, 0.28f, 1f, 0.5f, 0.35f, 0.72f, 1f, 0.95f, 0f)),
        'X' to listOf(pts(0.1f, 0f, 0.9f, 1f), pts(0.9f, 0f, 0.1f, 1f)),
        'Y' to listOf(pts(0.1f, 0f, 0.5f, 0.5f), pts(0.9f, 0f, 0.5f, 0.5f), pts(0.5f, 0.5f, 0.5f, 1f)),
        'Z' to listOf(pts(0.1f, 0f, 0.9f, 0f, 0.1f, 1f, 0.9f, 1f)),
    )

    /** Lowercase: ascender line y=0, x-height y=0.35, baseline y=0.78, descender y=1.0. */
    private val lowerUnits: Map<Char, List<List<Pt>>> = mapOf(
        'a' to listOf(arc(0.42f, 0.565f, 0.32f, 0.215f, -30f, -390f), pts(0.74f, 0.35f, 0.74f, 0.78f)),
        'b' to listOf(pts(0.25f, 0f, 0.25f, 0.78f), arc(0.55f, 0.565f, 0.30f, 0.215f, 180f, 540f)),
        'c' to listOf(arc(0.6f, 0.565f, 0.32f, 0.215f, -40f, -320f)),
        'd' to listOf(arc(0.45f, 0.565f, 0.30f, 0.215f, -30f, -390f), pts(0.75f, 0f, 0.75f, 0.78f)),
        'e' to listOf(pts(0.15f, 0.565f, 0.75f, 0.565f) + arc(0.45f, 0.565f, 0.30f, 0.215f, 0f, -320f)),
        'f' to listOf(arc(0.65f, 0.17f, 0.25f, 0.17f, -10f, -180f) + pts(0.40f, 0.78f), pts(0.2f, 0.38f, 0.65f, 0.38f)),
        'g' to listOf(arc(0.45f, 0.565f, 0.30f, 0.215f, -30f, -390f), pts(0.75f, 0.35f, 0.75f, 0.85f) + arc(0.45f, 0.85f, 0.30f, 0.15f, 0f, 150f)),
        'h' to listOf(pts(0.2f, 0f, 0.2f, 0.78f), arc(0.5f, 0.55f, 0.30f, 0.20f, 180f, 360f) + pts(0.8f, 0.78f)),
        'i' to listOf(pts(0.5f, 0.35f, 0.5f, 0.78f), pts(0.5f, 0.04f, 0.5f, 0.22f)),
        'j' to listOf(pts(0.55f, 0.35f, 0.55f, 0.85f) + arc(0.30f, 0.85f, 0.25f, 0.15f, 0f, 150f), pts(0.55f, 0.04f, 0.55f, 0.22f)),
        'k' to listOf(pts(0.2f, 0f, 0.2f, 0.78f), pts(0.75f, 0.35f, 0.2f, 0.6f), pts(0.4f, 0.51f, 0.78f, 0.78f)),
        'l' to listOf(pts(0.5f, 0f, 0.5f, 0.78f)),
        'm' to listOf(pts(0.12f, 0.35f, 0.12f, 0.78f), arc(0.31f, 0.5f, 0.19f, 0.15f, 180f, 360f) + pts(0.5f, 0.78f), arc(0.69f, 0.5f, 0.19f, 0.15f, 180f, 360f) + pts(0.88f, 0.78f)),
        'n' to listOf(pts(0.2f, 0.35f, 0.2f, 0.78f), arc(0.5f, 0.55f, 0.30f, 0.20f, 180f, 360f) + pts(0.8f, 0.78f)),
        'o' to listOf(arc(0.5f, 0.565f, 0.35f, 0.215f, -90f, 270f)),
        'p' to listOf(pts(0.25f, 0.35f, 0.25f, 1f), arc(0.55f, 0.565f, 0.30f, 0.215f, 180f, 540f)),
        'q' to listOf(arc(0.45f, 0.565f, 0.30f, 0.215f, -30f, -390f), pts(0.75f, 0.35f, 0.75f, 1f)),
        'r' to listOf(pts(0.25f, 0.35f, 0.25f, 0.78f), arc(0.55f, 0.55f, 0.30f, 0.20f, 180f, 300f)),
        's' to listOf(arc(0.5f, 0.46f, 0.28f, 0.11f, -30f, -270f) + arc(0.5f, 0.68f, 0.30f, 0.11f, -90f, 150f)),
        't' to listOf(pts(0.4f, 0.12f, 0.4f, 0.78f), pts(0.15f, 0.38f, 0.7f, 0.38f)),
        'u' to listOf(pts(0.2f, 0.35f, 0.2f, 0.6f) + arc(0.5f, 0.6f, 0.30f, 0.18f, 180f, 0f) + pts(0.8f, 0.35f), pts(0.8f, 0.35f, 0.8f, 0.78f)),
        'v' to listOf(pts(0.1f, 0.35f, 0.5f, 0.78f, 0.9f, 0.35f)),
        'w' to listOf(pts(0.05f, 0.35f, 0.28f, 0.78f, 0.5f, 0.45f, 0.72f, 0.78f, 0.95f, 0.35f)),
        'x' to listOf(pts(0.15f, 0.35f, 0.85f, 0.78f), pts(0.85f, 0.35f, 0.15f, 0.78f)),
        'y' to listOf(pts(0.15f, 0.35f, 0.5f, 0.78f), pts(0.85f, 0.35f, 0.35f, 1f)),
        'z' to listOf(pts(0.15f, 0.35f, 0.85f, 0.35f, 0.15f, 0.78f, 0.85f, 0.78f)),
    )

    private val allUnits = units + lowerUnits

    /** Ids 1-26 are A-Z, ids 27-52 are a-z. */
    val all: List<Letter> = (('A'..'Z') + ('a'..'z')).mapIndexed { i, ch ->
        val strokes = allUnits.getValue(ch).mapIndexed { k, s ->
            TraceLevel(i * 10 + k, s.map { Pt(LetterBox.X + it.x * LetterBox.W, LetterBox.Y + it.y * LetterBox.H) }, emptyList(), smooth = false)
        }
        Letter(i + 1, ch, strokes)
    }

    /** The strokes of one letter in a unit box, or null when there is no such glyph. */
    fun glyph(ch: Char): List<List<Pt>>? = allUnits[ch]

    fun byId(id: Int): Letter = all[(id - 1).coerceIn(0, all.size - 1)]
}

/**
 * Writing one letter stroke by stroke. Lifting the pen is fine. Leaving the corridor pauses the line (as before) but is
 * counted as a mistake; the letter can still be finished, and only a clean letter ([clean]) earns the star.
 */
data class LetterState(
    val letter: Letter,
    val stroke: Int = 0,
    val cur: TraceState,
    val mistakes: Int = 0,
    val finished: Boolean = false,
    val difficulty: TraceDifficulty = TraceDifficulty.Easy,
) {
    val clean: Boolean get() = finished && mistakes == 0
    val strokeLevel: TraceLevel get() = letter.strokes[stroke]

    /** Fraction of the whole letter written so far (0..1), for the progress feel. */
    val fraction: Float get() {
        val total = letter.strokes.sumOf { it.path.length.toDouble() }.toFloat()
        val done = letter.strokes.take(stroke).sumOf { it.path.length.toDouble() }.toFloat() + cur.progress
        return if (finished) 1f else (done / total).coerceIn(0f, 1f)
    }

    fun down(p: Pt): LetterState = if (finished) this else copy(cur = cur.down(p))

    fun move(p: Pt): LetterState {
        if (finished) return this
        val u = cur.move(p)
        var next = copy(cur = u.state, mistakes = mistakes + if (u.becameInvalid) 1 else 0)
        if (u.state.completed) {
            next = if (stroke + 1 >= letter.strokes.size) next.copy(finished = true)
            else next.copy(stroke = stroke + 1, cur = TraceState(letter.strokes[stroke + 1], difficulty = difficulty))
        }
        return next
    }

    fun up(): LetterState = copy(cur = cur.up())

    fun reset(): LetterState = start(letter, difficulty)

    companion object {
        fun start(letter: Letter, difficulty: TraceDifficulty = TraceDifficulty.Easy) =
            LetterState(letter, 0, TraceState(letter.strokes[0], difficulty = difficulty), 0, false, difficulty)
    }
}

/** What is said aloud (in English) when a letter is written correctly: its name and an example word. */
object LetterSpeech {
    /** Uppercase and lowercase use the same spoken letter name. */
    fun textFor(ch: Char): String = ch.uppercaseChar().toString()
}
