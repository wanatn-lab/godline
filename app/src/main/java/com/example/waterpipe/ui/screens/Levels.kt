package com.example.waterpipe.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.scale
import com.example.waterpipe.R
import com.example.waterpipe.domain.Progress
import com.example.waterpipe.domain.LEVEL_COUNT
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.IconView
import com.example.waterpipe.ui.art.drawCheckBadge
import com.example.waterpipe.ui.art.drawStar
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.StarChip
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.components.rememberPulse
import com.example.waterpipe.ui.theme.C

private const val NODE = 112f
private const val GAP = 28f

private fun zoneFor(id: Int) = when (id) {
    in 1..5 -> R.string.zone_a
    in 6..8 -> R.string.zone_b
    in 9..10 -> R.string.zone_c
    in 11..12 -> R.string.zone_d
    in 13..15 -> R.string.zone_e
    in 16..20 -> R.string.zone_f
    in 21..25 -> R.string.zone_g
    else -> R.string.zone_h
}

@Composable
fun LevelsScreen(progress: Progress, onBack: () -> Unit, onPlay: (Int) -> Unit, onLocked: () -> Unit) {
    val pulse by rememberPulse(900)
    val current = progress.continueLevel()
    DesignBox {
        RoundIconButton(IconKind.Back, stringResource(R.string.back), onBack, Modifier.at(48, 40, 96, 104))
        Text(stringResource(R.string.select_level), color = C.TextBrown, fontSize = 56.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(420, 44, 440, 90))
        StarChip(progress.stars, stringResource(R.string.stars_total_desc, progress.stars), Modifier.at(1044, 40, 188, 88))

        // The garden path scrolls horizontally to show every level.
        val stripW = 48f * 2 + LEVEL_COUNT * NODE + (LEVEL_COUNT - 1) * GAP
        Box(Modifier.at(0, 230, 1280, 330).horizontalScroll(rememberScrollState())) {
            Box(Modifier.requiredWidth(stripW.dp).height(330.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val d = density
                    drawLine(C.Wood, Offset(48f * d, 190f * d), Offset((stripW - 48f) * d, 190f * d), strokeWidth = 18f * d)
                }
                for (id in 1..LEVEL_COUNT) {
                    val x = 48f + (id - 1) * (NODE + GAP)
                    val zoneStart = id == 1 || zoneFor(id) != zoneFor(id - 1)
                    if (zoneStart) {
                        Box(
                            Modifier.offset(x.dp, 0.dp).size(150.dp, 60.dp)
                                .background(C.Wood, RoundedCornerShape(16.dp)).border(4.dp, C.WoodBorder, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) { Text(stringResource(zoneFor(id)), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold) }
                    }
                    val done = id in progress.completed
                    val open = progress.unlocked(id)
                    val desc = when {
                        done -> stringResource(R.string.level_done, id)
                        open -> stringResource(R.string.level_open, id)
                        else -> stringResource(R.string.level_locked)
                    }
                    val isCurrent = open && !done && id == current
                    Box(
                        Modifier.offset(x.dp, 134.dp).size(NODE.dp)
                            .scale(if (isCurrent) 1f + 0.08f * pulse else 1f)
                            .semantics { contentDescription = desc }
                            .clickable(role = Role.Button) { if (open) onPlay(id) else onLocked() },
                    ) {
                        val fill = if (done) C.Success else if (open) C.Primary else C.Locked
                        val edge = if (done) C.SuccessBorder else if (open) C.PrimaryBorder else C.LockedBorder
                        Box(Modifier.fillMaxSize().background(fill, CircleShape).border(6.dp, edge, CircleShape), contentAlignment = Alignment.Center) {
                            if (open) Text("$id", color = C.ButtonText, fontSize = 52.sp, fontWeight = FontWeight.Bold)
                            else IconView(IconKind.Lock, 60.dp, C.LockedBorder)
                        }
                        if (done) {
                            Canvas(Modifier.fillMaxSize()) {
                                val d = density
                                drawCheckBadge(Offset(size.width - 12f * d, 16f * d), 18f * d)
                                drawStar(size.width / 2, size.height + 14f * d, 24f * d)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun LevelsPreview() = LevelsScreen(Progress(completed = setOf(1, 2, 3)), {}, {}, {})
