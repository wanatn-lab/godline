package com.example.waterpipe.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.audio.SfxKind
import com.example.waterpipe.domain.tracing.Letter
import com.example.waterpipe.domain.tracing.LetterSpeech
import com.example.waterpipe.domain.tracing.LetterState
import com.example.waterpipe.domain.tracing.Letters
import com.example.waterpipe.domain.tracing.Pt
import com.example.waterpipe.domain.tracing.TraceDifficulty
import com.example.waterpipe.domain.tracing.TraceRules
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.IconView
import com.example.waterpipe.ui.art.ParticleSystem
import com.example.waterpipe.ui.art.drawBuilding
import com.example.waterpipe.ui.art.HeroTint
import com.example.waterpipe.ui.art.MonsterKind
import com.example.waterpipe.ui.art.drawGlow
import com.example.waterpipe.ui.art.drawStartMarker
import com.example.waterpipe.ui.art.MonsterPose
import com.example.waterpipe.ui.components.Chunky
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.components.rememberAnimationsEnabled
import com.example.waterpipe.ui.components.rememberPulse
import com.example.waterpipe.ui.theme.C
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

private fun Offset.toPt() = Pt(x, y)
private fun Pt.toOffset() = Offset(x, y)

private const val MONSTER_H = 190f
private const val GROUND = 720f
private const val HOME_X = 130f

/** The target building grows with the letter: A is small, Z is a tall tower. Its right edge stays clear of the buttons. */
private class Bld(val base: Offset, val w: Float, val h: Float) {
    val target = Offset(base.x - w / 2f + 8f, GROUND - h * 0.55f)
}

private fun bldFor(t: Float): Bld {
    val w = 170f + 110f * t
    val h = 300f + 220f * t
    return Bld(Offset(1100f - w / 2f, GROUND), w, h)
}

