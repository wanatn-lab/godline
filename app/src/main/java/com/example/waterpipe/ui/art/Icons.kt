package com.example.waterpipe.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.example.waterpipe.ui.theme.C
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class IconKind { Home, Gear, Bulb, Speaker, SpeakerOff, Reset, Back, Check, Cross, Lock, Star, StarEmpty, Rotate, SoundOn, SoundOff }

@Composable
fun IconView(kind: IconKind, size: Dp, color: Color = C.ButtonText, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawIcon(kind, Offset.Zero, this.size.minDimension, color) }
}

fun starPath(cx: Float, cy: Float, outer: Float, inner: Float): Path {
    val p = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI / 2 + i * PI / 5
        val x = cx + (r * cos(a)).toFloat()
        val y = cy + (r * sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

fun DrawScope.drawStar(cx: Float, cy: Float, r: Float, fill: Color = C.Primary, edge: Color = C.PrimaryBorder) {
    val p = starPath(cx, cy, r, r * 0.45f)
    drawPath(p, fill, style = Fill)
    drawPath(p, edge, style = Stroke(r * 0.12f, join = StrokeJoin.Round))
}

fun DrawScope.drawCheckBadge(center: Offset, r: Float, bg: Color = C.Valid) {
    drawCircle(Color.White, r + r * 0.12f, center)
    drawCircle(bg, r, center)
    drawIcon(IconKind.Check, Offset(center.x - r * 0.7f, center.y - r * 0.7f), r * 1.4f, Color.White)
}

/** All icons are drawn inside a square of side [s] whose top-left is [o]. */
fun DrawScope.drawIcon(kind: IconKind, o: Offset, s: Float, color: Color) {
    val w = s * 0.11f
    val line = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun P(x: Float, y: Float) = Offset(o.x + x * s, o.y + y * s)
    when (kind) {
        IconKind.Home -> {
            val roof = Path().apply { moveTo(P(0.1f, 0.5f).x, P(0.1f, 0.5f).y); lineTo(P(0.5f, 0.12f).x, P(0.5f, 0.12f).y); lineTo(P(0.9f, 0.5f).x, P(0.9f, 0.5f).y) }
            drawPath(roof, color, style = line)
            val body = Path().apply {
                moveTo(P(0.2f, 0.46f).x, P(0.2f, 0.46f).y); lineTo(P(0.2f, 0.88f).x, P(0.2f, 0.88f).y)
                lineTo(P(0.8f, 0.88f).x, P(0.8f, 0.88f).y); lineTo(P(0.8f, 0.46f).x, P(0.8f, 0.46f).y)
            }
            drawPath(body, color, style = line)
            drawRect(color, P(0.43f, 0.6f), Size(s * 0.14f, s * 0.28f))
        }
        IconKind.Gear -> {
            for (i in 0 until 8) {
                val a = i * PI / 4
                drawLine(color, P(0.5f + 0.3f * cos(a).toFloat(), 0.5f + 0.3f * sin(a).toFloat()),
                    P(0.5f + 0.44f * cos(a).toFloat(), 0.5f + 0.44f * sin(a).toFloat()), strokeWidth = s * 0.14f, cap = StrokeCap.Round)
            }
            drawCircle(color, s * 0.32f, P(0.5f, 0.5f))
            drawCircle(Color.White.copy(alpha = 0.0f), s * 0.12f, P(0.5f, 0.5f))
            drawCircle(C.Primary, s * 0.13f, P(0.5f, 0.5f))
        }
        IconKind.Bulb -> {
            drawCircle(color, s * 0.3f, P(0.5f, 0.4f))
            drawRect(color, P(0.38f, 0.66f), Size(s * 0.24f, s * 0.1f))
            drawRect(color, P(0.42f, 0.8f), Size(s * 0.16f, s * 0.08f))
            drawCircle(Color.White.copy(alpha = 0.55f), s * 0.09f, P(0.42f, 0.33f))
        }
        IconKind.Speaker, IconKind.SoundOn -> {
            val body = Path().apply {
                moveTo(P(0.12f, 0.38f).x, P(0.12f, 0.38f).y); lineTo(P(0.3f, 0.38f).x, P(0.3f, 0.38f).y)
                lineTo(P(0.52f, 0.18f).x, P(0.52f, 0.18f).y); lineTo(P(0.52f, 0.82f).x, P(0.52f, 0.82f).y)
                lineTo(P(0.3f, 0.62f).x, P(0.3f, 0.62f).y); lineTo(P(0.12f, 0.62f).x, P(0.12f, 0.62f).y); close()
            }
            drawPath(body, color)
            drawArc(color, -45f, 90f, false, P(0.5f, 0.28f), Size(s * 0.3f, s * 0.44f), style = line)
            drawArc(color, -50f, 100f, false, P(0.56f, 0.12f), Size(s * 0.36f, s * 0.76f), style = line)
        }
        IconKind.SpeakerOff, IconKind.SoundOff -> {
            val body = Path().apply {
                moveTo(P(0.12f, 0.38f).x, P(0.12f, 0.38f).y); lineTo(P(0.3f, 0.38f).x, P(0.3f, 0.38f).y)
                lineTo(P(0.52f, 0.18f).x, P(0.52f, 0.18f).y); lineTo(P(0.52f, 0.82f).x, P(0.52f, 0.82f).y)
                lineTo(P(0.3f, 0.62f).x, P(0.3f, 0.62f).y); lineTo(P(0.12f, 0.62f).x, P(0.12f, 0.62f).y); close()
            }
            drawPath(body, color)
            drawLine(color, P(0.64f, 0.36f), P(0.9f, 0.64f), strokeWidth = w, cap = StrokeCap.Round)
            drawLine(color, P(0.9f, 0.36f), P(0.64f, 0.64f), strokeWidth = w, cap = StrokeCap.Round)
        }
        IconKind.Reset, IconKind.Rotate -> {
            drawArc(color, -60f, 290f, false, P(0.18f, 0.18f), Size(s * 0.64f, s * 0.64f), style = line)
            val tip = P(0.5f + 0.32f * cos(-PI / 3).toFloat(), 0.5f + 0.32f * sin(-PI / 3).toFloat())
            val head = Path().apply {
                moveTo(tip.x - s * 0.02f, tip.y - s * 0.16f); lineTo(tip.x + s * 0.2f, tip.y + s * 0.02f); lineTo(tip.x - s * 0.12f, tip.y + s * 0.1f); close()
            }
            drawPath(head, color)
        }
        IconKind.Back -> {
            val p = Path().apply {
                moveTo(P(0.62f, 0.18f).x, P(0.62f, 0.18f).y); lineTo(P(0.28f, 0.5f).x, P(0.28f, 0.5f).y); lineTo(P(0.62f, 0.82f).x, P(0.62f, 0.82f).y)
            }
            drawPath(p, color, style = Stroke(s * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        IconKind.Check -> {
            val p = Path().apply {
                moveTo(P(0.15f, 0.55f).x, P(0.15f, 0.55f).y); lineTo(P(0.4f, 0.78f).x, P(0.4f, 0.78f).y); lineTo(P(0.86f, 0.24f).x, P(0.86f, 0.24f).y)
            }
            drawPath(p, color, style = Stroke(s * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        IconKind.Cross -> {
            drawLine(color, P(0.2f, 0.2f), P(0.8f, 0.8f), strokeWidth = s * 0.16f, cap = StrokeCap.Round)
            drawLine(color, P(0.8f, 0.2f), P(0.2f, 0.8f), strokeWidth = s * 0.16f, cap = StrokeCap.Round)
        }
        IconKind.Lock -> {
            drawArc(color, 180f, 180f, false, P(0.27f, 0.12f), Size(s * 0.46f, s * 0.5f), style = Stroke(s * 0.1f, cap = StrokeCap.Butt))
            drawRoundRect(color, P(0.18f, 0.44f), Size(s * 0.64f, s * 0.46f), androidx.compose.ui.geometry.CornerRadius(s * 0.08f))
            drawCircle(Color.White.copy(alpha = 0.85f), s * 0.07f, P(0.5f, 0.64f))
            drawRect(Color.White.copy(alpha = 0.85f), P(0.47f, 0.64f), Size(s * 0.06f, s * 0.14f))
        }
        IconKind.Star -> drawStar(o.x + s / 2, o.y + s * 0.53f, s * 0.46f)
        IconKind.StarEmpty -> {
            val p = starPath(o.x + s / 2, o.y + s * 0.53f, s * 0.46f, s * 0.2f)
            drawPath(p, Color.White.copy(alpha = 0.55f))
            drawPath(p, C.LockedBorder, style = Stroke(s * 0.06f, join = StrokeJoin.Round))
        }
    }
}
