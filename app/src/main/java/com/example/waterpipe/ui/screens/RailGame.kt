package com.example.waterpipe.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.waterpipe.R
import com.example.waterpipe.audio.SfxKind
import com.example.waterpipe.data.RailStore
import com.example.waterpipe.domain.tracing.Letter
import com.example.waterpipe.domain.tracing.LetterState
import com.example.waterpipe.domain.tracing.Numbers
import com.example.waterpipe.domain.tracing.Pt
import com.example.waterpipe.domain.tracing.RailRound
import com.example.waterpipe.domain.tracing.RailTracks
import com.example.waterpipe.domain.tracing.TraceDifficulty
import com.example.waterpipe.domain.tracing.TraceState
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.MonsterKind
import com.example.waterpipe.ui.art.MonsterPose
import com.example.waterpipe.ui.art.drawKind
import com.example.waterpipe.ui.art.drawAttack
import com.example.waterpipe.ui.art.kindMouth
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.theme.C
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val sceneImages = listOf(R.drawable.rail_mine, R.drawable.rail_woodland, R.drawable.rail_desert,
    R.drawable.rail_park, R.drawable.rail_volcano, R.drawable.rail_ruins)
private val railMonsters = listOf(MonsterKind.Main, MonsterKind.Tidal, MonsterKind.Crystal)
private fun Pt.offset() = Offset(x, y)
private fun Offset.point() = Pt(x, y)

/** The journey is local and bounded, with a checkpoint. */
@Composable
fun RailGameScreen(
    difficulty: TraceDifficulty, voiceOn: Boolean, effectsOn: Boolean, voiceAvailable: Boolean,
    speakTwice: (String) -> Boolean, speechPlaying: () -> Boolean, stopSpeech: () -> Unit,
    toggleVoice: () -> Unit, toggleEffects: () -> Unit, playSfx: (SfxKind) -> Unit, stopEffects: () -> Unit,
    onCompleteNumber: (Int) -> Unit, onBack: () -> Unit, onChooseNumber: () -> Unit, onVoiceSettings: () -> Unit,
) {
    val ctx = LocalContext.current
    val store = remember { RailStore(ctx, MonsterKind.entries.map { it.name }.toSet()) }
    var round by remember { mutableStateOf(store.load()) }
    val cart = ImageBitmap.imageResource(R.drawable.rail_cart_child)
    val cave = ImageBitmap.imageResource(R.drawable.rail_tunnel)
    val active = round
    if (active == null || active.finished) {
        DesignBox {
            RoundIconButton(IconKind.Back, "กลับ", onBack, Modifier.at(48, 40, 96, 104))
            Text(if (active?.finished == true) "ถึงปลายทางแล้ว!" else "รถรางหนีไคจู",
                color = C.TextBrown, fontSize = 60.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.at(200, 150, 880, 90))
            Text(if (active?.finished == true) "เขียนครบชุดแล้ว พักสายตาก่อนนะ" else "เลือกชุดตัวเลข แล้วพารถหนีไคจู",
                color = C.Ink, fontSize = 34.sp, textAlign = TextAlign.Center, modifier = Modifier.at(200, 260, 880, 70))
            ChunkyButton("เลข 1–10", {
                val next = RailRound.create(railMonsters.map { it.name }, 1..10)
                store.save(next); round = next
            }, 330f, 110f, Tone.Primary, Modifier.at(285, 390, 330, 118), fontSize = 40)
            ChunkyButton("เลข 11–20", {
                val next = RailRound.create(railMonsters.map { it.name }, 11..20)
                store.save(next); round = next
            }, 330f, 110f, Tone.Primary, Modifier.at(665, 390, 330, 118), fontSize = 40)
            ChunkyButton("เลือกฝึกเลขเอง", onChooseNumber, 340f, 90f, Tone.Secondary,
                Modifier.at(470, 540, 340, 98), fontSize = 30)
        }
    } else {
        val scene = ImageBitmap.imageResource(sceneImages[active.scene])
        key(active.index) {
            RailStage(active, store, scene, cart, cave, difficulty, voiceOn, effectsOn, voiceAvailable, speakTwice, speechPlaying, stopSpeech, toggleVoice, toggleEffects,
                playSfx, stopEffects, onCompleteNumber, onBack, onVoiceSettings) { next -> round = next }
        }
    }
}

