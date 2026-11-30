package com.example.waterpipe.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.audio.SfxKind
import com.example.waterpipe.domain.Cell
import com.example.waterpipe.domain.GameState
import com.example.waterpipe.domain.Level
import com.example.waterpipe.domain.Piece
import com.example.waterpipe.domain.PieceType
import com.example.waterpipe.domain.Status
import com.example.waterpipe.domain.findHint
import com.example.waterpipe.domain.winningPath
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.IconView
import com.example.waterpipe.ui.art.drawCheckBadge
import com.example.waterpipe.ui.art.drawFlower
import com.example.waterpipe.ui.art.drawIcon
import com.example.waterpipe.ui.art.drawPipe
import com.example.waterpipe.ui.art.drawRock
import com.example.waterpipe.ui.art.drawStub
import com.example.waterpipe.ui.art.drawTap
import com.example.waterpipe.ui.components.Chunky
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.components.rememberAnimationsEnabled
import com.example.waterpipe.ui.components.rememberPulse
import com.example.waterpipe.ui.theme.C
import kotlinx.coroutines.delay
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private const val GAP = 6f

/** Geometry of the board and tray in design dp (SPEC §6). */
private class Geo(val level: Level) {
    val cs: Float = min(150f, min((980f - (level.cols - 1) * GAP) / level.cols, (430f - (level.rows - 1) * GAP) / level.rows))
    val bw = level.cols * cs + (level.cols - 1) * GAP
    val bh = level.rows * cs + (level.rows - 1) * GAP
    val bx = (1280f - bw) / 2f
    val by = 160f + (430f - bh) / 2f
    val tapSize = min(120f, bx - 14f - 48f).coerceAtLeast(70f)
    val n = max(1, level.tray.size)
    val slotW = min(108f, (1056f - 32f - (n - 1) * 8f) / n)
    val slotsX = 48f + (1056f - (n * slotW + (n - 1) * 8f)) / 2f
    val slotY = 612f + (140f - slotW) / 2f
    val trayRect = Rect(48f, 612f, 1104f, 752f)

    fun cellTopLeft(r: Int, c: Int) = Offset(bx + c * (cs + GAP), by + r * (cs + GAP))
    fun cellCenter(cell: Cell) = cellTopLeft(cell.r, cell.c) + Offset(cs / 2, cs / 2)
    fun tapRowY() = by + level.tapRow * (cs + GAP) + cs / 2
    fun plantRowY() = by + level.plantRow * (cs + GAP) + cs / 2
    fun slotTopLeft(i: Int) = Offset(slotsX + i * (slotW + 8f), slotY)
    fun slotRect(i: Int) = Rect(slotTopLeft(i), Size(slotW, slotW))

    fun cellAt(p: Offset): Cell? {
        if (p.x < bx || p.y < by) return null
        val c = floor((p.x - bx) / (cs + GAP)).toInt()
        val r = floor((p.y - by) / (cs + GAP)).toInt()
        if (r !in 0 until level.rows || c !in 0 until level.cols) return null
        val inX = (p.x - bx) - c * (cs + GAP)
        val inY = (p.y - by) - r * (cs + GAP)
        return if (inX <= cs && inY <= cs) Cell(r, c) else null
    }
}

private data class Drag(val piece: Piece, val pos: Offset, val over: Cell?, val trayId: Int?, val fromCell: Cell?)