private fun smooth(x: Float): Float { val t = x.coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
private fun seg(c: Float, a: Float, b: Float) = ((c - a) / (b - a)).coerceIn(0f, 1f)

/** Phase 1 = clean letter (monster wrecks the building). Phase 2 = mistakes (monster walks up, turns back). */
private const val WALK_H = 110f
private fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Feet position and height. While writing the monster stands beside the pen ([walker]); afterwards it starts from there. */
private class MFeet(val feet: Offset, val h: Float)

private fun monsterFeet(phase: Int, c: Float, walker: Offset): MFeet = when (phase) {
    1 -> {
        val g = smooth(seg(c, 0f, 0.2f))
        MFeet(Offset(lerpF(walker.x, 600f, smooth(seg(c, 0f, 0.3f))), lerpF(walker.y, GROUND, g)), lerpF(WALK_H, MONSTER_H, g))
    }
    2 -> {
        val g = smooth(seg(c, 0f, 0.3f))
        val x1 = lerpF(walker.x, 400f, smooth(seg(c, 0f, 0.45f)))
        MFeet(Offset(lerpF(x1, HOME_X, smooth(seg(c, 0.55f, 1f))), lerpF(walker.y, GROUND, g)), lerpF(WALK_H, MONSTER_H, g))
    }
    else -> MFeet(walker, WALK_H)
}

/** Where the monster stands for a pen at [pos]: just left of and below the pen tip. */
private fun penFeet(pos: Pt) = Offset(pos.x - 34f, pos.y + 64f)
private fun facingLeft(phase: Int, c: Float) = phase == 2 && c > 0.5f
private fun mouthOpen(phase: Int, c: Float) = if (phase == 1) minOf(seg(c, 0.28f, 0.34f), 1f - seg(c, 0.76f, 0.82f)) else 0f
private fun fireReach(c: Float) = seg(c, 0.34f, 0.5f)
private fun fireAlpha(phase: Int, c: Float) = if (phase == 1) minOf(seg(c, 0.34f, 0.38f), 1f - seg(c, 0.74f, 0.8f)) else 0f
private fun collapse(phase: Int, c: Float) = if (phase == 1) smooth(seg(c, 0.5f, 0.85f)) else 0f

/** Foot-anchored sprite transforms for idle, walking, anticipation, fire, roar and return. */
internal fun monsterPose(phase: Int, c: Float, time: Float, enabled: Boolean): MonsterPose {
    if (!enabled) return MonsterPose()
    val walking = (phase == 1 && c < 0.25f) || (phase == 2 && (c < 0.43f || c > 0.55f))
    val left = facingLeft(phase, c)
    if (walking) return MonsterPose(angle = if (left) -4f else 4f, scaleX = if (left) -1f else 1f,
        scaleY = 1f + 0.015f * sin(time * 11f), lift = -5f * kotlin.math.abs(sin(time * 11f)))
    if (phase == 2 && c in 0.43f..0.55f) return MonsterPose(angle = 5f * sin(time * 13f))
    if (phase == 1 && c in 0.25f..0.34f) {
        val t = seg(c, 0.25f, 0.34f)
        return MonsterPose(angle = if (t < 0.5f) -8f * t * 2f else -8f + 15f * (t - 0.5f) * 2f)
    }
    if (phase == 1 && c in 0.34f..0.75f) return MonsterPose(angle = 2f * sin(time * 28f), lift = sin(time * 28f))
    if (phase == 1 && c >= 0.75f) return MonsterPose(scaleY = 1f + 0.06f * sin(seg(c, 0.75f, 1f) * kotlin.math.PI.toFloat()))
    return MonsterPose(angle = 1.3f * sin(time * 2f), scaleY = 1f + 0.012f * sin(time * 3f))
}

@Composable
fun TracePlayScreen(
    letter: Letter,
    alreadyDone: Boolean,
    difficulty: TraceDifficulty,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onBack: () -> Unit,
    onWon: () -> Unit,
    playSfx: (SfxKind) -> Unit,
    speak: (String) -> Unit = {},
    streak: Int = 1,
    onFailed: () -> Unit = {},
    /** Use the original kaiju unless an existing word-round form is selected. */
    form: MonsterKind? = MonsterKind.Main,
    /** Number practice lets the child finish after a mistake and offers spoken guidance. */
    gentle: Boolean = false,
) {
    val helpers = remember(letter.id, streak, form) { pickHelpers(letter.id, helperCount(streak), form) }
    val tint = form?.tint ?: HeroTint
    var st by remember(letter.id) { mutableStateOf(LetterState.start(letter, difficulty)) }
    var showHint by remember(letter.id) { mutableStateOf(false) }
    val bld = remember(letter.id) { bldFor(letter.tier) }
    var phase by remember(letter.id) { mutableIntStateOf(0) }
    val outcome = remember(letter.id) { Animatable(0f) }
    val pulse by rememberPulse(800)
    val anim = rememberAnimationsEnabled()
    val particles = remember(letter.id) { ParticleSystem() }
    var frame by remember(letter.id) { mutableLongStateOf(0L) }
    var clock by remember(letter.id) { mutableFloatStateOf(0f) }
    var walker by remember(letter.id) { mutableStateOf(penFeet(LetterState.start(letter, difficulty).cur.position)) }
    var launch by remember(letter.id) { mutableStateOf(Offset(HOME_X, GROUND)) }
    var walkLeft by remember(letter.id) { mutableStateOf(false) }

    LaunchedEffect(letter.id, gentle) {
        if (gentle) speak(letter.speech)
    }

    LaunchedEffect(letter.id, anim) {
        if (!anim) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    particles.step(dt)
                    clock += dt
                    if (phase == 0) {
                        val tgt = penFeet(st.cur.position)
                        val k = minOf(1f, dt * 9f)
                        val dx = tgt.x - walker.x
                        if (kotlin.math.abs(dx) > 1.5f) walkLeft = dx < 0f
                        walker = Offset(walker.x + dx * k, walker.y + (tgt.y - walker.y) * k)
                    }
                    val c = outcome.value
                    if (phase == 1) {
                        val col = collapse(1, c)
                        if (col > 0f && col < 1f) {
                            val bx = bld.base.x + Random.nextFloat() * bld.w - bld.w / 2
                            particles.emit(bx, GROUND - bld.h * (1f - col) + Random.nextFloat() * 60f, Random.nextFloat() * 120f - 60f, Random.nextFloat() * 40f, 0.9f, 8f, Color(0xFF8798B3), 1, 420f)
                        }
                        if (fireReach(c) >= 1f && fireAlpha(1, c) > 0.2f) {
                            particles.emit(870f + Random.nextFloat() * 40f, 520f + Random.nextFloat() * 60f, Random.nextFloat() * 160f - 40f, Random.nextFloat() * -220f, 0.8f, 5f, Color(0xFFFFE680), 1, 300f)
                        }
                        if (c > 0.5f && c < 0.97f) {
                            particles.emit(bld.base.x + Random.nextFloat() * bld.w - bld.w / 2, GROUND - 140f - Random.nextFloat() * bld.h * 0.55f * (1f - collapse(1, c)), Random.nextFloat() * 30f - 15f, Random.nextFloat() * -90f - 30f, 1.6f, 22f, Color(0xFF59606E), 0, -20f)
                        }
                        if (fireAlpha(1, c) > 0.3f) {
                            particles.emit(bld.target.x + Random.nextFloat() * 60f - 30f, bld.target.y + Random.nextFloat() * 60f - 30f, Random.nextFloat() * 120f - 60f, Random.nextFloat() * -160f, 0.7f, 6f, tint, 0, -60f)
                        }
                    }
                }
                last = now
                frame++
            }
        }
    }

    // Quiet steps while the monster actually moves. Sound settings are respected by Sfx.
    LaunchedEffect(phase, st.cur.active, anim) {
        if (!anim) return@LaunchedEffect
        while (true) {
            val c = outcome.value
            val walking = when (phase) {
                0 -> st.cur.active && (penFeet(st.cur.position) - walker).getDistance() > 3f
                1 -> c < 0.25f
                2 -> c < 0.43f || c > 0.55f
                else -> false
            }
            if (walking) playSfx(SfxKind.Footstep)
            delay(400)
        }
    }

    // finished letter: clean -> building falls; with mistakes -> monster walks up and goes away, then try again
    LaunchedEffect(st.finished) {
        if (!st.finished) return@LaunchedEffect
        launch = if (anim) walker else penFeet(st.cur.position)
        if (st.clean || gentle) {
            phase = 1
            playSfx(SfxKind.Bloom)
            speak(letter.speech)
            if (anim) {
                outcome.animateTo(0.34f, tween(1428, easing = LinearEasing))
                playSfx(form?.sfx ?: SfxKind.Slash)
                // helpers join one at a time, each with its own attack sound
                helpers.forEachIndexed { i, k ->
                    outcome.animateTo(helperStart(i), tween(350, easing = LinearEasing))
                    playSfx(k.sfx)
                }
                outcome.animateTo(0.5f, tween(672 + 450 * helpers.size, easing = LinearEasing))
                playSfx(SfxKind.Collapse)
                outcome.animateTo(0.78f, tween(1176, easing = LinearEasing))
                playSfx(SfxKind.Roar)
                outcome.animateTo(1f, tween(924, easing = LinearEasing))
                repeat(60) {
                    val a = Random.nextFloat() * 6.283f
                    val v = 80f + Random.nextFloat() * 240f
                    particles.emit(bld.base.x, GROUND - bld.h * 0.5f, kotlin.math.cos(a) * v, kotlin.math.sin(a) * v - 100f, 1.3f, 9f,
                        listOf(Color(0xFFFFC733), Color(0xFFFF7BAC), Color(0xFF7BE08E), Color(0xFF8FD3FF))[it % 4], if (it % 5 == 0) 2 else 1, 260f)
                }
                delay(1200)
            } else {
                outcome.snapTo(1f)
                playSfx(form?.sfx ?: SfxKind.Slash)
                delay(450)
                playSfx(SfxKind.Collapse)
                delay(450)
            }
            onWon()
        } else {
            phase = 2
            playSfx(SfxKind.Warn)
            onFailed()
            if (anim) outcome.animateTo(1f, tween(3800, easing = LinearEasing)) else delay(1500)
            outcome.snapTo(0f)
            particles.clear()
            phase = 0
            walker = Offset(HOME_X, GROUND)
            showHint = false
            st = st.reset()
        }
    }

    DesignBox {
        Canvas(
            Modifier.at(0, 0, 1280, 800).pointerInput(letter.id) {
                awaitEachGesture {
                    val d = density
                    // any pointer is accepted: finger, stylus, a pen the tablet reports as touch, or a mouse
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (phase != 0 || st.finished) return@awaitEachGesture
                    showHint = false
                    st = st.down((down.position / d).toPt())
                    if (!st.cur.active) { if (!gentle) playSfx(SfxKind.Invalid); return@awaitEachGesture }
                    playSfx(SfxKind.Pick)
                    val strokeAtDown = st.stroke
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val before = st.cur.progress
                        val mistakesBefore = st.mistakes
                        st = st.move((change.position / d).toPt())
                        if (anim && st.cur.progress > before && st.stroke == strokeAtDown) {
                            val q = st.cur.position
                            particles.emit(q.x + Random.nextFloat() * 14f - 7f, q.y + Random.nextFloat() * 14f - 7f, Random.nextFloat() * 40f - 20f, Random.nextFloat() * -50f, 0.6f, 7f,
                                if (Random.nextBoolean()) Color(0xFF8FD3FF) else Color(0xFFFFE680), 1, 0f)
                        }
                        if (!gentle && st.mistakes > mistakesBefore) playSfx(SfxKind.Warn)
                        change.consume()
                        if (st.stroke != strokeAtDown || st.finished) { if (!st.finished) playSfx(SfxKind.Place); break }
                    }
                    st = st.up()
                }
            },
        ) {
            scale(density, Offset.Zero) {
                frame // read so the canvas redraws every frame
                val cc = outcome.value
                val shake = if (anim && !gentle && phase == 1 && cc > 0.34f && cc < 0.9f) kotlin.math.sin(clock * 80f) * 4f else 0f
                translate(shake, -shake) { drawScene(st, showHint, phase, cc, pulse, clock, particles, anim, if (anim) walker else penFeet(st.cur.position), launch, walkLeft, bld, helpers, form, tint, showMistakes = !gentle) }
            }
        }

        RoundIconButton(IconKind.Back, stringResource(R.string.back), onBack, Modifier.at(48, 40, 96, 104))
        Box(
            Modifier.at(440, 44, 400, 88).background(Color.White, RoundedCornerShape(44.dp)).border(5.dp, C.PrimaryBorder, RoundedCornerShape(44.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(letter.label, color = C.TextBrown, fontSize = if (letter.label.length > 7) 34.sp else 48.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                if (!gentle) {
                    Spacer(Modifier.width(14.dp))
                    IconView(if (alreadyDone) IconKind.Star else IconKind.StarEmpty, 52.dp)
                }
            }
        }
        Chunky(156f, 96f, Tone.Primary, onClick = { if (phase == 0) showHint = true },
            modifier = Modifier.at(880, 44, 156, 104), description = stringResource(R.string.trace_hint_desc)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconView(IconKind.Bulb, 40.dp, C.ButtonText)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.hint), color = C.ButtonText, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            }
        }
        RoundIconButton(
            if (soundOn) IconKind.SoundOn else IconKind.SoundOff, stringResource(R.string.sound_toggle), onToggleSound,
            Modifier.at(1136, 40, 96, 104),
        )
        if (gentle) {
            RoundIconButton(IconKind.SoundOn, "ฟังชื่อเลข", { speak(letter.speech) },
                Modifier.at(48, 612, 96, 104), tone = Tone.Secondary)
        }
        RoundIconButton(IconKind.Reset, stringResource(R.string.reset_desc), {
            if (phase == 0) { st = st.reset(); showHint = false; particles.clear() }
        }, Modifier.at(1136, 612, 96, 104), tone = Tone.Secondary)
        Text(stringResource(R.string.reset), color = C.TextBrown, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(1120, 722, 128, 32), maxLines = 1)

        if (streak >= 2 && phase == 0) {
            Text(stringResource(R.string.trace_streak, streak - 1), color = C.TextBrown, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(330, 100, 300, 44))
        }
        if (phase == 2) {
            Text(stringResource(R.string.trace_try_again), color = C.TextBrown, fontSize = 44.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(400, 150, 500, 70))
        }
        if (phase == 1 && outcome.value > 0.8f) {
            Text(stringResource(R.string.trace_great), color = C.TextBrown, fontSize = 52.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(400, 150, 500, 80))
        }
    }
}