@Composable
private fun RailStage(
    round: RailRound, store: RailStore, background: ImageBitmap, cart: ImageBitmap, cave: ImageBitmap,
    difficulty: TraceDifficulty, voiceOn: Boolean, effectsOn: Boolean, voiceAvailable: Boolean,
    speakTwice: (String) -> Boolean, speechPlaying: () -> Boolean, stopSpeech: () -> Unit,
    toggleVoice: () -> Unit, toggleEffects: () -> Unit, playSfx: (SfxKind) -> Unit, stopEffects: () -> Unit,
    onCompleteNumber: (Int) -> Unit, onBack: () -> Unit, onVoiceSettings: () -> Unit, onAdvance: (RailRound) -> Unit,
) {
    val number = requireNotNull(round.number)
    val letter = remember(number) { Numbers.forRail(number) }
    var st by remember(number) {
        val level = letter.strokes[round.stroke]
        mutableStateOf(LetterState(letter = letter, stroke = round.stroke,
            cur = TraceState(level = level, progress = round.progress, difficulty = difficulty), difficulty = difficulty))
    }
    var elapsed by remember(number) { mutableFloatStateOf(round.elapsedSeconds) }
    var caught by remember(number) { mutableStateOf(round.caught) }
    var paused by remember(number) { mutableStateOf(false) }
    var foreground by remember { mutableStateOf(false) }
    var keepCheckpoint by remember { mutableStateOf(true) }
    var showHint by remember(number) { mutableStateOf(false) }
    var lastCartSound by remember(number) { mutableStateOf(0L) }
    var wasCaught by remember(number) { mutableStateOf(round.caught) }
    var frame by remember { mutableIntStateOf(0) }
    var escape by remember(number) { mutableFloatStateOf(0f) }
    var intro by remember(number) { mutableFloatStateOf(0f) }
    var fadeOut by remember(number) { mutableFloatStateOf(0f) }
    var savedNext by remember(number) { mutableStateOf<RailRound?>(null) }
    val monster = MonsterKind.valueOf(round.monster)
    fun snapshot() = round.copy(stroke = st.stroke, progress = st.cur.progress,
        elapsedSeconds = elapsed.coerceIn(0f, RailRound.CATCH_SECONDS), caught = caught)
    fun checkpoint() { if (keepCheckpoint && !st.finished) store.save(snapshot()) }

    DisposableEffect(Unit) {
        onDispose { checkpoint(); stopEffects(); stopSpeech() }
    }
    LifecycleResumeEffect(Unit) {
        foreground = true
        onPauseOrDispose { foreground = false; checkpoint(); stopEffects(); stopSpeech() }
    }
    LaunchedEffect(foreground) {
        if (!foreground) return@LaunchedEffect
        var last = 0L
        while (intro < 1f) withFrameNanos { now ->
            if (last != 0L) intro = (intro + ((now - last) / 600_000_000f).coerceAtMost(.15f)).coerceAtMost(1f)
            last = now
        }
    }
    LaunchedEffect(paused, foreground, caught, st.finished, intro == 1f) {
        if (paused || !foreground || caught || st.finished || intro < 1f) return@LaunchedEffect
        var last = 0L
        while (true) withFrameNanos { now ->
            if (last != 0L) elapsed = (elapsed + ((now - last) / 1_000_000_000f).coerceAtMost(.05f))
                .coerceAtMost(RailRound.CATCH_SECONDS)
            last = now
            frame++
            if (elapsed >= RailRound.CATCH_SECONDS) caught = true
        }
    }
    LaunchedEffect(caught) {
        if (caught && !wasCaught) { checkpoint(); playSfx(monster.sfx) }
        wasCaught = caught
    }
    LaunchedEffect(paused, foreground, caught, st.finished) {
        if (paused || !foreground || caught || st.finished) return@LaunchedEffect
        while (true) { delay(1400); playSfx(SfxKind.Footstep) }
    }
    LaunchedEffect(paused, foreground, caught, st.finished) {
        if (paused || !foreground || caught || st.finished) return@LaunchedEffect
        while (true) { delay(2000); playSfx(SfxKind.RailClock) }
    }
    LaunchedEffect(paused, foreground, caught, st.finished) {
        if (paused || !foreground || caught || st.finished) return@LaunchedEffect
        delay((((4.08f - elapsed % 6f + 6f) % 6f) * 1000f).toLong())
        while (true) { playSfx(monster.sfx); delay(6000) }
    }
    LaunchedEffect(st.finished) {
        if (!st.finished) return@LaunchedEffect
        if (savedNext == null) round.advance(railMonsters.map { it.name }).also {
            onCompleteNumber(number); store.save(it); keepCheckpoint = false; savedNext = it; playSfx(SfxKind.Bloom)
        }
    }
    LaunchedEffect(st.finished, foreground, savedNext) {
        val next = savedNext ?: return@LaunchedEffect
        if (!st.finished || !foreground) return@LaunchedEffect
        val queuedSpeech = speakTwice(letter.speech)
        var last = 0L
        while (escape < 1f) withFrameNanos { now ->
            if (last != 0L) escape = (escape + ((now - last) / 2_500_000_000f).coerceAtMost(.04f)).coerceAtMost(1f)
            last = now
        }
        if (queuedSpeech) withTimeoutOrNull(12_000L) {
            delay(200)
            while (speechPlaying()) delay(100)
        }
        last = 0L
        while (fadeOut < 1f) withFrameNanos { now ->
            if (last != 0L) fadeOut = (fadeOut + ((now - last) / 800_000_000f).coerceAtMost(.10f)).coerceAtMost(1f)
            last = now
        }
        onAdvance(next)
    }
    LaunchedEffect(st.finished, foreground) {
        if (!st.finished || !foreground) return@LaunchedEffect
        while (escape < 1f) { playSfx(SfxKind.RailCart); delay(500) }
    }

    DesignBox {
        Canvas(Modifier.at(0, 0, 1280, 800).pointerInput(number, paused, caught) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (paused || !foreground || intro < 1f || caught || st.finished) return@awaitEachGesture
                st = st.down((down.position / density).point())
                if (!st.cur.active) return@awaitEachGesture
                showHint = false
                val stroke = st.stroke
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    val oldFraction = st.fraction
                    st = st.move((change.position / density).point())
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (st.fraction > oldFraction && now - lastCartSound >= 450L) {
                        playSfx(SfxKind.RailCart); lastCartSound = now
                    }
                    change.consume()
                    if (st.stroke != stroke || st.finished) break
                }
                st = st.up()
                checkpoint()
            }
        }) {
            scale(density, Offset.Zero) {
                frame
                drawRailBoard(background, cart, cave, monster, round.track, st.fraction, elapsed, caught, escape, st.finished, paused || !foreground)
                drawWritingPanel(letter, st, showHint)
                val fade = if (st.finished) fadeOut else 1f - intro
                if (fade > 0f) drawRect(Color(0xFFFFF5DB).copy(alpha = fade), size = Size(1280f, 800f))
            }
        }
        RoundIconButton(IconKind.Back, "กลับและบันทึก", onBack, Modifier.at(20, 20, 90, 96))
        Text("${round.index + 1} / ${round.numbers.size}", color = C.TextBrown, fontSize = 30.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, modifier = Modifier.at(150, 40, 150, 50))
        RoundIconButton(if (voiceOn) IconKind.SoundOn else IconKind.SoundOff, "เปิดหรือปิดเสียงอ่าน", toggleVoice,
            Modifier.at(1165, 20, 90, 96))
        ChunkyButton(if (effectsOn) "เอฟเฟกต์ เปิด" else "เอฟเฟกต์ ปิด", toggleEffects,
            185f, 70f, Tone.Secondary, Modifier.at(795, 30, 185, 78), fontSize = 22)
        ChunkyButton(if (paused) "เล่นต่อ" else "พัก", {
            if (!st.finished && !caught) { paused = !paused; if (paused) stopEffects(); checkpoint() }
        }, 125f, 70f, Tone.Secondary, Modifier.at(1000, 30, 125, 78), fontSize = 25)
        ChunkyButton("ใบ้", { showHint = true }, 130f, 78f, Tone.Secondary,
            Modifier.at(30, 685, 130, 86), fontSize = 27, icon = IconKind.Bulb)
        Text("บันทึกเมื่อยกนิ้ว", color = C.TextBrown, fontSize = 20.sp, modifier = Modifier.at(330, 705, 200, 35))
        if (!voiceAvailable) {
            ChunkyButton("ตั้งค่าเสียงไทย", onVoiceSettings, 240f, 58f, Tone.Secondary,
                Modifier.at(540, 700, 240, 66), fontSize = 22)
        }
        if (paused || caught) {
            Text(if (caught) "ไคจูมาใกล้แล้ว ลองต่อได้นะ" else "พักอยู่ เมื่อพร้อมกดเล่นต่อ",
                color = C.TextBrown, fontSize = 27.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.at(535, 655, 680, 45))
            if (caught) ChunkyButton("ลองต่อ", {
                caught = false; elapsed = 0f; checkpoint()
            }, 180f, 74f, Tone.Primary, Modifier.at(820, 710, 180, 82), fontSize = 28)
        }
        if (st.finished) Text("หนีสำเร็จ!", color = C.TextBrown, fontSize = 30.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, modifier = Modifier.at(540, 665, 650, 45))
    }
}