@Composable
fun PlayScreen(
    level: Level,
    alreadyDone: Boolean,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onHome: () -> Unit,
    onWon: () -> Unit,
    playSfx: (SfxKind) -> Unit,
) {
    val geo = remember(level.id) { Geo(level) }
    var state by remember(level.id) { mutableStateOf(GameState.initial(level)) }
    var drag by remember(level.id) { mutableStateOf<Drag?>(null) }
    var wet by remember(level.id) { mutableIntStateOf(0) }
    val bloom = remember(level.id) { Animatable(0f) }
    val pulse by rememberPulse(800)
    val anim = rememberAnimationsEnabled()
    val haptics = LocalHapticFeedback.current

    fun commit(next: GameState) {
        state = if (next.status == Status.Playing && next.isWon()) next.withStatus(Status.Flowing) else next
    }

    // Water flows along the route, the flower blooms, then the level is recorded (no input is accepted meanwhile).
    LaunchedEffect(state.status) {
        if (state.status == Status.Flowing) {
            val path = winningPath(level, state.grid) ?: emptyList()
            playSfx(SfxKind.Water)
            if (anim) {
                for (i in 1..path.size) { wet = i; playSfx(SfxKind.Tick); delay(260) }
                playSfx(SfxKind.Bloom)
                bloom.animateTo(1f, tween(800))
                delay(500)
            } else {
                wet = path.size
                bloom.snapTo(1f)
                delay(300)
            }
            state = state.withStatus(Status.Complete)
            onWon()
        }
    }

    DesignBox {
        Canvas(
            Modifier.at(0, 0, 1280, 800).pointerInput(level.id) {
                awaitEachGesture {
                    val d = density
                    val down = awaitFirstDown()
                    val start = down.position / d
                    if (state.status != Status.Playing) return@awaitEachGesture
                    state = state.clearHint()
                    var trayId: Int? = null
                    var fromCell: Cell? = null
                    var piece: Piece? = null
                    for (item in state.tray) if (geo.slotRect(item.id).contains(start)) { trayId = item.id; piece = item.piece }
                    if (piece == null) {
                        val cell = geo.cellAt(start)
                        if (cell != null && cell in state.placedFrom) { fromCell = cell; piece = state.grid[cell] }
                    }
                    if (piece == null) return@awaitEachGesture
                    playSfx(SfxKind.Pick)
                    var moved = false
                    var pos = start
                    var released = false
                    var endTime = down.uptimeMillis
                    while (!released) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        pos = change.position / d
                        endTime = change.uptimeMillis
                        if (!change.pressed) { released = true } else if ((pos - start).getDistance() > 10f) moved = true
                        change.consume()
                        if (moved && !released) {
                            val over = geo.cellAt(pos)?.takeIf { state.canPlace(it) }
                            drag = Drag(piece, pos, over, trayId, fromCell)
                        }
                    }
                    drag = null
                    if (!released) return@awaitEachGesture
                    if (!moved) {
                        // short tap (<10dp, <250 ms): rotate when the level allows it; a long press without movement does nothing
                        if (endTime - down.uptimeMillis < 250L) {
                            val next = if (trayId != null) state.rotateTray(trayId) else state.rotateCell(fromCell!!)
                            if (next !== state) { playSfx(SfxKind.Tick); commit(next) }
                        }
                        return@awaitEachGesture
                    }
                    val over = geo.cellAt(pos)?.takeIf { state.canPlace(it) }
                    if (trayId != null) {
                        if (over != null) { commit(state.place(trayId, over)); playSfx(SfxKind.Place); haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        else playSfx(SfxKind.Invalid)
                    } else if (fromCell != null) {
                        if (over != null) { commit(state.move(fromCell, over)); playSfx(SfxKind.Place); haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        else if (geo.trayRect.contains(pos)) { commit(state.returnToTray(fromCell)); playSfx(SfxKind.Pick) }
                        else playSfx(SfxKind.Invalid)
                    }
                }
            },
        ) {
            scale(density, Offset.Zero) {
                drawBoard(geo, state, drag, wet, bloom.value, pulse)
            }
        }

        // top bar
        RoundIconButton(IconKind.Home, stringResource(R.string.home), onHome, Modifier.at(48, 40, 96, 104))
        Box(
            Modifier.at(440, 44, 400, 88).background(Color.White, RoundedCornerShape(44.dp)).border(5.dp, C.PrimaryBorder, RoundedCornerShape(44.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.level_n, level.id), color = C.TextBrown, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(14.dp))
                IconView(if (alreadyDone) IconKind.Star else IconKind.StarEmpty, 52.dp)
            }
        }
        Chunky(156f, 96f, Tone.Primary, onClick = {
            if (state.status == Status.Playing) {
                val hint = findHint(state)
                if (hint != null) state = state.copy(hint = hint)
            }
        }, modifier = Modifier.at(880, 44, 156, 104), description = stringResource(R.string.hint_desc)) {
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
        // reset
        RoundIconButton(IconKind.Reset, stringResource(R.string.reset_desc), {
            if (state.status == Status.Playing) state = state.reset()
        }, Modifier.at(1136, 612, 96, 104), tone = Tone.Secondary)
        Text(stringResource(R.string.reset), color = C.TextBrown, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(1120, 722, 128, 32), maxLines = 1)
    }
}

private fun DrawScope.dashedRing(color: Color, tl: Offset, s: Float, width: Float, radius: Float = 14f) {
    drawRoundRect(color, tl, Size(s, s), CornerRadius(radius), style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))))
}

