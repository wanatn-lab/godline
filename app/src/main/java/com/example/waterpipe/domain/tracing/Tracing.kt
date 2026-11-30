package com.example.waterpipe.domain.tracing

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class Pt(val x: Float, val y: Float) {
    operator fun plus(o: Pt) = Pt(x + o.x, y + o.y)
    operator fun minus(o: Pt) = Pt(x - o.x, y - o.y)
    operator fun times(k: Float) = Pt(x * k, y * k)
    fun dist(o: Pt) = hypot(x - o.x, y - o.y)
}

enum class ObstacleKind { Puddle, Bush, Rock, Fence, FlowerBed }

/** A stationary decoration: an axis-aligned box of size [w] x [h] centred on ([cx], [cy]). */
data class Obstacle(val kind: ObstacleKind, val cx: Float, val cy: Float, val w: Float, val h: Float) {
    /** Distance from [p] to the box (0 when inside). */
    fun distanceTo(p: Pt): Float {
        val dx = max(abs(p.x - cx) - w / 2, 0f)
        val dy = max(abs(p.y - cy) - h / 2, 0f)
        return hypot(dx, dy)
    }
}

data class TraceLevel(val id: Int, val waypoints: List<Pt>, val obstacles: List<Obstacle>, val smooth: Boolean = true) {
    val path: TracePath by lazy { if (smooth) TracePath.fromWaypoints(waypoints) else TracePath.fromPolyline(waypoints) }
}

/** Tuning values (design dp). The corridor is deliberately wide so no level needs fine precision. */
object TraceRules {
    const val TOLERANCE = 46f        // half-width of the allowed corridor
    const val BEHIND = 60f           // how far back along the path a touch may snap
    const val AHEAD = 240f           // how far ahead along the path a touch may snap (stops shortcuts)
    const val RESUME_RADIUS = 120f   // touch must land this close to the last valid point to resume
    const val END_RADIUS = 50f       // reaching this close (along the path) to the end wins
    const val HINT_AHEAD = 140f
    const val STEP = 6f
    const val LEVEL_COUNT = 52
}

/** How narrow the allowed corridor is. Narrower = steadier hand needed (pencil-grip practice). */
enum class TraceDifficulty(val tolerance: Float) {
    Easy(46f), Medium(36f), Steady(28f);

    companion object {
        fun fromIndex(i: Int?): TraceDifficulty = entries.getOrNull(i ?: 0) ?: Easy
    }
}

class Projection(val s: Float, val dist: Float)

/** A smooth path sampled every [TraceRules.STEP] dp; positions are measured as arc length `s` from the start. */
class TracePath(val points: List<Pt>) {
    val cumulative: FloatArray = FloatArray(points.size).also { c ->
        for (i in 1 until points.size) c[i] = c[i - 1] + points[i].dist(points[i - 1])
    }
    val length: Float get() = cumulative.last()
    val start: Pt get() = points.first()
    val end: Pt get() = points.last()

    fun pointAt(s: Float): Pt {
        val t = s.coerceIn(0f, length)
        var i = indexAtOrAfter(t)
        if (i <= 0) return points.first()
        val span = cumulative[i] - cumulative[i - 1]
        val f = if (span <= 0f) 0f else (t - cumulative[i - 1]) / span
        return points[i - 1] + (points[i] - points[i - 1]) * f
    }

    /** Closest sampled point to [p] with arc length in [sMin, sMax]. */
    fun project(p: Pt, sMin: Float, sMax: Float): Projection {
        val lo = indexAtOrAfter(sMin.coerceAtLeast(0f)).coerceAtMost(points.size - 1)
        var hi = indexAtOrAfter(sMax.coerceAtMost(length))
        if (hi > points.size - 1) hi = points.size - 1
        var best = lo
        var bestD = Float.MAX_VALUE
        for (i in lo..max(lo, hi)) {
            val d = points[i].dist(p)
            if (d < bestD) { bestD = d; best = i }
        }
        return Projection(cumulative[best], bestD)
    }

    private fun indexAtOrAfter(s: Float): Int {
        var lo = 0
        var hi = cumulative.size - 1
        while (lo < hi) {
            val mid = (lo + hi) / 2
            if (cumulative[mid] < s) lo = mid + 1 else hi = mid
        }
        return lo
    }