private fun DrawScope.drawScene(
    st: LetterState,
    showHint: Boolean,
    phase: Int,
    c: Float,
    pulse: Float,
    clock: Float,
    particles: ParticleSystem,
    animationsEnabled: Boolean,
    walker: Offset,
    launch: Offset,
    walkLeft: Boolean,
    bld: Bld,
    helpers: List<com.example.waterpipe.ui.art.MonsterKind>,
    form: MonsterKind?,
    tint: Color,
    showMistakes: Boolean,
) {
    val letter = st.letter
    // ground strip
    drawRect(Color(0x33000000), Offset(0f, GROUND), androidx.compose.ui.geometry.Size(1280f, 6f))

    // building the monster will knock down
    val col = collapse(phase, c)
    drawBuilding(bld.base, bld.w, bld.h, col, clock)

    // letter panel
    drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(letter.panel.x, letter.panel.y), androidx.compose.ui.geometry.Size(letter.panel.w, letter.panel.h), androidx.compose.ui.geometry.CornerRadius(40f))

    letter.strokes.forEachIndexed { i, lv ->
        val pts = lv.path.points.map { it.toOffset() }
        val dots = pts.filterIndexed { k, _ -> k % 3 == 0 }
        when {
            st.finished || i < st.stroke -> {
                drawPoints(pts, PointMode.Polygon, C.Water.copy(alpha = 0.25f), 56f, StrokeCap.Round)
                drawPoints(pts, PointMode.Polygon, C.PipeOutline, 32f, StrokeCap.Round)
                drawPoints(pts, PointMode.Polygon, C.Water, 22f, StrokeCap.Round)
                drawPoints(pts, PointMode.Polygon, Color.White.copy(alpha = 0.55f), 6f, StrokeCap.Round)
            }
            i == st.stroke -> {
                // corridor band shows how precise the line has to be at this difficulty
                drawPoints(pts, PointMode.Polygon, Color.White.copy(alpha = 0.30f), st.cur.tolerance * 2f, StrokeCap.Round)
                drawPoints(pts, PointMode.Polygon, Color.White.copy(alpha = 0.7f), 38f, StrokeCap.Round)
                drawPoints(dots, PointMode.Points, C.TextBrown, 11f, StrokeCap.Round)
                val upTo = (st.cur.progress / TraceRules.STEP).toInt().coerceIn(0, pts.size - 1)
                if (upTo >= 1) {
                    val done = ArrayList<Offset>(upTo + 2)
                    for (k in 0..upTo) done.add(pts[k])
                    done.add(st.cur.position.toOffset())
                    drawPoints(done, PointMode.Polygon, C.Water.copy(alpha = 0.25f), 56f, StrokeCap.Round)
                    drawPoints(done, PointMode.Polygon, C.PipeOutline, 32f, StrokeCap.Round)
                    drawPoints(done, PointMode.Polygon, C.Water, 22f, StrokeCap.Round)
                    drawPoints(done, PointMode.Polygon, Color.White.copy(alpha = 0.55f), 6f, StrokeCap.Round)
                }
            }
            else -> {
                drawPoints(pts, PointMode.Polygon, Color.White.copy(alpha = 0.45f), 24f, StrokeCap.Round)
                drawPoints(dots, PointMode.Points, C.TextBrown.copy(alpha = 0.5f), 8f, StrokeCap.Round)
            }
        }
    }

    if (!st.finished) {
        val path = st.cur.path
        val pos = st.cur.position.toOffset()
        if (st.cur.progress < 1f) {
            drawGlow(path.start.toOffset(), 50f + 6f * pulse, C.Valid, 0.55f)
            drawStartMarker(path.start.toOffset(), 26f)
        }
        drawGlow(pos, 48f + 10f * pulse, C.Water, 0.8f)
        if (st.cur.offPath) drawCircle(C.Selected, 50f + 8f * pulse, pos, style = androidx.compose.ui.graphics.drawscope.Stroke(8f))
        if (showHint && phase == 0) {
            val from = (st.cur.progress / TraceRules.STEP).toInt().coerceIn(0, path.points.size - 1)
            val to = ((st.cur.progress + TraceRules.HINT_AHEAD) / TraceRules.STEP).toInt().coerceIn(0, path.points.size - 1)
            if (to > from) drawPoints(path.points.subList(from, to + 1).map { it.toOffset() }, PointMode.Polygon, C.Hint.copy(alpha = 0.55f + 0.35f * pulse), 30f, StrokeCap.Round)
        }
    }

    // fire hitting the building: bright impact, flames licking the wall, shockwave when it falls
    if (phase == 1) {
        val hit = fireReach(c) >= 1f
        val burn = minOf(seg(c, 0.45f, 0.55f), 1f - seg(c, 0.9f, 1f)) * (1f - col * 0.6f)
        if (hit && burn > 0f) {
            drawGlow(bld.target, 110f + 25f * pulse, tint, 0.95f * burn)
            drawGlow(bld.target, 55f, Color(0xFFFFF3B0), burn)
            for (k in 0 until 5) {
                val fy = GROUND - 60f - k * (bld.h / 8f) * (1f - col)
                val wob = sin(clock * 9f + k * 1.7f) * 6f
                drawGlow(Offset(bld.base.x - bld.w / 2 + 20f + wob, fy), 38f + 8f * sin(clock * 11f + k), tint, 0.8f * burn)
            }
        }
        val wave = seg(c, 0.6f, 0.95f)
        if (wave > 0f && wave < 1f) {
            drawCircle(Color.White.copy(alpha = 0.5f * (1f - wave)), 40f + 260f * wave, Offset(bld.base.x, GROUND), style = androidx.compose.ui.graphics.drawscope.Stroke(8f))
        }
    }

    // mistakes so far: small red dots (no penalty to the star count shown elsewhere)
    if (showMistakes) repeat(minOf(st.mistakes, 6)) { drawCircle(Color(0xFFE5484D), 9f, Offset(330f + it * 28f, 165f)) }

    // monster: walks beside the pen while writing, then wrecks the building or walks away
    val mf = monsterFeet(phase, c, if (phase == 0) walker else launch)
    val feet = mf.feet
    val pose = if (phase == 0) {
        val moving = animationsEnabled && st.cur.active
        MonsterPose(
            angle = if (moving) (if (walkLeft) -4f else 4f) else 1.3f * sin(clock * 2f),
            scaleX = if (walkLeft) -1f else 1f,
            lift = if (moving) -5f * kotlin.math.abs(sin(st.cur.progress * 0.22f)) else 0f,
        )
    } else monsterPose(phase, c, clock, animationsEnabled)
    drawLead(form, phase, c, feet, mf.h, pose, phase == 0 && animationsEnabled && st.cur.active, mouthOpen(phase, c), clock, bld.target)
    if (phase == 1) drawHelpers(helpers, c, bld.target, clock, animationsEnabled)
    particles.draw(this)
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun TracePlayPreview() = TracePlayScreen(Letters.all[0], false, TraceDifficulty.Easy, true, {}, {}, {}, {})
