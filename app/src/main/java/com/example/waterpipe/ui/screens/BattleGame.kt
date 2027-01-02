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
import com.example.waterpipe.data.BattleStore
import com.example.waterpipe.domain.battle.AttemptRule
import com.example.waterpipe.domain.battle.BattleJourney
import com.example.waterpipe.domain.battle.BattleState
import com.example.waterpipe.domain.battle.CaseSet
import com.example.waterpipe.domain.battle.Exchange
import com.example.waterpipe.domain.battle.Outcome
import com.example.waterpipe.domain.battle.PoseLogic
import com.example.waterpipe.domain.battle.Result
import com.example.waterpipe.domain.battle.Side
import com.example.waterpipe.domain.tracing.Letter
import com.example.waterpipe.domain.tracing.LetterState
import com.example.waterpipe.domain.tracing.Pt
import com.example.waterpipe.domain.tracing.TraceDifficulty
import com.example.waterpipe.domain.tracing.TraceState
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.MonsterKind
import com.example.waterpipe.ui.art.BattleArt
import com.example.waterpipe.ui.art.MonsterPose
import com.example.waterpipe.ui.art.drawArenaLayers
import com.example.waterpipe.ui.art.drawPose
import com.example.waterpipe.ui.art.hasPoseArt
import com.example.waterpipe.ui.art.poseChest
import com.example.waterpipe.ui.art.poseMouth
import com.example.waterpipe.ui.art.rememberBattleArt
import com.example.waterpipe.ui.art.drawBattleAttack
import com.example.waterpipe.ui.art.drawKind
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.theme.C
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val kaijuNames = MonsterKind.entries.map { it.name }
private fun Pt.offset() = Offset(x, y)
private fun Offset.point() = Pt(x, y)

private const val ANIM_LEN = 1.6f     // one whole exchange, seconds
private const val IMPACT = 1.05f      // the moment the effect reaches the target
private const val FEET_Y = 600f
private const val PLAYER_X = 720f
private const val ENEMY_X = 1050f
private const val KAIJU_SCALE = 1.1f

private data class Anim(val side: Side, val kaiju: MonsterKind, val variant: Int, val start: Float)

/** Battle mode: its own saved state, finite (six battles per journey), nothing starts by itself. */
@Composable
fun BattleGameScreen(
    difficulty: TraceDifficulty, voiceOn: Boolean, effectsOn: Boolean,
    speak: (String) -> Unit, toggleVoice: () -> Unit, toggleEffects: () -> Unit,
    playSfx: (SfxKind) -> Unit, stopEffects: () -> Unit, onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val store = remember { BattleStore(ctx, kaijuNames.toSet()) }
    var state by remember { mutableStateOf(store.load()) }
    var inMenu by remember { mutableStateOf(true) }
    var stageKey by remember { mutableIntStateOf(0) }
    val scene = rememberBattleArt()
    val current = state

    fun begin(set: CaseSet, battle: Int) {
        val next = BattleState.start(set, battle, kaijuNames, store.previousPlayer(), store.previousEnemy(), current?.decks.orEmpty())
        store.save(next); state = next; stageKey++; inMenu = false
    }

    if (inMenu || current == null) {
        DesignBox {
            RoundIconButton(IconKind.Back, "กลับ", onBack, Modifier.at(48, 40, 96, 104))
            Text("ประลองไคจู", color = C.TextBrown, fontSize = 64.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.at(240, 110, 800, 100))
            Text("เขียนตัวอักษรให้สำเร็จ ไคจูของเราจะโจมตี", color = C.Ink, fontSize = 32.sp,
                textAlign = TextAlign.Center, modifier = Modifier.at(240, 220, 800, 60))
            for ((i, set) in CaseSet.entries.withIndex()) {
                val done = store.done(set)
                val resumable = current != null && current.set == set && !(current.ended && current.result == Result.Won)
                val label = if (set == CaseSet.Upper) "ตัวใหญ่  A–Z" else "ตัวเล็ก  a–z"
                val sub = when {
                    resumable -> "เล่นต่อ ด่าน ${current!!.battle + 1} จาก ${BattleJourney.BATTLES}"
                    done >= BattleJourney.BATTLES -> "ครบแล้ว เริ่มใหม่ได้"
                    else -> "ด่านถัดไป ${done + 1} จาก ${BattleJourney.BATTLES}"
                }
                val y = 320 + i * 190
                ChunkyButton(label, {
                    if (resumable) { stageKey++; inMenu = false }
                    else if (done >= BattleJourney.BATTLES) { store.restartJourney(set); begin(set, 0) }
                    else begin(set, done)
                }, 560f, 110f, Tone.Primary, Modifier.at(360, y, 560, 118), fontSize = 46)
                Text(sub, color = C.TextBrown, fontSize = 28.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.at(360, y + 122, 560, 40))
            }
        }
    } else {
        key(stageKey) {
            BattleStage(current, store, scene, difficulty, voiceOn, effectsOn, speak, toggleVoice, toggleEffects,
                playSfx, stopEffects, onBack, onState = { state = it },
                onNext = { begin(current.set, current.battle + 1) }, onMenu = { inMenu = true })
        }
    }
}