    companion object {
        /** Straight segments between [w] (keeps sharp corners), resampled at even steps. */
        fun fromPolyline(w: List<Pt>): TracePath {
            require(w.size >= 2)
            val out = ArrayList<Pt>()
            out.add(w.first())
            var carry = 0f
            for (i in 1 until w.size) {
                var a = w[i - 1]
                val b = w[i]
                var seg = a.dist(b)
                while (seg + carry >= TraceRules.STEP && seg > 0f) {
                    val need = TraceRules.STEP - carry
                    a = a + (b - a) * (need / seg)
                    out.add(a)
                    seg -= need
                    carry = 0f
                }
                carry += seg
            }
            if (out.last().dist(w.last()) > 0.01f) out.add(w.last())
            return TracePath(out)
        }

        /** Catmull-Rom spline through [w] (end points repeated), resampled at even arc-length steps. */
        fun fromWaypoints(w: List<Pt>): TracePath {
            require(w.size >= 2)
            val p = listOf(w.first()) + w + listOf(w.last())
            val dense = ArrayList<Pt>()
            for (i in 1 until p.size - 2) {
                val p0 = p[i - 1]; val p1 = p[i]; val p2 = p[i + 1]; val p3 = p[i + 2]
                for (k in 0 until 32) {
                    val t = k / 32f
                    fun f(a: Float, b: Float, c: Float, d: Float) =
                        0.5f * ((2 * b) + (-a + c) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (-a + 3 * b - 3 * c + d) * t * t * t)
                    dense.add(Pt(f(p0.x, p1.x, p2.x, p3.x), f(p0.y, p1.y, p2.y, p3.y)))
                }
            }
            dense.add(w.last())
            val out = ArrayList<Pt>()
            out.add(dense.first())
            var carry = 0f
            for (i in 1 until dense.size) {
                var a = dense[i - 1]
                val b = dense[i]
                var seg = a.dist(b)
                while (seg + carry >= TraceRules.STEP && seg > 0f) {
                    val need = TraceRules.STEP - carry
                    a = a + (b - a) * (need / seg)
                    out.add(a)
                    seg -= need
                    carry = 0f
                }
                carry += seg
            }
            if (out.last().dist(w.last()) > 0.01f) out.add(w.last())
            return TracePath(out)
        }
    }
}

class TraceUpdate(val state: TraceState, val becameInvalid: Boolean)

class TraceHint(val from: Pt, val to: Pt)

/**
 * Immutable tracing state. [progress] is the arc length reached in order along the path.
 * Lifting the pointer never lowers it; going off the corridor only pauses it. There is no timer, penalty or fail state.
 */
data class TraceState(
    val level: TraceLevel,
    val progress: Float = 0f,
    val active: Boolean = false,
    val offPath: Boolean = false,
    val completed: Boolean = false,
    val difficulty: TraceDifficulty = TraceDifficulty.Easy,
) {
    val tolerance: Float get() = difficulty.tolerance
    val path: TracePath get() = level.path
    val position: Pt get() = path.pointAt(progress)

    /** Pointer down: resumes only when it lands near the last valid point (start marker at the beginning). */
    fun down(p: Pt): TraceState {
        if (completed) return this
        return if (p.dist(position) <= TraceRules.RESUME_RADIUS) copy(active = true, offPath = false) else copy(active = false)
    }

    fun move(p: Pt): TraceUpdate {
        if (!active || completed) return TraceUpdate(this, false)
        val proj = path.project(p, progress - TraceRules.BEHIND, progress + TraceRules.AHEAD)
        if (proj.dist <= tolerance) {
            val next = max(progress, proj.s)
            val done = next >= path.length - TraceRules.END_RADIUS
            return TraceUpdate(copy(progress = if (done) path.length else next, offPath = false, completed = done), false)
        }
        return TraceUpdate(copy(offPath = true), !offPath)
    }

    fun up(): TraceState = copy(active = false, offPath = false)

    fun reset(): TraceState = TraceState(level, difficulty = difficulty)

    fun hint(): TraceHint = TraceHint(position, path.pointAt(min(path.length, progress + TraceRules.HINT_AHEAD)))
}

/** Tracing progress, stored separately from the pipe game. Every level can be played at any time. */
data class TracingProgress(
    val completed: Set<Int> = emptySet(),
    val seenTutorial: Boolean = false,
    val difficulty: TraceDifficulty = TraceDifficulty.Easy,
) {
    val stars: Int get() = completed.count { it in 1..TraceRules.LEVEL_COUNT }
    fun canPlay(id: Int) = id in 1..TraceRules.LEVEL_COUNT
    fun complete(id: Int) = if (canPlay(id)) copy(completed = completed + id) else this
    fun clearProgress() = copy(completed = emptySet())
}

fun tracingProgressFromRaw(completed: Collection<String>?, seenTutorial: Boolean?, difficulty: Int? = null): TracingProgress = TracingProgress(
    completed = completed.orEmpty().mapNotNull { it.toIntOrNull() }.filter { it in 1..TraceRules.LEVEL_COUNT }.toSet(),
    seenTutorial = seenTutorial ?: false,
    difficulty = TraceDifficulty.fromIndex(difficulty),
)

/** Storage key names; the two games must never share a key. */
object StoreKeys {
    val pipe = listOf("completed", "music", "sfx", "voice", "seenTutorial")
    val tracing = listOf("letter_completed", "letter_seen_tutorial", "letter_difficulty")
    val words = listOf("word_completed")
}
