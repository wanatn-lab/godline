package com.example.waterpipe.ui.screens

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.domain.tracing.Letter
import com.example.waterpipe.domain.tracing.LetterState
import com.example.waterpipe.domain.tracing.Pt
import com.example.waterpipe.domain.tracing.ThaiBox
import com.example.waterpipe.domain.tracing.ThaiLetters
import com.example.waterpipe.domain.tracing.TraceDifficulty
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sin

private const val GROUND_Y = 700f
private val InkColor = Color(0xFF5A3A1E)
private val DoneColor = Color(0xFF2E7D32)

private fun Offset.toPt() = Pt(x, y)
private fun Pt.toOffset() = Offset(x, y)
private fun seg(c: Float, a: Float, b: Float) = ((c - a) / (b - a)).coerceIn(0f, 1f)

/**
 * Thai MVP: write ก ข ค ง จ one after another. Write the letter -> hear its name twice (with a pause to repeat it)
 * -> the plant shoots a seed -> the zombie is beaten -> next letter. No timer, no score, no penalty.
 */
@Composable
fun ThaiGameScreen(speak: (String) -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("thai_progress", Context.MODE_PRIVATE) }
    val letters = ThaiLetters.all
    var index by remember { mutableIntStateOf(prefs.getInt("index", 0).coerceIn(0, letters.size - 1)) }
    var roundDone by remember { mutableStateOf(false) }
    val plant = ImageBitmap.imageResource(R.drawable.thai_plant)
    val plantShoot = ImageBitmap.imageResource(R.drawable.thai_plant_shoot)
    val zombie = ImageBitmap.imageResource(R.drawable.thai_zombie)

    if (roundDone) {
        DesignBox {
            Text("เก่งมาก! เขียน ก ข ค ง จ ครบแล้ว", color = InkColor, fontSize = 52.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.at(140, 190, 1000, 90))
            Text("พักสายตาสักครู่ แล้วค่อยเล่นใหม่นะ", color = InkColor, fontSize = 36.sp,
                textAlign = TextAlign.Center, modifier = Modifier.at(240, 300, 800, 60))
            ChunkyButton("เล่นอีกรอบ", {
                index = 0
                prefs.edit().putInt("index", 0).apply()
                roundDone = false
            }, 400f, 132f, Tone.Primary, Modifier.at(440, 420, 400, 140), fontSize = 48)
        }
    } else {
        key(index) {
            ThaiTrace(letters[index], index + 1, letters.size, plant, plantShoot, zombie, speak) {
                val next = index + 1
                if (next >= letters.size) {
                    prefs.edit().putInt("index", 0).apply()
                    roundDone = true
                } else {
                    prefs.edit().putInt("index", next).apply()
                    index = next
                }
            }
        }
    }
}

@Composable
private fun ThaiTrace(
    letter: Letter, number: Int, total: Int, plant: ImageBitmap, plantShoot: ImageBitmap, zombie: ImageBitmap,
    speak: (String) -> Unit, onDone: () -> Unit,
) {
    var st by remember { mutableStateOf(LetterState.start(letter, TraceDifficulty.Easy)) }
    var phase by remember { mutableIntStateOf(0) }   // 0 writing, 1 reading the name aloud, 2 attack
    val attack = remember { Animatable(0f) }
    var clock by remember { mutableFloatStateOf(0f) }
    var frame by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) clock += ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now
                frame++
            }
        }
    }

    LaunchedEffect(st.finished) {
        if (!st.finished) return@LaunchedEffect
        phase = 1
        delay(700)
        speak(letter.speech)
        delay(2600)          // let the name finish, then leave a gap for the child to repeat it
        speak(letter.speech)
        delay(2600)
        phase = 2
        attack.animateTo(1f, tween(3500, easing = LinearEasing))
        delay(600)
        onDone()
    }

    DesignBox {
        Canvas(
            Modifier.at(0, 0, 1280, 800).pointerInput(letter.id) {
                awaitEachGesture {
                    val d = density
                    // any pointer is accepted: finger, stylus, a pen the tablet reports as touch, or a mouse
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (phase != 0 || st.finished) return@awaitEachGesture
                    st = st.down((down.position / d).toPt())
                    if (!st.cur.active) return@awaitEachGesture
                    val strokeAtDown = st.stroke
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        st = st.move((change.position / d).toPt())
                        change.consume()
                        if (st.stroke != strokeAtDown || st.finished) break
                    }
                    st = st.up()
                }
            },
        ) {
            scale(density, Offset.Zero) {
                frame // read so the canvas redraws every frame
                drawThaiScene(st, phase, attack.value, clock, plant, plantShoot, zombie)
            }
        }

        Text("$number / $total", color = InkColor, fontSize = 32.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.at(48, 40, 200, 50))
        Text(letter.label, color = InkColor, fontSize = 64.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, modifier = Modifier.at(540, 40, 200, 100))
        if (phase >= 1) {
            Text(letter.speech, color = InkColor, fontSize = 56.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.at(340, 620, 600, 90))
        }
    }
}

