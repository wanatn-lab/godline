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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.domain.LEVEL_COUNT
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.drawFlower
import com.example.waterpipe.ui.art.drawStar
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.StarChip
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.components.rememberAnimationsEnabled
import com.example.waterpipe.ui.components.rememberPulse
import com.example.waterpipe.ui.theme.C

@Composable
fun CompleteScreen(
    levelId: Int,
    stars: Int,
    voiceOn: Boolean,
    onSpeak: (String) -> Unit,
    onReplay: () -> Unit,
    onNext: () -> Unit,
    onAllComplete: () -> Unit,
    onLevels: () -> Unit,
) {
    val anim = rememberAnimationsEnabled()
    val pop = remember { Animatable(if (anim) 0f else 1f) }
    LaunchedEffect(Unit) { if (anim) pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    val sway = rememberPulse(1200)
    val praise = stringResource(R.string.well_done)
    val drank = stringResource(R.string.flower_drank)
    DesignBox {
        Box(Modifier.at(0, 0, 1280, 800).background(C.Dim))
        Box(
            Modifier.at(200, 80, 880, 640)
                .background(Color.White, RoundedCornerShape(48.dp))
                .border(6.dp, C.WoodBorder, RoundedCornerShape(48.dp)),
        ) {
            Canvas(Modifier.at(340, 10, 200, 190).scale(pop.value)) { drawStar(size.width / 2, size.height / 2, size.width * 0.5f) }
            Text(praise, color = C.TextBrown, fontSize = 60.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(40, 200, 800, 84))
            Text(drank, color = C.Ink, fontSize = 36.sp, textAlign = TextAlign.Center, modifier = Modifier.at(120, 290, 560, 56))
            RoundIconButton(
                if (voiceOn) IconKind.Speaker else IconKind.SpeakerOff, stringResource(R.string.speak),
                { onSpeak("$praise $drank") }, Modifier.at(700, 270, 96, 104), size = 88f, enabled = voiceOn,
            )
            Canvas(Modifier.at(30, 220, 180, 200)) { drawFlower(Offset(size.width / 2, size.height / 2), 60f * density, 1f, sway = sway.value - 0.5f) }
            StarChip(stars, stringResource(R.string.stars_total_desc, stars), Modifier.at(646, 90, 188, 88))
            ChunkyButton(stringResource(R.string.play_again), onReplay, 250f, 96f, Tone.Secondary, Modifier.at(30, 470, 250, 104), fontSize = 32)
            if (stars == LEVEL_COUNT) {
                ChunkyButton(stringResource(R.string.go_all_complete), onAllComplete, 290f, 112f, Tone.Primary, Modifier.at(300, 456, 290, 120), fontSize = 28)
            } else if (levelId < LEVEL_COUNT) {
                ChunkyButton(stringResource(R.string.next_level), onNext, 290f, 112f, Tone.Primary, Modifier.at(300, 456, 290, 120), fontSize = 40)
            } else {
                ChunkyButton(stringResource(R.string.select_level), onLevels, 290f, 112f, Tone.Primary, Modifier.at(300, 456, 290, 120), fontSize = 32)
            }
            ChunkyButton(stringResource(R.string.select_level), onLevels, 250f, 96f, Tone.Secondary, Modifier.at(600, 470, 250, 104), fontSize = 32)
        }
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun CompletePreview() = CompleteScreen(4, 4, true, {}, {}, {}, {}, {})