private fun DrawScope.solidRing(color: Color, tl: Offset, s: Float, width: Float, radius: Float = 14f) {
    drawRoundRect(color, tl, Size(s, s), CornerRadius(radius), style = Stroke(width))
}

private fun DrawScope.drawBoard(geo: Geo, state: GameState, drag: Drag?, wetCount: Int, bloom: Float, pulse: Float) {
    val level = geo.level
    val cs = geo.cs
    val path = if (wetCount > 0) winningPath(level, state.grid) ?: emptyList() else emptyList()
    val wetCells = path.take(wetCount).toSet()
    val flowing = state.status != Status.Playing

    // board frame
    drawRoundRect(C.Wood, Offset(geo.bx - 14f, geo.by - 14f), Size(geo.bw + 28f, geo.bh + 28f), CornerRadius(26f))
    drawRoundRect(C.WoodBorder, Offset(geo.bx - 14f, geo.by - 14f), Size(geo.bw + 28f, geo.bh + 28f), CornerRadius(26f), style = Stroke(6f))

    // tap + flower with their stubs
    val tapY = geo.tapRowY()
    val tapX = geo.bx - 14f - geo.tapSize + 10f
    drawTap(Offset(tapX, tapY - geo.tapSize * 0.57f), geo.tapSize)
    drawStub(Offset(tapX + geo.tapSize * 0.9f, tapY), Offset(geo.bx, tapY), 22f, wetCount > 0)
    val plantY = geo.plantRowY()
    drawStub(Offset(geo.bx + geo.bw, plantY), Offset(geo.bx + geo.bw + 36f, plantY), 22f, path.isNotEmpty() && wetCount >= path.size)
    drawFlower(Offset(geo.bx + geo.bw + 14f + 62f, plantY - 4f), 50f, bloom)

    // cells
    for (r in 0 until level.rows) for (c in 0 until level.cols) {
        val cell = Cell(r, c)
        val tl = geo.cellTopLeft(r, c)
        val fixed = level.fixed[cell]
        val placed = if (cell in state.placedFrom) state.grid[cell] else null
        val hiddenByDrag = drag?.fromCell == cell
        when {
            cell in level.rocks -> {
                drawRoundRect(Color(0xFFBFE8A8), tl, Size(cs, cs), CornerRadius(14f))
                drawRock(tl, cs)
            }
            fixed != null -> {
                drawRoundRect(C.FixedPlate, tl, Size(cs, cs), CornerRadius(14f))
                drawRoundRect(Color(0xFF8E9AAB), tl, Size(cs, cs), CornerRadius(14f), style = Stroke(4f))
                for (dx in listOf(0.1f, 0.9f)) for (dy in listOf(0.1f, 0.9f)) drawCircle(Color(0xFF8E9AAB), 6f, tl + Offset(cs * dx, cs * dy))
                drawPipe(fixed, tl, cs, cell in wetCells)
            }
            placed != null && !hiddenByDrag -> {
                drawRoundRect(C.Cell, tl, Size(cs, cs), CornerRadius(14f))
                drawRoundRect(C.CellBorder, tl, Size(cs, cs), CornerRadius(14f), style = Stroke(4f))
                drawPipe(placed, tl, cs, cell in wetCells)
            }
            else -> {
                drawRoundRect(C.Cell.copy(alpha = 0.75f), tl, Size(cs, cs), CornerRadius(14f))
                dashedRing(C.CellBorder, tl, cs, 4f)
            }
        }
        if (cell == state.selected && !flowing && placed != null) {
            solidRing(C.Selected, tl, cs, 8f)
            if (level.rotatable) {
                drawCircle(C.Selected, 22f, tl + Offset(cs - 18f, 18f))
                drawIcon(IconKind.Rotate, tl + Offset(cs - 32f, 4f), 28f, Color.White)
            }
        }
    }

    // hint
    val hint = state.hint
    if (hint != null) {
        val ring = 6f + 4f * pulse
        val target = geo.cellTopLeft(hint.cell.r, hint.cell.c)
        solidRing(C.Hint, target - Offset(4f, 4f), cs + 8f, ring)
        drawCircle(C.Hint, 22f, target + Offset(24f, 24f))
        drawIcon(IconKind.Bulb, target + Offset(8f, 8f), 32f, C.ButtonText)
        var from: Offset? = null
        if (hint.trayItemId != null) {
            val slot = geo.slotTopLeft(hint.trayItemId)
            solidRing(C.Hint, slot - Offset(4f, 4f), geo.slotW + 8f, ring)
            from = slot + Offset(geo.slotW / 2, 0f)
        } else if (hint.placedCell != null && hint.placedCell != hint.cell) {
            val pc = geo.cellTopLeft(hint.placedCell.r, hint.placedCell.c)
            solidRing(C.Hint, pc - Offset(4f, 4f), cs + 8f, ring)
            from = pc + Offset(cs / 2, cs / 2)
        }
        if (from != null) drawHintArrow(from, geo.cellCenter(hint.cell))
    }

    // level 1 coach arrow
    if (level.id == 1 && state.placedFrom.isEmpty() && hint == null && state.status == Status.Playing) {
        val target = level.solution.keys.sortedWith(compareBy({ it.r }, { it.c })).firstOrNull { it !in state.grid }
        if (target != null) {
            val tl = geo.cellTopLeft(target.r, target.c)
            val bob = 10f * pulse
            val x = tl.x + cs / 2
            val y = tl.y - 8f - bob
            val arrow = Path().apply { moveTo(x - 24f, y - 40f); lineTo(x + 24f, y - 40f); lineTo(x, y); close() }
            drawPath(arrow, C.Hint)
            drawPath(arrow, C.PrimaryBorder, style = Stroke(4f))
        }
    }

    // tray
    val t = geo.trayRect
    drawRoundRect(C.Wood, t.topLeft, t.size, CornerRadius(28f))
    drawRoundRect(C.WoodBorder, t.topLeft, t.size, CornerRadius(28f), style = Stroke(6f))
    for (i in 0 until level.tray.size) {
        val tl = geo.slotTopLeft(i)
        val item = state.tray.firstOrNull { it.id == i }
        if (item == null || drag?.trayId == i) {
            drawRoundRect(Color.Black.copy(alpha = 0.18f), tl, Size(geo.slotW, geo.slotW), CornerRadius(14f))
            dashedRing(C.Cell, tl, geo.slotW, 4f)
        } else {
            drawRoundRect(C.Cell, tl, Size(geo.slotW, geo.slotW), CornerRadius(14f))
            drawRoundRect(C.CellBorder, tl, Size(geo.slotW, geo.slotW), CornerRadius(14f), style = Stroke(4f))
            drawPipe(item.piece, tl, geo.slotW, false)
        }
    }

    // valid drop target + dragged piece
    if (drag != null) {
        val over = drag.over
        if (over != null) {
            val tl = geo.cellTopLeft(over.r, over.c)
            dashedRing(C.Valid, tl - Offset(4f, 4f), cs + 8f, 7f)
            drawCheckBadge(tl + Offset(cs - 10f, 10f), 20f)
        }
        val size = cs * 1.1f
        val tl = drag.pos - Offset(size / 2, size / 2)
        drawRoundRect(Color.Black.copy(alpha = 0.25f), tl + Offset(8f, 12f), Size(size, size), CornerRadius(16f))
        drawRoundRect(C.Cell, tl, Size(size, size), CornerRadius(16f))
        drawPipe(drag.piece, tl, size, false)
    }
}