private fun DrawScope.blit(img: ImageBitmap, centerX: Float, bottomY: Float, h: Float, alpha: Float = 1f, anchor: Float = 0.5f) {
    val w = img.width * h / img.height
    drawImage(
        img,
        srcOffset = IntOffset.Zero, srcSize = IntSize(img.width, img.height),
        dstOffset = IntOffset((centerX - w * anchor).toInt(), (bottomY - h).toInt()), dstSize = IntSize(w.toInt(), h.toInt()),
        alpha = alpha, filterQuality = FilterQuality.Medium,
    )
}

private fun DrawScope.drawThaiScene(st: LetterState, phase: Int, a: Float, clock: Float, plant: ImageBitmap, plantShoot: ImageBitmap, zombie: ImageBitmap) {
    val letter = st.letter
    // ground
    drawRect(Color(0x33000000), Offset(0f, GROUND_Y), Size(1280f, 6f))

    // letter panel
    drawRoundRect(Color.White.copy(alpha = 0.55f), Offset(ThaiBox.X - 40f, ThaiBox.Y - 40f), Size(ThaiBox.W + 80f, ThaiBox.H + 80f), CornerRadius(40f))

    letter.strokes.forEachIndexed { i, lv ->
        val pts = lv.path.points.map { it.toOffset() }
        val dots = pts.filterIndexed { k, _ -> k % 3 == 0 }
        when {
            st.finished || i < st.stroke -> {
                drawPoints(pts, PointMode.Polygon, DoneColor.copy(alpha = 0.25f), 56f, StrokeCap.Round)
                drawPoints(pts, PointMode.Polygon, DoneColor, 30f, StrokeCap.Round)
                drawPoints(pts, PointMode.Polygon, Color.White.copy(alpha = 0.45f), 6f, StrokeCap.Round)
            }
            i == st.stroke -> {
                drawPoints(pts, PointMode.Polygon, Color.White.copy(alpha = 0.7f), 38f, StrokeCap.Round)
                drawPoints(dots, PointMode.Points, InkColor, 11f, StrokeCap.Round)
                val upTo = (st.cur.progress / 6f).toInt().coerceIn(0, pts.size - 1)
                if (upTo >= 1) {
                    val done = ArrayList<Offset>(upTo + 2)
                    for (k in 0..upTo) done.add(pts[k])
                    done.add(st.cur.position.toOffset())
                    drawPoints(done, PointMode.Polygon, DoneColor.copy(alpha = 0.25f), 56f, StrokeCap.Round)
                    drawPoints(done, PointMode.Polygon, DoneColor, 30f, StrokeCap.Round)
                    drawPoints(done, PointMode.Polygon, Color.White.copy(alpha = 0.45f), 6f, StrokeCap.Round)
                }
            }
            else -> {
                drawPoints(pts, PointMode.Polygon, Color.White.copy(alpha = 0.45f), 24f, StrokeCap.Round)
                drawPoints(dots, PointMode.Points, InkColor.copy(alpha = 0.5f), 8f, StrokeCap.Round)
            }
        }
    }

    // start point + arrow for the stroke being written
    if (!st.finished) {
        val p = st.cur.position.toOffset()
        val q = st.cur.path.pointAt(min(st.cur.path.length, st.cur.progress + 60f)).toOffset()
        val pulse = 1f + 0.15f * sin(clock * 6f)
        drawCircle(Color.White, 30f * pulse + 6f, p)
        drawCircle(Color(0xFFE53935), 30f * pulse, p)
        val ang = atan2(q.y - p.y, q.x - p.x)
        val dir = Offset(kotlin.math.cos(ang), sin(ang))
        val side = Offset(-dir.y, dir.x)
        val tip = p + dir * 78f
        val tri = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(tip.x - dir.x * 30f + side.x * 20f, tip.y - dir.y * 30f + side.y * 20f)
            lineTo(tip.x - dir.x * 30f - side.x * 20f, tip.y - dir.y * 30f - side.y * 20f)
            close()
        }
        drawPath(tri, Color(0xFFE53935))
    }

    // plant (left): bobs gently; cheers while its name is read; leans forward when it shoots
    val bob = when (phase) {
        0 -> 4f * abs(sin(clock * 2.2f))
        1 -> 14f * abs(sin(clock * 5f))
        else -> 0f
    }
    val lunge = if (phase == 2) 24f * sin(seg(a, 0.04f, 0.16f) * Math.PI.toFloat()) else 0f
    val plantX = 170f + lunge
    // both poses share one canvas, so the feet stay in place when the pose changes; anchor 0.34 = the stem
    val shooting = phase == 2 && a >= 0.03f && a <= 0.42f
    blit(if (shooting) plantShoot else plant, plantX, GROUND_Y - bob, 450f, anchor = 0.34f)

    // zombie (right): walks closer while the child writes, but never reaches the plant
    val zx = if (phase == 0) 1070f - 60f * st.fraction else 1010f
    val sway = if (phase == 2 && a > 0.36f) 0f else 6f * sin(clock * 3f)
    val hit = seg(a, 0.36f, 0.9f)
    val zAlpha = if (phase == 2) 1f - seg(a, 0.6f, 0.95f) else 1f
    val zAngle = if (phase == 2) 80f * hit else sway
    val zHop = if (phase == 0) 5f * abs(sin(clock * 4f)) else 0f
    rotate(zAngle, Offset(zx, GROUND_Y)) {
        blit(zombie, zx + 80f * hit, GROUND_Y - zHop, 500f, zAlpha.coerceIn(0f, 1f))
    }

    // a fireball flies from the plant's mouth to the zombie, then a flash
    if (phase == 2) {
        if (a >= 0.12f && a <= 0.36f) {
            val f = seg(a, 0.12f, 0.36f)
            val x0 = plantX + 250f
            val sx = x0 + (zx - 90f - x0) * f
            val sy = GROUND_Y - 240f - 30f * sin(f * Math.PI.toFloat())
            for (k in 3 downTo 1) {
                drawCircle(Color(0xFFFF8A00).copy(alpha = 0.18f * (4 - k)), 24f - k * 4f, Offset(sx - k * 28f, sy + k * 3f))
            }
            drawCircle(Color(0xFFFF6D00), 30f, Offset(sx, sy))
            drawCircle(Color(0xFFFFEB3B), 17f, Offset(sx, sy))
        }
        val flash = seg(a, 0.36f, 0.52f)
        if (flash > 0f && flash < 1f) {
            drawCircle(Color(0xFFFFEB3B).copy(alpha = 0.75f * (1f - flash)), 40f + 110f * flash, Offset(zx - 60f, GROUND_Y - 280f))
        }
    }
}
