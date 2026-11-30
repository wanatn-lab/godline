package com.example.waterpipe.ui.art

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.waterpipe.R
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform

private val Outline = Color(0xFF173F32)
private val BodyTop = Color(0xFF2C7A58)
private val BodyBottom = Color(0xFF58B88C)
private val Belly = Color(0xFFEBD9A4)
private val BellyShade = Color(0xFFC7AE78)
private val SpikeBase = Color(0xFF1E5FD0)
private val SpikeTip = Color(0xFF8FE3FF)

/** Where the flame leaves the mouth, for a monster drawn at [feet] with height [h]. */
data class MonsterPose(val angle: Float = 0f, val scaleX: Float = 1f, val scaleY: Float = 1f, val lift: Float = 0f)

/** Mouth position follows the same foot-centred transform as the sprite. */
fun monsterMouth(feet: Offset, h: Float, pose: MonsterPose = MonsterPose()): Offset {
    val img = MonsterSprite.image
    val width = if (img == null) h else h * img.width / img.height
    val x = 0.38f * width * pose.scaleX
    val y = -0.80f * h * pose.scaleY
    val radians = pose.angle * kotlin.math.PI.toFloat() / 180f
    return Offset(feet.x + x * kotlin.math.cos(radians) - y * kotlin.math.sin(radians),
        feet.y + pose.lift + x * kotlin.math.sin(radians) + y * kotlin.math.cos(radians))
}

/**
 * An original cartoon dinosaur monster, facing right (not based on any existing character).
 * [mouth] 0..1 opens the jaw; [time] drives blinking and breathing; [h] is the full height.
 */
