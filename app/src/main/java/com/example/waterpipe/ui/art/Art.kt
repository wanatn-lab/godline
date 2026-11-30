package com.example.waterpipe.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import com.example.waterpipe.domain.Dir
import com.example.waterpipe.domain.Piece
import com.example.waterpipe.ui.theme.C
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun Dir.vec(): Offset = when (this) {
    Dir.N -> Offset(0f, -1f)
    Dir.E -> Offset(1f, 0f)
    Dir.S -> Offset(0f, 1f)
    Dir.W -> Offset(-1f, 0f)
}

/** Draws one pipe piece inside the square at [topLeft] with side [size]. */
fun DrawScope.drawPipe(piece: Piece, topLeft: Offset, size: Float, wet: Boolean) {
    val c = Offset(topLeft.x + size / 2, topLeft.y + size / 2)
    val ends = piece.openings().map { Offset(c.x + it.vec().x * size / 2, c.y + it.vec().y * size / 2) }
    fun pass(width: Float, color: Color) {
        ends.forEach { drawLine(color, c, it, strokeWidth = width, cap = StrokeCap.Butt) }
        drawCircle(color, width / 2, c)
    }
    pass(size * 0.42f, C.PipeOutline)
    pass(size * 0.30f, C.PipeBody)
    if (wet) pass(size * 0.18f, C.Water)
}

/** A plain horizontal pipe stub from [from] to [to] (used between tap/flower and the board). */
fun DrawScope.drawStub(from: Offset, to: Offset, thickness: Float, wet: Boolean) {
    drawLine(C.PipeOutline, from, to, strokeWidth = thickness * 1.4f)
    drawLine(C.PipeBody, from, to, strokeWidth = thickness)
    if (wet) drawLine(C.Water, from, to, strokeWidth = thickness * 0.6f)
}

fun DrawScope.drawTap(topLeft: Offset, size: Float) {
    val x = topLeft.x
    val y = topLeft.y
    drawRoundRect(C.PipeOutline, Offset(x + size * 0.05f, y + size * 0.42f), Size(size * 0.55f, size * 0.3f), CornerRadius(size * 0.08f))
    drawRoundRect(Color(0xFFB8C4D4), Offset(x + size * 0.09f, y + size * 0.46f), Size(size * 0.47f, size * 0.22f), CornerRadius(size * 0.06f))
    drawRect(C.PipeOutline, Offset(x + size * 0.28f, y + size * 0.28f), Size(size * 0.1f, size * 0.16f))
    drawCircle(Color(0xFFE5483B), size * 0.14f, Offset(x + size * 0.33f, y + size * 0.24f))
    drawCircle(Color(0xFFFF7B6E), size * 0.07f, Offset(x + size * 0.3f, y + size * 0.21f))
    drawRoundRect(C.PipeOutline, Offset(x + size * 0.56f, y + size * 0.46f), Size(size * 0.42f, size * 0.22f), CornerRadius(size * 0.06f))
    drawRoundRect(Color(0xFFB8C4D4), Offset(x + size * 0.58f, y + size * 0.49f), Size(size * 0.38f, size * 0.16f), CornerRadius(size * 0.05f))
}

