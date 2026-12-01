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
// Layout (landscape): writing panel at the far left, flower in the middle (stem x=600), zombies walk in from the far right.
// Fail-soft pressure: the zombie's walking time is set per letter/zombie/wave (see baseSec in ThaiTrace). Strokes are kept when it eats.
// A wave = this many letters; the last zombie of a wave carries a flag (like the flag zombie in Plants vs. Zombies).
private const val WAVE_SIZE = 5
private const val ZOMBIE_START = 1230f
private const val ZOMBIE_STOP = 860f
private val InkColor = Color(0xFF5A3A1E)
/** One zombie type. [posed] = has its own walk/eat/hit art; otherwise one still image is animated by code. */
private class ZKind(
    val walk: List<ImageBitmap>, val eat: ImageBitmap, val hit: ImageBitmap,
    val flagWalk: List<ImageBitmap>?, val flagHit: ImageBitmap?,
    val h: Float,            // drawn height on the 1280x800 canvas
    val timeMul: Float,      // >1 = slower zombie = more time to write
) { val posed get() = flagWalk != null }

/** All bitmaps used by the Thai scene (drafts from the design team, normalised by tools/prep_art.py). */
private class ThaiArt(
    val bgs: List<ImageBitmap>,   // garden (waves 1-3), orchard (4-6), twilight (7-9)
    val plant: ImageBitmap, val plantShoot: ImageBitmap, val plantCheer: ImageBitmap, val plantScared: ImageBitmap,
    val kinds: List<ZKind>,       // introduced one per wave, in this order
    val fire: ImageBitmap, val hit: ImageBitmap, val poof: ImageBitmap,
)

@Composable
private fun rememberThaiArt(): ThaiArt {
    @Composable fun img(id: Int) = ImageBitmap.imageResource(id)
    @Composable fun still(id: Int, h: Float, mul: Float): ZKind { val i = img(id); return ZKind(listOf(i, i), i, i, null, null, h, mul) }
    val boy = ZKind(
        listOf(img(R.drawable.thai_zombie_walk1), img(R.drawable.thai_zombie_walk2)),
        img(R.drawable.thai_zombie_eat), img(R.drawable.thai_zombie_hit),
        listOf(img(R.drawable.thai_zflag_walk1), img(R.drawable.thai_zflag_walk2)), img(R.drawable.thai_zflag_hit), 500f, 1.0f)
    return ThaiArt(
        listOf(img(R.drawable.thai_bg), img(R.drawable.thai_bg_orchard), img(R.drawable.thai_bg_twilight)),
        img(R.drawable.thai_plant), img(R.drawable.thai_plant_shoot), img(R.drawable.thai_plant_cheer), img(R.drawable.thai_plant_scared),
        listOf(boy, still(R.drawable.thai_z_sprout, 430f, 0.9f), still(R.drawable.thai_z_courier, 520f, 0.85f),
            still(R.drawable.thai_z_mummy, 500f, 1.1f), still(R.drawable.thai_z_franken, 500f, 1.1f), still(R.drawable.thai_z_brute, 560f, 1.3f)),
        img(R.drawable.thai_fx_fire), img(R.drawable.thai_fx_hit), img(R.drawable.thai_fx_poof),
    )
}