private fun DrawScope.drawMonsterVector(feet: Offset, h: Float, mouth: Float = 0f, time: Float = 0f) {
    val breathe = kotlin.math.sin(time * 3f) * 0.01f
    fun p(ux: Float, uy: Float) = Offset(feet.x + ux * h, feet.y + (uy + breathe) * h)
    fun sz(w: Float, hh: Float) = Size(w * h, hh * h)
    val line = Stroke(h * 0.022f)

    // ground shadow
    drawOval(Color.Black.copy(alpha = 0.22f), p(-0.34f, -0.04f), sz(0.82f, 0.08f))

    // tail (tapered)
    val tail = Path().apply {
        moveTo(p(-0.08f, -0.56f).x, p(-0.08f, -0.56f).y)
        cubicTo(p(-0.40f, -0.50f).x, p(-0.40f, -0.50f).y, p(-0.66f, -0.36f).x, p(-0.66f, -0.36f).y, p(-0.86f, -0.40f).x, p(-0.86f, -0.40f).y)
        cubicTo(p(-0.70f, -0.22f).x, p(-0.70f, -0.22f).y, p(-0.40f, -0.12f).x, p(-0.40f, -0.12f).y, p(-0.06f, -0.20f).x, p(-0.06f, -0.20f).y)
        close()
    }
    drawPath(tail, Brush.linearGradient(listOf(BodyTop, BodyBottom), p(-0.5f, -0.55f), p(-0.5f, -0.12f)))
    drawPath(tail, Outline, style = line)

    // back spikes along the tail and back
    val spikes = listOf(
        Triple(-0.78f, -0.37f, 0.07f), Triple(-0.62f, -0.40f, 0.09f), Triple(-0.46f, -0.44f, 0.11f),
        Triple(-0.30f, -0.52f, 0.13f), Triple(-0.18f, -0.64f, 0.15f), Triple(-0.06f, -0.76f, 0.15f),
        Triple(0.06f, -0.86f, 0.13f),
    )
    for ((sx, sy, sh) in spikes) {
        val base = p(sx, sy)
        val tip = Offset(base.x - sh * h * 0.55f, base.y - sh * h * 1.4f)
        val sp = Path().apply {
            moveTo(base.x - sh * h * 0.7f, base.y + sh * h * 0.2f)
            lineTo(tip.x, tip.y)
            lineTo(base.x + sh * h * 0.7f, base.y - sh * h * 0.1f)
            close()
        }
        drawPath(sp, Brush.linearGradient(listOf(SpikeTip, SpikeBase), tip, base))
        drawPath(sp, Outline.copy(alpha = 0.8f), style = Stroke(h * 0.012f))
    }

    // far leg + near leg
    for ((lx, shade) in listOf(-0.19f to 0.75f, 0.03f to 1f)) {
        val leg = Color(0xFF2C7A58).copy(alpha = 1f)
        drawRoundRect(lerpColor(Outline, leg, shade), p(lx, -0.26f), sz(0.19f, 0.25f), CornerRadius(h * 0.07f))
        drawOval(lerpColor(Outline, BodyTop, shade), p(lx - 0.03f, -0.07f), sz(0.27f, 0.08f))
        for (k in 0..2) drawCircle(Color(0xFFF3EBD6), h * 0.012f, Offset(feet.x + (lx + 0.12f + k * 0.045f) * h, feet.y - 0.035f * h))
    }

    // body + belly
    val body = Path().apply {
        moveTo(p(-0.26f, -0.50f).x, p(-0.26f, -0.50f).y)
        cubicTo(p(-0.22f, -0.84f).x, p(-0.22f, -0.84f).y, p(0.12f, -0.90f).x, p(0.12f, -0.90f).y, p(0.26f, -0.62f).x, p(0.26f, -0.62f).y)
        cubicTo(p(0.34f, -0.36f).x, p(0.34f, -0.36f).y, p(0.16f, -0.16f).x, p(0.16f, -0.16f).y, p(-0.04f, -0.16f).x, p(-0.04f, -0.16f).y)
        cubicTo(p(-0.20f, -0.20f).x, p(-0.20f, -0.20f).y, p(-0.28f, -0.34f).x, p(-0.28f, -0.34f).y, p(-0.26f, -0.50f).x, p(-0.26f, -0.50f).y)
        close()
    }
    drawPath(body, Brush.linearGradient(listOf(BodyTop, BodyBottom), p(-0.2f, -0.9f), p(0.1f, -0.2f)))
    drawPath(body, Outline, style = line)
    val belly = Path().apply {
        moveTo(p(0.10f, -0.74f).x, p(0.10f, -0.74f).y)
        cubicTo(p(0.34f, -0.64f).x, p(0.34f, -0.64f).y, p(0.30f, -0.30f).x, p(0.30f, -0.30f).y, p(0.08f, -0.20f).x, p(0.08f, -0.20f).y)
        cubicTo(p(-0.04f, -0.34f).x, p(-0.04f, -0.34f).y, p(-0.02f, -0.62f).x, p(-0.02f, -0.62f).y, p(0.10f, -0.74f).x, p(0.10f, -0.74f).y)
        close()
    }
    drawPath(belly, Brush.verticalGradient(listOf(Belly, BellyShade), p(0f, -0.74f).y, p(0f, -0.2f).y))
    for (k in 0..3) drawLine(BellyShade, p(0.04f, -0.62f + k * 0.1f), p(0.26f - k * 0.02f, -0.60f + k * 0.1f), h * 0.008f, cap = StrokeCap.Round)
    // scales on the back
    for (k in 0..9) {
        val sx = -0.22f + (k % 5) * 0.075f
        val sy = -0.74f + (k / 5) * 0.12f + (k % 5) * 0.045f
        drawArc(Outline.copy(alpha = 0.35f), 200f, 140f, false, p(sx, sy), sz(0.05f, 0.04f), style = Stroke(h * 0.008f))
    }
    // rim light along the top of the back
    drawArc(Color.White.copy(alpha = 0.28f), 195f, 70f, false, p(-0.22f, -0.86f), sz(0.34f, 0.22f), style = Stroke(h * 0.016f, cap = StrokeCap.Round))

    // small arm
    drawLine(Outline, p(0.20f, -0.54f), p(0.31f, -0.46f), h * 0.058f, cap = StrokeCap.Round)
    drawLine(BodyBottom, p(0.20f, -0.54f), p(0.31f, -0.46f), h * 0.04f, cap = StrokeCap.Round)
    for (k in 0..1) drawLine(Color(0xFFF3EBD6), p(0.31f, -0.46f), p(0.35f, -0.44f + k * 0.03f), h * 0.01f, cap = StrokeCap.Round)

    // neck + head
    drawOval(BodyTop, p(0.04f, -0.96f), sz(0.34f, 0.40f))
    val head = Path().apply {
        moveTo(p(0.12f, -0.99f).x, p(0.12f, -0.99f).y)
        cubicTo(p(0.24f, -1.10f).x, p(0.24f, -1.10f).y, p(0.46f, -1.04f).x, p(0.46f, -1.04f).y, p(0.62f, -0.92f).x, p(0.62f, -0.92f).y)
        lineTo(p(0.62f, -0.84f).x, p(0.62f, -0.84f).y)
        lineTo(p(0.26f, -0.80f).x, p(0.26f, -0.80f).y)
        cubicTo(p(0.10f, -0.82f).x, p(0.10f, -0.82f).y, p(0.08f, -0.92f).x, p(0.08f, -0.92f).y, p(0.12f, -0.99f).x, p(0.12f, -0.99f).y)
        close()
    }
    drawPath(head, Brush.linearGradient(listOf(BodyBottom, BodyTop), p(0.3f, -1.08f), p(0.3f, -0.80f)))
    drawPath(head, Outline, style = line)

    // mouth interior + lower jaw (rotates open)
    if (mouth > 0.02f) {
        val open = Path().apply {
            moveTo(p(0.28f, -0.82f).x, p(0.28f, -0.82f).y)
            lineTo(p(0.62f, -0.84f).x, p(0.62f, -0.84f).y)
            lineTo(p(0.60f, -0.84f + 0.11f * mouth).x, p(0.60f, -0.84f + 0.11f * mouth).y)
            lineTo(p(0.28f, -0.76f).x, p(0.28f, -0.76f).y)
            close()
        }
        drawPath(open, Brush.horizontalGradient(listOf(Color(0xFF7A1820), Color(0xFFFF7A2E)), p(0.28f, 0f).x, p(0.62f, 0f).x))
    }
    rotate(32f * mouth, p(0.28f, -0.80f)) {
        val jaw = Path().apply {
            moveTo(p(0.26f, -0.82f).x, p(0.26f, -0.82f).y)
            lineTo(p(0.60f, -0.82f).x, p(0.60f, -0.82f).y)
            lineTo(p(0.57f, -0.74f).x, p(0.57f, -0.74f).y)
            lineTo(p(0.30f, -0.72f).x, p(0.30f, -0.72f).y)
            close()
        }
        drawPath(jaw, Brush.verticalGradient(listOf(BodyTop, BodyBottom), p(0f, -0.82f).y, p(0f, -0.72f).y))
        drawPath(jaw, Outline, style = Stroke(h * 0.018f))
        for (k in 0..3) {
            val tx = 0.36f + k * 0.06f
            val tooth = Path().apply {
                moveTo(p(tx, -0.82f).x, p(tx, -0.82f).y)
                lineTo(p(tx + 0.02f, -0.86f).x, p(tx + 0.02f, -0.86f).y)
                lineTo(p(tx + 0.04f, -0.82f).x, p(tx + 0.04f, -0.82f).y)
                close()
            }
            drawPath(tooth, Color.White)
        }
    }

    // eye (blinks) and brow
    val blink = (time % 4f) in 3.85f..4f
    val eye = p(0.30f, -0.93f)
    if (blink) {
        drawLine(Outline, eye - Offset(h * 0.04f, 0f), eye + Offset(h * 0.04f, 0f), h * 0.015f, cap = StrokeCap.Round)
    } else {
        drawCircle(Color(0xFFFFE9A8), h * 0.05f, eye)
        drawCircle(Color(0xFFE8A21E), h * 0.032f, eye + Offset(h * 0.008f, 0f))
        drawOval(Color(0xFF1A1208), eye + Offset(-h * 0.004f, -h * 0.032f), sz(0.016f, 0.064f))
        drawCircle(Color.White, h * 0.011f, eye + Offset(-h * 0.014f, -h * 0.018f))
    }
    drawLine(Outline, p(0.22f, -1.00f), p(0.37f, -0.97f), h * 0.02f, cap = StrokeCap.Round)
    drawCircle(Outline, h * 0.011f, p(0.58f, -0.91f))
    // cheek blush
    drawCircle(Color(0xFFFF8FA0).copy(alpha = 0.35f), h * 0.035f, p(0.34f, -0.86f))
}

