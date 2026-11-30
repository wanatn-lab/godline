package com.example.waterpipe.ui.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.waterpipe.domain.tracing.Obstacle
import com.example.waterpipe.domain.tracing.ObstacleKind
import com.example.waterpipe.ui.theme.C

/** Friendly stationary scenery (no animals). Drawn in design dp. */
fun DrawScope.drawObstacle(o: Obstacle) {
    val l = o.cx - o.w / 2
    val t = o.cy - o.h / 2
    when (o.kind) {
        ObstacleKind.Puddle -> {
            drawOval(Color(0xFF8FD3FF), Offset(l, t), Size(o.w, o.h))
            drawOval(C.SecondaryBorder, Offset(l, t), Size(o.w, o.h), style = Stroke(5f))
            drawOval(Color.White.copy(alpha = 0.6f), Offset(l + o.w * 0.2f, t + o.h * 0.25f), Size(o.w * 0.25f, o.h * 0.15f))
        }
        ObstacleKind.Bush -> {
            val g = Color(0xFF3FA535)
            drawCircle(C.GrassDark, o.h * 0.5f, Offset(o.cx - o.w * 0.25f, o.cy + o.h * 0.08f))
            drawCircle(C.GrassDark, o.h * 0.5f, Offset(o.cx + o.w * 0.25f, o.cy + o.h * 0.08f))
            drawCircle(C.GrassDark, o.h * 0.55f, Offset(o.cx, o.cy - o.h * 0.05f))
            drawCircle(g, o.h * 0.44f, Offset(o.cx - o.w * 0.25f, o.cy + o.h * 0.08f))
            drawCircle(g, o.h * 0.44f, Offset(o.cx + o.w * 0.25f, o.cy + o.h * 0.08f))
            drawCircle(C.Grass, o.h * 0.48f, Offset(o.cx, o.cy - o.h * 0.05f))
            drawCircle(C.Petal, 6f, Offset(o.cx - o.w * 0.1f, o.cy - o.h * 0.1f))
            drawCircle(C.Primary, 6f, Offset(o.cx + o.w * 0.18f, o.cy + o.h * 0.05f))
        }
        ObstacleKind.Rock -> {
            val s = maxOf(o.w, o.h) * 1.05f
            drawRock(Offset(o.cx - s / 2, o.cy - s / 2), s)
        }
        ObstacleKind.Fence -> {
            val posts = maxOf(2, (o.w / 34f).toInt())
            val gap = o.w / posts
            val vertical = o.h > o.w
            if (vertical) {
                val n = maxOf(2, (o.h / 34f).toInt())
                val g = o.h / n
                drawRoundRect(C.WoodBorder, Offset(l + o.w * 0.3f, t), Size(o.w * 0.4f, o.h), CornerRadius(4f))
                for (i in 0 until n) drawRoundRect(C.Wood, Offset(l, t + i * g + 4f), Size(o.w, g - 8f), CornerRadius(6f))
            } else {
                drawRoundRect(C.WoodBorder, Offset(l, t + o.h * 0.25f), Size(o.w, o.h * 0.18f), CornerRadius(4f))
                drawRoundRect(C.WoodBorder, Offset(l, t + o.h * 0.65f), Size(o.w, o.h * 0.18f), CornerRadius(4f))
                for (i in 0 until posts) {
                    drawRoundRect(C.Wood, Offset(l + i * gap + 4f, t - 6f), Size(gap - 8f, o.h + 12f), CornerRadius(6f))
                    drawRoundRect(C.WoodBorder, Offset(l + i * gap + 4f, t - 6f), Size(gap - 8f, o.h + 12f), CornerRadius(6f), style = Stroke(3f))
                }
            }
        }
        ObstacleKind.FlowerBed -> {
            drawRoundRect(C.WoodBorder, Offset(l, t), Size(o.w, o.h), CornerRadius(16f))
            drawRoundRect(Color(0xFF7A4A24), Offset(l + 6f, t + 6f), Size(o.w - 12f, o.h - 12f), CornerRadius(12f))
            val n = maxOf(2, (o.w / 44f).toInt())
            val colors = listOf(C.Petal, C.Primary, Color(0xFFFFFFFF), Color(0xFFB77CFF))
            for (i in 0 until n) {
                val x = l + (i + 0.5f) * o.w / n
                val y = o.cy + (if (i % 2 == 0) -1f else 1f) * o.h * 0.12f
                drawCircle(C.Grass, 7f, Offset(x, y + 12f))
                drawCircle(colors[i % colors.size], 13f, Offset(x, y))
                drawCircle(C.Primary, 5f, Offset(x, y))
            }
        }
    }
}

fun DrawScope.drawHeart(center: Offset, r: Float, color: Color = Color(0xFFFF5C8A)) {
    val p = Path().apply {
        moveTo(center.x, center.y + r * 0.9f)
        cubicTo(center.x - r * 1.6f, center.y - r * 0.2f, center.x - r * 0.7f, center.y - r * 1.2f, center.x, center.y - r * 0.4f)
        cubicTo(center.x + r * 0.7f, center.y - r * 1.2f, center.x + r * 1.6f, center.y - r * 0.2f, center.x, center.y + r * 0.9f)
        close()
    }
    drawPath(p, color)
}

/**
 * A simple child / mother figure. [feet] is where the figure stands, [h] its height,
 * [hug] 0..1 raises the arms toward [facing] (+1 right, -1 left).
 */
