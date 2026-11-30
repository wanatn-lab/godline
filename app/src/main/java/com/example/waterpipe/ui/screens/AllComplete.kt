package com.example.waterpipe.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.domain.LEVEL_COUNT
import com.example.waterpipe.ui.art.drawFlower
import com.example.waterpipe.ui.art.drawStar
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.StarChip
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.components.rememberPulse
import com.example.waterpipe.ui.theme.C

@Composable
fun AllCompleteScreen(onReplay: () -> Unit, onLevels: () -> Unit) {
    val sway by rememberPulse(1500)
    DesignBox {
        Text(stringResource(R.string.garden_full), color = C.TextBrown, fontSize = 76.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(240, 40, 800, 110))
        StarChip(LEVEL_COUNT, stringResource(R.string.stars_total_desc, LEVEL_COUNT), Modifier.at(48, 40, 188, 88))
        Canvas(Modifier.at(40, 160, 1200, 90)) {
            val d = density
            for (i in 0 until LEVEL_COUNT) drawStar((20f + (i % 15) * 80f) * d, (23f + (i / 15) * 45f) * d, 19f * d)
        }
        Canvas(Modifier.at(40, 280, 1200, 280)) {
            val d = density
            for (i in 0 until LEVEL_COUNT) {
                val row = i / 15
                val col = i % 15
                val x = 40f + col * 80f
                drawFlower(Offset(x * d, (row * 130f + 100f) * d), 28f * d, 1f, sway = if (i % 2 == 0) sway - 0.5f else 0.5f - sway)
            }
        }
        ChunkyButton(stringResource(R.string.play_again), onReplay, 360f, 104f, Tone.Primary, Modifier.at(260, 620, 360, 112), fontSize = 40)
        ChunkyButton(stringResource(R.string.select_level), onLevels, 360f, 104f, Tone.Secondary, Modifier.at(660, 620, 360, 112), fontSize = 40)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun AllCompletePreview() = AllCompleteScreen({}, {})