/** The monster picture (res/drawable-nodpi/monster.png, supplied by the user). Set once by [ProvideMonsterSprite]. */
object MonsterSprite {
    @Volatile var image: ImageBitmap? = null
}

@Composable
fun ProvideMonsterSprite() {
    val img = ImageBitmap.imageResource(R.drawable.monster)
    SideEffect { MonsterSprite.image = img }
}

/**
 * Draws the monster picture with its feet at [feet], [h] tall, facing right. [mouth] is unused for the picture
 * (its mouth is always open); the old vector monster is only a fallback if the picture is not loaded yet.
 */
fun DrawScope.drawMonster(feet: Offset, h: Float, mouth: Float = 0f, time: Float = 0f, pose: MonsterPose = MonsterPose()) {
    val img = MonsterSprite.image
    withTransform({
        translate(0f, pose.lift)
        rotate(pose.angle, pivot = feet)
        scale(pose.scaleX, pose.scaleY, pivot = feet)
    }) {
        if (img == null) {
            drawMonsterVector(feet, h, mouth, 0f)
        } else {
            val w = h * img.width / img.height
            drawImage(img, srcOffset = IntOffset.Zero, srcSize = IntSize(img.width, img.height),
                dstOffset = IntOffset((feet.x - w / 2f).toInt(), (feet.y - h).toInt()),
                dstSize = IntSize(w.toInt(), h.toInt()), filterQuality = FilterQuality.High)
        }
    }
}