private fun DrawScope.drawWritingPanel(letter: Letter, st: LetterState, hint: Boolean) {
    val panel = letter.panel
    drawRoundRect(Color(0xFFCD8A31), Offset(panel.x - 5, panel.y - 5), Size(panel.w + 10, panel.h + 10), CornerRadius(36f))
    drawRoundRect(Color(0xFFFFF5DB), Offset(panel.x, panel.y), Size(panel.w, panel.h), CornerRadius(32f))
    letter.strokes.forEachIndexed { i, level ->
        val pts = level.path.points.map { it.offset() }
        when {
            st.finished || i < st.stroke -> drawPoints(pts, PointMode.Polygon, Color(0xFF48A866), 25f, StrokeCap.Round)
            i == st.stroke -> {
                drawPoints(pts.filterIndexed { k, _ -> k % 4 == 0 }, PointMode.Points, Color(0xFF594D43), 11f, StrokeCap.Round)
                val count = (st.cur.progress / 6f).toInt().coerceIn(0, pts.size - 1)
                if (count > 0) drawPoints(pts.take(count + 1), PointMode.Polygon, Color(0xFF48A866), 25f, StrokeCap.Round)
            }
            else -> drawPoints(pts.filterIndexed { k, _ -> k % 4 == 0 }, PointMode.Points, Color(0xFF91857A), 8f, StrokeCap.Round)
        }
    }
    if (!st.finished) {
        val p = st.cur.position.offset()
        drawCircle(Color.White, 22f, p)
        drawCircle(Color(0xFF2EAF62), 17f, p)
        if (hint) {
            val q = st.cur.hint().to.offset()
            drawLine(Color(0xFF2EAF62), p, q, 8f, StrokeCap.Round)
            drawCircle(Color(0xFF2EAF62), 12f, q)
        }
    }
}