fun DrawScope.drawFlower(center: Offset, r: Float, bloom: Float, sway: Float = 0f) {
    val top = Offset(center.x + sway * r * 0.15f, center.y - r * 0.2f)
    drawLine(C.GrassDark, Offset(center.x, center.y + r * 0.9f), top, strokeWidth = r * 0.16f, cap = StrokeCap.Round)
    val leaf = Path().apply {
        moveTo(center.x, center.y + r * 0.55f)
        quadraticBezierTo(center.x + r * 0.55f, center.y + r * 0.2f, center.x + r * 0.7f, center.y + r * 0.5f)
        quadraticBezierTo(center.x + r * 0.35f, center.y + r * 0.75f, center.x, center.y + r * 0.55f)
        close()
    }
    drawPath(leaf, C.Grass)
    val petalColor = lerpColor(Color(0xFFB9A98C), C.Petal, bloom)
    val petalR = r * (0.2f + 0.2f * bloom)
    val ring = r * (0.2f + 0.3f * bloom)
    val droop = (1f - bloom) * r * 0.25f
    for (i in 0 until 6) {
        val a = i * PI / 3
        drawCircle(petalColor, petalR, Offset(top.x + ring * cos(a).toFloat(), top.y + ring * sin(a).toFloat() + droop))
    }
    drawCircle(if (bloom > 0.5f) C.Primary else Color(0xFFD9C28A), r * 0.2f, Offset(top.x, top.y + droop))
    if (bloom < 0.5f) {
        // sad face for the thirsty flower
        drawCircle(Color(0xFF4A3A2A), r * 0.03f, Offset(top.x - r * 0.07f, top.y + droop - r * 0.02f))
        drawCircle(Color(0xFF4A3A2A), r * 0.03f, Offset(top.x + r * 0.07f, top.y + droop - r * 0.02f))
    }
}

fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f,
)

/** The drop mascot "น้องหยด". */
fun DrawScope.drawDrop(center: Offset, r: Float) {
    val p = Path().apply {
        moveTo(center.x, center.y - r * 1.3f)
        cubicTo(center.x + r * 0.2f, center.y - r * 0.8f, center.x + r * 1.0f, center.y - r * 0.3f, center.x + r * 1.0f, center.y + r * 0.3f)
        cubicTo(center.x + r * 1.0f, center.y + r * 0.9f, center.x + r * 0.55f, center.y + r * 1.1f, center.x, center.y + r * 1.1f)
        cubicTo(center.x - r * 0.55f, center.y + r * 1.1f, center.x - r * 1.0f, center.y + r * 0.9f, center.x - r * 1.0f, center.y + r * 0.3f)
        cubicTo(center.x - r * 1.0f, center.y - r * 0.3f, center.x - r * 0.2f, center.y - r * 0.8f, center.x, center.y - r * 1.3f)
        close()
    }
    drawPath(p, C.Water)
    drawPath(p, C.PipeOutline, style = Stroke(r * 0.1f))
    drawCircle(Color.White, r * 0.22f, Offset(center.x - r * 0.35f, center.y + r * 0.1f))
    drawCircle(Color.White, r * 0.22f, Offset(center.x + r * 0.35f, center.y + r * 0.1f))
    drawCircle(C.Ink, r * 0.1f, Offset(center.x - r * 0.33f, center.y + r * 0.12f))
    drawCircle(C.Ink, r * 0.1f, Offset(center.x + r * 0.37f, center.y + r * 0.12f))
    drawArc(C.Ink, 20f, 140f, false, Offset(center.x - r * 0.28f, center.y + r * 0.3f), Size(r * 0.56f, r * 0.4f), style = Stroke(r * 0.08f, cap = StrokeCap.Round))
    drawCircle(Color.White.copy(alpha = 0.6f), r * 0.14f, Offset(center.x - r * 0.45f, center.y - r * 0.35f))
}

fun DrawScope.drawRock(topLeft: Offset, size: Float) {
    drawRoundRect(C.GrassDark, Offset(topLeft.x + size * 0.08f, topLeft.y + size * 0.7f), Size(size * 0.84f, size * 0.2f), CornerRadius(size * 0.1f))
    drawRoundRect(C.Rock, Offset(topLeft.x + size * 0.14f, topLeft.y + size * 0.22f), Size(size * 0.72f, size * 0.56f), CornerRadius(size * 0.26f))
    drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(topLeft.x + size * 0.26f, topLeft.y + size * 0.3f), Size(size * 0.24f, size * 0.1f), CornerRadius(size * 0.05f))
    drawRoundRect(C.Ink.copy(alpha = 0.35f), Offset(topLeft.x + size * 0.14f, topLeft.y + size * 0.22f), Size(size * 0.72f, size * 0.56f), CornerRadius(size * 0.26f), style = Stroke(size * 0.03f))
}