@Composable
private fun BattleStage(
    initial: BattleState, store: BattleStore, scene: BattleArt, difficulty: TraceDifficulty,
    voiceOn: Boolean, effectsOn: Boolean, speak: (String) -> Unit, toggleVoice: () -> Unit, toggleEffects: () -> Unit,
    playSfx: (SfxKind) -> Unit, stopEffects: () -> Unit, onBack: () -> Unit,
    onState: (BattleState) -> Unit, onNext: () -> Unit, onMenu: () -> Unit,
) {
    val random = remember { Random.Default }
    var s by remember { mutableStateOf(initial) }
    // The panel moves to the next letter only after the exchange has played, so the letter just written stays in view.
    var panelIndex by remember { mutableIntStateOf(initial.letterIndex) }
    val letter: Letter = remember(panelIndex) {
        BattleJourney.letterFor(s.letters[panelIndex.coerceAtMost(s.letters.length - 1)])
    }
    var writeKey by remember { mutableIntStateOf(0) }
    var st by remember(panelIndex, writeKey) {
        val si = s.stroke
        mutableStateOf(
            if (si in letter.strokes.indices && s.progress <= letter.strokes[si].path.length)
                LetterState(letter, si, TraceState(letter.strokes[si], progress = s.progress, difficulty = difficulty), difficulty = difficulty)
            else LetterState.start(letter, difficulty)
        )
    }
    var time by remember { mutableFloatStateOf(0f) }
    var frame by remember { mutableIntStateOf(0) }
    var anim by remember { mutableStateOf<Anim?>(null) }
    var impacted by remember { mutableStateOf(true) }
    var shownPlayer by remember { mutableIntStateOf(initial.playerHp) }
    var shownEnemy by remember { mutableIntStateOf(initial.enemyHp) }
    var offSeconds by remember { mutableFloatStateOf(0f) }
    var foreground by remember { mutableStateOf(false) }
    var endSoundPlayed by remember { mutableStateOf(initial.ended) }
    var hintOn by remember { mutableStateOf(false) }
    val player = MonsterKind.valueOf(s.player)
    val enemy = MonsterKind.valueOf(s.enemy)

    fun checkpoint() {
        if (!s.ended && anim == null && !st.finished) {
            s = s.copy(stroke = st.stroke, progress = st.cur.progress)
            store.save(s); onState(s)
        }
    }
    /** The state change is applied and saved here, once; the animation only plays it. */
    fun begin(ex: Exchange) {
        s = ex.state
        store.save(s); onState(s)
        if (s.result == Result.Won) store.markDone(s.set, s.battle)
        val kind = MonsterKind.valueOf(ex.kaiju)
        anim = Anim(ex.attacker, kind, ex.variant, time)
        impacted = false
        playSfx(kind.sfx)
    }
    fun afterAnim() {
        if (s.ended) {
            if (!endSoundPlayed) { endSoundPlayed = true; playSfx(if (s.result == Result.Won) SfxKind.Win else SfxKind.Lose) }
        } else { panelIndex = s.letterIndex; writeKey++; offSeconds = 0f; hintOn = false }
    }
    fun failAttempt() {
        offSeconds = 0f
        st = st.up()
        begin(s.failed(random))
    }

    DisposableEffect(Unit) { onDispose { checkpoint(); stopEffects() } }
    LifecycleResumeEffect(Unit) {
        foreground = true
        onPauseOrDispose { foreground = false; checkpoint(); stopEffects() }
    }
    LaunchedEffect(panelIndex, writeKey, anim == null) { if (!s.ended && anim == null) speak(letter.speech) }
    LaunchedEffect(foreground) {
        if (!foreground) return@LaunchedEffect
        var last = 0L
        while (true) withFrameNanos { now ->
            val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
            last = now
            time += dt; frame++
            val a = anim
            if (a != null) {
                val t = time - a.start
                if (!impacted && t >= IMPACT) {
                    impacted = true; shownPlayer = s.playerHp; shownEnemy = s.enemyHp; playSfx(SfxKind.Hit)
                }
                if (t >= ANIM_LEN) { anim = null; shownPlayer = s.playerHp; shownEnemy = s.enemyHp; afterAnim() }
            } else if (!s.ended && !st.finished) {
                offSeconds = AttemptRule.offSeconds(offSeconds, st.cur.active && st.cur.offPath, dt)
                if (AttemptRule.failed(offSeconds)) failAttempt()
            }
        }
    }
    LaunchedEffect(st.finished) {
        if (!st.finished || anim != null || s.ended) return@LaunchedEffect
        speak(letter.speech)
        delay(600)
        begin(s.succeeded(random))
    }

    DesignBox {
        Canvas(Modifier.at(0, 0, 1280, 800).pointerInput(panelIndex, writeKey) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (!foreground || anim != null || s.ended || st.finished) return@awaitEachGesture
                st = st.down((down.position / density).point())
                if (!st.cur.active) return@awaitEachGesture
                hintOn = false
                val stroke = st.stroke
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed || anim != null) break
                    st = st.move((change.position / density).point())
                    change.consume()
                    if (st.stroke != stroke || st.finished) break
                }
                st = st.up()
                checkpoint()
            }
        }) {
            scale(density, Offset.Zero) {
                frame
                drawArenaLayers(scene, time)
                drawFighter(scene, player, Side.Player, anim, time, s.result)
                drawFighter(scene, enemy, Side.Enemy, anim, time, s.result)
                anim?.let { a ->
                    val t = time - a.start
                    if (t in 0.35f..IMPACT) {
                        val fromSide = a.side
                        val src = if (fromSide == Side.Player) player else enemy
                        val dst = if (fromSide == Side.Player) enemy else player
                        val dir = if (fromSide == Side.Player) 1f else -1f
                        val srcX = if (fromSide == Side.Player) PLAYER_X else ENEMY_X
                        val dstX = if (fromSide == Side.Player) ENEMY_X else PLAYER_X
                        drawBattleAttack(a.kaiju, a.variant, mouthOf(src, srcX + 30f * dir, dir), chestOf(dst, dstX, -dir), FEET_Y, (t - 0.35f) / (IMPACT - 0.35f), time)
                    }
                }
                drawBar(585f, 48f, shownPlayer, Color(0xFF48A866))
                drawBar(935f, 48f, shownEnemy, Color(0xFFE08A2F))
                drawWritingPanel(letter, st, hintOn)
            }
        }
        RoundIconButton(IconKind.Back, "กลับและบันทึก", onBack, Modifier.at(20, 20, 90, 96))
        Text("ด่าน ${s.battle + 1}/${BattleJourney.BATTLES}  ${s.letters}  ${min(s.letterIndex + 1, s.letters.length)}/${s.letters.length}",
            color = C.TextBrown, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(122, 28, 360, 36))
        Text("YOU", color = C.TextBrown, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(500, 42, 80, 40))
        Text("COM", color = C.TextBrown, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(850, 42, 80, 40))
        RoundIconButton(if (voiceOn) IconKind.SoundOn else IconKind.SoundOff, "เปิดหรือปิดเสียงอ่าน", toggleVoice, Modifier.at(1185, 20, 80, 96))
        ChunkyButton("ฟังเสียง", { speak(letter.speech) }, 145f, 78f, Tone.Secondary,
            Modifier.at(30, 685, 145, 86), fontSize = 26, icon = IconKind.SoundOn)
        ChunkyButton("ใบ้", { hintOn = true }, 130f, 78f, Tone.Secondary,
            Modifier.at(190, 685, 130, 86), fontSize = 27, icon = IconKind.Bulb)
        ChunkyButton(if (effectsOn) "เอฟเฟกต์ เปิด" else "เอฟเฟกต์ ปิด", toggleEffects, 150f, 70f, Tone.Secondary,
            Modifier.at(330, 690, 150, 78), fontSize = 20)
        if (s.ended && anim == null) {
            val won = s.result == Result.Won
            Text(if (won) "ชนะแล้ว!" else "ไม่เป็นไร ลองอีกครั้งนะ", color = C.TextBrown, fontSize = 60.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(500, 230, 760, 90))
            Text(if (won && s.battle >= BattleJourney.BATTLES - 1) "ครบทั้ง 6 ด่านแล้ว พักสายตาก่อนนะ"
                 else if (won) "พักก่อน หรือไปด่านต่อไปก็ได้" else "ตัวอักษรที่เขียนได้แล้วยังอยู่ครบ", color = C.Ink, fontSize = 30.sp,
                textAlign = TextAlign.Center, modifier = Modifier.at(500, 330, 760, 50))
            if (won) {
                ChunkyButton("พักก่อน", onMenu, 280f, 100f, Tone.Secondary, Modifier.at(600, 420, 280, 108), fontSize = 36)
                if (s.battle < BattleJourney.BATTLES - 1) ChunkyButton("ด่านต่อไป", onNext, 280f, 100f, Tone.Primary, Modifier.at(910, 420, 280, 108), fontSize = 36)
            } else {
                ChunkyButton("พักก่อน", onMenu, 280f, 100f, Tone.Secondary, Modifier.at(600, 420, 280, 108), fontSize = 36)
                ChunkyButton("ลองใหม่", {
                    s = s.retry(); store.save(s); onState(s)
                    shownPlayer = s.playerHp; endSoundPlayed = false; writeKey++; offSeconds = 0f
                }, 280f, 100f, Tone.Primary, Modifier.at(910, 420, 280, 108), fontSize = 36)
            }
        }
    }
}

