package com.example.waterpipe.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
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
import com.example.waterpipe.R
import com.example.waterpipe.domain.tracing.Letters
import com.example.waterpipe.domain.tracing.TraceDifficulty
import com.example.waterpipe.domain.tracing.TracingProgress
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.drawCheckBadge
import com.example.waterpipe.ui.art.drawStar
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.StarChip
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.components.rememberPulse
import com.example.waterpipe.ui.theme.C

/** 15 tracing levels; every level can be opened at any time. */
@Composable
fun TraceLevelsScreen(progress: TracingProgress, onBack: () -> Unit, onPlay: (Int) -> Unit, onHowTo: () -> Unit, onDifficulty: (TraceDifficulty) -> Unit = {}) {
    val pulse by rememberPulse(900)
    var set by remember { mutableIntStateOf(0) }
    val firstOpen = (1..52).firstOrNull { it !in progress.completed }
    DesignBox {
        RoundIconButton(IconKind.Back, stringResource(R.string.back), onBack, Modifier.at(48, 40, 96, 104))
        Text(stringResource(R.string.trace_title), color = C.TextBrown, fontSize = 52.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(180, 48, 460, 90), maxLines = 1)
        ChunkyButton(stringResource(R.string.how_to_play), onHowTo, 240f, 88f, Tone.Secondary, Modifier.at(720, 44, 240, 96), fontSize = 30)
        StarChip(progress.stars, stringResource(R.string.trace_stars_total_desc, progress.stars), Modifier.at(1044, 40, 188, 88), total = 52)
        // difficulty: narrower corridor = steadier pencil hold
        val labels = listOf(R.string.diff_easy, R.string.diff_medium, R.string.diff_steady)
        TraceDifficulty.values().forEachIndexed { i, dff ->
            val on = progress.difficulty == dff
            val label = stringResource(labels[i])
            Box(
                Modifier.at(184 + i * 236, 148, 220, 46)
                    .semantics { contentDescription = label }
                    .background(if (on) C.Primary else Color.White.copy(alpha = 0.7f), CircleShape)
                    .border(4.dp, if (on) C.PrimaryBorder else C.TextBrown.copy(alpha = 0.3f), CircleShape)
                    .clickable(role = Role.Button) { onDifficulty(dff) },
                contentAlignment = Alignment.Center,
            ) { Text(label, color = C.TextBrown, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
        }
        // two sets: capitals and lowercase
        listOf("ABC", "abc").forEachIndexed { i, label ->
            val on = set == i
            Box(
                Modifier.at(900 + i * 170, 148, 150, 46)
                    .semantics { contentDescription = label }
                    .background(if (on) C.Primary else Color.White.copy(alpha = 0.7f), CircleShape)
                    .border(4.dp, if (on) C.PrimaryBorder else C.TextBrown.copy(alpha = 0.3f), CircleShape)
                    .clickable(role = Role.Button) { set = i },
                contentAlignment = Alignment.Center,
            ) { Text(label, color = C.TextBrown, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
        }
        for (id in (set * 26 + 1)..(set * 26 + 26)) {
            val col = (id - 1 - set * 26) % 7
            val row = (id - 1 - set * 26) / 7
            val x = 118 + col * 148
            val y = 214 + row * 136
            val done = id in progress.completed
            val desc = if (done) stringResource(R.string.trace_level_done, id) else stringResource(R.string.trace_level_open, id)
            Box(
                Modifier.at(x, y, 100, 100)
                    .scale(if (id == firstOpen) 1f + 0.08f * pulse else 1f)
                    .semantics { contentDescription = desc }
                    .clickable(role = Role.Button) { onPlay(id) },
            ) {
                val fill = if (done) C.Success else C.Primary
                val edge = if (done) C.SuccessBorder else C.PrimaryBorder
                Box(Modifier.fillMaxSize().background(fill, CircleShape).border(6.dp, edge, CircleShape), contentAlignment = Alignment.Center) {
                    Text(Letters.byId(id).ch.toString(), color = C.ButtonText, fontSize = 52.sp, fontWeight = FontWeight.Bold)
                }
                if (done) {
                    Canvas(Modifier.fillMaxSize()) {
                        val d = density
                        drawCheckBadge(Offset(size.width - 12f * d, 16f * d), 18f * d)
                        drawStar(size.width / 2, size.height + 12f * d, 20f * d)
                    }
                }
            }
        }
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun TraceLevelsPreview() = TraceLevelsScreen(TracingProgress(setOf(2, 5)), {}, {}, {})