private fun DrawScope.drawRailBoard(background: ImageBitmap, cart: ImageBitmap, cave: ImageBitmap, monster: MonsterKind,
    track: Int, fraction: Float, elapsed: Float, caught: Boolean, escape: Float, finished: Boolean, stopped: Boolean) {
    drawImage(background, srcOffset = IntOffset.Zero, srcSize = IntSize(background.width, background.height),
        dstOffset = IntOffset(500, 120), dstSize = IntSize(750, 550), filterQuality = FilterQuality.Medium)
    val path = RailTracks.all[track]
    val pts = path.points
    val base = Path().apply { moveTo(pts.first().x, pts.first().y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
    drawPath(base, Color(0xFF70513E), style = Stroke(22f, cap = StrokeCap.Round))
    for (i in 2 until pts.lastIndex step 3) {
        val p = pts[i]; val a = pts[i - 1]; val b = pts[i + 1]
        val angle = atan2(b.y - a.y, b.x - a.x)
        val side = Offset(-sin(angle), cos(angle)) * 15f
        drawLine(Color(0xFFB98555), p.offset() - side, p.offset() + side, 6f, StrokeCap.Round)
    }
    val railA = Path(); val railB = Path()
    pts.forEachIndexed { i, p ->
        val a = pts[(i - 1).coerceAtLeast(0)]; val b = pts[(i + 1).coerceAtMost(pts.lastIndex)]
        val angle = atan2(b.y - a.y, b.x - a.x)
        val side = Offset(-sin(angle), cos(angle)) * 7f
        val l = p.offset() - side; val r = p.offset() + side
        if (i == 0) { railA.moveTo(l.x, l.y); railB.moveTo(r.x, r.y) }
        else { railA.lineTo(l.x, l.y); railB.lineTo(r.x, r.y) }
    }
    drawPath(railA, Color(0xFFD8DDE0), style = Stroke(4f, cap = StrokeCap.Round))
    drawPath(railB, Color(0xFFD8DDE0), style = Stroke(4f, cap = StrokeCap.Round))
    val exit = path.end.offset()
    clipRect(500f, 120f, 1250f, 670f) {
        drawImage(cave, IntOffset.Zero, IntSize(cave.width, cave.height),
            IntOffset((exit.x - 90f).toInt(), (exit.y - 108f).toInt()), IntSize(180, 120), filterQuality = FilterQuality.High)
    }
    val writingProgress = .26f + .25f * fraction.coerceIn(0f, 1f)
    val trainProgress = (writingProgress + if (finished) (1f - writingProgress) * (escape / .85f).coerceAtMost(1f) else 0f).coerceIn(0f, 1f)
    val gap = (.13f - .115f * elapsed / RailRound.CATCH_SECONDS).coerceAtLeast(.015f)
    val train = path.pointAt(path.length * trainProgress).offset()
    val chaseProgress = (writingProgress - gap).coerceAtLeast(0f)
    val chase = path.pointAt(path.length * chaseProgress).offset()
    val facing = path.pointAt((path.length * chaseProgress + 20f).coerceAtMost(path.length)).x >= chase.x
    val feet = chase + Offset(0f, 14f)
    val pose = MonsterPose(scaleX = if (facing) 1f else -1f,
        lift = if (stopped || caught || finished) 0f else -3f * kotlin.math.abs(sin(elapsed * 3f)))
    drawKind(monster, feet, 100f, pose)
    if (!finished && !caught) {
        val attack = (elapsed % 6f) / 6f
        if (attack > .68f) clipRect(500f, 120f, 1250f, 670f) {
            drawAttack(monster, kindMouth(monster, feet, 100f, pose), train + Offset(0f, -35f), (attack - .68f) / .32f, elapsed)
        }
    }
    // During the final approach, the cart recedes into the opening instead of stopping at the rail end.
    val entering = if (finished) ((escape - .78f) / .22f).coerceIn(0f, 1f) else 0f
    val size = 100f * (1f - .55f * entering)
    val w = size * cart.width / cart.height
    val cartFeet = train + Offset(0f, 12f - 35f * entering)
    drawImage(cart, IntOffset.Zero, IntSize(cart.width, cart.height), IntOffset((cartFeet.x - w / 2).toInt(), (cartFeet.y - size).toInt()),
        IntSize(w.toInt(), size.toInt()), alpha = 1f - entering, filterQuality = FilterQuality.Medium)
    if (caught) {
        val effect = when (monster) {
            MonsterKind.Tidal -> Color(0x994ADDE7)
            MonsterKind.Crystal -> Color(0x99D88CFF)
            else -> Color(0x99FFD666)
        }
        drawCircle(effect, 26f, train + Offset(0f, -32f))
        drawCircle(Color(0xFFFAECBA), 12f, train + Offset(0f, -32f))
    }
}