private fun DrawScope.drawHintArrow(from: Offset, to: Offset) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
    val v = to - from
    val len = v.getDistance()
    if (len < 1f) return
    val dir = v / len
    val end = to - dir * 40f
    drawLine(C.Hint, from, end, strokeWidth = 8f, pathEffect = dash)
    val side = Offset(-dir.y, dir.x)
    val head = Path().apply {
        moveTo((end + dir * 22f).x, (end + dir * 22f).y)
        lineTo((end + side * 16f).x, (end + side * 16f).y)
        lineTo((end - side * 16f).x, (end - side * 16f).y)
        close()
    }
    drawPath(head, C.Hint)
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun PlayPreview() {
    val level = Level(
        id = 1, group = "A", rows = 3, cols = 4, tapRow = 1, plantRow = 1, rotatable = false,
        fixed = mapOf(Cell(1, 0) to Piece(PieceType.STRAIGHT, 0), Cell(1, 3) to Piece(PieceType.STRAIGHT, 0)),
        rocks = emptySet(), tray = listOf(Piece(PieceType.STRAIGHT, 0), Piece(PieceType.STRAIGHT, 0)),
        solution = mapOf(Cell(1, 1) to Piece(PieceType.STRAIGHT, 0), Cell(1, 2) to Piece(PieceType.STRAIGHT, 0)),
    )
    PlayScreen(level, false, true, {}, {}, {}, {})
}