private fun mouthOf(kind: MonsterKind, feetX: Float, dir: Float): Offset =
    poseMouth(kind, Offset(feetX, FEET_Y), kind.h * KAIJU_SCALE, dir) ?: run {
        val h = kind.h * KAIJU_SCALE
        Offset(feetX + dir * h * kind.aspect * (kind.mx - 0.5f), FEET_Y - h * (1f - kind.my))
    }

private fun chestOf(kind: MonsterKind, feetX: Float, dir: Float): Offset =
    poseChest(kind, Offset(feetX, FEET_Y), kind.h * KAIJU_SCALE, dir) ?: Offset(feetX, FEET_Y - kind.h * KAIJU_SCALE * 0.45f)

private fun DrawScope.drawBar(x: Float, y: Float, hp: Int, color: Color) {
    for (i in 0 until BattleJourney.MAX_HP) {
        val left = x + i * 50f
        val full = i < hp
        drawRoundRect(if (full) color else Color(0x66FFFFFF), Offset(left, y), Size(44f, 28f), CornerRadius(8f))
        drawRoundRect(Color(0xFF5A3410), Offset(left, y), Size(44f, 28f), CornerRadius(8f), style = Stroke(3f))
    }
}

/** Gentle poses only: lean and step to attack, a small wobble when hit, a hop when winning, a soft lean when losing. */
private fun DrawScope.drawFighter(art: BattleArt, kind: MonsterKind, side: Side, anim: Anim?, time: Float, result: Result) {
    val dir = if (side == Side.Player) 1f else -1f
    var dx = 0f; var angle = 0f
    var lift = sin(time * 2.5f + (if (side == Side.Player) 0f else 1.5f)) * 3f
    var squash = 1f
    val a = anim
    if (a != null) {
        val t = time - a.start
        if (a.side == side) {
            dx = when {
                t < 0.3f -> 0f
                t < 0.5f -> 36f * dir * ((t - 0.3f) / 0.2f)
                t < 1.0f -> 36f * dir
                else -> 36f * dir * (1f - ((t - 1f) / 0.6f).coerceIn(0f, 1f))
            }
            if (t < 0.3f) angle = -6f * dir * (t / 0.3f)
        } else if (t >= IMPACT) {
            val k = ((t - IMPACT) / 0.5f).coerceIn(0f, 1f)
            dx = -16f * dir * (1f - k)
            angle = 7f * sin(k * PI.toFloat() * 3f) * (1f - k)
        }
    }
    val outcome = if (result == Result.None) Outcome.None else if ((result == Result.Won) == (side == Side.Player)) Outcome.Won else Outcome.Lost
    val tAnim = anim?.let { time - it.start }
    val pose = PoseLogic.pose(tAnim, anim?.side == side, IMPACT, if (anim == null) outcome else Outcome.None)
    val usePose = hasPoseArt(kind)
    if (result != Result.None && anim == null) {
        val won = (result == Result.Won) == (side == Side.Player)
        if (won) lift = -abs(sin(time * 5f)) * 12f else if (!usePose) { angle = -14f * dir; squash = 0.92f }
    }
    val x = (if (side == Side.Player) PLAYER_X else ENEMY_X) + dx
    drawOval(Color(0x44000000), Offset(x - 90f, FEET_Y - 10f), Size(180f, 24f))
    if (usePose) {
        drawPose(art, kind, pose, Offset(x, FEET_Y), kind.h * KAIJU_SCALE, dir, angle, lift)
        return
    }
    drawKind(kind, Offset(x, FEET_Y), kind.h * KAIJU_SCALE, MonsterPose(angle = angle, scaleX = dir, scaleY = squash, lift = lift))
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