fun DrawScope.drawBee(center: Offset, r: Float, wing: Float = 0f) {
    drawOval(Color.White.copy(alpha = 0.85f), Offset(center.x - r * 0.6f, center.y - r * (1.0f + wing * 0.2f)), Size(r * 0.7f, r * 0.8f))
    drawOval(C.Primary, Offset(center.x - r, center.y - r * 0.55f), Size(r * 2f, r * 1.1f))
    drawRect(C.Ink, Offset(center.x - r * 0.3f, center.y - r * 0.5f), Size(r * 0.2f, r * 1.0f))
    drawRect(C.Ink, Offset(center.x + r * 0.15f, center.y - r * 0.5f), Size(r * 0.2f, r * 1.0f))
    drawCircle(C.Ink, r * 0.1f, Offset(center.x + r * 0.7f, center.y - r * 0.1f))
}

fun DrawScope.drawCloud(center: Offset, r: Float) {
    val c = Color.White.copy(alpha = 0.9f)
    drawCircle(c, r * 0.6f, Offset(center.x - r * 0.6f, center.y))
    drawCircle(c, r * 0.8f, Offset(center.x, center.y - r * 0.2f))
    drawCircle(c, r * 0.6f, Offset(center.x + r * 0.7f, center.y))
    drawRoundRect(c, Offset(center.x - r * 1.1f, center.y), Size(r * 2.4f, r * 0.5f), CornerRadius(r * 0.25f))
}

fun DrawScope.drawGarden(time: Float = 0f) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(C.SkyTop, C.SkyBottom), 0f, h * 0.82f))
    // sun with soft halo
    val sun = Offset(w * 0.9f, h * 0.14f)
    drawCircle(Brush.radialGradient(listOf(Color(0x99FFF3B0), Color(0x00FFF3B0)), sun, h * 0.3f), h * 0.3f, sun)
    drawCircle(Color(0xFFFFE680), h * 0.07f, sun)
    // clouds drift slowly (time = 0 keeps them still)
    drawCloud(Offset(w * 0.18f + (time * 6f) % (w * 0.1f), h * 0.18f), h * 0.07f)
    drawCloud(Offset(w * 0.62f - (time * 4f) % (w * 0.08f), h * 0.1f), h * 0.05f)
    // far hill, near hill, darker front strip
    val far = Path().apply {
        moveTo(0f, h * 0.80f)
        quadraticBezierTo(w * 0.3f, h * 0.68f, w * 0.6f, h * 0.80f)
        quadraticBezierTo(w * 0.85f, h * 0.88f, w, h * 0.78f)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(far, C.Grass.copy(alpha = 0.55f))
    val hill = Path().apply {
        moveTo(0f, h * 0.86f)
        quadraticBezierTo(w * 0.25f, h * 0.76f, w * 0.5f, h * 0.86f)
        quadraticBezierTo(w * 0.75f, h * 0.95f, w, h * 0.84f)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(hill, Brush.verticalGradient(listOf(C.Grass, C.GrassDark), h * 0.78f, h))
    drawRect(C.GrassDark, Offset(0f, h * 0.95f), Size(w, h * 0.05f))
    // little flowers along the front
    val petals = listOf(Color(0xFFFF7BAC), Color(0xFFFFE680), Color.White)
    for (i in 0 until 14) {
        val fx = w * (0.04f + 0.07f * i)
        val fy = h * (0.93f + 0.025f * ((i * 5) % 3))
        val r = h * 0.012f
        val c = petals[i % 3]
        for (k in 0 until 5) {
            val ang = k * 1.2566f
            drawCircle(c, r, Offset(fx + cos(ang) * r * 1.4f, fy + sin(ang) * r * 1.4f))
        }
        drawCircle(Color(0xFFFFB300), r * 0.9f, Offset(fx, fy))
    }
}

@Composable
fun GardenBackground(modifier: Modifier = Modifier) {
    Canvas(modifier) { drawGarden() }
}

/** Rotation helper kept for callers that draw rotated art. */
fun DrawScope.withAngle(degrees: Float, pivot: Offset, block: DrawScope.() -> Unit) {
    rotate(degrees, pivot) { block() }
}