/** Which zombie comes for the letter: one new type per wave joins the mix; the flag zombie (last of a wave) is the newest type. */
private fun pickKind(art: ThaiArt, waveIdx: Int, pos: Int, isFlag: Boolean): ZKind {
    val pool = minOf(waveIdx + 1, art.kinds.size)
    return if (isFlag) art.kinds[pool - 1] else art.kinds[pos % pool]
}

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
    var waveDone by remember { mutableStateOf(false) }
    val art = rememberThaiArt()

    if (roundDone) {
        DesignBox {
            Text("เก่งมาก! เขียน ก–ฮ ครบแล้ว", color = InkColor, fontSize = 52.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.at(140, 190, 1000, 90))
            Text("พักสายตาสักครู่ แล้วค่อยเล่นใหม่นะ", color = InkColor, fontSize = 36.sp,
                textAlign = TextAlign.Center, modifier = Modifier.at(240, 300, 800, 60))
            ChunkyButton("เล่นอีกรอบ", {
                index = 0
                prefs.edit().putInt("index", 0).apply()
                roundDone = false
            }, 400f, 132f, Tone.Primary, Modifier.at(440, 420, 400, 140), fontSize = 48)
        }
    } else if (waveDone) {
        DesignBox {
            Text("จบระลอกที่ ${index / WAVE_SIZE} แล้ว เก่งมาก!", color = InkColor, fontSize = 52.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.at(140, 190, 1000, 90))
            Text("พักสายตาได้นะ พร้อมแล้วค่อยไปต่อ", color = InkColor, fontSize = 36.sp,
                textAlign = TextAlign.Center, modifier = Modifier.at(240, 300, 800, 60))
            ChunkyButton("ระลอกต่อไป", { waveDone = false }, 400f, 132f, Tone.Primary, Modifier.at(440, 420, 400, 140), fontSize = 48)
        }
    } else {
        key(index) {
            ThaiTrace(letters[index], index + 1, letters.size, art, speak) {
                val next = index + 1
                if (next >= letters.size) {
                    prefs.edit().putInt("index", 0).apply()
                    roundDone = true
                } else {
                    prefs.edit().putInt("index", next).apply()
                    index = next
                    if (next % WAVE_SIZE == 0) waveDone = true
                }
            }
        }
    }
}

