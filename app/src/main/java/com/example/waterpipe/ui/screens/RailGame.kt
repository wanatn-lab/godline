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
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.theme.C
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val sceneImages = listOf(R.drawable.rail_mine, R.drawable.rail_woodland, R.drawable.rail_desert,
    R.drawable.rail_park, R.drawable.rail_volcano, R.drawable.rail_ruins)
private val railMonsters = listOf(MonsterKind.Main, MonsterKind.Tidal, MonsterKind.Crystal)
private fun Pt.offset() = Offset(x, y)
private fun Offset.point() = Pt(x, y)

/** The journey is local and bounded: one shuffled set of twenty numbers, with a checkpoint. */
@Composable
fun RailGameScreen(
    difficulty: TraceDifficulty, voiceOn: Boolean, effectsOn: Boolean, voiceAvailable: Boolean,
    speak: (String) -> Unit, toggleVoice: () -> Unit, toggleEffects: () -> Unit, playSfx: (SfxKind) -> Unit, stopEffects: () -> Unit,
    onCompleteNumber: (Int) -> Unit, onBack: () -> Unit, onChooseNumber: () -> Unit, onVoiceSettings: () -> Unit,
) {
    val ctx = LocalContext.current
    val store = remember { RailStore(ctx, MonsterKind.entries.map { it.name }.toSet()) }
    var round by remember { mutableStateOf(store.load()) }
    val cart = ImageBitmap.imageResource(R.drawable.rail_cart_child)
    val active = round
    if (active == null || active.finished) {
        DesignBox {
            RoundIconButton(IconKind.Back, "กลับ", onBack, Modifier.at(48, 40, 96, 104))
            Text(if (active?.finished == true) "ถึงปลายทางแล้ว!" else "รถรางหนีไคจู",
                color = C.TextBrown, fontSize = 60.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.at(200, 150, 880, 90))
            Text(if (active?.finished == true) "เขียนครบ 20 ตัวแล้ว พักสายตาก่อนนะ" else "เขียนเลข 1–20 พารถไปตามราง",
                color = C.Ink, fontSize = 34.sp, textAlign = TextAlign.Center, modifier = Modifier.at(200, 260, 880, 70))
            ChunkyButton(if (active == null) "เริ่มเดินทาง" else "เริ่มรอบใหม่", {
                val next = RailRound.create(railMonsters.map { it.name })
                store.save(next); round = next
            }, 420f, 110f, Tone.Primary, Modifier.at(430, 390, 420, 118), fontSize = 44)
            ChunkyButton("เลือกฝึกเลขเอง", onChooseNumber, 340f, 90f, Tone.Secondary,
                Modifier.at(470, 540, 340, 98), fontSize = 30)
        }
    } else {
        val scene = ImageBitmap.imageResource(sceneImages[active.scene])
        key(active.index) {
            RailStage(active, store, scene, cart, difficulty, voiceOn, effectsOn, voiceAvailable, speak, toggleVoice, toggleEffects,
                playSfx, stopEffects, onCompleteNumber, onBack, onVoiceSettings) { next -> round = next }
        }
    }
}

