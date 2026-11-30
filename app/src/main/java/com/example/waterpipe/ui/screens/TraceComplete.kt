package com.example.waterpipe.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.ui.art.drawMonster
import com.example.waterpipe.ui.art.drawBuilding
import com.example.waterpipe.ui.art.drawPerson
import com.example.waterpipe.ui.art.drawStar
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.StarChip
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.components.rememberAnimationsEnabled
import com.example.waterpipe.ui.components.rememberPulse
import com.example.waterpipe.ui.theme.C

@Composable
fun TraceCompleteScreen(levelId: Int, stars: Int, onReplay: () -> Unit, onNext: () -> Unit, onLevels: () -> Unit, total: Int = 52, starsDesc: String? = null) {
    val anim = rememberAnimationsEnabled()
    val pop = remember { Animatable(if (anim) 0f else 1f) }
    LaunchedEffect(Unit) { if (anim) pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    val beat by rememberPulse(1000)
    DesignBox {
        Box(Modifier.at(0, 0, 1280, 800).background(C.Dim))
        Box(
            Modifier.at(200, 80, 880, 640)
                .background(Color.White, RoundedCornerShape(48.dp))
                .border(6.dp, C.WoodBorder, RoundedCornerShape(48.dp)),
        ) {
            Canvas(Modifier.at(340, 10, 200, 190).scale(pop.value)) { drawStar(size.width / 2, size.height / 2, size.width * 0.5f) }
            Text(stringResource(R.string.trace_found), color = C.TextBrown, fontSize = 56.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(40, 200, 800, 80))
            Text(stringResource(R.string.trace_hug), color = C.Ink, fontSize = 34.sp, textAlign = TextAlign.Center, modifier = Modifier.at(120, 284, 640, 52))
            Canvas(Modifier.at(290, 330, 300, 140)) {
                scale(density, Offset.Zero) {
                    scale(0.48f, Offset.Zero) { drawMonster(Offset(300f, 285f), 200f, 1f, 0f)
                    drawBuilding(Offset(560f, 285f), 150f, 200f, 1f, 0f) }
                }
            }
            StarChip(stars, starsDesc ?: stringResource(R.string.trace_stars_total_desc, stars), Modifier.at(646, 90, 188, 88), total = total)
            ChunkyButton(stringResource(R.string.play_again), onReplay, 250f, 96f, Tone.Secondary, Modifier.at(30, 490, 250, 104), fontSize = 32)
            if (levelId < total) {
                ChunkyButton(stringResource(R.string.next_level), onNext, 290f, 112f, Tone.Primary, Modifier.at(300, 476, 290, 120), fontSize = 40)
            }
            ChunkyButton(stringResource(R.string.select_level), onLevels, 250f, 96f, Tone.Secondary, Modifier.at(600, 490, 250, 104), fontSize = 32)
        }
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun TraceCompletePreview() = TraceCompleteScreen(4, 4, {}, {}, {})