@Composable
private fun ThaiTrace(
    letter: Letter, number: Int, total: Int, art: ThaiArt,
    speak: (String) -> Unit, onDone: () -> Unit,
) {
    val waveIdx = (number - 1) / WAVE_SIZE
    val pos = (number - 1) % WAVE_SIZE
    val isFlag = pos == WAVE_SIZE - 1 || number == total
    val kind = remember(number) { pickKind(art, waveIdx, pos, isFlag) }
    val bg = art.bgs[(waveIdx / 3).coerceIn(0, art.bgs.size - 1)]
    // seconds the zombie needs to arrive: longer letters, slower zombies and the first waves get more time;
    // every time it eats the flower on this letter the next walk is 50% slower (help, not punishment)
    val baseSec = remember(letter.id) {
        val len = letter.strokes.sumOf { it.path.length.toDouble() }.toFloat()
        (50f + len / 20f).coerceIn(70f, 150f) * kind.timeMul * when (waveIdx) { 0 -> 1.5f; 1 -> 1.25f; else -> 1f }
    }
    var eatenCount by remember { mutableIntStateOf(0) }
    var st by remember { mutableStateOf(LetterState.start(letter, TraceDifficulty.Easy)) }
    var phase by remember { mutableIntStateOf(0) }   // 0 writing, 1 reading the name aloud, 2 attack
    val attack = remember { Animatable(0f) }
    var clock by remember { mutableFloatStateOf(0f) }
    var frame by remember { mutableLongStateOf(0L) }
    var zombieX by remember { mutableFloatStateOf(ZOMBIE_START) }
    var eating by remember { mutableStateOf(false) }
    val eat = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last != 0L) ((now - last) / 1_000_000_000f).coerceAtMost(0.05f) else 0f
                clock += dt
                last = now
                // the zombie keeps walking toward the flower while the child writes
                if (phase == 0 && !eating && !st.finished) {
                    zombieX -= (ZOMBIE_START - ZOMBIE_STOP) / (baseSec * (1f + 0.5f * eatenCount)) * dt
                    if (zombieX <= ZOMBIE_STOP) { zombieX = ZOMBIE_STOP; eating = true }
                }
                frame++
            }
        }
    }

    // zombie reached the flower: soft cartoon "gulp", then it walks back and the child tries again (strokes are kept)
    LaunchedEffect(eating) {
        if (!eating) return@LaunchedEffect
        eat.snapTo(0f)
        eat.animateTo(1f, tween(2200, easing = LinearEasing))
        zombieX = ZOMBIE_START
        eatenCount++
        eat.snapTo(0f)
        eating = false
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
                drawThaiScene(st, phase, attack.value, clock, art, kind, bg, zombieX, if (eating) eat.value else 0f, eating,
                    isFlag = isFlag)
            }
        }

        Text("ระลอก ${(number - 1) / WAVE_SIZE + 1} · $number/$total", color = InkColor, fontSize = 32.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.at(48, 40, 420, 50))
        Text(letter.label, color = InkColor, fontSize = 64.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, modifier = Modifier.at(115, 40, 200, 100))
        if (eating) {
            Text("โอ๊ะ! ซอมบี้หิว ลองใหม่อีกทีนะ", color = InkColor, fontSize = 48.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.at(480, 60, 760, 80))
        }
        if (phase >= 1) {
            Text(letter.speech, color = InkColor, fontSize = 56.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.at(20, 660, 420, 90))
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

/** Draw an image centred on (cx, cy), [w] wide. */
private fun DrawScope.stamp(img: ImageBitmap, cx: Float, cy: Float, w: Float, alpha: Float = 1f) {
    val h = w * img.height / img.width
    drawImage(img, srcOffset = IntOffset.Zero, srcSize = IntSize(img.width, img.height),
        dstOffset = IntOffset((cx - w / 2).toInt(), (cy - h / 2).toInt()), dstSize = IntSize(w.toInt(), h.toInt()),
        alpha = alpha.coerceIn(0f, 1f), filterQuality = FilterQuality.Medium)
}

/** Fireball sprite: the ball (about 78% across, 49% down in the image) sits on (sx, sy); the tail trails to the left. */
private fun DrawScope.fireball(img: ImageBitmap, sx: Float, sy: Float, power: Float) {
    val w = 180f * power
    val h = w * img.height / img.width
    drawImage(img, srcOffset = IntOffset.Zero, srcSize = IntSize(img.width, img.height),
        dstOffset = IntOffset((sx - 0.78f * w).toInt(), (sy - 0.49f * h).toInt()), dstSize = IntSize(w.toInt(), h.toInt()),
        filterQuality = FilterQuality.Medium)
}

private fun DrawScope.drawThaiScene(
    st: LetterState, phase: Int, a: Float, clock: Float, art: ThaiArt, kind: ZKind, bg: ImageBitmap,
    zombieX: Float, eatP: Float, eating: Boolean, isFlag: Boolean,
) {
    val letter = st.letter
    drawImage(bg, srcOffset = IntOffset.Zero, srcSize = IntSize(bg.width, bg.height),
        dstOffset = IntOffset.Zero, dstSize = IntSize(1280, 800), filterQuality = FilterQuality.Medium)

    // the more strokes are written, the bigger the plant's fire
    val power = 0.6f + 0.9f * (if (phase >= 1) 1f else st.fraction.coerceIn(0f, 1f))
    val period = 1.6f
    val shotT = (clock % period) / period                 // 0..1 inside the current continuous shot
    val autoFire = phase <= 1 && !eating
    val bob = when (phase) {
        0 -> 4f * abs(sin(clock * 2.2f))
        1 -> 14f * abs(sin(clock * 5f))
        else -> 0f
    }
    val lunge = if (phase == 2) 24f * sin(seg(a, 0.04f, 0.16f) * Math.PI.toFloat()) else 0f
    val plantX = 600f + lunge
    // being eaten: the flower looks scared, shakes and shrinks a little, then pops back
    val squash = if (eating) 1f - 0.25f * sin(seg(eatP, 0.25f, 0.75f) * Math.PI.toFloat()) else 1f
    val shake = if (eating && eatP in 0.2f..0.8f) 8f * sin(clock * 40f) else 0f
    val shooting = (phase == 2 && a >= 0.03f && a <= 0.42f) || (autoFire && shotT < 0.2f)
    // every pose shares the same stem position (34% of the width) so the flower does not jump when the pose changes
    val plantImg = when {
        eating -> art.plantScared
        shooting -> art.plantShoot
        phase == 1 -> art.plantCheer
        else -> art.plant
    }
    blit(plantImg, plantX + shake, GROUND_Y - bob, 450f * squash, anchor = 0.34f)

    // zombie (right): walks toward the flower; when it arrives it lunges at the flower (soft, no gore)
    val lungeZ = if (eating) -50f * sin(seg(eatP, 0.1f, 0.5f) * Math.PI.toFloat()) else 0f
    val zx = zombieX + lungeZ
    val hit = seg(a, 0.36f, 0.9f)
    val knocked = phase == 2 && a >= 0.36f
    val walking = phase == 0 && !eating
    val frame = if (walking) ((clock * 4f).toInt() % 2) else 0
    val flagArt = isFlag && kind.flagWalk != null            // only the first zombie type has hand-drawn flag poses
    val zImg = when {
        knocked -> if (flagArt) kind.flagHit!! else kind.hit
        eating -> if (flagArt) kind.flagWalk!![0] else kind.eat
        flagArt -> kind.flagWalk!![frame]
        else -> kind.walk[frame]
    }
    val zAlpha = if (phase == 2) 1f - seg(a, 0.6f, 0.95f) else 1f
    // still images are animated by code: sway while walking, tip over when hit
    val sway = if (!kind.posed && walking) 5f * sin(clock * 6f) else 0f
    val zAngle = if (phase == 2) (if (kind.posed) 20f else 60f) * hit else sway
    val zHop = if (walking) (if (kind.posed) 5f else 9f) * abs(sin(clock * 4f)) else 0f
    rotate(zAngle, Offset(zx, GROUND_Y)) {
        blit(zImg, zx + 60f * hit, GROUND_Y - zHop, kind.h, zAlpha.coerceIn(0f, 1f))
        if (isFlag && !flagArt) {     // no flag art for this type: a plain pole and flag
            val k = kind.h / 500f
            val fx = zx + 110f * k + 60f * hit
            val fy = GROUND_Y - zHop
            drawRect(Color(0xFF6D4C41), Offset(fx, fy - 560f * k), Size(8f, 300f * k))
            drawPath(Path().apply { moveTo(fx + 8f, fy - 560f * k); lineTo(fx + 100f, fy - 530f * k); lineTo(fx + 8f, fy - 495f * k); close() },
                Color(0xFFE53935).copy(alpha = zAlpha.coerceIn(0f, 1f)))
        }
    }
    if (phase == 2 && a in 0.5f..0.98f) {          // defeated: a soft puff
        val k = seg(a, 0.5f, 0.98f)
        stamp(art.poof, zx + 60f, GROUND_Y - 220f, 300f + 140f * k, 0.9f * (1f - k))
    }

    // the flower keeps shooting fireballs at the approaching zombie
    if (autoFire && shotT in 0.1f..0.55f) {
        val f = seg(shotT, 0.1f, 0.55f)
        val x0 = plantX + 250f
        fireball(art.fire, x0 + (zx - 90f - x0) * f, GROUND_Y - 240f - 30f * sin(f * Math.PI.toFloat()), power)
    }
    if (autoFire && shotT in 0.55f..0.7f) {
        val fl = seg(shotT, 0.55f, 0.7f)
        stamp(art.hit, zx - 70f, GROUND_Y - 240f, 100f + 100f * power * fl, 0.8f * (1f - fl))
    }

    // success: the big final fireball defeats the zombie where it stands
    if (phase == 2) {
        if (a >= 0.12f && a <= 0.36f) {
            val f = seg(a, 0.12f, 0.36f)
            val x0 = plantX + 250f
            fireball(art.fire, x0 + (zx - 90f - x0) * f, GROUND_Y - 240f - 30f * sin(f * Math.PI.toFloat()), power)
        }
        val flash = seg(a, 0.36f, 0.52f)
        if (flash > 0f && flash < 1f) stamp(art.hit, zx - 60f, GROUND_Y - 280f, 220f + 260f * flash, 0.9f * (1f - flash))
    }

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
}