@Composable
private fun RailStage(
    round: RailRound, store: RailStore, background: ImageBitmap, cart: ImageBitmap,
    difficulty: TraceDifficulty, voiceOn: Boolean, effectsOn: Boolean, voiceAvailable: Boolean,
    speak: (String) -> Unit, toggleVoice: () -> Unit, toggleEffects: () -> Unit, playSfx: (SfxKind) -> Unit, stopEffects: () -> Unit,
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
    val monster = MonsterKind.valueOf(round.monster)
    fun snapshot() = round.copy(stroke = st.stroke, progress = st.cur.progress,
        elapsedSeconds = elapsed.coerceIn(0f, RailRound.CATCH_SECONDS), caught = caught)
    fun checkpoint() { if (keepCheckpoint && !st.finished) store.save(snapshot()) }

    DisposableEffect(Unit) {
        onDispose { checkpoint(); stopEffects() }
    }
    LifecycleResumeEffect(Unit) {
        foreground = true
        onPauseOrDispose { foreground = false; checkpoint(); stopEffects() }
    }
    LaunchedEffect(number) { speak(letter.speech) }
    LaunchedEffect(paused, foreground, caught, st.finished) {
        if (paused || !foreground || caught || st.finished) return@LaunchedEffect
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
        while (true) { delay(2000); playSfx(SfxKind.Footstep) }
    }
    LaunchedEffect(st.finished) {
        if (!st.finished) return@LaunchedEffect
        onCompleteNumber(number)
        val next = round.advance()
        store.save(next)
        keepCheckpoint = false
        speak(letter.speech)
        delay(1300)
        onAdvance(next)
    }

    DesignBox {
        Canvas(Modifier.at(0, 0, 1280, 800).pointerInput(number, paused, caught) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (paused || !foreground || caught || st.finished) return@awaitEachGesture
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
                    if (st.fraction > oldFraction && elapsed >= 1.3f && now - lastCartSound >= 450L) {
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
                drawRailBoard(background, cart, monster, round, st.fraction, elapsed, caught)
                drawWritingPanel(letter, st, showHint)
            }
        }
        RoundIconButton(IconKind.Back, "กลับและบันทึก", onBack, Modifier.at(20, 20, 90, 96))
        Text("${round.index + 1} / 20", color = C.TextBrown, fontSize = 30.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, modifier = Modifier.at(150, 40, 150, 50))
        RoundIconButton(if (voiceOn) IconKind.SoundOn else IconKind.SoundOff, "เปิดหรือปิดเสียงอ่าน", toggleVoice,
            Modifier.at(1165, 20, 90, 96))
        ChunkyButton(if (effectsOn) "เอฟเฟกต์ เปิด" else "เอฟเฟกต์ ปิด", toggleEffects,
            185f, 70f, Tone.Secondary, Modifier.at(795, 30, 185, 78), fontSize = 22)
        ChunkyButton(if (paused) "เล่นต่อ" else "พัก", {
            if (!st.finished && !caught) { paused = !paused; if (paused) stopEffects(); checkpoint() }
        }, 125f, 70f, Tone.Secondary, Modifier.at(1000, 30, 125, 78), fontSize = 25)
        ChunkyButton("ฟังเลข", { speak(letter.speech) }, 145f, 78f, Tone.Secondary,
            Modifier.at(30, 685, 145, 86), fontSize = 26, icon = IconKind.SoundOn)
        ChunkyButton("ใบ้", { showHint = true }, 130f, 78f, Tone.Secondary,
            Modifier.at(190, 685, 130, 86), fontSize = 27, icon = IconKind.Bulb)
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

private fun DrawScope.drawRailBoard(background: ImageBitmap, cart: ImageBitmap, monster: MonsterKind,
    round: RailRound, fraction: Float, elapsed: Float, caught: Boolean) {
    drawImage(background, srcOffset = IntOffset.Zero, srcSize = IntSize(background.width, background.height),
        dstOffset = IntOffset(500, 120), dstSize = IntSize(750, 550), filterQuality = FilterQuality.Medium)
    val path = RailTracks.all[round.track]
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
    val trainProgress = (.14f + .82f * (round.index + fraction.coerceIn(0f, 1f)) / Numbers.COUNT).coerceIn(0f, 1f)
    val gap = (.13f - .115f * elapsed / RailRound.CATCH_SECONDS).coerceAtLeast(.015f)
    val train = path.pointAt(path.length * trainProgress).offset()
    val chase = path.pointAt(path.length * (trainProgress - gap).coerceAtLeast(0f)).offset()
    val facing = path.pointAt((path.length * (trainProgress - gap) + 20f).coerceAtMost(path.length)).x >= chase.x
    drawKind(monster, chase + Offset(0f, 14f), 100f, MonsterPose(scaleX = if (facing) 1f else -1f))
    val size = 100f
    val w = size * cart.width / cart.height
    drawImage(cart, IntOffset.Zero, IntSize(cart.width, cart.height), IntOffset((train.x - w / 2).toInt(), (train.y - size + 12).toInt()),
        IntSize(w.toInt(), size.toInt()), filterQuality = FilterQuality.Medium)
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