fun DrawScope.drawPerson(feet: Offset, h: Float, mother: Boolean, hug: Float = 0f, facing: Float = 1f, cheer: Float = 0f) {
    val skin = Color(0xFFFFD7B0)
    val dress = if (mother) Color(0xFFFF7BAC) else Color(0xFF3C9BFF)
    val hair = if (mother) Color(0xFF6B3A1A) else Color(0xFF3A2A1A)
    val headR = h * 0.2f
    val head = Offset(feet.x, feet.y - h + headR)
    val shoulderY = head.y + headR + h * 0.08f
    // legs
    drawLine(skin, Offset(feet.x - h * 0.07f, feet.y - h * 0.18f), Offset(feet.x - h * 0.07f, feet.y), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
    drawLine(skin, Offset(feet.x + h * 0.07f, feet.y - h * 0.18f), Offset(feet.x + h * 0.07f, feet.y), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
    // arms: down at rest, reaching toward the other person when hugging, raised when cheering
    val shL = Offset(feet.x - h * 0.15f, shoulderY + h * 0.04f)
    val shR = Offset(feet.x + h * 0.15f, shoulderY + h * 0.04f)
    fun tip(sh: Offset, side: Float): Offset {
        val rest = Offset(sh.x + side * h * 0.05f, shoulderY + h * 0.22f)
        val hugTip = Offset(sh.x + facing * h * 0.30f, shoulderY - h * 0.05f)
        val cheerTip = Offset(sh.x + side * h * 0.12f, shoulderY - h * 0.30f)
        return androidx.compose.ui.geometry.lerp(androidx.compose.ui.geometry.lerp(rest, hugTip, hug), cheerTip, cheer)
    }
    drawLine(skin, shL, tip(shL, -1f), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
    drawLine(skin, shR, tip(shR, 1f), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
    // dress
    val body = Path().apply {
        moveTo(feet.x - h * 0.13f, shoulderY)
        lineTo(feet.x + h * 0.13f, shoulderY)
        lineTo(feet.x + h * (if (mother) 0.26f else 0.2f), feet.y - h * 0.16f)
        lineTo(feet.x - h * (if (mother) 0.26f else 0.2f), feet.y - h * 0.16f)
        close()
    }
    drawPath(body, dress)
    drawPath(body, Color.Black.copy(alpha = 0.18f), style = Stroke(h * 0.02f))
    // head, hair, face
    if (mother) drawCircle(hair, headR * 0.5f, Offset(head.x, head.y - headR * 1.0f))
    drawCircle(skin, headR, head)
    drawArc(hair, 180f, 180f, true, Offset(head.x - headR * 1.05f, head.y - headR * 1.05f), Size(headR * 2.1f, headR * 1.3f))
    drawCircle(C.Ink, headR * 0.08f, Offset(head.x - headR * 0.35f, head.y + headR * 0.1f))
    drawCircle(C.Ink, headR * 0.08f, Offset(head.x + headR * 0.35f, head.y + headR * 0.1f))
    drawArc(C.Ink, 20f, 140f, false, Offset(head.x - headR * 0.3f, head.y + headR * 0.15f), Size(headR * 0.6f, headR * 0.4f), style = Stroke(headR * 0.08f, cap = StrokeCap.Round))
}

fun DrawScope.drawStartMarker(center: Offset, r: Float) {
    drawCircle(Color.White, r + 6f, center)
    drawCircle(C.Valid, r, center)
    val tri = Path().apply {
        moveTo(center.x - r * 0.25f, center.y - r * 0.45f)
        lineTo(center.x + r * 0.5f, center.y)
        lineTo(center.x - r * 0.25f, center.y + r * 0.45f)
        close()
    }
    drawPath(tri, Color.White)
}

fun DrawScope.drawEndMarker(center: Offset, r: Float) {
    drawCircle(Color.White, r + 6f, center)
    drawCircle(C.Primary, r, center)
    drawStar(center.x, center.y, r * 0.8f, Color.White, C.PrimaryBorder)
}

/** Mother and child walk hand in hand towards a small house. */
fun DrawScope.drawFamilyHome(end: Offset, walk: Float) {
    val dir = if (end.x < 500f) 1f else -1f
    val startX = end.x.coerceIn(330f, 950f)
    val travel = walk.coerceIn(0f, 1f) * 120f * dir
    val houseX = startX + 185f * dir
    val ground = end.y + 56f
    val houseTop = ground - 110f
    drawRect(Color(0xFFFFE6AA), Offset(houseX - 55f, houseTop), Size(110f, 100f))
    val roof = Path().apply { moveTo(houseX - 68f, houseTop); lineTo(houseX, houseTop - 55f); lineTo(houseX + 68f, houseTop); close() }
    drawPath(roof, Color(0xFFD77862))
    drawRoundRect(Color(0xFF9A6531), Offset(houseX - 14f, ground - 50f), Size(28f, 40f), CornerRadius(5f))
    val motherX = startX + travel
    val childX = motherX - 65f * dir
    val bob = kotlin.math.sin(walk * 18f) * 3f
    drawPerson(Offset(motherX, ground + bob), 130f, mother = true)
    drawPerson(Offset(childX, ground - bob), 100f, mother = false)
    drawLine(Color(0xFFFFD7B0), Offset(motherX - 24f * dir, ground - 52f + bob),
        Offset(childX + 20f * dir, ground - 38f - bob), strokeWidth = 9f, cap = StrokeCap.Round)
}
